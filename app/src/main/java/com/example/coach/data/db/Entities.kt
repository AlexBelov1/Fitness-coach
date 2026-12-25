package com.example.coach.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val age: Int = 25,
    val gender: String = "MALE",
    val weightKg: Double = 70.0,
    val heightCm: Double = 175.0,
    val activity: String = "MODERATE",
    val goal: String = "HYPERTROPHY",
    val level: String = "BEGINNER",
    val daysPerWeek: Int = 3,
    val reminderHour: Int = 19,
    val onboarded: Boolean = false,
    val tdeeOverride: Double? = null,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lastTrainingAt: Long? = null,
    val hasBarbell: Boolean = true,
    val hasDumbbells: Boolean = true,
    val hasKettlebell: Boolean = false,
    val hasWeightPlates: Boolean = true,
    val hasEzBar: Boolean = false,
    val hasBench: Boolean = true,
    val hasSquatRack: Boolean = false,
    val hasPullupBar: Boolean = true,
    val hasDipBar: Boolean = false,
    val hasCableMachine: Boolean = false,
    val hasLatPulldown: Boolean = false,
    val hasLegPress: Boolean = false,
    val hasSmithMachine: Boolean = false,
    val hasHackSquat: Boolean = false,
    val hasCardioMachine: Boolean = false,
    val hasResistanceBands: Boolean = false,
    val hasMat: Boolean = false,
    val hasFoamRoller: Boolean = false,
    val hasMedicineBall: Boolean = false,
    val hasBattleRopes: Boolean = false,
    val hasPlyoBox: Boolean = false,
    val hasWeightVest: Boolean = false,
    val hasTrx: Boolean = false,
    val injuryKnee: Boolean = false,
    val injuryShoulder: Boolean = false,
    val injuryBack: Boolean = false,
    val injuryElbow: Boolean = false,
    val waterGoalMl: Int = 2000,
    val questionnaireCompleted: Boolean = false,
    val smartWaterEnabled: Boolean = true,
    val smartWeighinEnabled: Boolean = true,
    val smartCheckInEnabled: Boolean = true,
    val smartWorkoutEnabled: Boolean = true,
    val smartDeloadEnabled: Boolean = true,
    val smartProteinEnabled: Boolean = true,
    val smartStreakEnabled: Boolean = true,
    val smartMissedEnabled: Boolean = true,
    val smartStagnationEnabled: Boolean = true,
    val smartGoalEnabled: Boolean = true,
    val useRir: Boolean = false,   // ← НОВОЕ: использовать RIR вместо RPE
    val weekStartsMonday: Boolean = true,   // ← НОВОЕ: true = Пн, false = Вс
    val autoSyncWorkoutsToHealthConnect: Boolean = false,  // ← НОВОЕ
    val selectedDiet: String = "BALANCED",
    val fastingStartHour: Int = 12,
    val fastingEndHour: Int = 20
)

@Entity(tableName = "program")
data class ProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goal: String,
    val level: String,
    val daysPerWeek: Int,
    val createdAt: Long,
    val mesocycleWeek: Int = 1,
    val phase: String = "ACCUMULATION"
)

@Entity(tableName = "workout_day")
data class WorkoutDayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val programId: Long,
    val name: String,
    val orderIndex: Int
)

@Entity(tableName = "exercise")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayId: Long,
    val name: String,
    val sets: Int,
    val repsLow: Int,
    val repsHigh: Int,
    val restSec: Int,
    val isCompound: Boolean,
    val orderIndex: Int,
    val currentWeightKg: Double,
    val isUnilateral: Boolean = false  // ← НОВОЕ: одностороннее упражнение
)

@Entity(tableName = "log_entry")
data class LogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val dayName: String,
    val completed: Boolean,
    val volume: Double,
    val rpe: Int,
    val isDeload: Boolean = false,
    val note: String = ""
)

@Entity(tableName = "set_log")
data class SetLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: Long,
    val exerciseName: String,
    val sets: Int,
    val reps: Int,
    val weightKg: Double,
    val rpe: Int,
    val repsLeft: Int? = null,   // ← НОВОЕ: повторы левой стороны (если unilateral)
    val repsRight: Int? = null,  // ← НОВОЕ: повторы правой стороны
    val failed: Boolean = false  // ← НОВОЕ: не дотянул до цели
)

@Entity(tableName = "weight_log")
data class WeightLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val weightKg: Double
)

@Entity(tableName = "measurement")
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val chestCm: Double? = null,
    val waistCm: Double? = null,
    val hipCm: Double? = null,
    val armCm: Double? = null,
    val thighCm: Double? = null,
    val photoPath: String? = null,
    val leftArmCm: Double? = null,
    val rightArmCm: Double? = null,
    val leftForearmCm: Double? = null,
    val rightForearmCm: Double? = null,
    val leftThighCm: Double? = null,
    val rightThighCm: Double? = null
)

@Entity(tableName = "achievement")
data class AchievementEntity(
    @PrimaryKey val code: String,
    val unlockedAt: Long
)

@Entity(tableName = "food_product")
data class FoodProductEntity(
    @PrimaryKey val barcode: String,
    val name: String,
    val brand: String? = null,
    val caloriesPer100g: Double,
    val proteinsPer100g: Double,
    val fatsPer100g: Double,
    val carbsPer100g: Double,
    val servingSizeG: Double? = null,
    val isUserCreated: Boolean = false,
    val isFavorite: Boolean = false,
    val fiberPer100g: Double = 0.0,   // ← НОВОЕ
    val saltPer100g: Double = 0.0,    // ← НОВОЕ
    val sugarPer100g: Double = 0.0    // ← НОВОЕ
)

@Entity(tableName = "food_entry")
data class FoodEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val mealType: String,
    val productName: String,
    val grams: Double,
    val calories: Double,
    val proteins: Double,
    val fats: Double,
    val carbs: Double,
    val barcode: String? = null,
    val fiber: Double = 0.0,   // ← НОВОЕ: клетчатка, г
    val salt: Double = 0.0,    // ← НОВОЕ: соль, г
    val sugar: Double = 0.0    // ← НОВОЕ: сахар, г
)
@Entity(tableName = "check_in")
data class CheckInEntity(
    @PrimaryKey val date: Long,
    val sleepHours: Double,
    val sleepQuality: Int,
    val wellbeing: Int,
    val soreness: Int,
    val stress: Int,
    val readiness: Int
)
@Entity(tableName = "water_log")
data class WaterLogEntity(
    @PrimaryKey val date: Long,
    val totalMl: Int
)
@Entity(tableName = "food_template")
data class FoodTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val mealType: String,
    val itemsJson: String
)
@Entity(tableName = "goal")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,                // STRENGTH / WEIGHT / MEASURE / HABIT
    val title: String,               // отображаемое название
    val exerciseName: String? = null, // для STRENGTH
    val measureField: String? = null, // для MEASURE: waist, chest, hip, arm, thigh
    val targetValue: Double,         // целевое значение
    val targetDate: Long? = null,    // опциональный дедлайн
    val createdAt: Long = System.currentTimeMillis(),
    val isArchived: Boolean = false
)
@Entity(tableName = "exercise")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayId: Long,
    val name: String,
    val sets: Int,
    val repsLow: Int,
    val repsHigh: Int,
    val restSec: Int,
    val isCompound: Boolean,
    val orderIndex: Int,
    val currentWeightKg: Double,
    val isUnilateral: Boolean = false,
    val repsPerSet: String? = null   // ← НОВОЕ: "12,10,8,6" через запятую; null = использовать repsLow..repsHigh
)

@Entity(tableName = "exercise")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayId: Long,
    val name: String,
    val sets: Int,
    val repsLow: Int,
    val repsHigh: Int,
    val restSec: Int,
    val isCompound: Boolean,
    val orderIndex: Int,
    val currentWeightKg: Double,
    val isUnilateral: Boolean = false,
    val repsPerSet: String? = null,
    val supersetGroup: Int? = null  // ← НОВОЕ: номер группы суперсета (одинаковый у двух упражнений)
)
