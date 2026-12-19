package com.example.coach.data

import com.example.coach.data.db.*
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BackupData(
    val version: Int = 1,
    val exportedAt: Long,
    val profile: ProfileEntity? = null,
    val program: ProgramEntity? = null,
    val workoutDays: List<WorkoutDayEntity> = emptyList(),
    val exercises: List<ExerciseEntity> = emptyList(),
    val logs: List<LogEntity> = emptyList(),
    val setLogs: List<SetLogEntity> = emptyList(),
    val weightLogs: List<WeightLogEntity> = emptyList(),
    val measurements: List<MeasurementEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val foodProducts: List<FoodProductEntity> = emptyList(),
    val foodEntries: List<FoodEntryEntity> = emptyList(),
    val checkIns: List<CheckInEntity> = emptyList(),
    val waterLogs: List<WaterLogEntity> = emptyList()
)

object BackupManager {

    private val gson: Gson = GsonBuilder().setPrettyPrinting().create()

    fun toJson(data: BackupData): String = gson.toJson(data)

    fun fromJson(json: String): BackupData? = try {
        gson.fromJson(json, BackupData::class.java)
    } catch (_: Exception) {
        null
    }

    suspend fun exportData(db: AppDatabase): BackupData = withContext(Dispatchers.IO) {
        val profile = db.profile().get()
        val program = db.program().latest()
        val days = if (program != null) db.day().forProgram(program.id) else emptyList()
        val exercises = days.flatMap { db.exercise().forDay(it.id) }
        val logs = db.log().all()
        val setLogs = db.setLog().all()
        val weightLogs = db.weightLog().all()
        val measurements = db.measurement().all()
        val achievements = db.achievement().all()
        val foodProducts = db.foodDao().allProducts()
        val foodEntries = db.foodDao().allEntries()
        val checkIns = db.checkInDao().all()
        val waterLogs = db.waterDao().all()

        BackupData(
            exportedAt = System.currentTimeMillis(),
            profile = profile,
            program = program,
            workoutDays = days,
            exercises = exercises,
            logs = logs,
            setLogs = setLogs,
            weightLogs = weightLogs,
            measurements = measurements,
            achievements = achievements,
            foodProducts = foodProducts,
            foodEntries = foodEntries,
            checkIns = checkIns,
            waterLogs = waterLogs
        )
    }

    suspend fun importData(db: AppDatabase, data: BackupData): Boolean = withContext(Dispatchers.IO) {
        try {
            val sql = db.openHelper.writableDatabase
            sql.beginTransaction()
            try {
                sql.execSQL("DELETE FROM profile")
                sql.execSQL("DELETE FROM program")
                sql.execSQL("DELETE FROM workout_day")
                sql.execSQL("DELETE FROM exercise")
                sql.execSQL("DELETE FROM log_entry")
                sql.execSQL("DELETE FROM set_log")
                sql.execSQL("DELETE FROM weight_log")
                sql.execSQL("DELETE FROM measurement")
                sql.execSQL("DELETE FROM achievement")
                sql.execSQL("DELETE FROM food_product")
                sql.execSQL("DELETE FROM food_entry")
                sql.execSQL("DELETE FROM check_in")
                sql.execSQL("DELETE FROM water_log")
                sql.setTransactionSuccessful()
            } finally {
                sql.endTransaction()
            }

            data.profile?.let { db.profile().save(it) }
            data.program?.let { db.program().insert(it) }
            data.workoutDays.forEach { db.day().insert(it) }
            data.exercises.forEach { db.exercise().insert(it) }
            data.logs.forEach { db.log().insert(it) }
            if (data.setLogs.isNotEmpty()) db.setLog().insertAll(data.setLogs)
            if (data.weightLogs.isNotEmpty()) db.weightLog().insertAll(data.weightLogs)
            if (data.measurements.isNotEmpty()) db.measurement().insertAll(data.measurements)
            if (data.achievements.isNotEmpty()) db.achievement().insertAll(data.achievements)
            if (data.foodProducts.isNotEmpty()) db.foodDao().insertProducts(data.foodProducts)
            if (data.foodEntries.isNotEmpty()) db.foodDao().insertEntries(data.foodEntries)
            if (data.checkIns.isNotEmpty()) db.checkInDao().insertAll(data.checkIns)
            if (data.waterLogs.isNotEmpty()) db.waterDao().insertAll(data.waterLogs)

            true
        } catch (_: Exception) {
            false
        }
    }
}
