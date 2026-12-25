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
        WeightLogEntity::class, MeasurementEntity::class, AchievementEntity::class,
        FoodProductEntity::class, FoodEntryEntity::class, CheckInEntity::class,
        WaterLogEntity::class, FoodTemplateEntity::class,
        GoalEntity::class
    ],
    version = 25,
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
    abstract fun foodDao(): FoodDao
    abstract fun checkInDao(): CheckInDao
    abstract fun waterDao(): WaterDao
    abstract fun foodTemplateDao(): FoodTemplateDao
    abstract fun goalDao(): GoalDao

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
                db.execSQL("ALTER TABLE profile ADD COLUMN hasWeightPlates INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasEzBar INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasSquatRack INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasDipBar INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasCableMachine INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasLatPulldown INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasLegPress INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasSmithMachine INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasHackSquat INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasCardioMachine INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasFoamRoller INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasMedicineBall INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasBattleRopes INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasPlyoBox INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE profile ADD COLUMN hasWeightVest INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE profile SET hasCableMachine = 1 WHERE hasMachines = 1")
                db.execSQL("UPDATE profile SET hasLatPulldown = 1 WHERE hasMachines = 1")
                db.execSQL("UPDATE profile SET hasLegPress = 1 WHERE hasMachines = 1")
                db.execSQL("UPDATE profile SET hasBench = 1 WHERE hasDumbbells = 1")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profile ADD COLUMN questionnaireCompleted INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE profile SET questionnaireCompleted = 1 WHERE onboarded = 1")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS food_product (" +
                        "barcode TEXT PRIMARY KEY NOT NULL, " +
                        "name TEXT NOT NULL, " +
                        "brand TEXT, " +
                        "caloriesPer100g REAL NOT NULL, " +
                        "proteinsPer100g REAL NOT NULL, " +
                        "fatsPer100g REAL NOT NULL, " +
                        "carbsPer100g REAL NOT NULL, " +
                        "servingSizeG REAL, " +
                        "isUserCreated INTEGER NOT NULL DEFAULT 0)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS food_entry (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "date INTEGER NOT NULL, " +
                        "mealType TEXT NOT NULL, " +
                        "productName TEXT NOT NULL, " +
                        "grams REAL NOT NULL, " +
                        "calories REAL NOT NULL, " +
                        "proteins REAL NOT NULL, " +
                        "fats REAL NOT NULL, " +
                        "carbs REAL NOT NULL, " +
                        "barcode TEXT)"
                )
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS check_in (" +
                        "date INTEGER PRIMARY KEY NOT NULL, " +
                        "sleepHours REAL NOT NULL, " +
                        "sleepQuality INTEGER NOT NULL, " +
                        "wellbeing INTEGER NOT NULL, " +
                        "soreness INTEGER NOT NULL, " +
                        "stress INTEGER NOT NULL, " +
                        "readiness INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE food_product ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS water_log (" +
                        "date INTEGER PRIMARY KEY NOT NULL, " +
                        "totalMl INTEGER NOT NULL)"
                )
            }
        }

        private val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS food_template (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "name TEXT NOT NULL, " +
                        "mealType TEXT NOT NULL, " +
                        "itemsJson TEXT NOT NULL)"
                )
            }
        }
        
private val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE exercise ADD COLUMN isUnilateral INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE set_log ADD COLUMN repsLeft INTEGER")
        db.execSQL("ALTER TABLE set_log ADD COLUMN repsRight INTEGER")
        db.execSQL("ALTER TABLE set_log ADD COLUMN failed INTEGER NOT NULL DEFAULT 0")
    }
}
        private val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profile ADD COLUMN smartWaterEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN smartWeighinEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN smartCheckInEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN smartWorkoutEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN smartDeloadEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }
        private val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profile ADD COLUMN selectedDiet TEXT NOT NULL DEFAULT 'BALANCED'")
                db.execSQL("ALTER TABLE profile ADD COLUMN fastingStartHour INTEGER NOT NULL DEFAULT 12")
                db.execSQL("ALTER TABLE profile ADD COLUMN fastingEndHour INTEGER NOT NULL DEFAULT 20")
            }
        }
        private val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE log_entry ADD COLUMN note TEXT NOT NULL DEFAULT ''")
            }
        }
                private val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS goal (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "type TEXT NOT NULL, " +
                        "title TEXT NOT NULL, " +
                        "exerciseName TEXT, " +
                        "measureField TEXT, " +
                        "targetValue REAL NOT NULL, " +
                        "targetDate INTEGER, " +
                        "createdAt INTEGER NOT NULL, " +
                        "isArchived INTEGER NOT NULL DEFAULT 0)"
                )
            }
        }
        private val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profile ADD COLUMN smartProteinEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN smartStreakEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN smartMissedEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN smartStagnationEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE profile ADD COLUMN smartGoalEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }
        private val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profile ADD COLUMN useRir INTEGER NOT NULL DEFAULT 0")
            }
        }
        private val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profile ADD COLUMN weekStartsMonday INTEGER NOT NULL DEFAULT 1")
            }
        }
        private val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE food_entry ADD COLUMN fiber REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE food_entry ADD COLUMN salt REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE food_entry ADD COLUMN sugar REAL NOT NULL DEFAULT 0")
            }
        }
        private val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE food_product ADD COLUMN fiberPer100g REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE food_product ADD COLUMN saltPer100g REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE food_product ADD COLUMN sugarPer100g REAL NOT NULL DEFAULT 0")
            }
        }
        private val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercise ADD COLUMN repsPerSet TEXT")
            }
        }
        private val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercise ADD COLUMN supersetGroup INTEGER")
            }
        }
        private val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE profile ADD COLUMN autoSyncWorkoutsToHealthConnect INTEGER NOT NULL DEFAULT 0")
            }
        }
        fun get(ctx: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                ctx.applicationContext, AppDatabase::class.java, "coach.db"
            )
                .addMigrations(
                    MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
                    MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7,
                    MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10,
                    MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, 
                    MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16,
                    MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19,
                    MIGRATION_19_20, MIGRATION_20_21, MIGRATION_21_22,
                    MIGRATION_22_23, MIGRATION_23_24, MIGRATION_24_25
                )
                .fallbackToDestructiveMigration()
                .build()
                .also { INSTANCE = it }
        }
    }
}
