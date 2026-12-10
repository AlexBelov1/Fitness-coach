// === START CoachViewModel.kt ===
package com.example.coach.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.db.AppDatabase
import com.example.coach.data.db.ExerciseEntity
import com.example.coach.data.db.LogEntity
import com.example.coach.data.db.MeasurementEntity
import com.example.coach.data.db.ProfileEntity
import com.example.coach.data.db.ProgramEntity
import com.example.coach.data.db.SetLogEntity
import com.example.coach.data.db.WeightLogEntity
import com.example.coach.data.db.WorkoutDayEntity
import com.example.coach.domain.AchievementEngine
import com.example.coach.domain.Periodization
import com.example.coach.domain.Phase
import com.example.coach.domain.TdeeEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CoachViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)

    val profile = db.profile().flow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val program = db.program().flowLatest()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val logs = db.log().flowAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val weights = db.weightLog().flowAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val measurements = db.measurement().flowAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val achievements = db.achievement().flowAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val currentDays = program.flatMapLatest { p ->
        if (p == null) flowOf(emptyList()) else db.day().flowFor(p.id)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

       fun exercisesFor(dayId: Long): Flow<List<ExerciseEntity>> =
        db.exercise().flowFor(dayId)

    fun setHistoryFor(name: String): Flow<List<SetLogEntity>> =
        db.setLog().flowForExercise(name)

    // ============================ ПРОФИЛЬ ============================

    fun saveProfile(p: ProfileEntity, regenerate: Boolean = false) {
        viewModelScope.launch {
            db.profile().save(p)
            if (regenerate) generateProgram(p)
        }
    }

    private suspend fun generateProgram(p: ProfileEntity) {
        db.program().clear()
        val created = db.program().insert(
            ProgramEntity(
                goal = p.goal,
                level = p.level,
                daysPerWeek = p.daysPerWeek,
                createdAt = System.currentTimeMillis()
            )
        )
        val plan = ProgramGenerator.generate(p)
        plan.days.forEachIndexed { di, d ->
            val dayId = db.day().insert(
                WorkoutDayEntity(programId = created, name = d.name, orderIndex = di)
            )
            d.exercises.forEachIndexed { ei, ex ->
                db.exercise().insert(
                    ExerciseEntity(
                        dayId = dayId,
                        name = ex.name,
                        sets = ex.sets,
                        repsLow = ex.repsLow,
                        repsHigh = ex.repsHigh,
                        restSec = ex.restSec,
                        isCompound = ex.isCompound,
                        orderIndex = ei,
                        currentWeightKg = ProgramGenerator.estimateStartingWeight(ex.name, p)
                    )
                )
            }
        }
    }

    // ============================ ЛОГИРОВАНИЕ ============================

    fun logWorkout(
        dayName: String,
        completed: Boolean,
        exercises: List<ExerciseEntity>,
        setLogs: List<SetLogEntity>
    ) {
        viewModelScope.launch {
            val vol = setLogs.sumOf { it.sets * it.reps * it.weightKg }
            val avgRpe = setLogs.map { it.rpe }
                .let { if (it.isEmpty()) 7 else it.average().toInt() }
            val prog = db.program().latest()

            val entryId = db.log().insert(
                LogEntity(
                    date = System.currentTimeMillis(),
                    dayName = dayName,
                    completed = completed,
                    volume = vol,
                    rpe = avgRpe,
                    isDeload = prog?.phase == Phase.DELOAD.name
                )
            )
            db.setLog().insertAll(setLogs.map { it.copy(entryId = entryId) })

            val profileNow = db.profile().get() ?: return@launch
            setLogs.groupBy { it.exerciseName }.forEach { (name, logsForEx) ->
                val current = db.exercise().byName(name)?.currentWeightKg ?: return@forEach
                if (current <= 0) return@forEach
                val step = progressionStep(name, profileNow.level)
                val rpeAvg = logsForEx.map { it.rpe }.average()
                val newW = when {
                    rpeAvg <= 7.0 -> current + step
                    rpeAvg >= 9.5 -> current * 0.95
                    rpeAvg >= 9.0 -> current
                    else -> current + step * 0.5
                }
                db.exercise().updateWeight(name, kotlin.math.round(newW * 2) / 2.0)
            }

            val p = db.profile().get() ?: return@launch
            val (newStreak, best, at) = AchievementEngine.nextStreak(p, System.currentTimeMillis())
            db.profile().updateStreak(newStreak, best, at)

            val unlocked = db.achievement().all().map { it.code }.toSet()
            AchievementEngine.evaluate(p, db.log().all(), setLogs, unlocked).forEach {
                db.achievement().unlock(AchievementEngine.toEntity(it, System.currentTimeMillis()))
            }

            val progAfter = db.program().latest()
            if (progAfter != null) {
                val completedCount = db.log().all().count { it.completed }
                val weeksPassed = completedCount / progAfter.daysPerWeek.coerceAtLeast(1)
                if (weeksPassed > progAfter.mesocycleWeek - 1) {
                    val (nextWeek, nextPhase) =
                        Periodization.nextWeekState(progAfter, db.log().all())
                    db.program().advance(progAfter.id, nextWeek, nextPhase.name)
                    db.program().latest()?.let { applyPhase(it) }
                }
            }
                        // Обновить виджет после сохранения тренировки
            com.example.coach.widget.TrainerWidget().updateAll(getApplication())
        }
    }

    private suspend fun applyPhase(prog: ProgramEntity) {
        val phase = runCatching { Phase.valueOf(prog.phase) }
            .getOrDefault(Phase.ACCUMULATION)
        db.day().forProgram(prog.id).forEach { d ->
            db.exercise().forDay(d.id).forEach { ex ->
                val target = (ex.sets * Periodization.setsMultiplier(phase))
                    .toInt().coerceAtLeast(1)
                db.exercise().updateSets(d.id, ex.name, target)
            }
        }
    }

    private fun progressionStep(name: String, level: String): Double {
        val info = ExerciseLibrary.info(name)
        val base = if (info?.compound == true) 2.5 else 1.0
        return when (level) {
            "ADVANCED" -> base * 0.6
            else -> base
        }
    }

    // ============================ ВЕС / TDEE ============================

    fun addWeight(kg: Double) {
        viewModelScope.launch {
            db.weightLog().insert(
                WeightLogEntity(date = System.currentTimeMillis(), weightKg = kg)
            )
            val p = db.profile().get() ?: return@launch
            db.profile().save(p.copy(weightKg = kg))

            val tdee = estimateTdee(p)
            val target = targetKcal(tdee, p.goal)
            val adj = (target - tdee).toDouble()
            val newTdee = TdeeEngine.calibrate(db.weightLog().last14(), tdee, adj)
            if (newTdee != null) db.profile().updateTdee(newTdee)
        }
    }

    fun addMeasurement(m: MeasurementEntity) {
        viewModelScope.launch { db.measurement().insert(m) }
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch { db.measurement().delete(id) }
    }

    // ============================ ПРОЧЕЕ ============================

    fun swapExercise(dayId: Long, oldName: String, newName: String) {
        viewModelScope.launch { db.exercise().swapExercise(dayId, oldName, newName) }
    }

    fun estimateTdee(p: ProfileEntity): Double {
        p.tdeeOverride?.let { return it }
        val bmr = if (p.gender == "MALE")
            10 * p.weightKg + 6.25 * p.heightCm - 5 * p.age + 5
        else
            10 * p.weightKg + 6.25 * p.heightCm - 5 * p.age - 161
        val mult = when (p.activity) {
            "SEDENTARY" -> 1.2
            "LIGHT" -> 1.375
            "MODERATE" -> 1.55
            "HIGH" -> 1.725
            "ATHLETE" -> 1.9
            else -> 1.55
        }
        return bmr * mult
    }

    fun targetKcal(tdee: Double, goal: String): Int = when (goal) {
        "STRENGTH" -> (tdee * 1.05).toInt()
        "HYPERTROPHY" -> (tdee * 1.10).toInt()
        else -> (tdee * 0.80).toInt()
    }
}

// ==================================================================
// ProgramGenerator — генератор программ + оценка стартовых весов.
// ==================================================================

// ==================================================================
// ProgramGenerator — генератор программ + оценка стартовых весов.
// Учитывает:
//   1) оборудование (hasBarbell / hasDumbbells / hasMachines / hasPullupBar)
//   2) травмы (injuryKnee / injuryShoulder / injuryBack / injuryElbow)
// Если упражнение не подходит — ищет альтернативу из ExerciseLibrary.
// ==================================================================

object ProgramGenerator {

    data class GeneratedDay(val name: String, val exercises: List<GeneratedExercise>)
    data class GeneratedExercise(
        val name: String,
        val sets: Int,
        val repsLow: Int,
        val repsHigh: Int,
        val restSec: Int,
        val isCompound: Boolean
    )
    data class GeneratedProgram(val days: List<GeneratedDay>)

    private val pool = mapOf(
        "Всё тело A" to listOf(
            "Приседания со штангой", "Жим лёжа", "Тяга штанги в наклоне",
            "Жим стоя", "Планка"
        ),
        "Всё тело B" to listOf(
            "Румынская тяга", "Отжимания на брусьях", "Подтягивания",
            "Выпады с гантелями", "Скручивания"
        ),
        "Всё тело C" to listOf(
            "Жим ногами", "Жим гантелей лёжа", "Тяга верхнего блока",
            "Махи гантелями в стороны", "Гиперэкстензия"
        ),
        "Верх A" to listOf(
            "Жим лёжа", "Тяга штанги в наклоне", "Жим гантелей сидя",
            "Тяга верхнего блока", "Французский жим"
        ),
        "Низ A" to listOf(
            "Приседания со штангой", "Румынская тяга", "Выпады с гантелями",
            "Подъём на носки", "Планка"
        ),
        "Верх B" to listOf(
            "Жим стоя", "Подтягивания", "Разведения гантелей",
            "Тяга штанги к поясу", "Подъём на бицепс"
        ),
        "Низ B" to listOf(
            "Жим ногами", "Становая тяга", "Болгарский присед",
            "Сгибания ног лёжа", "Скручивания"
        ),
        "Push" to listOf(
            "Жим лёжа", "Жим гантелей сидя", "Разведения гантелей",
            "Французский жим", "Разгибания на трицепс"
        ),
        "Pull" to listOf(
            "Подтягивания", "Тяга штанги в наклоне", "Тяга верхнего блока",
            "Шраги", "Подъём на бицепс"
        ),
        "Legs" to listOf(
            "Приседания со штангой", "Румынская тяга", "Выпады с гантелями",
            "Подъём на носки", "Планка"
        ),
        "Upper" to listOf(
            "Жим лёжа", "Тяга верхнего блока", "Жим гантелей сидя",
            "Тяга штанги в наклоне", "Французский жим"
        ),
        "Lower" to listOf(
            "Жим ногами", "Становая тяга", "Болгарский присед",
            "Сгибания ног лёжа", "Скручивания"
        ),
        "Full body" to listOf(
            "Приседания со штангой", "Жим лёжа", "Подтягивания",
            "Жим стоя", "Планка"
        )
    )

    private fun requiredEquipment(name: String): String? = when (name) {
        "Приседания со штангой", "Жим лёжа", "Становая тяга",
        "Румынская тяга", "Жим стоя", "Тяга штанги в наклоне",
        "Тяга штанги к поясу" -> "barbell"

        "Жим гантелей лёжа", "Жим гантелей сидя", "Разведения гантелей",
        "Махи гантелями в стороны", "Выпады с гантелями",
        "Подъём на бицепс", "Французский жим", "Шраги" -> "dumbbells"

        "Жим ногами", "Тяга верхнего блока", "Разгибания на трицепс",
        "Сгибания ног лёжа" -> "machines"

        "Подтягивания", "Отжимания на брусьях" -> "pullupbar"

        else -> null
    }

    private fun available(name: String, p: ProfileEntity): Boolean =
        when (requiredEquipment(name)) {
            "barbell" -> p.hasBarbell
            "dumbbells" -> p.hasDumbbells
            "machines" -> p.hasMachines
            "pullupbar" -> p.hasPullupBar
            else -> true
        }

    /** Какие суставы / зоны нагружает упражнение. */
    private fun stressedJoints(name: String): Set<String> = when (name) {
        "Приседания со штангой" -> setOf("knee", "back")
        "Жим лёжа" -> setOf("shoulder", "elbow")
        "Становая тяга" -> setOf("back")
        "Румынская тяга" -> setOf("back")
        "Жим стоя" -> setOf("shoulder")
        "Подтягивания" -> setOf("shoulder", "elbow")
        "Отжимания на брусьях" -> setOf("shoulder", "elbow")
        "Тяга штанги в наклоне" -> setOf("back", "elbow")
        "Тяга штанги к поясу" -> setOf("back", "elbow")
        "Жим ногами" -> setOf("knee")
        "Болгарский присед" -> setOf("knee")
        "Выпады с гантелями" -> setOf("knee")
        "Жим гантелей лёжа" -> setOf("shoulder", "elbow")
        "Жим гантелей сидя" -> setOf("shoulder")
        "Тяга верхнего блока" -> setOf("shoulder", "elbow")
        "Подъём на бицепс" -> setOf("elbow")
        "Французский жим" -> setOf("elbow")
        "Разгибания на трицепс" -> setOf("elbow")
        "Разведения гантелей" -> setOf("shoulder")
        "Махи гантелями в стороны" -> setOf("shoulder")
        "Шраги" -> setOf("shoulder")
        "Гиперэкстензия" -> setOf("back")
        else -> emptySet()
    }

    private fun isSafe(name: String, p: ProfileEntity): Boolean {
        val joints = stressedJoints(name)
        return !(
            ("knee" in joints && p.injuryKnee) ||
            ("shoulder" in joints && p.injuryShoulder) ||
            ("back" in joints && p.injuryBack) ||
            ("elbow" in joints && p.injuryElbow)
        )
    }

    private fun pickExercise(original: String, p: ProfileEntity, taken: Set<String>): String {
        if (available(original, p) && isSafe(original, p) && original !in taken) return original
        val alts = com.example.coach.data.ExerciseLibrary.alternatives(original)
        for (alt in alts) {
            if (alt in taken) continue
            if (com.example.coach.data.ExerciseLibrary.info(alt) == null) continue
            if (!available(alt, p)) continue
            if (!isSafe(alt, p)) continue
            return alt
        }
        // безопасную замену не нашли — оставляем оригинал
        return original
    }

    fun generate(p: ProfileEntity): GeneratedProgram {
        val names = when {
            p.daysPerWeek <= 3 -> listOf("Всё тело A", "Всё тело B", "Всё тело C")
                .take(p.daysPerWeek)
            p.daysPerWeek == 4 -> listOf("Верх A", "Низ A", "Верх B", "Низ B")
            else -> listOf("Push", "Pull", "Legs", "Upper", "Lower", "Full body")
                .take(p.daysPerWeek)
        }

        var baseSets = when (p.goal) {
            "STRENGTH" -> 4
            "HYPERTROPHY" -> 3
            else -> 3
        }
        val (repsLow, repsHigh, rest) = when (p.goal) {
            "STRENGTH" -> Triple(3, 5, 180)
            "HYPERTROPHY" -> Triple(8, 12, 90)
            else -> Triple(12, 15, 60)
        }

        if (p.age >= 45) baseSets = (baseSets - 1).coerceAtLeast(2)
        if (p.age >= 60) baseSets = 2
        if (p.level == "ADVANCED") baseSets += 1

        val days = names.map { dn ->
            val sourceList = pool[dn].orEmpty()
            val taken = mutableSetOf<String>()

            val exercises = sourceList.map { originalName ->
                val finalName = pickExercise(originalName, p, taken)
                taken += finalName

                val info = com.example.coach.data.ExerciseLibrary.info(finalName)
                val isCompound = info?.compound ?: true
                val extra = if (p.level == "ADVANCED" && isCompound) 1 else 0

                GeneratedExercise(
                    name = finalName,
                    sets = (baseSets + extra).coerceIn(2, 6),
                    repsLow = repsLow,
                    repsHigh = repsHigh,
                    restSec = if (isCompound) rest else rest / 2,
                    isCompound = isCompound
                )
            }
            GeneratedDay(dn, exercises)
        }
        return GeneratedProgram(days)
    }

    fun estimateStartingWeight(name: String, p: ProfileEntity): Double {
        val ratio = when {
            name.startsWith("Приседания") -> 0.50
            name.startsWith("Жим лёжа") -> 0.40
            name.startsWith("Становая") || name.startsWith("Мёртвая") -> 0.60
            name.startsWith("Тяга штанги") -> 0.35
            name.startsWith("Жим стоя") -> 0.25
            name.startsWith("Румынская") -> 0.45
            name.startsWith("Жим ногами") -> 1.20
            name.startsWith("Жим гантелей") -> 0.20
            name.startsWith("Тяга верхнего") -> 0.35
            name.startsWith("Болгарский") -> 0.20
            name.startsWith("Выпады") -> 0.15
            name.startsWith("Подтягивания") || name.contains("брусьях") -> 0.0
            name.startsWith("Планка") || name.startsWith("Скручивания")
                || name.startsWith("Гиперэкстензия") -> 0.0
            name.startsWith("Разведения") || name.startsWith("Махи") -> 0.06
            name.startsWith("Французский") || name.startsWith("Разгибания") -> 0.10
            name.startsWith("Подъём на бицепс") -> 0.15
            name.startsWith("Шраги") -> 0.50
            name.startsWith("Подъём на носки") -> 0.50
            name.startsWith("Сгибания ног") -> 0.20
            else -> 0.10
        }
        val genderMult = if (p.gender == "MALE") 1.0 else 0.7
        val levelMult = when (p.level) {
            "BEGINNER" -> 1.0
            "INTERMEDIATE" -> 1.4
            else -> 1.9
        }
        val raw = p.weightKg * ratio * genderMult * levelMult
        return kotlin.math.round(raw * 2) / 2.0
    }
}
