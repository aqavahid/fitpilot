package com.fitpilot.fitness.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("DELETE FROM user_profile")
    suspend fun clearAll()
}

@Dao
interface WeightMeasurementDao {
    @Query("SELECT * FROM weight_measurements ORDER BY epochDay DESC, id DESC")
    fun observeAll(): Flow<List<WeightMeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WeightMeasurementEntity)

    @Query("DELETE FROM weight_measurements")
    suspend fun clearAll()
}

@Dao
interface WorkoutPlanDao {
    @Query("SELECT * FROM workout_plans ORDER BY isCustom DESC, id ASC")
    fun observeAll(): Flow<List<WorkoutPlanEntity>>

    @Query("SELECT * FROM workout_plans ORDER BY isCustom DESC, id ASC")
    suspend fun getAllOnce(): List<WorkoutPlanEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(plan: WorkoutPlanEntity): Long

    @Update
    suspend fun update(plan: WorkoutPlanEntity)

    @Query("DELETE FROM workout_plans WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM workout_plans")
    suspend fun clearAll()
}

@Dao
interface WorkoutLogDao {
    @Query("SELECT * FROM workout_logs ORDER BY completedAt DESC")
    fun observeAll(): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workout_logs ORDER BY completedAt DESC")
    suspend fun getAllOnce(): List<WorkoutLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: WorkoutLogEntity)

    @Query("DELETE FROM workout_logs")
    suspend fun clearAll()
}

@Dao
interface MealLogDao {
    @Query("SELECT * FROM meal_logs ORDER BY loggedAt DESC")
    fun observeAll(): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM meal_logs WHERE epochDay = :epochDay ORDER BY loggedAt DESC")
    fun observeForDay(epochDay: Long): Flow<List<MealLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meal: MealLogEntity)

    @Update
    suspend fun update(meal: MealLogEntity)

    @Query("DELETE FROM meal_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM meal_logs")
    suspend fun clearAll()
}

@Dao
interface WaterLogDao {
    @Query("SELECT * FROM water_logs ORDER BY loggedAt DESC")
    fun observeAll(): Flow<List<WaterLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: WaterLogEntity)

    @Query("DELETE FROM water_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM water_logs")
    suspend fun clearAll()
}

@Dao
interface DailyActivityDao {
    @Query("SELECT * FROM daily_activity ORDER BY epochDay DESC")
    fun observeAll(): Flow<List<DailyActivityEntity>>

    @Query("SELECT * FROM daily_activity WHERE epochDay = :epochDay")
    suspend fun getForDay(epochDay: Long): DailyActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(activity: DailyActivityEntity)

    @Query("DELETE FROM daily_activity")
    suspend fun clearAll()
}

@Dao
interface InjuryRecordDao {
    @Query("SELECT * FROM injury_records ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<InjuryRecordEntity>>

    @Query("SELECT * FROM injury_records ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<InjuryRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: InjuryRecordEntity)

    @Update
    suspend fun update(record: InjuryRecordEntity)

    @Query("DELETE FROM injury_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM injury_records")
    suspend fun clearAll()
}

@Dao
interface ChallengeDao {
    @Query("SELECT * FROM challenges")
    fun observeAll(): Flow<List<ChallengeEntity>>

    @Query("SELECT * FROM challenges")
    suspend fun getAllOnce(): List<ChallengeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<ChallengeEntity>)

    @Query("DELETE FROM challenges")
    suspend fun clearAll()
}
