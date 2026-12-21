package com.fitpilot.fitness.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fitpilot.fitness.data.local.WorkoutPlanEntity
import com.fitpilot.fitness.data.repository.FitPilotSnapshot
import com.fitpilot.fitness.i18n.Str
import com.fitpilot.fitness.sensors.StepSensorReading
import com.fitpilot.fitness.sensors.StepSensorStatus
import com.fitpilot.fitness.ui.components.*
import com.fitpilot.fitness.ui.theme.*

@Composable
fun HomeScreen(
    snapshot: FitPilotSnapshot,
    stepReading: StepSensorReading,
    strings: Str,
    onStartWorkout: (WorkoutPlanEntity) -> Unit,
    onQuickWater: (Int) -> Unit,
    onOpenNutrition: () -> Unit,
    onOpenFitoCoach: () -> Unit,
    onOpenReports: () -> Unit,
    onStepPermissionGranted: () -> Unit
) {
    val profile = snapshot.profile ?: return
    val isFa = strings.isFa

    val stepPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> if (granted) onStepPermissionGranted() }
    )

    val todayWorkout = snapshot.workoutPlans.firstOrNull()
    val weekStartDay = snapshot.todayEpochDay - 6
    val weeklyLogs = snapshot.workoutLogs.filter { it.epochDay >= weekStartDay }
    val monthlyLogs = snapshot.workoutLogs.filter { it.epochDay >= snapshot.todayEpochDay - 29 }

    ResponsiveContentContainer(modifier = Modifier.background(BackgroundLight)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Fito Greeting & Motivation Hero
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(PrimaryBlue, SecondaryPurple)))
                            .drawBehind {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.08f),
                                    radius = size.height * 0.65f,
                                    center = Offset(size.width * 0.9f, size.height * 0.15f)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.06f),
                                    radius = size.height * 0.45f,
                                    center = Offset(size.width * 0.12f, size.height * 0.92f)
                                )
                            }
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FitoAnimatedAvatar(
                                size = 90.dp,
                                mood = FitoMood.HAPPY_WAVE,
                                animateJumpWave = true
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(
                                        color = Color.White.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = if (isFa) "تداوم ${profile.currentStreakDays} روز" else "${profile.currentStreakDays}d rhythm",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Surface(
                                        color = Color.White.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "Lv.${profile.level}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = strings.fitoGreeting(profile.name),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                FilledTonalButton(
                                    onClick = onOpenFitoCoach,
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.White,
                                        contentColor = PrimaryBlue
                                    ),
                                    modifier = Modifier.testTag("home_ask_fito_button")
                                ) {
                                    Icon(Icons.Default.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.askFito)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Quick Actions Row
            item {
                Text(
                    text = strings.quickActions,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = DarkNavyText
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Default.FitnessCenter,
                        label = if (isFa) "تمرین" else "Workout",
                        color = PrimaryBlue,
                        tag = "quick_workout",
                        modifier = Modifier.weight(1f)
                    ) { todayWorkout?.let(onStartWorkout) }

                    QuickActionTile(
                        icon = Icons.Default.Restaurant,
                        label = if (isFa) "ثبت غذا" else "Log Food",
                        color = SecondaryPurple,
                        tag = "quick_food",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenNutrition
                    )
                    QuickActionTile(
                        icon = Icons.Default.WaterDrop,
                        label = if (isFa) "+۲۵۰ آب" else "+250ml",
                        color = PrimaryBlueLight,
                        tag = "quick_water",
                        modifier = Modifier.weight(1f)
                    ) { onQuickWater(250) }

                    QuickActionTile(
                        icon = Icons.Default.ChatBubble,
                        label = if (isFa) "فیتو" else "Fito",
                        color = GreenSuccess,
                        tag = "quick_fito",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenFitoCoach
                    )
                }
            }

            // 3. Today's Personalized Workout
            if (todayWorkout != null) {
                item {
                    FitPilotCard {
                        FitPilotSectionHeader(
                            title = strings.todayWorkout,
                            icon = Icons.Default.FitnessCenter,
                            trailing = {
                                Surface(color = PrimaryBlueSoft, shape = RoundedCornerShape(10.dp)) {
                                    Text(
                                        text = "${todayWorkout.durationMinutes} ${if (isFa) "دقیقه" else "min"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = PrimaryBlue,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        )
                        Text(
                            text = if (isFa) todayWorkout.titleFa else todayWorkout.titleEn,
                            style = MaterialTheme.typography.titleLarge,
                            color = DarkNavyText
                        )
                        if (snapshot.activeInjuries.isNotEmpty()) {
                            FitPilotStatusBanner(
                                tone = BannerTone.WARNING,
                                message = if (isFa)
                                    "حالت ایمنی فعال: حرکات مرتبط با نواحی درد به‌طور خودکار فیلتر می‌شوند."
                                else
                                    "Safety filter active: exercises stressing reported pain zones are paused."
                            )
                        }
                        Button(
                            onClick = { onStartWorkout(todayWorkout) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("home_start_today_workout")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.startWorkout)
                        }
                    }
                }
            }

            // 4. Training level and XP — independent of any companion avatar
            item {
                FitPilotCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FitPilotSectionHeader(
                                title = if (isFa) "سطح تمرینی شما" else "Your Training Level",
                                icon = Icons.Default.EmojiEvents,
                                tint = PrimaryBlue
                            )
                            Surface(color = PrimaryBlueSoft, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "Lv.${profile.level} • ${profile.xp} XP",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PrimaryBlue,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (profile.xp % 100) / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                            color = PrimaryBlue,
                            trackColor = PrimaryBlueSoft
                        )
                        Text(
                            text = if (isFa) "با تمرین منظم، سطح آمادگی‌ات را ارتقا بده." else "Build consistency and advance your fitness level.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedNavyText
                        )
                    }
                }
            }

            // 5. Step Count & Water Intake Side-by-Side
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FitPilotCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                        FitPilotSectionHeader(
                            title = strings.stepsLabel,
                            icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                            tint = PrimaryBlue
                        )
                        when (stepReading.status) {
                            StepSensorStatus.ACTIVE -> {
                                Text(
                                    text = "${snapshot.todayActivity.steps} / ${profile.dailyStepGoal}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DarkNavyText
                                )
                                LinearProgressIndicator(
                                    progress = { (snapshot.todayActivity.steps.toFloat() / profile.dailyStepGoal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                                    color = PrimaryBlue,
                                    trackColor = PrimaryBlueSoft
                                )
                            }
                            StepSensorStatus.PERMISSION_REQUIRED -> {
                                Text(
                                    text = if (isFa) "نیازمند مجوز فعالیت بدنی" else "Activity permission needed",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OrangeWarning
                                )
                                TextButton(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            stepPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                        }
                                    },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(if (isFa) "فعال‌سازی" else "Grant")
                                }
                            }
                            StepSensorStatus.SENSOR_UNAVAILABLE -> {
                                Text(
                                    text = if (isFa) "سنسور گام‌شمار در این دستگاه موجود نیست" else "Step sensor unavailable",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedNavyText
                                )
                            }
                        }
                    }

                    FitPilotCard(modifier = Modifier.weight(1f), contentPadding = PaddingValues(14.dp)) {
                        FitPilotSectionHeader(
                            title = strings.waterLabel,
                            icon = Icons.Default.WaterDrop,
                            tint = PrimaryBlueLight
                        )
                        Text(
                            text = "${snapshot.todayWaterMl} / ${profile.dailyWaterGoalMl} ml",
                            style = MaterialTheme.typography.titleMedium,
                            color = PrimaryBlue
                        )
                        LinearProgressIndicator(
                            progress = { (snapshot.todayWaterMl.toFloat() / profile.dailyWaterGoalMl.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                            color = PrimaryBlueLight,
                            trackColor = PrimaryBlueSoft
                        )
                    }
                }
            }

            // 6. Nutrition Summary + Macro Bar
            item {
                FitPilotCard(modifier = Modifier.clickable(onClick = onOpenNutrition)) {
                    FitPilotSectionHeader(
                        title = strings.nutritionLabel,
                        icon = Icons.Default.Restaurant,
                        tint = GreenSuccess,
                        trailing = {
                            Surface(color = GreenSuccessSoft, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "${snapshot.todayCalories} / ${profile.dailyCalorieGoal} kcal",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GreenSuccess,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    )
                    MacroBreakdownBar(
                        proteinG = snapshot.todayProteinG,
                        carbsG = snapshot.todayCarbsG,
                        fatG = snapshot.todayFatG,
                        isFa = isFa
                    )
                }
            }

            // 7. Weight & Measurement Chart
            item {
                FitPilotCard {
                    FitPilotSectionHeader(
                        title = strings.bodyTrendTitle,
                        icon = Icons.AutoMirrored.Filled.ShowChart,
                        tint = PrimaryBlue
                    )
                    val weights = snapshot.weightHistory.take(10).reversed().map { it.weightKg }
                    SimpleLineTrendChart(
                        values = weights,
                        emptyText = if (isFa) "برای مشاهده نمودار، وزن خود را در پروفایل ثبت کنید." else "Log weight in Profile to view your trend."
                    )
                }
            }

            // 8. Weekly Challenges & Progress Summary
            item {
                FitPilotCard {
                    FitPilotSectionHeader(
                        title = strings.progressReportTitle,
                        icon = Icons.Default.BarChart,
                        tint = SecondaryPurple,
                        trailing = {
                            TextButton(onClick = onOpenReports) {
                                Text(if (isFa) "گزارش کامل" else "Full Report")
                            }
                        }
                    )
                    val weeklyMinTotal = weeklyLogs.sumOf { (it.durationSeconds / 60).coerceAtLeast(if (it.durationSeconds > 0) 1 else 0) }
                    Text(
                        text = if (isFa)
                            "این هفته: ${weeklyLogs.size} جلسه ($weeklyMinTotal دقیقه) • این ماه: ${monthlyLogs.size} جلسه"
                        else
                            "This week: ${weeklyLogs.size} sessions (${weeklyMinTotal}m) • Month: ${monthlyLogs.size} sessions",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedNavyText
                    )
                    val dailyCounts = (6 downTo 0).map { offset ->
                        val day = snapshot.todayEpochDay - offset
                        snapshot.workoutLogs.count { it.epochDay == day }.toFloat()
                    }
                    SimpleBarComparisonChart(
                        labels = if (isFa) listOf("۶-", "۵-", "۴-", "۳-", "۲-", "دیروز", "امروز") else listOf("-6", "-5", "-4", "-3", "-2", "Yest", "Today"),
                        values = dailyCounts,
                        barColor = PrimaryBlue
                    )

                    HorizontalDivider(color = PrimaryBlueSoft)
                    Text(strings.weeklyChallenges, style = MaterialTheme.typography.titleSmall)
                    snapshot.challenges.take(2).forEach { ch ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isFa) ch.titleFa else ch.titleEn,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${ch.currentCount}/${ch.targetCount} (+${ch.xpReward} XP)",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (ch.completed) GreenSuccess else PrimaryBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    color: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderBlueTint),
        tonalElevation = 1.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 76.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
            }
            Text(label, style = MaterialTheme.typography.labelSmall, color = DarkNavyText, maxLines = 1)
        }
    }
}
