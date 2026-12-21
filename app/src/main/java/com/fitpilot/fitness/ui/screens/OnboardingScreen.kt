package com.fitpilot.fitness.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fitpilot.fitness.data.repository.BodyMeasurements
import com.fitpilot.fitness.i18n.AppLang
import com.fitpilot.fitness.i18n.Str
import com.fitpilot.fitness.ui.components.*
import com.fitpilot.fitness.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    activeLang: AppLang,
    strings: Str,
    onLanguageChange: (AppLang) -> Unit,
    onComplete: (
        name: String,
        ageYears: Int,
        goal: String,
        experience: String,
        lifestyle: String,
        activityLevel: String,
        availableMinutes: Int,
        measurements: BodyMeasurements
    ) -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var ageText by rememberSaveable { mutableStateOf("25") }
    var confirmed18 by rememberSaveable { mutableStateOf(false) }
    var blockedUnderage by rememberSaveable { mutableStateOf(false) }

    var name by rememberSaveable { mutableStateOf("") }
    var goal by rememberSaveable { mutableStateOf("GENERAL_WELLNESS") }
    var experience by rememberSaveable { mutableStateOf("BEGINNER") }
    var lifestyle by rememberSaveable { mutableStateOf("MODERATE") }
    var activityLevel by rememberSaveable { mutableStateOf("LIGHT") }
    var availableMinutes by rememberSaveable { mutableIntStateOf(25) }

    var heightText by rememberSaveable { mutableStateOf("") }
    var weightText by rememberSaveable { mutableStateOf("") }
    var waistText by rememberSaveable { mutableStateOf("") }
    var chestText by rememberSaveable { mutableStateOf("") }
    var armText by rememberSaveable { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PrimaryBlueSoft, BackgroundLight, SurfaceWhite)))
    ) {
        ResponsiveContentContainer {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Brand Bar (Official name Fit Pilot / فیت پایلوت without "AI")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.linearGradient(listOf(PrimaryBlue, SecondaryPurple))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FitnessCenter,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue
                            )
                            Text(
                                text = if (strings.isFa) "Fit Pilot" else "فیت پایلوت",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedNavyText
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = { onLanguageChange(if (strings.isFa) AppLang.EN else AppLang.FA) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("onboarding_language_toggle")
                    ) {
                        Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (strings.isFa) "English" else "فارسی")
                    }
                }

                // Fito welcome card
                FitPilotCard(
                    containerColor = SurfaceWhite,
                    borderColor = BorderBlueTint
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FitoAnimatedAvatar(
                            size = 86.dp,
                            mood = FitoMood.HAPPY_WAVE,
                            animateJumpWave = true
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (strings.isFa) "سلام! من فیتو هستم" else "Hi! I'm Fito",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue
                            )
                            Text(
                                text = if (strings.isFa)
                                    "من مربی هوشمند تمرینات خانگی تو هستم؛ برنامه‌ات را متناسب با هدفت و شرایط بدنت تنظیم می‌کنم."
                                else
                                    "I'm your personal home fitness coach. I'll adapt your training to your goals and needs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedNavyText
                            )
                        }
                    }
                }

                // Step Progress Header
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (strings.isFa) "مرحله ${step + 1} از ۳" else "Step ${step + 1} of 3",
                            style = MaterialTheme.typography.labelLarge,
                            color = PrimaryBlue
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (0..2).forEach { idx ->
                                Box(
                                    modifier = Modifier
                                        .size(width = if (idx == step) 22.dp else 8.dp, height = 8.dp)
                                        .clip(CircleShape)
                                        .background(if (idx <= step) PrimaryBlue else BorderBlueTint)
                                )
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (step + 1) / 3f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = PrimaryBlue,
                        trackColor = PrimaryBlueSoft
                    )
                }

                when (step) {
                    0 -> {
                        // Step 0: Mandatory 18+ Adult Gate + Name
                        FitPilotCard {
                            FitPilotSectionHeader(
                                title = strings.adultOnlyTitle,
                                icon = Icons.Default.VerifiedUser,
                                tint = PrimaryBlue
                            )
                            Text(
                                text = strings.adultOnlyBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedNavyText
                            )

                            OutlinedTextField(
                                value = ageText,
                                onValueChange = {
                                    ageText = it.filter { ch -> ch.isDigit() }.take(3)
                                    blockedUnderage = false
                                },
                                label = { Text(strings.ageInputLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_age_input")
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        confirmed18 = !confirmed18
                                        blockedUnderage = false
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = confirmed18,
                                    onCheckedChange = {
                                        confirmed18 = it
                                        blockedUnderage = false
                                    },
                                    modifier = Modifier.testTag("onboarding_18_checkbox")
                                )
                                Text(strings.confirm18Check, style = MaterialTheme.typography.bodyMedium)
                            }

                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it },
                                label = { Text(strings.yourNameLabel) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_name_input")
                            )

                            if (blockedUnderage) {
                                FitPilotStatusBanner(
                                    tone = BannerTone.ERROR,
                                    title = strings.underageBlockedTitle,
                                    message = strings.underageBlockedMsg,
                                    modifier = Modifier.testTag("underage_blocked_banner")
                                )
                            }

                            Button(
                                onClick = {
                                    val parsedAge = ageText.toIntOrNull() ?: 0
                                    if (!confirmed18 || parsedAge < 18) {
                                        blockedUnderage = true
                                    } else {
                                        blockedUnderage = false
                                        step = 1
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("onboarding_step0_next")
                            ) {
                                Text(strings.nextBtn)
                            }
                        }
                    }

                    1 -> {
                        // Step 1: Goals, Experience, Lifestyle, Activity Level, Available Time
                        FitPilotCard {
                            FitPilotSectionHeader(
                                title = strings.goalTitle,
                                icon = Icons.Default.AccessibilityNew,
                                tint = SecondaryPurple
                            )
                            val goals = listOf(
                                "FAT_LOSS" to (if (strings.isFa) "کاهش چربی متعادل" else "Balanced Fat Loss"),
                                "MUSCLE_TONE" to (if (strings.isFa) "فرم‌دهی و قدرت خانگی" else "Home Strength & Tone"),
                                "FLEXIBILITY" to (if (strings.isFa) "انعطاف و یوگا" else "Flexibility & Yoga"),
                                "ENDURANCE" to (if (strings.isFa) "انرژی و استقامت" else "Energy & Endurance"),
                                "GENERAL_WELLNESS" to (if (strings.isFa) "سلامت عمومی" else "General Wellness")
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                goals.forEach { (id, label) ->
                                    FilterChip(
                                        selected = goal == id,
                                        onClick = { goal = id },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            HorizontalDivider(color = PrimaryBlueSoft)

                            Text(strings.experienceTitle, style = MaterialTheme.typography.titleMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "BEGINNER" to (if (strings.isFa) "مبتدی" else "Beginner"),
                                    "INTERMEDIATE" to (if (strings.isFa) "متوسط" else "Intermediate"),
                                    "ADVANCED" to (if (strings.isFa) "پیشرفته" else "Advanced")
                                ).forEach { (id, label) ->
                                    FilterChip(
                                        selected = experience == id,
                                        onClick = { experience = id },
                                        label = { Text(label, maxLines = 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            Text(strings.lifestyleTitle, style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "DESK_JOB" to (if (strings.isFa) "پشت‌میزنشین" else "Desk Job"),
                                    "MODERATE" to (if (strings.isFa) "تحرک متوسط" else "Moderate"),
                                    "ACTIVE" to (if (strings.isFa) "پرتحرک" else "Active")
                                ).forEach { (id, label) ->
                                    FilterChip(
                                        selected = lifestyle == id,
                                        onClick = {
                                            lifestyle = id
                                            activityLevel = if (id == "DESK_JOB") "SEDENTARY" else id
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }

                            Surface(
                                color = PrimaryBlueSoft,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "${strings.timePerDayLabel}: $availableMinutes",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PrimaryBlue
                                    )
                                    Slider(
                                        value = availableMinutes.toFloat(),
                                        onValueChange = { availableMinutes = it.toInt() },
                                        valueRange = 10f..60f,
                                        steps = 9
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { step = 0 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Text(strings.backBtn)
                                }
                                Button(
                                    onClick = { step = 2 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("onboarding_step1_next")
                                ) {
                                    Text(strings.nextBtn)
                                }
                            }
                        }
                    }

                    else -> {
                        // Step 2: Optional Body Measurements (locally encrypted)
                        FitPilotCard {
                            FitPilotSectionHeader(
                                title = strings.optionalMeasurementsTitle,
                                icon = Icons.Default.Straighten,
                                tint = PrimaryBlue
                            )
                            FitPilotStatusBanner(
                                tone = BannerTone.INFO,
                                message = if (strings.isFa)
                                    "این مقادیر کاملاً اختیاری هستند و به‌صورت رمزنگاری‌شده روی دستگاه نگهداری می‌شوند."
                                else
                                    "These measurements are optional and stored encrypted on this device."
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = heightText,
                                    onValueChange = { heightText = it },
                                    label = { Text(if (strings.isFa) "قد (cm)" else "Height (cm)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = weightText,
                                    onValueChange = { weightText = it },
                                    label = { Text(if (strings.isFa) "وزن (kg)" else "Weight (kg)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = waistText,
                                    onValueChange = { waistText = it },
                                    label = { Text(if (strings.isFa) "دور کمر (cm)" else "Waist (cm)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = chestText,
                                    onValueChange = { chestText = it },
                                    label = { Text(if (strings.isFa) "دور سینه (cm)" else "Chest (cm)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = armText,
                                    onValueChange = { armText = it },
                                    label = { Text(if (strings.isFa) "بازو (cm)" else "Arm (cm)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { step = 1 },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                ) {
                                    Text(strings.backBtn)
                                }
                                Button(
                                    onClick = {
                                        val parsedAge = (ageText.toIntOrNull() ?: 25).coerceAtLeast(18)
                                        val finalName = name.trim().ifBlank { if (strings.isFa) "ورزشکار" else "Athlete" }
                                        onComplete(
                                            finalName,
                                            parsedAge,
                                            goal,
                                            experience,
                                            lifestyle,
                                            activityLevel,
                                            availableMinutes,
                                            BodyMeasurements(
                                                heightCm = heightText.toFloatOrNull(),
                                                weightKg = weightText.toFloatOrNull(),
                                                waistCm = waistText.toFloatOrNull(),
                                                chestCm = chestText.toFloatOrNull(),
                                                armCm = armText.toFloatOrNull()
                                            )
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(50.dp)
                                        .testTag("onboarding_finish_button")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.startJourneyBtn)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
