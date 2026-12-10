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
    version = 5,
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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profile ADD COLUMN injuryKnee INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN injuryShoulder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN injuryBack INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN injuryElbow INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profile ADD COLUMN waterGoalMl INTEGER NOT NULL DEFAULT 2000")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE measurement ADD COLUMN leftArmCm REAL")
                db.execSQL("ALTER TABLE measurement ADD COLUMN rightArmCm REAL")
                db.execSQL("ALTER TABLE measurement ADD COLUMN leftForearmCm REAL")
                db.execSQL("ALTER TABLE measurement ADD COLUMN rightForearmCm REAL")
                db.execSQL("ALTER TABLE measurement ADD COLUMN leftThighCm REAL")
                db.execSQL("ALTER TABLE measurement ADD COLUMN rightThighCm REAL")
            }
        }

        fun get(ctx: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                ctx.applicationContext, AppDatabase::class.java, "coach.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .fallbackToDestructiveMigration()
                .build()
                .also { INSTANCE = it }
        }
    }
}
