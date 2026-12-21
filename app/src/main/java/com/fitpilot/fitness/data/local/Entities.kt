package com.fitpilot.fitness.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val ageConfirmed18Plus: Boolean = false,
    val ageYears: Int = 25,
    val goal: String = "GENERAL_WELLNESS",
    val experience: String = "BEGINNER",
    val lifestyle: String = "MODERATE",
    val activityLevel: String = "LIGHT",
    val availableMinutesPerDay: Int = 25,
    val language: String = "fa",
    val encryptedMeasurementsJson: String = "",
    val dailyCalorieGoal: Int = 2000,
    val dailyWaterGoalMl: Int = 2200,
    val dailyStepGoal: Int = 7000,
    val xp: Int = 0,
    val level: Int = 1,
    // Legacy database column retained for existing installs; no companion/avatar feature reads it.
    @ColumnInfo(name = "fitolakStage") val legacyCompanionStage: Int = 1,
    // Legacy column kept only so existing Room databases remain readable.
    @ColumnInfo(name = "selectedOutfitId") val legacyCoachOutfitId: String = "starter_blue",
    val unlockedAreasCsv: String = "studio_core",
    val unlockedEquipmentCsv: String = "yoga_mat",
    val unlockedBadgesCsv: String = "",
    val currentStreakDays: Int = 0,
    val lastActiveEpochDay: Long = 0L,
    val approvedWeeklyScheduleJson: String = ""
)

@Entity(tableName = "weight_measurements")
data class WeightMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val epochDay: Long,
    val weightKg: Float,
    val waistCm: Float? = null,
    val chestCm: Float? = null,
    val armCm: Float? = null,
    val encryptedNote: String = ""
)

@Entity(tableName = "workout_plans")
data class WorkoutPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val titleFa: String,
    val titleEn: String,
    val category: String,
    val difficulty: String,
    val durationMinutes: Int,
    val scheduledDaysCsv: String = "1,3,5",
    val exerciseIdsCsv: String,
    val isCustom: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "workout_logs")
data class WorkoutLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val planId: Long,
    val titleFa: String,
    val titleEn: String,
    val category: String,
    val completedAt: Long = System.currentTimeMillis(),
    val epochDay: Long,
    val durationSeconds: Int,
    val estimatedCalories: Int,
    val xpAwarded: Int,
    val setsSummaryJson: String,
    val perceivedFatigue: Int = 2,
    val rescheduledFromDay: String = ""
)

@Entity(tableName = "meal_logs")
data class MealLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val epochDay: Long,
    val loggedAt: Long = System.currentTimeMillis(),
    val mealType: String,
    val name: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val photoUri: String? = null,
    val isAiEstimate: Boolean = false,
    val userReviewed: Boolean = true
)

@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val epochDay: Long,
    val amountMl: Int,
    val loggedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_activity")
data class DailyActivityEntity(
    @PrimaryKey val epochDay: Long,
    val steps: Int = 0,
    val cardioMinutes: Int = 0,
    val cardioCalories: Int = 0,
    val cardioSummary: String = ""
)

@Entity(tableName = "injury_records")
data class InjuryRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val bodyZoneId: String,
    val bodySide: String,
    val severity: Int,
    val onsetText: String,
    val durationText: String,
    val painContext: String,
    val encryptedNotes: String = "",
    val clearedForExercise: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "challenges")
data class ChallengeEntity(
    @PrimaryKey val id: String,
    val titleFa: String,
    val titleEn: String,
    val descriptionFa: String,
    val descriptionEn: String,
    val period: String, // WEEKLY or MONTHLY
    val targetCount: Int,
    val currentCount: Int,
    val xpReward: Int,
    val completed: Boolean = false
)
