package com.example.coach.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class, ProgramEntity::class, WorkoutDayEntity::class,
        ExerciseEntity::class, LogEntity::class, SetLogEntity::class,
        WeightLogEntity::class, MeasurementEntity::class, AchievementEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profile(): ProfileDao
    abstract fun program(): ProgramDao
    abstract fun day(): DayDao
    abstract fun exercise(): ExerciseDao
    abstract fun log(): LogDao
    abstract fun setLog(): SetLogDao
    abstract fun weightLog(): WeightLogDao
    abstract fun measurement(): MeasurementDao
    abstract fun achievement(): AchievementDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(ctx: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                ctx.applicationContext, AppDatabase::class.java, "coach.db"
            ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
        }
    }
}
