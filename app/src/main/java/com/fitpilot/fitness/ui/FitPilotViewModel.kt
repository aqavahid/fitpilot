package com.fitpilot.fitness.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitpilot.fitness.ai.AiShareSelections
import com.fitpilot.fitness.ai.ChatTurn
import com.fitpilot.fitness.ai.FoodEstimateResult
import com.fitpilot.fitness.ai.GeminiCoachService
import com.fitpilot.fitness.data.local.*
import com.fitpilot.fitness.data.repository.BodyMeasurements
import com.fitpilot.fitness.data.repository.FitPilotRepository
import com.fitpilot.fitness.data.repository.FitPilotSnapshot
import com.fitpilot.fitness.i18n.AppLang
import com.fitpilot.fitness.notifications.ReminderScheduler
import com.fitpilot.fitness.notifications.ReminderType
import com.fitpilot.fitness.security.CryptoManager
import com.fitpilot.fitness.sensors.StepCounterManager
import com.fitpilot.fitness.sensors.StepSensorReading
import com.fitpilot.fitness.sensors.StepSensorStatus
import com.fitpilot.fitness.voice.VoiceCoachManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

private const val TAG = "FitPilotViewModel"

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

sealed interface FoodEstimateUiState {
    data object Idle : FoodEstimateUiState
    data object Loading : FoodEstimateUiState
    data class Ready(val estimate: FoodEstimateResult, val photoUri: String?) : FoodEstimateUiState
    data class Error(val message: String) : FoodEstimateUiState
}

data class PendingAiConsent(
    val prompt: String,
    val photoBitmap: Bitmap? = null,
    val photoUri: String? = null,
    val isFoodPhoto: Boolean = false
)

class FitPilotViewModel(application: Application) : AndroidViewModel(application) {
    private val db = FitPilotDatabase.getInstance(application)
    val prefs = PreferencesRepository(application)
    private val crypto = CryptoManager(application)
    val repo = FitPilotRepository(db, prefs, crypto)
    val gemini = GeminiCoachService(application)
    val stepManager = StepCounterManager(application)
    val voiceCoach = VoiceCoachManager(application)

    val snapshot: StateFlow<FitPilotSnapshot> = repo.snapshotFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FitPilotSnapshot())

    val scheduleApproved: StateFlow<Boolean> = repo.scheduleApprovedFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _selectedLangOverride = MutableStateFlow<AppLang?>(null)
    val activeLang: StateFlow<AppLang> = combine(snapshot, _selectedLangOverride) { snap, override ->
        override ?: AppLang.fromCode(snap.profile?.language)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppLang.FA)

    private val _stepReading = MutableStateFlow(
        StepSensorReading(
            status = when {
                !stepManager.hasActivityPermission() -> StepSensorStatus.PERMISSION_REQUIRED
                !stepManager.isStepSensorAvailable() -> StepSensorStatus.SENSOR_UNAVAILABLE
                else -> StepSensorStatus.ACTIVE
            }
        )
    )
    val stepReading: StateFlow<StepSensorReading> = _stepReading.asStateFlow()

    private var stepJob: Job? = null

    private val _chatHistory = MutableStateFlow<List<ChatTurn>>(emptyList())
    val chatHistory: StateFlow<List<ChatTurn>> = _chatHistory.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _foodEstimateState = MutableStateFlow<FoodEstimateUiState>(FoodEstimateUiState.Idle)
    val foodEstimateState: StateFlow<FoodEstimateUiState> = _foodEstimateState.asStateFlow()

    private val _pendingConsent = MutableStateFlow<PendingAiConsent?>(null)
    val pendingConsent: StateFlow<PendingAiConsent?> = _pendingConsent.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        startStepTrackingIfPermitted()
        viewModelScope.launch {
            prefs.voiceSettings.collect { vs ->
                voiceCoach.audioEnabled = vs.audioEnabled
                voiceCoach.speechRate = vs.speechRate
                voiceCoach.preferMale = vs.voiceGender == "MALE"
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun setOnboardingLanguage(lang: AppLang) {
        _selectedLangOverride.value = lang
    }

    fun switchLanguage(lang: AppLang) {
        _selectedLangOverride.value = lang
        viewModelScope.launch {
            repo.updateLanguage(lang.code)
        }
    }

    fun completeOnboarding(
        name: String,
        ageYears: Int,
        goal: String,
        experience: String,
        lifestyle: String,
        activityLevel: String,
        availableMinutes: Int,
        measurements: BodyMeasurements
    ) {
        viewModelScope.launch {
            repo.completeAdultOnboarding(
                name = name,
                ageYears = ageYears,
                goal = goal,
                experience = experience,
                lifestyle = lifestyle,
                activityLevel = activityLevel,
                availableMinutesPerDay = availableMinutes,
                language = activeLang.value.code,
                measurements = measurements
            )
            _selectedLangOverride.value = null
        }
    }

    fun startStepTrackingIfPermitted() {
        stepJob?.cancel()
        stepJob = viewModelScope.launch {
            stepManager.observeSteps().collect { reading ->
                _stepReading.value = reading
                if (reading.status == StepSensorStatus.ACTIVE && reading.totalStepsSinceBoot > 0) {
                    val todaySteps = prefs.getAndUpdateDailySensorSteps(
                        reading.totalStepsSinceBoot,
                        repo.todayEpochDay()
                    )
                    repo.recordStepsFromSensor(todaySteps)
                }
            }
        }
    }

    // --- Workouts & Plans ---
    fun saveCustomPlan(
        existingId: Long? = null,
        titleFa: String,
        titleEn: String,
        category: String,
        difficulty: String,
        durationMinutes: Int,
        exerciseIds: List<String>
    ) {
        viewModelScope.launch {
            repo.saveCustomPlan(existingId, titleFa, titleEn, category, difficulty, durationMinutes, exerciseIds)
        }
    }

    fun duplicatePlan(plan: WorkoutPlanEntity) {
        viewModelScope.launch { repo.duplicatePlan(plan) }
    }

    fun deletePlan(planId: Long) {
        viewModelScope.launch { repo.deletePlan(planId) }
    }

    fun saveApprovedWeeklySchedule(json: String) {
        viewModelScope.launch {
            repo.saveApprovedWeeklySchedule(json)
            val isFa = activeLang.value == AppLang.FA
            _statusMessage.value = if (isFa) "برنامه هفتگی ذخیره شد." else "Weekly schedule updated."
        }
    }

    fun completeWorkout(
        planId: Long,
        titleFa: String,
        titleEn: String,
        category: String,
        durationSeconds: Int,
        setsSummaryJson: String,
        fatigue: Int,
        rescheduledFromDay: String = ""
    ) {
        viewModelScope.launch {
            val xp = repo.recordCompletedWorkout(
                planId, titleFa, titleEn, category, durationSeconds, setsSummaryJson, fatigue, rescheduledFromDay
            )
            val isFa = activeLang.value == AppLang.FA
            _statusMessage.value = if (isFa) "+$xp XP دریافت شد! آفرین، به پیشرفتت ادامه بده." else "+$xp XP earned! Keep up the progress."
        }
    }

    fun logCardioSession(name: String, minutes: Int, calories: Int) {
        viewModelScope.launch {
            repo.logCardioSession(name, minutes, calories)
            val isFa = activeLang.value == AppLang.FA
            _statusMessage.value = if (isFa) "جلسه کاردیو ذخیره شد (+۳۰ XP)." else "Cardio session logged (+30 XP)."
        }
    }

    // --- Nutrition & Hydration ---
    fun logWater(amountMl: Int) {
        viewModelScope.launch { repo.logWater(amountMl) }
    }

    fun logMeal(
        mealType: String,
        name: String,
        calories: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int,
        photoUri: String? = null,
        isAiEstimate: Boolean = false
    ) {
        viewModelScope.launch {
            repo.logMeal(mealType, name, calories, proteinG, carbsG, fatG, photoUri, isAiEstimate)
            _foodEstimateState.value = FoodEstimateUiState.Idle
        }
    }

    fun updateMeal(meal: MealLogEntity) {
        viewModelScope.launch { repo.updateMeal(meal) }
    }

    fun deleteMeal(id: Long) {
        viewModelScope.launch { repo.deleteMeal(id) }
    }

    // --- Injury & Pain Safety ---
    fun saveInjury(
        id: Long = 0L,
        bodyZoneId: String,
        bodySide: String,
        severity: Int,
        onsetText: String,
        durationText: String,
        painContext: String,
        notes: String,
        clearedForExercise: Boolean
    ) {
        viewModelScope.launch {
            repo.saveInjuryRecord(id, bodyZoneId, bodySide, severity, onsetText, durationText, painContext, notes, clearedForExercise)
        }
    }

    fun deleteInjury(id: Long) {
        viewModelScope.launch { repo.deleteInjuryRecord(id) }
    }

    // --- Profile, Notifications, Voice, Encrypted Backups ---
    fun updateProfile(
        name: String,
        goal: String,
        experience: String,
        lifestyle: String,
        availableMinutes: Int,
        calorieGoal: Int,
        waterGoalMl: Int,
        stepGoal: Int,
        measurements: BodyMeasurements
    ) {
        viewModelScope.launch {
            repo.updateProfileAndMeasurements(
                name, goal, experience, lifestyle, availableMinutes,
                calorieGoal, waterGoalMl, stepGoal, measurements
            )
        }
    }

    fun updateNotificationSettings(settings: NotificationSettings) {
        viewModelScope.launch {
            prefs.updateNotificationSettings(settings)
            ReminderScheduler.scheduleDailyWorkoutReminder(getApplication(), settings)
        }
    }

    fun sendTestReminderIfAllowed() {
        viewModelScope.launch {
            val isFa = activeLang.value == AppLang.FA
            val sent = ReminderScheduler.postReminderIfAllowed(
                context = getApplication(),
                prefs = prefs,
                type = ReminderType.MOTIVATION,
                title = if (isFa) "فیت پایلوت • فیتو" else "Fit Pilot • Fito",
                body = if (isFa) "وقت یک حرکت کوتاه و نوشیدن یک لیوان آب است!" else "Time for a quick stretch and a glass of water!",
                bypassCooldown = true
            )
            _statusMessage.value = if (sent) {
                if (isFa) "یادآور با موفقیت ارسال شد." else "Reminder sent."
            } else {
                if (isFa) "یادآور مسدود شد (مکث سراسری، ساعت سکوت یا مجوز نوتیفیکیشن)." else "Reminder skipped (paused, quiet hours, or permission)."
            }
        }
    }

    fun updateVoiceSettings(settings: VoiceSettings) {
        viewModelScope.launch { prefs.updateVoiceSettings(settings) }
    }

    suspend fun exportPlainJson(): String = repo.exportPlainInspectableJson()

    suspend fun exportEncryptedBackup(password: String): String = repo.exportEncryptedBackup(password)

    suspend fun restoreEncryptedBackup(payload: String, password: String) {
        repo.restoreEncryptedBackup(payload, password)
    }

    fun deleteAllData() {
        viewModelScope.launch {
            repo.deleteAllUserData()
            _chatHistory.value = emptyList()
            _aiState.value = AiUiState.Idle
        }
    }

    // --- Explicit-Consent Gemini Flows ---
    fun requestGeminiConsent(prompt: String) {
        _pendingConsent.value = PendingAiConsent(prompt = prompt, isFoodPhoto = false)
    }

    fun requestFoodPhotoConsent(bitmap: Bitmap, uriString: String?) {
        val isFa = activeLang.value == AppLang.FA
        val prompt = if (isFa) "برآورد کالری و درشت‌مغذی‌های تصویر غذا" else "Estimate approximate calories and macros from food photo"
        _pendingConsent.value = PendingAiConsent(prompt = prompt, photoBitmap = bitmap, photoUri = uriString, isFoodPhoto = true)
    }

    fun dismissConsent() {
        _pendingConsent.value = null
    }

    fun approveAndSendConsent(selections: AiShareSelections) {
        val pending = _pendingConsent.value ?: return
        _pendingConsent.value = null
        val isFa = activeLang.value == AppLang.FA

        if (!gemini.isOnline()) {
            val offlineMsg = if (isFa) {
                "اتصال اینترنت برقرار نیست. برای استفاده از جمینی اینترنت لازم است؛ سایر امکانات به‌صورت آفلاین در دسترس هستند."
            } else {
                "No internet connection. Gemini features require internet while local tracking remains available offline."
            }
            if (pending.isFoodPhoto) {
                _foodEstimateState.value = FoodEstimateUiState.Error(offlineMsg)
            } else {
                _aiState.value = AiUiState.Error(offlineMsg)
            }
            return
        }

        val approvedPayload = gemini.buildExactConsentPayload(
            prompt = pending.prompt,
            selections = selections,
            snapshot = snapshot.value,
            includesPhoto = pending.photoBitmap != null
        )

        if (pending.isFoodPhoto && pending.photoBitmap != null) {
            viewModelScope.launch {
                _foodEstimateState.value = FoodEstimateUiState.Loading
                try {
                    val est = gemini.analyzeFoodPhoto(pending.photoBitmap, approvedPayload, isFa)
                    _foodEstimateState.value = FoodEstimateUiState.Ready(est, pending.photoUri)
                } catch (e: TimeoutCancellationException) {
                    Log.e(TAG, "Food photo analysis timed out", e)
                    _foodEstimateState.value = FoodEstimateUiState.Error(
                        if (isFa) "زمان تحلیل تصویر به پایان رسید. لطفاً دوباره تلاش کنید." else "Image analysis timed out. Please try again."
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Food photo analysis failed", e)
                    _foodEstimateState.value = FoodEstimateUiState.Error(
                        e.localizedMessage ?: if (isFa) "خطا در تحلیل تصویر." else "Image analysis failed."
                    )
                }
            }
            return
        }

        // Standard Gemini Coach Chat / Analysis
        if (_aiState.value is AiUiState.Loading || _aiState.value is AiUiState.Streaming) return
        val historySnapshot = _chatHistory.value
        _chatHistory.value = historySnapshot + ChatTurn(isUser = true, text = pending.prompt)

        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                val reply = gemini.streamCoachReply(
                    approvedPayload = approvedPayload,
                    history = historySnapshot,
                    isFa = isFa
                ) { partial ->
                    _aiState.value = AiUiState.Streaming(partial)
                }
                _chatHistory.value = _chatHistory.value + ChatTurn(isUser = false, text = reply)
                _aiState.value = AiUiState.Success(reply)
                if (voiceCoach.audioEnabled) {
                    voiceCoach.speak(reply, isFa)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini chat timed out", e)
                _aiState.value = AiUiState.Error(
                    if (isFa) "پاسخ‌گویی جمینی طول کشید. لطفاً دوباره امتحان کنید." else "Gemini timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini chat failed", e)
                _aiState.value = AiUiState.Error(
                    e.localizedMessage ?: if (isFa) "خطا در ارتباط با جمینی." else "Gemini request failed."
                )
            }
        }
    }

    fun clearFoodEstimate() {
        _foodEstimateState.value = FoodEstimateUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        voiceCoach.release()
    }
}
