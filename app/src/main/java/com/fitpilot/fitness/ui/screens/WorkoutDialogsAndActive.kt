package com.fitpilot.fitness.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitpilot.fitness.data.local.WorkoutPlanEntity
import com.fitpilot.fitness.data.repository.FitPilotRepository
import com.fitpilot.fitness.data.repository.FitPilotSnapshot
import com.fitpilot.fitness.domain.ExerciseCatalog
import com.fitpilot.fitness.domain.ExerciseItem
import com.fitpilot.fitness.i18n.Str
import com.fitpilot.fitness.ui.components.*
import com.fitpilot.fitness.ui.theme.*
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private val WarmWhiteBackground = Color(0xFFFCFBF9)
private val NeutralTimerGray = Color(0xFF8E929B)
private val MinimalPillGray = Color(0xFFF1F3F6)

@Composable
fun ActiveWorkoutScreen(
    plan: WorkoutPlanEntity,
    snapshot: FitPilotSnapshot,
    repo: FitPilotRepository,
    strings: Str,
    onOpenTutorial: (ExerciseItem) -> Unit,
    onCancel: () -> Unit,
    onFinish: (durationSec: Int, setsJson: String, fatigue: Int, rescheduledFrom: String) -> Unit
) {
    val isFa = strings.isFa
    val rawExercises = remember(plan) {
        plan.exerciseIdsCsv.split(",").mapNotNull { ExerciseCatalog.findById(it.trim()) }
    }
    val (safeExercises, pausedExercises) = remember(rawExercises, snapshot.activeInjuries) {
        repo.filterSafeExercises(rawExercises, snapshot.activeInjuries)
    }

    var currentIdx by remember(safeExercises) { mutableIntStateOf(0) }
    var showMistakeCheck by remember { mutableStateOf(false) }
    var isRunning by remember { mutableStateOf(true) }
    var isExpanded by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var restSecondsLeft by remember { mutableIntStateOf(0) }
    var restSessionTrigger by remember { mutableIntStateOf(0) }
    var fatigueLevel by remember { mutableIntStateOf(2) }
    var rejectIntensityAdjust by remember { mutableStateOf(false) }

    // Manual sets & reps state per exercise
    val repsMap = remember(safeExercises) {
        mutableStateMapOf<String, Int>().apply {
            safeExercises.forEach { put(it.id, it.defaultRepsOrSec) }
        }
    }
    val setsMap = remember(safeExercises) {
        mutableStateMapOf<String, Int>().apply {
            safeExercises.forEach { put(it.id, it.defaultSets) }
        }
    }

    val safeIndex = if (safeExercises.isNotEmpty()) currentIdx.coerceIn(0, safeExercises.lastIndex) else 0
    val currentEx = safeExercises.getOrNull(safeIndex)
    val initialCountdown = remember(currentEx?.id, repsMap[currentEx?.id]) {
        val ex = currentEx
        if (ex == null) 30
        else if (ex.isTimedSeconds) (repsMap[ex.id] ?: ex.defaultRepsOrSec).coerceIn(10, 180)
        else ((repsMap[ex.id] ?: ex.defaultRepsOrSec) * 3).coerceIn(20, 120)
    }
    var exerciseCountdownSec by remember(currentEx?.id) { mutableIntStateOf(initialCountdown) }

    LaunchedEffect(isRunning, restSecondsLeft) {
        while (isRunning) {
            delay(1000L)
            elapsedSec += 1
            if (restSecondsLeft == 0 && exerciseCountdownSec > 0) {
                exerciseCountdownSec -= 1
            }
        }
    }

    LaunchedEffect(restSessionTrigger) {
        while (restSecondsLeft > 0) {
            delay(1000L)
            restSecondsLeft = (restSecondsLeft - 1).coerceAtLeast(0)
        }
    }

    fun requestExit() {
        if (elapsedSec >= 5) showExitConfirm = true else onCancel()
    }

    BackHandler {
        if (isExpanded) {
            isExpanded = false
        } else {
            requestExit()
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = if (isFa) "خروج از تمرین؟" else "Leave Workout?",
                    color = DarkNavyText
                )
            },
            text = {
                Text(
                    text = if (isFa)
                        "پیشرفت این جلسه هنوز ذخیره نشده است. مطمئن هستید می‌خواهید تمرین را متوقف کنید؟"
                    else
                        "Your progress for this session is not saved yet. Exit workout?",
                    color = MutedNavyText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirm = false
                        onCancel()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) {
                    Text(if (isFa) "خروج" else "Exit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text(if (isFa) "ادامه تمرین" else "Keep Going")
                }
            }
        )
    }

    ResponsiveContentContainer(modifier = Modifier.background(WarmWhiteBackground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(WarmWhiteBackground)
        ) {
            // Scrollable Minimalist Portrait Workout Canvas
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(WarmWhiteBackground)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (safeExercises.isEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = { onCancel() },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = DarkNavyText)
                        }
                    }
                    FitPilotEmptyState(
                        icon = Icons.Default.Timer,
                        title = if (isFa) "همه حرکات این برنامه به‌دلیل ایمنی متوقف شده‌اند" else "All Exercises Paused for Injury Safety",
                        message = if (isFa)
                            "با توجه به سطح درد فعال ثبت‌شده، حرکات ایمن برای این برنامه یافت نشد. لطفاً استراحت کنید یا از تب یوگا/کشش ملایم استفاده کنید."
                        else
                            "Based on your active pain report, exercises in this plan are temporarily paused. Rest gently or try Yoga & Stretching.",
                        actionLabel = if (isFa) "بازگشت" else "Go Back",
                        onAction = onCancel
                    )
                } else {
                    val activeEx = currentEx!!
                    val currentSets = setsMap[activeEx.id] ?: activeEx.defaultSets
                    val currentReps = repsMap[activeEx.id] ?: activeEx.defaultRepsOrSec

                    // Minimal Top Row: Exit • Small Rounded Progress Pill • Expand/Full-Screen Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { requestExit() },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("workout_exit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (isFa) "بستن تمرین" else "Exit workout",
                                tint = MutedNavyText
                            )
                        }

                        Surface(
                            color = MinimalPillGray,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("exercise_progress_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isFa)
                                        "حرکت ${safeIndex + 1} از ${safeExercises.size}"
                                    else
                                        "${safeIndex + 1} of ${safeExercises.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DarkNavyText,
                                    modifier = Modifier.testTag("exercise_progress_label")
                                )
                                Box(
                                    modifier = Modifier
                                        .width(44.dp)
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFD9DEE6))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(((safeIndex + 1f) / safeExercises.size).coerceIn(0.08f, 1f))
                                            .background(PrimaryBlue)
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isExpanded) {
                                IconButton(
                                    onClick = { onOpenTutorial(activeEx) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("workout_guide_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = if (isFa) "راهنمای کامل حرکت" else "Full Guide",
                                        tint = MutedNavyText
                                    )
                                }
                            }
                            IconButton(
                                onClick = { isExpanded = !isExpanded },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("workout_fullscreen_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.CloseFullscreen else Icons.Default.OpenInFull,
                                    contentDescription = if (isExpanded) {
                                        if (isFa) "خروج از تمام‌صفحه" else "Exit full screen"
                                    } else {
                                        if (isFa) "نمایش تمام‌صفحه" else "Full screen"
                                    },
                                    tint = DarkNavyText
                                )
                            }
                        }
                    }

                    if (!isExpanded && pausedExercises.isNotEmpty()) {
                        Surface(
                            color = OrangeWarningSoft,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isFa)
                                    "ایمنی درد: ${pausedExercises.joinToString("، ") { it.nameFa }} متوقف شد."
                                else
                                    "Pain safety: paused ${pausedExercises.joinToString(", ") { it.nameEn }}.",
                                style = MaterialTheme.typography.bodySmall,
                                color = OrangeWarning,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    if (!isExpanded && fatigueLevel >= 4 && !rejectIntensityAdjust) {
                        Surface(
                            color = MinimalPillGray,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isFa) "خستگی بالا: کاهش ۱ ست؟" else "High fatigue: drop 1 set?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DarkNavyText,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    setsMap.keys.forEach { k -> setsMap[k] = ((setsMap[k] ?: 2) - 1).coerceAtLeast(1) }
                                    rejectIntensityAdjust = true
                                }) { Text(if (isFa) "بله" else "Yes") }
                                TextButton(onClick = { rejectIntensityAdjust = true }) {
                                    Text(if (isFa) "خیر" else "No")
                                }
                            }
                        }
                    }

                    // Upper-Middle Area: Large Borderless 3D Monochromatic Blue Fito Animation
                    // Tap viewport to toggle playback controls
                    ExerciseDemoStage(
                        poseKey = activeEx.poseKey,
                        affectedZones = activeEx.affectedZones,
                        isMistakeDemo = showMistakeCheck,
                        isFa = isFa,
                        category = activeEx.category,
                        viewportHeight = if (isExpanded) 370.dp else 258.dp,
                        minimalistMode = true,
                        externalPlaying = isRunning
                    )

                    // Centered Exercise Title + Short 1-Sentence Persian Instruction
                    val shortCue = remember(activeEx.id, isFa, showMistakeCheck) {
                        if (showMistakeCheck) {
                            if (isFa) "پرهیز از: ${activeEx.mistakeFa}" else "Avoid: ${activeEx.mistakeEn}"
                        } else {
                            val steps = if (isFa) activeEx.stepsFa else activeEx.stepsEn
                            steps.firstOrNull().orEmpty()
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .testTag("exercise_instructions_card"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isFa) activeEx.nameFa else activeEx.nameEn,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = DarkNavyText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("active_exercise_title")
                        )
                        Text(
                            text = shortCue,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (showMistakeCheck) OrangeWarning else MutedNavyText,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }

                    // Lower-Middle Large Rounded Neutral-Gray Countdown Timer with Large White Numbers
                    val displaySeconds = if (restSecondsLeft > 0) restSecondsLeft else exerciseCountdownSec
                    val timerFormatted = "%02d:%02d".format(displaySeconds / 60, displaySeconds % 60)
                    Surface(
                        color = NeutralTimerGray,
                        shape = RoundedCornerShape(30.dp),
                        modifier = Modifier
                            .widthIn(min = 196.dp)
                            .clip(RoundedCornerShape(30.dp))
                            .clickable {
                                if (restSecondsLeft > 0) {
                                    restSecondsLeft = 0
                                } else if (exerciseCountdownSec == 0) {
                                    exerciseCountdownSec = initialCountdown
                                    isRunning = true
                                } else {
                                    isRunning = !isRunning
                                }
                            }
                            .testTag("workout_countdown_timer")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 36.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (restSecondsLeft > 0) {
                                Text(
                                    text = if (isFa) "استراحت" else "REST",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                            Text(
                                text = timerFormatted,
                                fontSize = 36.sp,
                                lineHeight = 40.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.testTag("workout_countdown_text")
                            )
                        }
                    }

                    // Secondary Minimal Controls (Hidden in Full-Screen Focus Mode)
                    if (!isExpanded) {
                        // Compact Minimal Rep & Set Strip (Clean Warm-White, no decorative heavy box)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MinimalPillGray)
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("prominent_rep_counter_card"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        val nextVal = (currentReps - 1).coerceAtLeast(1)
                                        repsMap[activeEx.id] = nextVal
                                        if (activeEx.isTimedSeconds) exerciseCountdownSec = nextVal
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease reps", tint = DarkNavyText)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$currentReps",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryBlue,
                                        modifier = Modifier.testTag("reps_value_${activeEx.id}")
                                    )
                                    Text(
                                        text = if (activeEx.isTimedSeconds) (if (isFa) "ثانیه" else "sec") else (if (isFa) "تکرار" else "reps"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedNavyText
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        val nextVal = (currentReps + 1).coerceAtMost(120)
                                        repsMap[activeEx.id] = nextVal
                                        if (activeEx.isTimedSeconds) exerciseCountdownSec = nextVal
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("reps_plus_${activeEx.id}")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase reps", tint = PrimaryBlue)
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { setsMap[activeEx.id] = (currentSets - 1).coerceAtLeast(1) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease sets", tint = MutedNavyText)
                                }
                                Text(
                                    text = "$currentSets ${if (isFa) "ست" else "sets"}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DarkNavyText
                                )
                                IconButton(
                                    onClick = { setsMap[activeEx.id] = (currentSets + 1).coerceAtMost(10) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase sets", tint = MutedNavyText)
                                }
                            }
                        }

                        // Previous / Mistake Check / Next Exercise Minimal Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (safeExercises.size > 1) {
                                OutlinedButton(
                                    onClick = {
                                        if (safeIndex > 0) {
                                            currentIdx = safeIndex - 1
                                            showMistakeCheck = false
                                        }
                                    },
                                    enabled = safeIndex > 0,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isFa) "قبلی" else "Prev")
                                }
                            }

                            FilterChip(
                                selected = showMistakeCheck,
                                onClick = { showMistakeCheck = !showMistakeCheck },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (showMistakeCheck) Icons.Default.Warning else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        if (showMistakeCheck) (if (isFa) "فرم صحیح" else "Correct")
                                        else (if (isFa) "اشتباه رایج" else "Mistake"),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )

                            if (safeExercises.size > 1) {
                                FilledTonalButton(
                                    onClick = {
                                        if (safeIndex < safeExercises.lastIndex) {
                                            currentIdx = safeIndex + 1
                                            showMistakeCheck = false
                                        }
                                    },
                                    enabled = safeIndex < safeExercises.lastIndex,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("next_exercise_button")
                                ) {
                                    Text(if (isFa) "بعدی" else "Next")
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        // Compact Fatigue Selector Chips (1..5)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isFa) "خستگی:" else "Fatigue:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedNavyText
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                (1..5).forEach { level ->
                                    FilterChip(
                                        selected = fatigueLevel == level,
                                        onClick = { fatigueLevel = level },
                                        label = { Text("$level", style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                val arr = JSONArray().apply {
                                    safeExercises.forEach { ex ->
                                        put(JSONObject().put("id", ex.id).put("sets", setsMap[ex.id] ?: 1).put("reps", repsMap[ex.id] ?: 10))
                                    }
                                }
                                onFinish(elapsedSec.coerceAtLeast(30), arr.toString(), fatigueLevel, "")
                            },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("finish_workout_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (isFa) "تکمیل تمرین و دریافت XP" else "Complete Workout & Earn XP")
                        }
                    }
                }
            }

            // Pinned Minimal Bottom Action Bar (Always reachable without scrolling; hidden in full-screen expand mode)
            if (safeExercises.isNotEmpty() && !isExpanded) {
                HorizontalDivider(color = Color(0xFFEAEDF2))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(WarmWhiteBackground)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = { isRunning = !isRunning },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MinimalPillGray,
                            contentColor = DarkNavyText
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("workout_pause_resume")
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "%02d:%02d • %s".format(
                                elapsedSec / 60,
                                elapsedSec % 60,
                                if (isRunning) (if (isFa) "مکث" else "Pause") else (if (isFa) "ادامه" else "Resume")
                            ),
                            maxLines = 1
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            if (restSecondsLeft > 0) {
                                restSecondsLeft = 0
                            } else {
                                restSecondsLeft = 45
                                restSessionTrigger += 1
                            }
                        },
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (restSecondsLeft > 0) NeutralTimerGray else MinimalPillGray,
                            contentColor = if (restSecondsLeft > 0) Color.White else DarkNavyText
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("workout_rest_timer_btn")
                    ) {
                        Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (restSecondsLeft > 0) "${restSecondsLeft}s (${if (isFa) "لغو" else "Skip"})"
                            else (if (isFa) "استراحت ۴۵ث" else "Rest 45s"),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Fito-only 5-step exercise coaching dialog:
 * Fito explains the movement, illustrates common mistakes and correct technique,
 * then explains posture, breathing, and safety.
 */
@Composable
fun ExerciseTutorialDialog(
    exercise: ExerciseItem,
    isFa: Boolean,
    onDismiss: () -> Unit
) {
    var teachingStep by remember { mutableIntStateOf(0) } // 0..4
    val isMistakeStep = teachingStep == 1 || teachingStep == 2

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmWhiteBackground,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FitoAnimatedAvatar(
                    size = 44.dp,
                    mood = if (isMistakeStep) FitoMood.EMPATHETIC else FitoMood.COACHING,
                    animateJumpWave = false,
                    expressionOverride = if (isMistakeStep) FitoExpression.SURPRISE else FitoExpression.ENCOURAGEMENT
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFa) exercise.nameFa else exercise.nameEn,
                        style = MaterialTheme.typography.titleLarge,
                        color = DarkNavyText
                    )
                    Text(
                        text = if (isFa) "فیتو (مربی) • ${exercise.targetMusclesFa}"
                            else "Fito (Coach) • ${exercise.targetMusclesEn}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isMistakeStep) OrangeWarning else PrimaryBlue,
                        modifier = Modifier.testTag("tutorial_actor_label")
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExerciseDemoStage(
                    poseKey = exercise.poseKey,
                    affectedZones = exercise.affectedZones,
                    isMistakeDemo = isMistakeStep,
                    isFa = isFa,
                    category = exercise.category,
                    expressionOverride = when (teachingStep) {
                        0 -> FitoExpression.HAPPINESS
                        1, 2 -> FitoExpression.SURPRISE
                        3 -> FitoExpression.CONCENTRATION
                        else -> FitoExpression.ENCOURAGEMENT
                    },
                    viewportHeight = 250.dp,
                    minimalistMode = false,
                    proportions = FitoProportions.ADULT_FITO,
                    monochromaticDemo = false
                )

                // Teaching flow selector (Steps 1-5)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    (0..4).forEach { idx ->
                        FilterChip(
                            selected = teachingStep == idx,
                            onClick = { teachingStep = idx },
                            label = { Text("${idx + 1}") },
                            modifier = Modifier.testTag("tutorial_step_$idx")
                        )
                    }
                }

                // Step-by-step Fito Coaching Note
                Surface(
                    color = if (isMistakeStep) OrangeWarningSoft else MinimalPillGray,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (teachingStep) {
                            0 -> if (isFa) "۱. توضیح حرکت توسط فیتو: ${exercise.purposeFa} | عضلات هدف: ${exercise.targetMusclesFa}" else "1. Fito Explains the Move: ${exercise.purposeEn} Targets: ${exercise.targetMusclesEn}"
                            1 -> if (isFa) "۲. فیتو یک اشتباه رایج را نمایش می‌دهد: ${exercise.mistakeFa}" else "2. Fito demonstrates a common mistake: ${exercise.mistakeEn}"
                            2 -> if (isFa) "۳. توضیح مشکل توسط فیتو: ${exercise.mistakeWhyFa}" else "3. Fito Explains the Problem: ${exercise.mistakeWhyEn}"
                            3 -> if (isFa) "۴. فیتو تکنیک صحیح را نمایش می‌دهد: ${(exercise.stepsFa).mapIndexed { i, s -> "${i + 1}) $s" }.joinToString(" • ")}" else "4. Fito demonstrates correct form: ${(exercise.stepsEn).mapIndexed { i, s -> "${i + 1}) $s" }.joinToString(" • ")}"
                            else -> if (isFa) "۵. پوسچر، تنفس و ایمنی (فیتو): ${exercise.postureFa} | تنفس: ${exercise.breathingFa} | احتیاط: ${exercise.precautionFa}"
                                else "5. Posture, Breath & Safety (Fito): ${exercise.postureEn} | Breath: ${exercise.breathingEn} | Caution: ${exercise.precautionEn}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DarkNavyText,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                // Target set/rep summary
                Surface(
                    color = PrimaryBlueSoft,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = PrimaryBlue, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isFa) "تعداد پیشنهادی" else "Recommended Target",
                                style = MaterialTheme.typography.labelLarge,
                                color = DarkNavyText
                            )
                        }
                        Text(
                            text = "${exercise.defaultSets} × ${exercise.defaultRepsOrSec} ${if (exercise.isTimedSeconds) (if (isFa) "ثانیه" else "sec") else (if (isFa) "تکرار" else "reps")}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryBlue
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(if (isFa) "متوجه شدم" else "Got It")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlanEditorDialog(
    existing: WorkoutPlanEntity?,
    isFa: Boolean,
    onDismiss: () -> Unit,
    onSave: (Long?, String, String, String, String, Int, List<String>) -> Unit
) {
    var title by remember { mutableStateOf(existing?.let { if (isFa) it.titleFa else it.titleEn } ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "STRENGTH") }
    var difficulty by remember { mutableStateOf(existing?.difficulty ?: "BEGINNER") }
    var duration by remember { mutableIntStateOf(existing?.durationMinutes ?: 20) }
    val selectedIds = remember {
        mutableStateListOf<String>().apply {
            existing?.exerciseIdsCsv?.split(",")?.filter { it.isNotBlank() }?.let { addAll(it) }
                ?: addAll(listOf("bodyweight_squat", "wall_incline_pushup", "glute_bridge"))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isFa) "ویرایش / ساخت برنامه خانگی" else "Custom Home Workout Plan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isFa) "نام برنامه" else "Plan Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("STRENGTH", "CORE", "CARDIO", "YOGA", "LIGHT").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("BEGINNER", "INTERMEDIATE", "ADVANCED").forEach { diff ->
                        FilterChip(
                            selected = difficulty == diff,
                            onClick = { difficulty = diff },
                            label = { Text(diff.take(5), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("${if (isFa) "مدت" else "Duration"}: $duration min", style = MaterialTheme.typography.labelLarge, color = PrimaryBlue)
                Slider(value = duration.toFloat(), onValueChange = { duration = it.toInt() }, valueRange = 10f..60f)
                ExerciseCatalog.all.forEach { ex ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Checkbox(
                            checked = ex.id in selectedIds,
                            onCheckedChange = { checked ->
                                if (checked) selectedIds.add(ex.id) else if (selectedIds.size > 1) selectedIds.remove(ex.id)
                            }
                        )
                        Text(if (isFa) ex.nameFa else ex.nameEn, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val clean = title.trim().ifBlank { if (isFa) "برنامه شخصی من" else "My Custom Plan" }
                onSave(existing?.id, clean, clean, category, difficulty, duration, selectedIds.toList())
            }) {
                Text(if (isFa) "ذخیره" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isFa) "انصراف" else "Cancel") }
        }
    )
}
