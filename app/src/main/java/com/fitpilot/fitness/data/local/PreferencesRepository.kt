package com.fitpilot.fitness.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "fit_pilot_prefs")

data class NotificationSettings(
    val workoutEnabled: Boolean = true,
    val workoutHour: Int = 18,
    val workoutMinute: Int = 0,
    val waterEnabled: Boolean = true,
    val waterIntervalHours: Int = 2,
    val mealEnabled: Boolean = false,
    val challengeEnabled: Boolean = true,
    val progressEnabled: Boolean = true,
    val motivationEnabled: Boolean = true,
    val quietStartHour: Int = 22,
    val quietEndHour: Int = 7,
    val globalPaused: Boolean = false,
    val snoozedUntilMillis: Long = 0L
)

data class VoiceSettings(
    val audioEnabled: Boolean = true,
    val voiceGender: String = "FEMALE", // FEMALE or MALE
    val speechRate: Float = 1.0f
)

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val WORKOUT_ENABLED = booleanPreferencesKey("notif_workout")
        val WORKOUT_HOUR = intPreferencesKey("notif_workout_hour")
        val WORKOUT_MINUTE = intPreferencesKey("notif_workout_minute")
        val WATER_ENABLED = booleanPreferencesKey("notif_water")
        val WATER_INTERVAL = intPreferencesKey("notif_water_interval")
        val MEAL_ENABLED = booleanPreferencesKey("notif_meal")
        val CHALLENGE_ENABLED = booleanPreferencesKey("notif_challenge")
        val PROGRESS_ENABLED = booleanPreferencesKey("notif_progress")
        val MOTIVATION_ENABLED = booleanPreferencesKey("notif_motivation")
        val QUIET_START = intPreferencesKey("notif_quiet_start")
        val QUIET_END = intPreferencesKey("notif_quiet_end")
        val GLOBAL_PAUSED = booleanPreferencesKey("notif_global_paused")
        val SNOOZED_UNTIL = longPreferencesKey("notif_snoozed_until")
        val VOICE_AUDIO = booleanPreferencesKey("voice_audio_enabled")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val VOICE_RATE = floatPreferencesKey("voice_rate")
        val STEP_SENSOR_BASELINE = intPreferencesKey("step_sensor_baseline")
        val STEP_SENSOR_BASELINE_DAY = longPreferencesKey("step_sensor_baseline_day")
        val LAST_HYDRATION_XP_DAY = longPreferencesKey("last_hydration_xp_day")
        val WEEKLY_SCHEDULE_APPROVED = booleanPreferencesKey("weekly_schedule_approved")
        val LAST_NOTIFIED_PREFIX = "last_notified_"
    }

    val notificationSettings: Flow<NotificationSettings> = context.dataStore.data.map { prefs ->
        NotificationSettings(
            workoutEnabled = prefs[Keys.WORKOUT_ENABLED] ?: true,
            workoutHour = prefs[Keys.WORKOUT_HOUR] ?: 18,
            workoutMinute = prefs[Keys.WORKOUT_MINUTE] ?: 0,
            waterEnabled = prefs[Keys.WATER_ENABLED] ?: true,
            waterIntervalHours = prefs[Keys.WATER_INTERVAL] ?: 2,
            mealEnabled = prefs[Keys.MEAL_ENABLED] ?: false,
            challengeEnabled = prefs[Keys.CHALLENGE_ENABLED] ?: true,
            progressEnabled = prefs[Keys.PROGRESS_ENABLED] ?: true,
            motivationEnabled = prefs[Keys.MOTIVATION_ENABLED] ?: true,
            quietStartHour = prefs[Keys.QUIET_START] ?: 22,
            quietEndHour = prefs[Keys.QUIET_END] ?: 7,
            globalPaused = prefs[Keys.GLOBAL_PAUSED] ?: false,
            snoozedUntilMillis = prefs[Keys.SNOOZED_UNTIL] ?: 0L
        )
    }

    val voiceSettings: Flow<VoiceSettings> = context.dataStore.data.map { prefs ->
        VoiceSettings(
            audioEnabled = prefs[Keys.VOICE_AUDIO] ?: true,
            voiceGender = prefs[Keys.VOICE_GENDER] ?: "FEMALE",
            speechRate = prefs[Keys.VOICE_RATE] ?: 1.0f
        )
    }

    suspend fun updateNotificationSettings(settings: NotificationSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WORKOUT_ENABLED] = settings.workoutEnabled
            prefs[Keys.WORKOUT_HOUR] = settings.workoutHour
            prefs[Keys.WORKOUT_MINUTE] = settings.workoutMinute
            prefs[Keys.WATER_ENABLED] = settings.waterEnabled
            prefs[Keys.WATER_INTERVAL] = settings.waterIntervalHours
            prefs[Keys.MEAL_ENABLED] = settings.mealEnabled
            prefs[Keys.CHALLENGE_ENABLED] = settings.challengeEnabled
            prefs[Keys.PROGRESS_ENABLED] = settings.progressEnabled
            prefs[Keys.MOTIVATION_ENABLED] = settings.motivationEnabled
            prefs[Keys.QUIET_START] = settings.quietStartHour
            prefs[Keys.QUIET_END] = settings.quietEndHour
            prefs[Keys.GLOBAL_PAUSED] = settings.globalPaused
            prefs[Keys.SNOOZED_UNTIL] = settings.snoozedUntilMillis
        }
    }

    suspend fun updateVoiceSettings(settings: VoiceSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.VOICE_AUDIO] = settings.audioEnabled
            prefs[Keys.VOICE_GENDER] = settings.voiceGender
            prefs[Keys.VOICE_RATE] = settings.speechRate.coerceIn(0.6f, 1.5f)
        }
    }

    suspend fun getLastNotifiedMillis(channelType: String): Long {
        val prefs = context.dataStore.data.first()
        return prefs[longPreferencesKey("${Keys.LAST_NOTIFIED_PREFIX}$channelType")] ?: 0L
    }

    suspend fun setLastNotifiedMillis(channelType: String, timeMillis: Long) {
        context.dataStore.edit { prefs ->
            prefs[longPreferencesKey("${Keys.LAST_NOTIFIED_PREFIX}$channelType")] = timeMillis
        }
    }

    suspend fun getAndUpdateDailySensorSteps(totalSinceBoot: Int, epochDay: Long): Int {
        var computedToday = 0
        context.dataStore.edit { prefs ->
            val savedDay = prefs[Keys.STEP_SENSOR_BASELINE_DAY] ?: -1L
            var baseline = prefs[Keys.STEP_SENSOR_BASELINE] ?: totalSinceBoot
            if (savedDay != epochDay || totalSinceBoot < baseline) {
                baseline = totalSinceBoot
                prefs[Keys.STEP_SENSOR_BASELINE_DAY] = epochDay
                prefs[Keys.STEP_SENSOR_BASELINE] = baseline
            }
            computedToday = (totalSinceBoot - baseline).coerceAtLeast(0)
        }
        return computedToday
    }

    val scheduleApproved: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.WEEKLY_SCHEDULE_APPROVED] ?: false
    }

    suspend fun setScheduleApproved(approved: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEEKLY_SCHEDULE_APPROVED] = approved
        }
    }

    /**
     * Atomically marks today's hydration XP reward as claimed; returns true only on first claim for [epochDay].
     */
    suspend fun claimDailyHydrationReward(epochDay: Long): Boolean {
        var claimedNow = false
        context.dataStore.edit { prefs ->
            val lastDay = prefs[Keys.LAST_HYDRATION_XP_DAY] ?: -1L
            if (lastDay != epochDay) {
                prefs[Keys.LAST_HYDRATION_XP_DAY] = epochDay
                claimedNow = true
            }
        }
        return claimedNow
    }

    suspend fun clearAll() {
        context.dataStore.edit { it.clear() }
    }
}
