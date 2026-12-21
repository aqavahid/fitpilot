package com.fitpilot.fitness.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fitpilot.fitness.data.local.NotificationSettings
import com.fitpilot.fitness.data.repository.BodyMeasurements
import com.fitpilot.fitness.data.repository.FitPilotSnapshot
import com.fitpilot.fitness.i18n.AppLang
import com.fitpilot.fitness.i18n.Str
import com.fitpilot.fitness.ui.components.*
import com.fitpilot.fitness.ui.theme.*

@Composable
fun ProfileScreen(
    snapshot: FitPilotSnapshot,
    activeLang: AppLang,
    strings: Str,
    onSwitchLanguage: (AppLang) -> Unit,
    onSaveProfile: (String, String, String, String, Int, Int, Int, Int, BodyMeasurements) -> Unit,
    onSaveInjury: (Long, String, String, Int, String, String, String, String, Boolean) -> Unit,
    onDeleteInjury: (Long) -> Unit,
    onUpdateNotifications: (NotificationSettings) -> Unit,
    onSendTestReminder: () -> Unit,
    onExportPlainJson: suspend () -> String,
    onExportEncrypted: suspend (String) -> String,
    onRestoreEncrypted: suspend (String, String) -> Unit,
    onDeleteAllData: () -> Unit
) {
    val profile = snapshot.profile ?: return
    val isFa = strings.isFa

    var name by remember(profile.name) { mutableStateOf(profile.name) }
    var weightText by remember(snapshot.measurements.weightKg) { mutableStateOf(snapshot.measurements.weightKg?.toString() ?: "") }
    var heightText by remember(snapshot.measurements.heightCm) { mutableStateOf(snapshot.measurements.heightCm?.toString() ?: "") }
    var waistText by remember(snapshot.measurements.waistCm) { mutableStateOf(snapshot.measurements.waistCm?.toString() ?: "") }
    var calorieGoal by remember(profile.dailyCalorieGoal) { mutableStateOf(profile.dailyCalorieGoal.toString()) }
    var waterGoal by remember(profile.dailyWaterGoalMl) { mutableStateOf(profile.dailyWaterGoalMl.toString()) }
    var stepGoal by remember(profile.dailyStepGoal) { mutableStateOf(profile.dailyStepGoal.toString()) }
    var savedBanner by remember { mutableStateOf(false) }

    ResponsiveContentContainer(modifier = Modifier.background(BackgroundLight)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Language & Identity
            item {
                FitPilotCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FitoAnimatedAvatar(
                                size = 50.dp,
                                mood = FitoMood.COACHING,
                                animateJumpWave = false
                            )
                            Column {
                                Text(
                                    text = "${profile.name} (${profile.ageYears}+)",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = DarkNavyText
                                )
                                Text(
                                    text = "Lv.${profile.level} • ${profile.xp} XP",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SecondaryPurple
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = { onSwitchLanguage(if (activeLang == AppLang.FA) AppLang.EN else AppLang.FA) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("profile_language_toggle")
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isFa) "English" else "فارسی")
                        }
                    }

                    HorizontalDivider(color = PrimaryBlueSoft)

                    FitPilotSectionHeader(
                        title = if (isFa) "اطلاعات فردی و اهداف روزانه" else "Personal Info & Daily Goals",
                        icon = Icons.Default.Person,
                        tint = PrimaryBlue
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; savedBanner = false },
                        label = { Text(strings.yourNameLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it; savedBanner = false },
                            label = { Text(if (isFa) "وزن (kg)" else "Weight (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it; savedBanner = false },
                            label = { Text(if (isFa) "قد (cm)" else "Height (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waistText,
                            onValueChange = { waistText = it; savedBanner = false },
                            label = { Text(if (isFa) "کمر (cm)" else "Waist (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = calorieGoal,
                            onValueChange = { calorieGoal = it.filter(Char::isDigit); savedBanner = false },
                            label = { Text(if (isFa) "هدف کالری" else "Kcal Goal") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waterGoal,
                            onValueChange = { waterGoal = it.filter(Char::isDigit); savedBanner = false },
                            label = { Text(if (isFa) "آب (ml)" else "Water (ml)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = stepGoal,
                            onValueChange = { stepGoal = it.filter(Char::isDigit); savedBanner = false },
                            label = { Text(if (isFa) "گام روزانه" else "Steps") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (savedBanner) {
                        FitPilotStatusBanner(
                            tone = BannerTone.SUCCESS,
                            message = if (isFa) "تغییرات پروفایل با موفقیت ذخیره و رمزنگاری شد." else "Profile changes saved and encrypted locally."
                        )
                    }

                    Button(
                        onClick = {
                            onSaveProfile(
                                name,
                                profile.goal,
                                profile.experience,
                                profile.lifestyle,
                                profile.availableMinutesPerDay,
                                calorieGoal.toIntOrNull() ?: profile.dailyCalorieGoal,
                                waterGoal.toIntOrNull() ?: profile.dailyWaterGoalMl,
                                stepGoal.toIntOrNull() ?: profile.dailyStepGoal,
                                snapshot.measurements.copy(
                                    weightKg = weightText.toFloatOrNull(),
                                    heightCm = heightText.toFloatOrNull(),
                                    waistCm = waistText.toFloatOrNull()
                                )
                            )
                            savedBanner = true
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isFa) "ذخیره تغییرات پروفایل" else "Save Profile Changes")
                    }
                }
            }

            // 2. Injury & Pain Safety Center
            item {
                InjurySafetySection(
                    snapshot = snapshot,
                    strings = strings,
                    onSaveInjury = onSaveInjury,
                    onDeleteInjury = onDeleteInjury
                )
            }

            // 3. Weekly & Monthly Reports + Challenges
            item {
                ReportsAndChallengesSection(snapshot = snapshot, strings = strings)
            }

            // 4. Notifications & Encrypted Local Storage / Backup
            item {
                NotificationsAndPrivacySection(
                    snapshot = snapshot,
                    strings = strings,
                    onUpdateNotifications = onUpdateNotifications,
                    onSendTestReminder = onSendTestReminder,
                    onExportPlainJson = onExportPlainJson,
                    onExportEncrypted = onExportEncrypted,
                    onRestoreEncrypted = onRestoreEncrypted,
                    onDeleteAllData = onDeleteAllData
                )
            }
        }
    }
}
