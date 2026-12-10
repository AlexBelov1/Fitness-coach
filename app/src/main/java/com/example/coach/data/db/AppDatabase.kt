package com.example.coach.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProfileEntity::class, ProgramEntity::class, WorkoutDayEntity::class,
        ExerciseEntity::class, LogEntity::class, SetLogEntity::class,
        WeightLogEntity::class, MeasurementEntity::class, AchievementEntity::class
    ],
    version = 2,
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

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profile ADD COLUMN hasBarbell INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasDumbbells INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasMachines INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasPullupBar INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun get(ctx: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                ctx.applicationContext, AppDatabase::class.java, "coach.db"
            )
                .addMigrations(MIGRATION_1_2)
                .fallbackToDestructiveMigration()
                .build()
                .also { INSTANCE = it }
        }
    }
}
