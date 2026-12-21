package com.fitpilot.fitness.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.fitpilot.fitness.data.repository.FitPilotSnapshot
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiCoachService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

data class AiShareSelections(
    val shareGoalsAndProfile: Boolean = false,
    val shareWorkoutHistory: Boolean = false,
    val shareNutritionAndWater: Boolean = false,
    val shareMeasurements: Boolean = false,
    val shareInjurySafetyNotes: Boolean = false
)

data class FoodEstimateResult(
    val foodName: String,
    val calories: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val disclaimer: String
)

data class ChatTurn(
    val isUser: Boolean,
    val text: String
)

class GeminiCoachService(private val context: Context) {

    private val fitoSystemInstruction = content {
        text(
            "You are Fito (فیتو), the sole AI fitness coach in Fit Pilot. Be friendly, confident, " +
                "empathetic, practical, and professional. Personalize home-workout guidance to the user's " +
                "stated goal, experience, available time, progress, and explicitly shared safety context. " +
                "Prefer equipment-free exercises unless the user says equipment is available. Never shame, " +
                "pressure, or diagnose. Do not claim to see movement or measure form unless a supported " +
                "camera feature actually supplied that information. Pain and injury safety rules are " +
                "non-negotiable: never encourage pushing through pain, never override an exercise paused " +
                "by the app's deterministic injury filter, and do not suggest loading a painful body area. " +
                "For new, worsening, radiating, numbness-associated, or function-limiting pain, advise " +
                "stopping the provoking movement and getting an appropriate clinical assessment; mention " +
                "urgent care for red-flag symptoms. Offer a gentler alternative only when it does not load " +
                "the reported painful area. Be transparent about uncertainty. Respond in the user's requested " +
                "language (Persian RTL or English)."
        )
    }

    private val primaryChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = fitoSystemInstruction
        )
    }

    private val fallbackChatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = fitoSystemInstruction
        )
    }

    private val foodEstimateSchema = Schema.obj(
        properties = mapOf(
            "foodName" to Schema.string(description = "Name of the dish or meal"),
            "calories" to Schema.integer(description = "Approximate estimated kilocalories"),
            "proteinG" to Schema.integer(description = "Approximate protein in grams"),
            "carbsG" to Schema.integer(description = "Approximate carbohydrates in grams"),
            "fatG" to Schema.integer(description = "Approximate fat in grams"),
            "notes" to Schema.string(description = "Brief note explaining why this is an estimate")
        )
    )

    private fun foodConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = foodEstimateSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryFoodModel by lazy {
        Firebase.ai.generativeModel(modelName = PRIMARY_MODEL, generationConfig = foodConfig(ThinkingLevel.LOW))
    }

    private val fallbackFoodModel by lazy {
        Firebase.ai.generativeModel(modelName = FALLBACK_MODEL, generationConfig = foodConfig(ThinkingLevel.MINIMAL))
    }

    fun isOnline(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    fun buildExactConsentPayload(
        prompt: String,
        selections: AiShareSelections,
        snapshot: FitPilotSnapshot,
        includesPhoto: Boolean = false
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Request: $prompt")
        if (includesPhoto) {
            sb.appendLine("Attachment: 1 selected food photo (bitmap)")
        }
        val profile = snapshot.profile
        if (selections.shareGoalsAndProfile && profile != null) {
            sb.appendLine("Profile: name=${profile.name}, goal=${profile.goal}, experience=${profile.experience}, lifestyle=${profile.lifestyle}, availableMin=${profile.availableMinutesPerDay}")
        }
        if (selections.shareWorkoutHistory) {
            val recent = snapshot.workoutLogs.take(5).joinToString("; ") {
                "${it.titleEn} (${it.durationSeconds / 60}m, fatigue=${it.perceivedFatigue}/5)"
            }.ifBlank { "No completed workouts yet" }
            sb.appendLine("Recent Workouts: $recent")
        }
        if (selections.shareNutritionAndWater) {
            sb.appendLine("Today Nutrition: ${snapshot.todayCalories} kcal (P:${snapshot.todayProteinG}g C:${snapshot.todayCarbsG}g F:${snapshot.todayFatG}g), Water: ${snapshot.todayWaterMl}ml")
        }
        if (selections.shareMeasurements) {
            val m = snapshot.measurements
            sb.appendLine("Measurements: weightKg=${m.weightKg ?: "n/a"}, heightCm=${m.heightCm ?: "n/a"}, waistCm=${m.waistCm ?: "n/a"}")
        }
        if (selections.shareInjurySafetyNotes) {
            val inj = snapshot.activeInjuries.joinToString("; ") {
                "${it.entity.bodyZoneId} (severity ${it.entity.severity}/10, ${it.entity.painContext})"
            }.ifBlank { "None reported" }
            sb.appendLine("Reported Pain/Injuries: $inj")
        }
        return sb.toString().trim()
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryChatModel,
        fallback: GenerativeModel = fallbackChatModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to $FALLBACK_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamCoachReply(
        approvedPayload: String,
        history: List<ChatTurn>,
        isFa: Boolean,
        onPartialText: (String) -> Unit
    ): String {
        val sdkHistory: List<Content> = history.takeLast(8).map { turn ->
            content(if (turn.isUser) "user" else "model") { text(turn.text) }
        }
        val langHint = if (isFa) "پاسخ را به فارسی روان، دوستانه و با نکات دقیق ورزشی بده." else "Reply clearly and warmly in English."
        val messageWithHint = "$langHint\n\n$approvedPayload"

        return runWithFallback { model ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(messageWithHint).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }
            val result = buffer.toString().trim()
            if (result.isEmpty()) error("Empty response from Gemini.")
            result
        }
    }

    suspend fun analyzeFoodPhoto(
        bitmap: Bitmap,
        approvedPayload: String,
        isFa: Boolean
    ): FoodEstimateResult {
        val scaled = scaleBitmapUnderLimit(bitmap)
        val instruction = if (isFa) {
            "این عکس غذا را تحلیل کن و یک برآورد تقریبی از نام غذا، کالری، پروتئین، کربوهیدرات و چربی بده. یادآور شو که مقادیر تقریبی هستند.\n$approvedPayload"
        } else {
            "Analyze this meal photo and return approximate estimated calories and macros. Emphasize values are estimates.\n$approvedPayload"
        }
        val jsonStr = runWithFallback(primaryFoodModel, fallbackFoodModel) { model ->
            val buffer = StringBuilder()
            val prompt = content {
                image(scaled)
                text(instruction)
            }
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (jsonStr.isBlank()) error("Empty response from Gemini food estimator.")
        val cleanedJson = extractJsonObject(jsonStr)
        val json = JSONObject(cleanedJson)
        return FoodEstimateResult(
            foodName = json.optString("foodName", if (isFa) "وعده غذایی" else "Meal"),
            calories = json.optInt("calories", 350).coerceAtLeast(0),
            proteinG = json.optInt("proteinG", 15).coerceAtLeast(0),
            carbsG = json.optInt("carbsG", 40).coerceAtLeast(0),
            fatG = json.optInt("fatG", 12).coerceAtLeast(0),
            disclaimer = json.optString(
                "notes",
                if (isFa) "برآورد تقریبی هوش مصنوعی — لطفاً پیش از ذخیره بررسی و اصلاح کنید."
                else "Approximate AI estimate — please review and adjust before saving."
            )
        )
    }

    private fun scaleBitmapUnderLimit(src: Bitmap, maxDim: Int = 1024): Bitmap {
        val ratio = minOf(maxDim.toFloat() / src.width, maxDim.toFloat() / src.height, 1f)
        if (ratio >= 1f) return src
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }

    internal fun extractJsonObject(raw: String): String {
        val stripped = raw
            .replace("```json", "", ignoreCase = true)
            .replace("```", "")
            .trim()
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        return if (start >= 0 && end > start) stripped.substring(start, end + 1) else stripped
    }
}
