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
    version = 7,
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

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profile ADD COLUMN hasResistanceBands INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasKettlebell INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasBench INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasMat INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasTrx INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Переименовываем старые флаги в новые (Room не умеет rename колонок в ALTER)
                // Вместо переименования — добавляем новые и копируем значения.
                // Старые hasMachines / hasBarbell / hasDumbbells / hasPullupBar остаются,
                // но мы их больше не используем — новые флаги точнее.

                // Свободные веса
                db.execSQL("ALTER TABLE profile ADD COLUMN hasWeightPlates INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasEzBar INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasSquatRack INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasDipBar INTEGER NOT NULL DEFAULT 0")

                // Тренажёры
                db.execSQL("ALTER TABLE profile ADD COLUMN hasCableMachine INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasLatPulldown INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasLegPress INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasSmithMachine INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasHackSquat INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasCardioMachine INTEGER NOT NULL DEFAULT 0")

                // Функциональный инвентарь
                db.execSQL("ALTER TABLE profile ADD COLUMN hasFoamRoller INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasMedicineBall INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasBattleRopes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasPlyoBox INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasWeightVest INTEGER NOT NULL DEFAULT 0")

                // Переносим значения старых флагов в новые (если были отмечены)
                db.execSQL("UPDATE profile SET hasCableMachine = 1 WHERE hasMachines = 1")
                db.execSQL("UPDATE profile SET hasLatPulldown = 1 WHERE hasMachines = 1")
                db.execSQL("UPDATE profile SET hasLegPress = 1 WHERE hasMachines = 1")
                db.execSQL("UPDATE profile SET hasBench = 1 WHERE hasDumbbells = 1")
            }
        }

        fun get(ctx: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                ctx.applicationContext, AppDatabase::class.java, "coach.db"
            )
                .addMigrations(
                    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
                    MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7
                )
                .fallbackToDestructiveMigration()
                .build()
                .also { INSTANCE = it }
        }
    }
}
