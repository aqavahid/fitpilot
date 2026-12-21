package com.fitpilot.fitness.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        WeightMeasurementEntity::class,
        WorkoutPlanEntity::class,
        WorkoutLogEntity::class,
        MealLogEntity::class,
        WaterLogEntity::class,
        DailyActivityEntity::class,
        InjuryRecordEntity::class,
        ChallengeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FitPilotDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun weightMeasurementDao(): WeightMeasurementDao
    abstract fun workoutPlanDao(): WorkoutPlanDao
    abstract fun workoutLogDao(): WorkoutLogDao
    abstract fun mealLogDao(): MealLogDao
    abstract fun waterLogDao(): WaterLogDao
    abstract fun dailyActivityDao(): DailyActivityDao
    abstract fun injuryRecordDao(): InjuryRecordDao
    abstract fun challengeDao(): ChallengeDao

    companion object {
        @Volatile
        private var INSTANCE: FitPilotDatabase? = null

        fun getInstance(context: Context): FitPilotDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FitPilotDatabase::class.java,
                    "fit_pilot_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
