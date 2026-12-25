package com.example.coach.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile WHERE id = 1") fun flow(): Flow<ProfileEntity?>
    @Query("SELECT * FROM profile WHERE id = 1") suspend fun get(): ProfileEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun save(p: ProfileEntity)
    @Query("UPDATE profile SET streak=:s, bestStreak=:b, lastTrainingAt=:at WHERE id=1")
    suspend fun updateStreak(s: Int, b: Int, at: Long)
    @Query("UPDATE profile SET tdeeOverride=:t WHERE id=1") suspend fun updateTdee(t: Double)
}

@Dao
interface ProgramDao {
    @Query("SELECT * FROM program ORDER BY createdAt DESC LIMIT 1") fun flowLatest(): Flow<ProgramEntity?>
    @Query("SELECT * FROM program ORDER BY createdAt DESC LIMIT 1") suspend fun latest(): ProgramEntity?
    @Insert suspend fun insert(p: ProgramEntity): Long
    @Query("DELETE FROM program") suspend fun clear()
    @Query("UPDATE program SET mesocycleWeek=:w, phase=:p WHERE id=:id")
    suspend fun advance(id: Long, w: Int, p: String)
}

@Dao
interface DayDao {
    @Query("SELECT * FROM workout_day WHERE programId=:pid ORDER BY orderIndex")
    fun flowFor(pid: Long): Flow<List<WorkoutDayEntity>>
    @Query("SELECT * FROM workout_day WHERE programId=:pid ORDER BY orderIndex")
    suspend fun forProgram(pid: Long): List<WorkoutDayEntity>
    @Insert suspend fun insert(d: WorkoutDayEntity): Long
    @Query("DELETE FROM workout_day WHERE programId=:pid") suspend fun clearFor(pid: Long)
    @Query("DELETE FROM workout_day WHERE id = :dayId") suspend fun deleteById(dayId: Long)
    @Query("UPDATE workout_day SET orderIndex = :index WHERE id = :dayId")
    suspend fun updateDayOrder(dayId: Long, index: Int)
    @Query("UPDATE workout_day SET name = :name WHERE id = :dayId")
    suspend fun updateDayName(dayId: Long, name: String)
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercise WHERE dayId=:did ORDER BY orderIndex")
    suspend fun forDay(did: Long): List<ExerciseEntity>
    @Query("SELECT * FROM exercise WHERE dayId=:did ORDER BY orderIndex")
    fun flowFor(did: Long): Flow<List<ExerciseEntity>>
    @Query("SELECT * FROM exercise WHERE name=:name LIMIT 1")
    suspend fun byName(name: String): ExerciseEntity?
    @Insert suspend fun insert(e: ExerciseEntity): Long
    @Query("UPDATE exercise SET currentWeightKg=:w WHERE dayId=:dayId AND name=:name")
    suspend fun updateWeightForDay(dayId: Long, name: String, w: Double)
    @Query("UPDATE exercise SET currentWeightKg=:w WHERE name=:name")
    suspend fun updateWeight(name: String, w: Double)
    @Query("UPDATE exercise SET sets=:s WHERE dayId=:did AND name=:name")
    suspend fun updateSets(did: Long, name: String, s: Int)
    @Query("UPDATE exercise SET name=:newName WHERE dayId=:did AND name=:oldName")
    suspend fun swapExercise(did: Long, oldName: String, newName: String)
    @Query("DELETE FROM exercise WHERE dayId=:did") suspend fun clearFor(did: Long)
    @Query("DELETE FROM exercise WHERE id = :exerciseId") suspend fun deleteById(exerciseId: Long)
    @Query("UPDATE exercise SET orderIndex = :index WHERE id = :exerciseId")
    suspend fun updateExerciseOrder(exerciseId: Long, index: Int)
    @Query("UPDATE exercise SET sets = :sets WHERE id = :exerciseId")
    suspend fun updateSetsById(exerciseId: Long, sets: Int)
    @Query("UPDATE exercise SET repsLow = :low, repsHigh = :high WHERE id = :exerciseId")
    suspend fun updateRepsById(exerciseId: Long, low: Int, high: Int)
    @Query("UPDATE exercise SET restSec = :rest WHERE id = :exerciseId")
    suspend fun updateRestById(exerciseId: Long, rest: Int)
    @Query("SELECT MAX(orderIndex) FROM exercise WHERE dayId = :dayId")
    suspend fun maxOrderIndex(dayId: Long): Int?
    @Query("UPDATE exercise SET isUnilateral = :unilateral WHERE name = :name")
    suspend fun updateUnilateral(name: String, unilateral: Boolean)
    @Query("UPDATE exercise SET repsPerSet = :scheme WHERE id = :exerciseId")
suspend fun updateRepsPerSet(exerciseId: Long, scheme: String?)
    @Query("UPDATE exercise SET supersetGroup = :group WHERE id = :exerciseId")
suspend fun updateSupersetGroup(exerciseId: Long, group: Int?)

@Query("UPDATE exercise SET supersetGroup = :group WHERE dayId = :dayId AND id IN (:ids)")
suspend fun updateSupersetGroupForIds(dayId: Long, ids: List<Long>, group: Int?)
}

@Dao
interface LogDao {
    @Query("SELECT * FROM log_entry ORDER BY date DESC") fun flowAll(): Flow<List<LogEntity>>
    @Query("SELECT * FROM log_entry ORDER BY date DESC") suspend fun all(): List<LogEntity>
    @Insert suspend fun insert(l: LogEntity): Long
    @Query("SELECT COUNT(*) FROM log_entry WHERE completed=1") suspend fun completedCount(): Int
}

@Dao
interface SetLogDao {
    @Query("SELECT * FROM set_log WHERE exerciseName=:name ORDER BY id ASC")
    fun flowForExercise(name: String): Flow<List<SetLogEntity>>
    @Query("SELECT * FROM set_log WHERE exerciseName=:name ORDER BY id ASC")
    suspend fun forExercise(name: String): List<SetLogEntity>
    @Insert suspend fun insertAll(list: List<SetLogEntity>)
    @Query("SELECT DISTINCT exerciseName FROM set_log") suspend fun allExercises(): List<String>
    @Query("SELECT * FROM set_log ORDER BY id ASC") fun flowAll(): Flow<List<SetLogEntity>>
    @Query("SELECT * FROM set_log ORDER BY id ASC") suspend fun all(): List<SetLogEntity>
}

@Dao
interface WeightLogDao {
    @Query("SELECT * FROM weight_log ORDER BY date ASC")
    fun flowAll(): Flow<List<WeightLogEntity>>
    @Insert suspend fun insert(w: WeightLogEntity)
    @Insert suspend fun insertAll(list: List<WeightLogEntity>)
    @Query("SELECT * FROM weight_log ORDER BY date DESC LIMIT 14")
    suspend fun last14(): List<WeightLogEntity>
    @Query("SELECT * FROM weight_log WHERE date >= :from AND date < :to ORDER BY date DESC LIMIT 1")
    suspend fun getForDay(from: Long, to: Long): WeightLogEntity?
    @Query("DELETE FROM weight_log WHERE id = :id")
    suspend fun deleteById(id: Long)
    @Query("SELECT * FROM weight_log ORDER BY date ASC") suspend fun all(): List<WeightLogEntity>
}

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM measurement ORDER BY date DESC")
    fun flowAll(): Flow<List<MeasurementEntity>>
    @Insert suspend fun insert(m: MeasurementEntity)
    @Insert suspend fun insertAll(list: List<MeasurementEntity>)
    @Query("DELETE FROM measurement WHERE id=:id") suspend fun delete(id: Long)
    @Query("SELECT * FROM measurement ORDER BY date DESC") suspend fun all(): List<MeasurementEntity>
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievement") fun flowAll(): Flow<List<AchievementEntity>>
    @Query("SELECT * FROM achievement") suspend fun all(): List<AchievementEntity>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun unlock(a: AchievementEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun insertAll(list: List<AchievementEntity>)
}

@Dao
interface FoodDao {
    @Query("SELECT * FROM food_entry WHERE date >= :dayStart AND date < :dayEnd ORDER BY id ASC")
    fun flowForDay(dayStart: Long, dayEnd: Long): Flow<List<FoodEntryEntity>>

    @Query("SELECT * FROM food_entry ORDER BY date DESC")
    fun flowAllEntries(): Flow<List<FoodEntryEntity>>

    @Insert suspend fun insertEntry(entry: FoodEntryEntity)
    @Insert suspend fun insertEntries(list: List<FoodEntryEntity>)

    @Delete suspend fun deleteEntry(entry: FoodEntryEntity)

    @Query("SELECT * FROM food_product WHERE barcode = :barcode LIMIT 1")
    suspend fun getProductByBarcode(barcode: String): FoodProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: FoodProductEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(list: List<FoodProductEntity>)

    @Query("SELECT * FROM food_product WHERE name LIKE '%' || :query || '%' ORDER BY name LIMIT 30")
    suspend fun searchProducts(query: String): List<FoodProductEntity>

    @Query("SELECT * FROM food_product WHERE isFavorite = 1 ORDER BY name")
    fun flowFavorites(): Flow<List<FoodProductEntity>>

    @Query("UPDATE food_product SET isFavorite = :fav WHERE barcode = :barcode")
    suspend fun setFavorite(barcode: String, fav: Boolean)

    @Query("SELECT * FROM food_entry ORDER BY id ASC") suspend fun allEntries(): List<FoodEntryEntity>
    @Query("SELECT * FROM food_product") suspend fun allProducts(): List<FoodProductEntity>
}

@Dao
interface CheckInDao {
    @Query("SELECT * FROM check_in WHERE date = :date LIMIT 1")
    suspend fun getForDay(date: Long): CheckInEntity?

    @Query("SELECT * FROM check_in ORDER BY date DESC LIMIT 30")
    fun flowRecent(): Flow<List<CheckInEntity>>

    @Query("SELECT * FROM check_in ORDER BY date DESC LIMIT 30")
    suspend fun recent(): List<CheckInEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(checkIn: CheckInEntity)

    @Query("DELETE FROM check_in WHERE date = :date")
    suspend fun deleteForDay(date: Long)

    @Query("SELECT * FROM check_in") suspend fun all(): List<CheckInEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(list: List<CheckInEntity>)
}

@Dao
interface WaterDao {
    @Query("SELECT * FROM water_log WHERE date = :date LIMIT 1")
    fun flowForDay(date: Long): Flow<WaterLogEntity?>

    @Query("SELECT * FROM water_log WHERE date = :date LIMIT 1")
    suspend fun getForDay(date: Long): WaterLogEntity?

    @Query("SELECT * FROM water_log ORDER BY date ASC")
    fun flowAll(): Flow<List<WaterLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(log: WaterLogEntity)

    @Query("SELECT * FROM water_log ORDER BY date ASC") suspend fun all(): List<WaterLogEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(list: List<WaterLogEntity>)
}

@Dao
interface FoodTemplateDao {
    @Query("SELECT * FROM food_template ORDER BY id DESC")
    fun flowAll(): Flow<List<FoodTemplateEntity>>

    @Insert suspend fun insert(t: FoodTemplateEntity)

    @Delete suspend fun delete(t: FoodTemplateEntity)

    @Query("SELECT * FROM food_template ORDER BY id DESC")
    suspend fun all(): List<FoodTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<FoodTemplateEntity>)
}
@Dao
interface GoalDao {
    @Query("SELECT * FROM goal WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun flowActive(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goal ORDER BY createdAt DESC")
    fun flowAll(): Flow<List<GoalEntity>>

    @Insert suspend fun insert(g: GoalEntity): Long

    @Query("UPDATE goal SET isArchived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("DELETE FROM goal WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM goal") suspend fun all(): List<GoalEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(list: List<GoalEntity>)
}
