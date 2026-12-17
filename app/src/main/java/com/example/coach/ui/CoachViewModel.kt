package com.example.coach.ui

import android.app.Application
import androidx.glance.appwidget.updateAll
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
import com.example.coach.widget.TrainerWidget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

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
    val setLogs = db.setLog().flowAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val currentDays = program.flatMapLatest { p ->
        if (p == null) flowOf(emptyList()) else db.day().flowFor(p.id)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _lastWorkoutSummary = MutableStateFlow<WorkoutSummary?>(null)
    val lastWorkoutSummary = _lastWorkoutSummary.asStateFlow()

    fun clearLastWorkoutSummary() {
        _lastWorkoutSummary.value = null
    }

    val weekMuscleLoad = combine(logs, setLogs) { logsNow, setsNow ->
        val weekAgo = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
        val ids = logsNow.filter { it.date > weekAgo && it.completed }.map { it.id }.toSet()
        muscleLoadFromSets(setsNow.filter { it.entryId in ids })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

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

    /** Отмечает, что анкета заполнена, но программа ещё не сгенерирована. */
    fun completeQuestionnaire(p: ProfileEntity) {
        viewModelScope.launch {
            db.profile().save(p.copy(onboarded = false))
        }
    }

    private suspend fun generateProgram(p: ProfileEntity) {
        db.program().latest()?.let { old ->
            db.day().forProgram(old.id).forEach { d ->
                db.exercise().clearFor(d.id)
            }
            db.day().clearFor(old.id)
        }
        db.program().clear()

        val created = db.program().insert(
            ProgramEntity(
                goal = p.goal, level = p.level,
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
                        dayId = dayId, name = ex.name, sets = ex.sets,
                        repsLow = ex.repsLow, repsHigh = ex.repsHigh,
                        restSec = ex.restSec, isCompound = ex.isCompound,
                        orderIndex = ei,
                        currentWeightKg = ProgramGenerator.estimateStartingWeight(ex.name, p)
                    )
                )
            }
        }
    }

    // ============================ ЛОГИРОВАНИЕ ============================

    fun logWorkout(
        dayName: String, completed: Boolean,
        exercises: List<ExerciseEntity>, setLogs: List<SetLogEntity>
    ) {
        viewModelScope.launch {
            val vol = setLogs.sumOf { it.sets * it.reps * it.weightKg }
            val avgRpe = setLogs.map { it.rpe }
                .let { if (it.isEmpty()) 7 else it.average().toInt() }
            val prog = db.program().latest()

            val prevPRs = mutableMapOf<String, Double>()
            setLogs.map { it.exerciseName }.distinct().forEach { name ->
                val hist = db.setLog().forExercise(name)
                val isTime = ExerciseLibrary.isTimeBased(name)
                val best = if (isTime) hist.maxOfOrNull { it.reps.toDouble() } ?: 0.0
                else hist.maxOfOrNull { it.weightKg } ?: 0.0
                prevPRs[name] = best
            }

            val entryId = db.log().insert(
                LogEntity(
                    date = System.currentTimeMillis(), dayName = dayName,
                    completed = completed, volume = vol, rpe = avgRpe,
                    isDeload = prog?.phase == Phase.DELOAD.name
                )
            )
            db.setLog().insertAll(setLogs.map { it.copy(entryId = entryId) })

            val newPRs = mutableListOf<Pair<String, Double>>()
            setLogs.groupBy { it.exerciseName }.forEach { (name, exSets) ->
                val isTime = ExerciseLibrary.isTimeBased(name)
                val best = if (isTime) exSets.maxOfOrNull { it.reps.toDouble() } ?: 0.0
                else exSets.maxOfOrNull { it.weightKg } ?: 0.0
                val prev = prevPRs[name] ?: 0.0
                if (best > prev && best > 0.0) newPRs += name to best
            }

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
                }
            }

            _lastWorkoutSummary.value = WorkoutSummary(
                dayName = dayName,
                volume = vol,
                rpe = avgRpe,
                streak = newStreak,
                newPRs = newPRs,
                muscleLoad = muscleLoadFromSets(setLogs)
            )

            runCatching { TrainerWidget().updateAll(getApplication()) }
        }
    }

    /** Сохраняет тренировку в прошедший день (дата = переданный timestamp). */
    fun logWorkoutPast(
        dateMs: Long,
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
                    date = dateMs, dayName = dayName,
                    completed = completed, volume = vol, rpe = avgRpe,
                    isDeload = prog?.phase == Phase.DELOAD.name
                )
            )
            db.setLog().insertAll(setLogs.map { it.copy(entryId = entryId) })

            runCatching { TrainerWidget().updateAll(getApplication()) }
        }
    }

    /** Сброс недели: сдвигает mesocycleWeek, не меняя историю. */
    fun resetWeek() {
        viewModelScope.launch {
            val prog = db.program().latest() ?: return@launch
            val nextWeek = prog.mesocycleWeek + 1
            val nextPhase = Periodization.phaseFor(nextWeek).name
            db.program().advance(prog.id, nextWeek, nextPhase)
        }
    }

    /** Сколько тренировок выполнено на текущей неделе (по дате >= понедельник). */
    fun completedThisWeek(): Int {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val weekStart = cal.timeInMillis
        return logs.value.count { it.completed && it.date >= weekStart }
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
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
            val todayStart = cal.timeInMillis
            val todayEnd = todayStart + 24 * 3600 * 1000L

            db.weightLog().getForDay(todayStart, todayEnd)?.let { existing ->
                db.weightLog().deleteById(existing.id)
            }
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

    fun swapExercise(dayId: Long, oldName: String, newName: String) {
        viewModelScope.launch {
            val profile = db.profile().get() ?: return@launch
            db.exercise().swapExercise(dayId, oldName, newName)
            val newWeight = ProgramGenerator.estimateStartingWeight(newName, profile)
            db.exercise().updateWeightForDay(dayId, newName, newWeight)
        }
    }

    fun setExerciseWeight(name: String, kg: Double) {
        viewModelScope.launch { db.exercise().updateWeight(name, kg) }
    }

    fun estimateTdee(p: ProfileEntity): Double {
        p.tdeeOverride?.let { return it }
        val bmr = if (p.gender == "MALE")
            10 * p.weightKg + 6.25 * p.heightCm - 5 * p.age + 5
        else
            10 * p.weightKg + 6.25 * p.heightCm - 5 * p.age - 161
        val mult = when (p.activity) {
            "SEDENTARY" -> 1.2; "LIGHT" -> 1.375; "MODERATE" -> 1.55
            "HIGH" -> 1.725; "ATHLETE" -> 1.9; else -> 1.55
        }
        return bmr * mult
    }

    fun targetKcal(tdee: Double, goal: String): Int = when (goal) {
        "STRENGTH" -> (tdee * 1.05).toInt()
        "HYPERTROPHY" -> (tdee * 1.10).toInt()
        else -> (tdee * 0.80).toInt()
    }

    fun personalRecords(): Map<String, Double> {
        val all = setLogs.value
        val result = mutableMapOf<String, Double>()
        all.groupBy { it.exerciseName }.forEach { (name, sets) ->
            val isTime = ExerciseLibrary.isTimeBased(name)
            val best = if (isTime) sets.maxOfOrNull { it.reps.toDouble() } ?: 0.0
            else sets.maxOfOrNull { it.weightKg } ?: 0.0
            if (best > 0.0) result[name] = best
        }
        return result
    }

    fun muscleLoadFromSets(sets: List<SetLogEntity>): Map<String, Float> {
        val result = mutableMapOf<String, Float>()
        sets.groupBy { it.exerciseName }.forEach { (name, exSets) ->
            val info = ExerciseLibrary.info(name) ?: return@forEach
            val vol = exSets.sumOf { it.sets * it.reps * it.weightKg }
                .toFloat()
                .let { if (it > 0f) it else exSets.size.toFloat() * 10f }
            info.primaryMuscles.forEach { muscle ->
                val key = mapMuscleToGroup(muscle.lowercase())
                if (key != null) {
                    result[key] = (result[key] ?: 0f) + vol
                }
            }
        }
        return result
    }

    private fun mapMuscleToGroup(m: String): String? = when {
        m.contains("бицепс бедра") -> "бицепс бедра"
        m.contains("грудь") -> "грудь"
        m.contains("спин") || m.contains("поясниц") || m.contains("трапец") -> "спина"
        m.contains("плеч") || m.contains("дельт") -> "плечи"
        m.contains("бицепс") -> "бицепс"
        m.contains("трицепс") -> "трицепс"
        m.contains("пресс") || m.contains("косые") -> "пресс"
        m.contains("квадрицепс") -> "квадрицепс"
        m.contains("ягодиц") -> "ягодицы"
        m.contains("голен") -> "голень"
        m.contains("кор") -> "кор"
        m.contains("предплеч") -> "предплечье"
        else -> null
    }
}

data class WorkoutSummary(
    val dayName: String,
    val volume: Double,
    val rpe: Int,
    val streak: Int,
    val newPRs: List<Pair<String, Double>>,
    val muscleLoad: Map<String, Float>
)
