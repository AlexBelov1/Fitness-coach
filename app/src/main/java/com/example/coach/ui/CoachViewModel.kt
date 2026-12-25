package com.example.coach.ui

import android.app.Application
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.coach.data.ApiClient
import com.example.coach.data.BackupManager
import com.example.coach.data.ExerciseLibrary
import com.example.coach.data.FoodRepository
import com.example.coach.data.HealthConnectRepository
import com.example.coach.data.db.AppDatabase
import com.example.coach.data.db.CheckInEntity
import com.example.coach.data.db.ExerciseEntity
import com.example.coach.data.db.FoodEntryEntity
import com.example.coach.data.db.FoodProductEntity
import com.example.coach.data.db.FoodTemplateEntity
import com.example.coach.data.db.GoalEntity
import com.example.coach.data.db.LogEntity
import com.example.coach.data.db.MeasurementEntity
import com.example.coach.data.db.ProfileEntity
import com.example.coach.data.db.ProgramEntity
import com.example.coach.data.db.SetLogEntity
import com.example.coach.data.db.WaterLogEntity
import com.example.coach.data.db.WeightLogEntity
import com.example.coach.data.db.WorkoutDayEntity
import com.example.coach.domain.AchievementEngine
import com.example.coach.domain.BalanceRatio
import com.example.coach.domain.Challenge
import com.example.coach.domain.ChallengeEngine
import com.example.coach.domain.CoachAdvisor
import com.example.coach.domain.DietMacros
import com.example.coach.domain.DietPlan
import com.example.coach.domain.DietPlans
import com.example.coach.domain.GoalEngine
import com.example.coach.domain.GoalProgress
import com.example.coach.domain.LifeScoreEngine
import com.example.coach.domain.Periodization
import com.example.coach.domain.Phase
import com.example.coach.domain.StructuralBalanceEngine
import com.example.coach.domain.TdeeEngine
import com.example.coach.domain.WeekUtils
import com.example.coach.widget.CoachWidget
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
    private val foodRepository = FoodRepository(db, ApiClient.api)
    private val healthRepo = HealthConnectRepository(app)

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
    val checkIns = db.checkInDao().flowRecent()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val favoriteProducts = db.foodDao().flowFavorites()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val allFoodEntries = db.foodDao().flowAllEntries()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val allWaterLogs = db.waterDao().flowAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val foodTemplates = db.foodTemplateDao().flowAll()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val goals = db.goalDao().flowActive()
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
            db.profile().save(p.copy(questionnaireCompleted = true))
            if (regenerate) generateProgram(p)
        }
    }

    fun saveProfileSilent(p: ProfileEntity) {
        viewModelScope.launch {
            val current = db.profile().get()
            val completed = p.weightKg > 0 && p.heightCm > 0
            db.profile().save(p.copy(
                onboarded = current?.onboarded ?: false,
                questionnaireCompleted = completed || (current?.questionnaireCompleted ?: false)
            ))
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
                        currentWeightKg = ProgramGenerator.estimateStartingWeight(ex.name, p),
                        isUnilateral = detectUnilateral(ex.name)
                    )
                )
            }
        }
    }

    // ============================ ЛОГИРОВАНИЕ ============================

    fun logWorkout(
        dayName: String, completed: Boolean,
        exercises: List<ExerciseEntity>, setLogs: List<SetLogEntity>,
        note: String = ""
    ) {
        viewModelScope.launch {
            val vol = setLogs.sumOf { sl ->
                val effectiveReps = if (sl.repsLeft != null && sl.repsRight != null) {
                    sl.repsLeft + sl.repsRight
                } else {
                    sl.reps
                }
                sl.sets * effectiveReps * sl.weightKg
            }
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
                    isDeload = prog?.phase == Phase.DELOAD.name,
                    note = note
                )
            )
            val entryDate = db.log().all().firstOrNull { it.id == entryId }?.date
                ?: System.currentTimeMillis()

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
            val exercisesByName = exercises.associateBy { it.name }
            val caloriesBurned = computeCaloriesBurned(setLogs, exercisesByName, profileNow)

            // DOUBLE PROGRESSION
            setLogs.groupBy { it.exerciseName }.forEach { (name, logsForEx) ->
                val ex = exercisesByName[name] ?: db.exercise().byName(name) ?: return@forEach
                if (ex.currentWeightKg <= 0) return@forEach

                val result = doubleProgression(ex, logsForEx, profileNow)
                if (result != null) {
                    db.exercise().updateWeightForDay(ex.dayId, name, result)
                }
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
                muscleLoad = muscleLoadFromSets(setLogs),
                caloriesBurned = caloriesBurned
            )

            // Автосинк в Health Connect
            if (db.profile().get()?.autoSyncWorkoutsToHealthConnect == true) {
                runCatching {
                    healthRepo.writeExerciseSession(entryDate, System.currentTimeMillis(), dayName)
                }
            }

            runCatching { CoachWidget().updateAll(getApplication()) }
        }
    }

    /** Пропустить тренировку — сдвигает ротацию. */
    fun skipWorkout(dayName: String) {
        viewModelScope.launch {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val todayStart = cal.timeInMillis
            val alreadyToday = db.log().all().any { it.date >= todayStart }
            if (alreadyToday) return@launch

            db.log().insert(
                LogEntity(
                    date = System.currentTimeMillis(), dayName = dayName,
                    completed = false, volume = 0.0, rpe = 0, isDeload = false
                )
            )
            runCatching { CoachWidget().updateAll(getApplication()) }
        }
    }

    private fun doubleProgression(
        exercise: ExerciseEntity,
        setLogs: List<SetLogEntity>,
        profile: ProfileEntity
    ): Double? {
        if (setLogs.isEmpty()) return null
        val current = exercise.currentWeightKg
        if (current <= 0.0) return null

        val avgRpe = setLogs.map { it.rpe }.average()

        if (avgRpe >= 9.5) {
            return kotlin.math.round(current * 0.95 * 2) / 2.0
        }

        val allReachedTop = setLogs.all { sl ->
            if (sl.repsLeft != null && sl.repsRight != null) {
                sl.repsLeft >= exercise.repsHigh &&
                    sl.repsRight >= exercise.repsHigh && !sl.failed
            } else {
                sl.reps >= exercise.repsHigh && !sl.failed
            }
        }

        if (allReachedTop && setLogs.size >= exercise.sets) {
            val step = progressionStep(exercise.name, profile.level)
            return kotlin.math.round((current + step) * 2) / 2.0
        }
        return null
    }

    private fun computeCaloriesBurned(
        setLogs: List<SetLogEntity>,
        exercisesByName: Map<String, ExerciseEntity>,
        profile: ProfileEntity
    ): Double {
        val weightKg = profile.weightKg
        return setLogs.sumOf { sl ->
            val met = estimateMet(sl.exerciseName)
            val restSec = exercisesByName[sl.exerciseName]?.restSec ?: 90
            val durationMin = (sl.reps * 3 + restSec) * sl.sets / 60.0
            met * weightKg / 60.0 * durationMin
        }
    }

    private fun estimateMet(name: String): Double {
        val info = ExerciseLibrary.info(name) ?: return 4.0
        return when {
            ExerciseLibrary.isTimeBased(name) -> 3.0
            info.compound -> 5.5
            else -> 3.5
        }
    }

    private fun detectUnilateral(name: String): Boolean = when {
        name.contains("Lunge", ignoreCase = true) -> true
        name.contains("Bulgarian", ignoreCase = true) -> true
        name.contains("Kettlebell Row", ignoreCase = true) -> true
        name.contains("Bench Dips", ignoreCase = true) -> true
        name.contains("Calf Raise", ignoreCase = true) -> true
        name.contains("Single", ignoreCase = true) -> true
        name.contains("One-arm", ignoreCase = true) -> true
        else -> false
    }

    fun logWorkoutPast(
        dateMs: Long, dayName: String, completed: Boolean,
        exercises: List<ExerciseEntity>, setLogs: List<SetLogEntity>,
        note: String = ""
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
                    isDeload = prog?.phase == Phase.DELOAD.name,
                    note = note
                )
            )
            db.setLog().insertAll(setLogs.map { it.copy(entryId = entryId) })
            runCatching { CoachWidget().updateAll(getApplication()) }
        }
    }

    fun resetWeek() {
        viewModelScope.launch {
            val prog = db.program().latest() ?: return@launch
            val nextWeek = prog.mesocycleWeek + 1
            val nextPhase = Periodization.phaseFor(nextWeek).name
            db.program().advance(prog.id, nextWeek, nextPhase)
        }
    }

    fun completedThisWeek(): Int {
        val weekStartsMonday = profile.value?.weekStartsMonday ?: true
        val weekStart = WeekUtils.startOfWeek(weekStartsMonday)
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
        m.contains("бицепс бедра") || m.contains("hamstring") -> "бицепс бедра"
        m.contains("грудь") || m.contains("chest") || m.contains("pectoral") -> "грудь"
        m.contains("спин") || m.contains("поясниц") || m.contains("трапец") ||
            m.contains("lats") || m.contains("trapezius") || m.contains("rhomboid") ||
            m.contains("back") || m.contains("erector") -> "спина"
        m.contains("плеч") || m.contains("дельт") || m.contains("deltoid") ||
            m.contains("shoulders") -> "плечи"
        m.contains("бицепс") || m.contains("biceps") -> "бицепс"
        m.contains("трицепс") || m.contains("triceps") -> "трицепс"
        m.contains("пресс") || m.contains("косые") || m.contains("abs") ||
            m.contains("abdominal") || m.contains("oblique") -> "пресс"
        m.contains("квадрицепс") || m.contains("quadriceps") || m.contains("quads") -> "квадрицепс"
        m.contains("ягодиц") || m.contains("glute") -> "ягодицы"
        m.contains("голен") || m.contains("calf") || m.contains("calves") -> "голень"
        m.contains("кор") || m.contains("core") -> "кор"
        m.contains("предплеч") || m.contains("forearm") -> "предплечье"
        else -> null
    }

    // ============================ ДНЕВНИК ПИТАНИЯ ============================

    fun foodEntriesForDay(dayStart: Long): Flow<List<FoodEntryEntity>> {
        val dayEnd = dayStart + 24 * 3600 * 1000L
        return db.foodDao().flowForDay(dayStart, dayEnd)
    }

    fun addFoodEntry(entry: FoodEntryEntity) {
        viewModelScope.launch {
            db.foodDao().insertEntry(entry)
            checkNutritionAchievements()
        }
    }

    fun deleteFoodEntry(entry: FoodEntryEntity) {
        viewModelScope.launch { db.foodDao().deleteEntry(entry) }
    }

    suspend fun getFoodProductByBarcode(barcode: String): FoodProductEntity? =
        foodRepository.getProductByBarcode(barcode)

    suspend fun searchFoodProducts(query: String): List<FoodProductEntity> =
        foodRepository.searchProducts(query)

    fun saveUserProduct(product: FoodProductEntity) {
        viewModelScope.launch { db.foodDao().insertProduct(product) }
    }

    fun setProductFavorite(barcode: String, fav: Boolean) {
        viewModelScope.launch { db.foodDao().setFavorite(barcode, fav) }
    }

    // ============================ ВОДА ============================

    fun waterForDay(dayStart: Long): Flow<WaterLogEntity?> =
        db.waterDao().flowForDay(dayStart)

    fun addWater(dayStart: Long, ml: Int) {
        viewModelScope.launch {
            val current = db.waterDao().getForDay(dayStart)
            val newTotal = (current?.totalMl ?: 0) + ml
            db.waterDao().save(WaterLogEntity(date = dayStart, totalMl = newTotal.coerceAtLeast(0)))
            checkNutritionAchievements()
        }
    }

    fun setWater(dayStart: Long, ml: Int) {
        viewModelScope.launch {
            db.waterDao().save(WaterLogEntity(date = dayStart, totalMl = ml.coerceAtLeast(0)))
        }
    }

    // ============================ ЧЕК-ИН ============================

    fun saveCheckIn(
        sleepHours: Double, sleepQuality: Int, wellbeing: Int,
        soreness: Int, stress: Int
    ) {
        viewModelScope.launch {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
            val today = cal.timeInMillis

            val readiness = calcReadiness(sleepHours, sleepQuality, wellbeing, soreness, stress)
            db.checkInDao().save(
                CheckInEntity(
                    date = today, sleepHours = sleepHours, sleepQuality = sleepQuality,
                    wellbeing = wellbeing, soreness = soreness, stress = stress,
                    readiness = readiness
                )
            )
        }
    }

    private fun calcReadiness(
        sleepHours: Double, sleepQuality: Int,
        wellbeing: Int, soreness: Int, stress: Int
    ): Int {
        val sleepScore = when {
            sleepHours < 4 -> 20.0
            sleepHours < 5 -> 40.0
            sleepHours < 6 -> 60.0
            sleepHours < 7 -> 80.0
            sleepHours <= 9 -> 100.0
            else -> 85.0
        }
        return (0.35 * sleepScore + 0.15 * ((sleepQuality - 1) * 25.0) +
            0.20 * ((wellbeing - 1) * 25.0) + 0.15 * ((soreness - 1) * 25.0) +
            0.15 * ((stress - 1) * 25.0)).toInt().coerceIn(0, 100)
    }

    suspend fun hasCheckInToday(): Boolean {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        return db.checkInDao().getForDay(cal.timeInMillis) != null
    }

    suspend fun todayCheckIn(): CheckInEntity? {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        return db.checkInDao().getForDay(cal.timeInMillis)
    }

    // ============================ ЭКСПОРТ / ИМПОРТ ============================

    suspend fun exportAllData(): String =
        BackupManager.toJson(BackupManager.exportData(db))

    suspend fun importAllData(json: String): Boolean {
        val data = BackupManager.fromJson(json) ?: return false
        return BackupManager.importData(db, data)
    }

    // ============================ HEALTH CONNECT ============================

    fun isHealthConnectAvailable(): Boolean = healthRepo.isAvailable()
    fun healthConnectPermissions(): Set<String> = healthRepo.getRequiredPermissions()

    suspend fun hasHealthConnectPermissions(): Boolean = healthRepo.hasAllPermissions()

    suspend fun syncWeightFromHealthConnect(): Boolean {
        val weight = healthRepo.readLatestWeight() ?: return false
        val current = db.profile().get() ?: return false
        if (kotlin.math.abs(current.weightKg - weight) > 0.05) {
            db.profile().save(current.copy(weightKg = weight))
            db.weightLog().insert(
                WeightLogEntity(date = System.currentTimeMillis(), weightKg = weight)
            )
            return true
        }
        return false
    }

    suspend fun writeWeightToHealthConnect() {
        val p = db.profile().get() ?: return
        healthRepo.writeWeight(p.weightKg)
    }

    suspend fun readStepsFromHealthConnect(): Int = healthRepo.readTodaySteps()
    suspend fun readSleepFromHealthConnect(): Double? = healthRepo.readLastNightSleepHours()

    suspend fun writeLastWorkoutToHealthConnect(): Boolean {
        val lastLog = db.log().all().firstOrNull { it.completed } ?: return false
        return try {
            healthRepo.writeExerciseSession(
                lastLog.date,
                lastLog.date + 3600 * 1000L,
                lastLog.dayName
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    fun setAutoSyncWorkouts(enabled: Boolean) {
        viewModelScope.launch {
            val current = db.profile().get() ?: return@launch
            db.profile().save(current.copy(autoSyncWorkoutsToHealthConnect = enabled))
        }
    }

    // ============================ ШАБЛОНЫ ПИТАНИЯ ============================

    fun saveFoodTemplate(name: String, mealType: String, itemsJson: String) {
        viewModelScope.launch {
            db.foodTemplateDao().insert(
                FoodTemplateEntity(name = name, mealType = mealType, itemsJson = itemsJson)
            )
        }
    }

    fun deleteFoodTemplate(template: FoodTemplateEntity) {
        viewModelScope.launch { db.foodTemplateDao().delete(template) }
    }

    // ============================ УМНЫЙ КОУЧ ============================

    fun getLifeScore(): LifeScoreEngine.LifeScore? {
        val p = profile.value ?: return null
        return LifeScoreEngine.compute(
            profile = p, foodEntries = allFoodEntries.value,
            waterLogs = allWaterLogs.value, logs = logs.value,
            checkIns = checkIns.value, weightLogs = weights.value
        )
    }

    fun getCoachAdvice(): List<CoachAdvisor.Advice> {
        val p = profile.value ?: return emptyList()
        return CoachAdvisor.getAdvice(
            profile = p, logs = logs.value, checkIns = checkIns.value,
            foodEntries = allFoodEntries.value, waterLogs = allWaterLogs.value,
            weightLogs = weights.value
        )
    }

    // ============================ ЧЕЛЛЕНДЖИ ============================

    fun getChallenges(): List<Challenge> {
        val p = profile.value ?: return emptyList()
        return ChallengeEngine.getChallenges(
            profile = p, logs = logs.value, waterLogs = allWaterLogs.value,
            foodEntries = allFoodEntries.value, weightLogs = weights.value
        )
    }

    // ============================ ПРОГНОЗ ВЕСА ============================

    fun weightForecast(): WeightForecast? {
        val all = weights.value
        if (all.size < 3) return null
        val sorted = all.sortedBy { it.date }
        val firstDate = sorted.first().date
        val xs = sorted.map { (it.date - firstDate) / 86_400_000.0 }
        val ys = sorted.map { it.weightKg }
        val n = xs.size
        val sumX = xs.sum(); val sumY = ys.sum()
        val sumXY = xs.zip(ys).sumOf { (x, y) -> x * y }
        val sumX2 = xs.sumOf { it * it }
        val denom = n * sumX2 - sumX * sumX
        if (denom == 0.0) return null
        val slope = (n * sumXY - sumX * sumY) / denom
        val current = ys.last()
        val perWeek = slope * 7
        val forecast4Weeks = current + slope * 28
        val trend = when {
            perWeek > 0.1 -> Trend.UP
            perWeek < -0.1 -> Trend.DOWN
            else -> Trend.FLAT
        }
        return WeightForecast(
            kgPerWeek = perWeek, currentKg = current,
            forecast4Weeks = forecast4Weeks, trend = trend,
            basedOnDays = xs.last().toInt()
        )
    }

    private suspend fun checkNutritionAchievements() {
        val p = db.profile().get() ?: return
        val entries = db.foodDao().allEntries()
        val water = db.waterDao().all()
        val unlocked = db.achievement().all().map { it.code }.toSet()
        AchievementEngine.evaluateNutrition(p, entries, water, unlocked).forEach { ach ->
            db.achievement().unlock(AchievementEngine.toEntity(ach, System.currentTimeMillis()))
        }
    }

    // ============================ РЕДАКТИРОВАНИЕ ПРОГРАММЫ ============================

    fun deleteExercise(exerciseId: Long) {
        viewModelScope.launch { db.exercise().deleteById(exerciseId) }
    }

    fun updateExerciseSets(exerciseId: Long, sets: Int) {
        viewModelScope.launch { db.exercise().updateSetsById(exerciseId, sets.coerceIn(1, 10)) }
    }

    fun updateExerciseReps(exerciseId: Long, low: Int, high: Int) {
        viewModelScope.launch {
            if (low in 1..50 && high in low..100) {
                db.exercise().updateRepsById(exerciseId, low, high)
            }
        }
    }

    fun updateExerciseRest(exerciseId: Long, restSec: Int) {
        viewModelScope.launch {
            db.exercise().updateRestById(exerciseId, restSec.coerceIn(15, 600))
        }
    }

    fun moveExercise(dayId: Long, exercise: ExerciseEntity, direction: Int) {
        viewModelScope.launch {
            val all = db.exercise().forDay(dayId).sortedBy { it.orderIndex }
            val idx = all.indexOfFirst { it.id == exercise.id }
            if (idx < 0) return@launch
            val newIdx = idx + direction
            if (newIdx < 0 || newIdx >= all.size) return@launch
            val other = all[newIdx]
            db.exercise().updateExerciseOrder(exercise.id, other.orderIndex)
            db.exercise().updateExerciseOrder(other.id, exercise.orderIndex)
        }
    }

    fun addExerciseToDay(dayId: Long, exerciseName: String) {
        viewModelScope.launch {
            val profile = db.profile().get() ?: return@launch
            val existing = db.exercise().forDay(dayId)
            if (existing.any { it.name == exerciseName }) return@launch
            val info = ExerciseLibrary.info(exerciseName)
            val nextIdx = (db.exercise().maxOrderIndex(dayId) ?: -1) + 1
            val defaultSets = if (profile.level == "ADVANCED" && info?.compound == true) 4 else 3
            val isTime = ExerciseLibrary.isTimeBased(exerciseName)
            val repsLow = if (isTime) 30 else 8
            val repsHigh = if (isTime) 60 else 12

            db.exercise().insert(
                ExerciseEntity(
                    dayId = dayId, name = exerciseName, sets = defaultSets,
                    repsLow = repsLow, repsHigh = repsHigh,
                    restSec = if (info?.compound == true) 90 else 60,
                    isCompound = info?.compound ?: false,
                    orderIndex = nextIdx,
                    currentWeightKg = ProgramGenerator.estimateStartingWeight(exerciseName, profile),
                    isUnilateral = detectUnilateral(exerciseName)
                )
            )
        }
    }

    fun renameDay(dayId: Long, name: String) {
        viewModelScope.launch {
            val trimmed = name.trim()
            if (trimmed.isNotEmpty()) db.day().updateDayName(dayId, trimmed)
        }
    }

    fun setRepsPerSet(exerciseId: Long, scheme: String?) {
        viewModelScope.launch {
            val cleaned = scheme
                ?.split(",")
                ?.mapNotNull { it.trim().toIntOrNull() }
                ?.filter { it in 1..100 }
                ?.joinToString(",")
                ?.takeIf { it.isNotBlank() }
            db.exercise().updateRepsPerSet(exerciseId, cleaned)
        }
    }

    fun toggleSuperset(ex1: ExerciseEntity, ex2: ExerciseEntity) {
        viewModelScope.launch {
            val dayId = ex1.dayId
            val allInDay = db.exercise().forDay(dayId)
            val currentGroups = allInDay.mapNotNull { it.supersetGroup }
            val nextGroup = (currentGroups.maxOrNull() ?: 0) + 1

            if (ex1.supersetGroup != null && ex1.supersetGroup == ex2.supersetGroup) {
                db.exercise().updateSupersetGroupForIds(dayId, listOf(ex1.id, ex2.id), null)
            } else {
                val targetGroup = ex1.supersetGroup ?: ex2.supersetGroup ?: nextGroup
                db.exercise().updateSupersetGroupForIds(dayId, listOf(ex1.id, ex2.id), targetGroup)
            }
        }
    }

    fun removeFromSuperset(ex: ExerciseEntity) {
        viewModelScope.launch {
            db.exercise().updateSupersetGroup(ex.id, null)
        }
    }

    // ============================ ЦЕЛИ ============================

    fun addGoal(
        type: String,
        title: String,
        exerciseName: String?,
        measureField: String?,
        targetValue: Double,
        targetDate: Long?
    ) {
        viewModelScope.launch {
            db.goalDao().insert(
                GoalEntity(
                    type = type,
                    title = title,
                    exerciseName = exerciseName,
                    measureField = measureField,
                    targetValue = targetValue,
                    targetDate = targetDate
                )
            )
        }
    }

    fun archiveGoal(id: Long) {
        viewModelScope.launch { db.goalDao().setArchived(id, true) }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch { db.goalDao().delete(id) }
    }

    fun calculateGoalProgress(goal: GoalEntity): GoalProgress? {
        val p = profile.value ?: return null
        return GoalEngine.calculate(
            goal = goal,
            profile = p,
            setLogs = setLogs.value,
            weightLogs = weights.value,
            measurements = measurements.value,
            logs = logs.value
        )
    }

    // ============================ ПЛАНЫ ПИТАНИЯ ============================

    fun getActiveDietPlan(): DietPlan {
        val p = profile.value ?: return DietPlans.byCode("BALANCED")
        return DietPlans.byCode(p.selectedDiet)
    }

    fun getDietMacros(): DietMacros? {
        val p = profile.value ?: return null
        val tdee = estimateTdee(p)
        val targetCal = targetKcal(tdee, p.goal)
        val plan = DietPlans.byCode(p.selectedDiet)
        return DietPlans.calculateMacros(plan, p.weightKg, targetCal)
    }

    fun selectDiet(code: String) {
        viewModelScope.launch {
            val current = db.profile().get() ?: return@launch
            db.profile().save(current.copy(selectedDiet = code))
        }
    }

    fun updateFastingWindow(startHour: Int, endHour: Int) {
        viewModelScope.launch {
            val current = db.profile().get() ?: return@launch
            db.profile().save(
                current.copy(
                    fastingStartHour = startHour.coerceIn(0, 23),
                    fastingEndHour = endHour.coerceIn(0, 23)
                )
            )
        }
    }

    // ============================ СТРУКТУРНЫЙ БАЛАНС ============================

    fun getStructuralBalance(days: Int = 30): List<BalanceRatio> =
        StructuralBalanceEngine.analyze(setLogs.value, days)
}

// ==================================================================
// Data-классы на верхнем уровне пакета (вне класса CoachViewModel)
// ==================================================================

data class WorkoutSummary(
    val dayName: String,
    val volume: Double,
    val rpe: Int,
    val streak: Int,
    val newPRs: List<Pair<String, Double>>,
    val muscleLoad: Map<String, Float>,
    val caloriesBurned: Double = 0.0
)

enum class Trend { UP, DOWN, FLAT }

data class WeightForecast(
    val kgPerWeek: Double,
    val currentKg: Double,
    val forecast4Weeks: Double,
    val trend: Trend,
    val basedOnDays: Int
)

// ==================================================================
// ProgramGenerator — генератор программ + оценка стартовых весов
// ==================================================================

object ProgramGenerator {

    data class GeneratedDay(val name: String, val exercises: List<GeneratedExercise>)
    data class GeneratedExercise(
        val name: String, val sets: Int, val repsLow: Int,
        val repsHigh: Int, val restSec: Int, val isCompound: Boolean
    )
    data class GeneratedProgram(val days: List<GeneratedDay>)

    private val pool = mapOf(
        "Всё тело A" to listOf(
            "Barbell Back Squat", "Barbell Bench Press", "Barbell Bent Over Row",
            "Barbell Overhead Press", "Plank"
        ),
        "Всё тело B" to listOf(
            "Barbell Romanian Deadlift", "Chest Dip", "Pull-Up",
            "Dumbbell Lunge", "Crunches"
        ),
        "Всё тело C" to listOf(
            "Leg Press", "Dumbbell Bench Press", "Lat Pulldown",
            "Dumbbell Lateral Raise", "Back Extension"
        ),
        "Верх A" to listOf(
            "Barbell Bench Press", "Barbell Bent Over Row", "Dumbbell Shoulder Press",
            "Lat Pulldown", "Overhead Triceps Extension"
        ),
        "Низ A" to listOf(
            "Barbell Back Squat", "Barbell Romanian Deadlift", "Dumbbell Lunge",
            "Calf Raise", "Plank"
        ),
        "Верх B" to listOf(
            "Barbell Overhead Press", "Pull-Up", "Dumbbell Fly",
            "Barbell Row", "Barbell Curl"
        ),
        "Низ B" to listOf(
            "Leg Press", "Barbell Deadlift", "Bulgarian Split Squat",
            "Lying Leg Curl", "Crunches"
        ),
        "Push" to listOf(
            "Barbell Bench Press", "Dumbbell Shoulder Press", "Dumbbell Fly",
            "Overhead Triceps Extension", "Triceps Extension"
        ),
        "Pull" to listOf(
            "Pull-Up", "Barbell Bent Over Row", "Lat Pulldown",
            "Barbell Shrug", "Barbell Curl"
        ),
        "Legs" to listOf(
            "Barbell Back Squat", "Barbell Romanian Deadlift", "Dumbbell Lunge",
            "Calf Raise", "Plank"
        ),
        "Upper" to listOf(
            "Barbell Bench Press", "Lat Pulldown", "Dumbbell Shoulder Press",
            "Barbell Bent Over Row", "Overhead Triceps Extension"
        ),
        "Lower" to listOf(
            "Leg Press", "Barbell Deadlift", "Bulgarian Split Squat",
            "Lying Leg Curl", "Crunches"
        ),
        "Full body" to listOf(
            "Barbell Back Squat", "Barbell Bench Press", "Pull-Up",
            "Barbell Overhead Press", "Plank"
        )
    )

    private val requiredEquipment: Map<String, List<String>> = mapOf(
        "Barbell Back Squat" to listOf("barbell"),
        "Barbell Bench Press" to listOf("barbell"),
        "Barbell Deadlift" to listOf("barbell"),
        "Barbell Romanian Deadlift" to listOf("barbell"),
        "Barbell Overhead Press" to listOf("barbell"),
        "Barbell Bent Over Row" to listOf("barbell"),
        "Barbell Row" to listOf("barbell"),
        "Dumbbell Bench Press" to listOf("dumbbells"),
        "Dumbbell Shoulder Press" to listOf("dumbbells"),
        "Dumbbell Fly" to listOf("dumbbells"),
        "Dumbbell Lateral Raise" to listOf("dumbbells"),
        "Dumbbell Lunge" to listOf("dumbbells"),
        "Barbell Curl" to listOf("dumbbells"),
        "Overhead Triceps Extension" to listOf("dumbbells"),
        "Barbell Shrug" to listOf("dumbbells"),
        "Calf Raise" to listOf("dumbbells"),
        "Bulgarian Split Squat" to listOf("bench"),
        "Pull-Up" to listOf("pullupBar"),
        "Chest Dip" to listOf("dipBar"),
        "Bench Dips" to listOf("bench"),
        "Plank" to emptyList(),
        "Side Plank" to emptyList(),
        "Wall Sit" to emptyList(),
        "Crunches" to emptyList(),
        "Back Extension" to emptyList(),
        "Leg Press" to listOf("legPress"),
        "Lat Pulldown" to listOf("latPulldown"),
        "Triceps Extension" to listOf("cableMachine"),
        "Lying Leg Curl" to listOf("machines"),
        "Kettlebell Swing" to listOf("kettlebell"),
        "Goblet Squat" to listOf("kettlebell"),
        "Kettlebell Overhead Press" to listOf("kettlebell"),
        "Kettlebell Row" to listOf("kettlebell"),
        "Kettlebell Romanian Deadlift" to listOf("kettlebell"),
        "Band Pull Apart" to listOf("resistanceBands"),
        "Band Lateral Raise" to listOf("resistanceBands"),
        "Band Squat" to listOf("resistanceBands"),
        "Band Overhead Press" to listOf("resistanceBands"),
        "TRX Row" to listOf("trx"),
        "TRX Push Up" to listOf("trx"),
        "TRX Plank" to listOf("trx"),
        "Battle Rope Waves" to listOf("battleRopes"),
        "Battle Rope Slams" to listOf("battleRopes"),
        "Box Jump" to listOf("plyoBox"),
        "Jump Squat" to emptyList(),
        "Burpees" to emptyList(),
        "Plate Squat" to listOf("weightPlates"),
        "Russian Twist" to listOf("weightPlates")
    )

    private fun hasEquipment(p: ProfileEntity, eq: String): Boolean = when (eq) {
        "barbell" -> p.hasBarbell; "dumbbells" -> p.hasDumbbells
        "kettlebell" -> p.hasKettlebell; "weightPlates" -> p.hasWeightPlates
        "ezBar" -> p.hasEzBar; "bench" -> p.hasBench
        "squatRack" -> p.hasSquatRack; "pullupBar" -> p.hasPullupBar
        "dipBar" -> p.hasDipBar; "cableMachine" -> p.hasCableMachine
        "latPulldown" -> p.hasLatPulldown; "legPress" -> p.hasLegPress
        "smithMachine" -> p.hasSmithMachine; "hackSquat" -> p.hasHackSquat
        "cardioMachine" -> p.hasCardioMachine; "resistanceBands" -> p.hasResistanceBands
        "mat" -> p.hasMat; "foamRoller" -> p.hasFoamRoller
        "medicineBall" -> p.hasMedicineBall; "battleRopes" -> p.hasBattleRopes
        "plyoBox" -> p.hasPlyoBox; "weightVest" -> p.hasWeightVest
        "trx" -> p.hasTrx
        "machines" -> p.hasCableMachine || p.hasLatPulldown || p.hasLegPress ||
            p.hasSmithMachine || p.hasHackSquat || p.hasCardioMachine
        else -> true
    }

    private fun available(name: String, p: ProfileEntity): Boolean {
        val req = requiredEquipment[name] ?: return true
        return req.all { hasEquipment(p, it) }
    }

    private fun stressedJoints(name: String): Set<String> = when (name) {
        "Barbell Back Squat" -> setOf("knee", "back")
        "Barbell Bench Press", "Dumbbell Bench Press" -> setOf("shoulder", "elbow")
        "Barbell Deadlift", "Barbell Romanian Deadlift", "Kettlebell Romanian Deadlift",
        "Back Extension", "Kettlebell Swing" -> setOf("back")
        "Barbell Overhead Press", "Dumbbell Shoulder Press", "Kettlebell Overhead Press",
        "Band Overhead Press", "Dumbbell Fly", "Dumbbell Lateral Raise",
        "Barbell Shrug" -> setOf("shoulder")
        "Pull-Up", "Chest Dip", "TRX Push Up", "Bench Dips" -> setOf("shoulder", "elbow")
        "Barbell Bent Over Row", "Barbell Row", "Kettlebell Row",
        "TRX Row", "Band Pull Apart", "Battle Rope Slams" -> setOf("back", "elbow")
        "Leg Press", "Bulgarian Split Squat", "Dumbbell Lunge",
        "Goblet Squat", "Band Squat", "Plate Squat",
        "Wall Sit", "Box Jump", "Jump Squat", "Burpees" -> setOf("knee")
        "Lat Pulldown" -> setOf("shoulder", "elbow")
        "Barbell Curl", "Overhead Triceps Extension", "Triceps Extension" -> setOf("elbow")
        "Russian Twist" -> setOf("back")
        "Battle Rope Waves", "Band Lateral Raise" -> setOf("shoulder")
        "TRX Plank" -> setOf("shoulder")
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
        for (alt in ExerciseLibrary.alternatives(original)) {
            if (alt in taken) continue
            if (ExerciseLibrary.info(alt) == null) continue
            if (!available(alt, p) || !isSafe(alt, p)) continue
            return alt
        }
        return original
    }

    fun generate(p: ProfileEntity): GeneratedProgram {
        val names = when {
            p.daysPerWeek <= 3 -> listOf("Всё тело A", "Всё тело B", "Всё тело C").take(p.daysPerWeek)
            p.daysPerWeek == 4 -> listOf("Верх A", "Низ A", "Верх B", "Низ B")
            else -> listOf("Push", "Pull", "Legs", "Upper", "Lower", "Full body").take(p.daysPerWeek)
        }

        var baseSets = when (p.goal) {
            "STRENGTH" -> 4; "HYPERTROPHY" -> 3; else -> 3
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
            val taken = mutableSetOf<String>()
            val exercises = (pool[dn] ?: emptyList()).map { original ->
                val finalName = pickExercise(original, p, taken)
                taken += finalName
                val info = ExerciseLibrary.info(finalName)
                val isCompound = info?.compound ?: true
                val extra = if (p.level == "ADVANCED" && isCompound) 1 else 0
                GeneratedExercise(
                    name = finalName,
                    sets = (baseSets + extra).coerceIn(2, 6),
                    repsLow = repsLow, repsHigh = repsHigh,
                    restSec = if (isCompound) rest else rest / 2,
                    isCompound = isCompound
                )
            }
            GeneratedDay(dn, exercises)
        }
        return GeneratedProgram(days)
    }

    fun estimateStartingWeight(name: String, p: ProfileEntity): Double {
        if (ExerciseLibrary.isTimeBased(name)) return 0.0

        val ratio = when {
            name.startsWith("Barbell Back Squat") || name == "Barbell Back Squat" -> 0.50
            name == "Barbell Bench Press" -> 0.40
            name == "Barbell Deadlift" -> 0.60
            name.startsWith("Barbell Bent Over Row") || name == "Barbell Row" -> 0.35
            name == "Barbell Overhead Press" -> 0.25
            name == "Barbell Romanian Deadlift" -> 0.45
            name == "Leg Press" -> 1.20
            name.startsWith("Dumbbell Bench Press") || name.startsWith("Dumbbell Shoulder Press") -> 0.20
            name == "Lat Pulldown" -> 0.35
            name == "Bulgarian Split Squat" -> 0.20
            name == "Dumbbell Lunge" -> 0.15
            name == "Pull-Up" || name == "Chest Dip" || name == "TRX Push Up"
                || name == "Burpees" || name == "Jump Squat" || name == "Box Jump" -> 0.0
            name == "Dumbbell Fly" || name == "Dumbbell Lateral Raise" -> 0.06
            name == "Overhead Triceps Extension" || name == "Triceps Extension" -> 0.10
            name == "Barbell Curl" -> 0.15
            name == "Barbell Shrug" -> 0.50
            name == "Calf Raise" -> 0.50
            name == "Lying Leg Curl" -> 0.20
            name == "Kettlebell Swing" -> 0.25
            name == "Goblet Squat" -> 0.25
            name == "Kettlebell Overhead Press" -> 0.20
            name == "Kettlebell Row" -> 0.20
            name == "Plate Squat" -> 0.10
            name == "Russian Twist" -> 0.10
            else -> 0.10
        }
        if (ratio == 0.0) return 0.0

        val genderMult = if (p.gender == "MALE") 1.0 else 0.65
        val levelMult = when (p.level) {
            "BEGINNER" -> 0.5; "INTERMEDIATE" -> 1.0; else -> 1.5
        }
        val raw = p.weightKg * ratio * genderMult * levelMult
        val rounded = kotlin.math.round(raw * 2) / 2.0

        val req = requiredEquipment[name] ?: emptyList()
        val minWeight = when {
            "barbell" in req -> 20.0
            "kettlebell" in req -> 8.0
            "weightPlates" in req -> 5.0
            "cableMachine" in req || "latPulldown" in req ||
                "legPress" in req || "machines" in req -> 5.0
            "dumbbells" in req -> 2.0
            else -> 2.0
        }
        return kotlin.math.max(minWeight, rounded)
    }
}
