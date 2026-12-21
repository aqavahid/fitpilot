package com.fitpilot.fitness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitpilot.fitness.ai.configureAppCheck
import com.fitpilot.fitness.data.local.WorkoutPlanEntity
import com.fitpilot.fitness.i18n.Str
import com.fitpilot.fitness.ui.FitPilotViewModel
import com.fitpilot.fitness.ui.components.AiConsentDialog
import com.fitpilot.fitness.ui.components.FitoAnimatedAvatar
import com.fitpilot.fitness.ui.components.FitoMood
import com.fitpilot.fitness.ui.screens.*
import com.fitpilot.fitness.ui.theme.*

enum class MainSection {
    HOME,
    WORKOUT,
    NUTRITION,
    PROFILE
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory Step 1: Configure App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val vm: FitPilotViewModel = viewModel()
            FitPilotAppRoot(vm = vm)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitPilotAppRoot(vm: FitPilotViewModel) {
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val activeLang by vm.activeLang.collectAsStateWithLifecycle()
    val scheduleApproved by vm.scheduleApproved.collectAsStateWithLifecycle()
    val stepReading by vm.stepReading.collectAsStateWithLifecycle()
    val chatHistory by vm.chatHistory.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val foodEstimateState by vm.foodEstimateState.collectAsStateWithLifecycle()
    val pendingConsent by vm.pendingConsent.collectAsStateWithLifecycle()
    val statusMsg by vm.statusMessage.collectAsStateWithLifecycle()

    val strings = remember(activeLang) { Str(activeLang) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusMsg) {
        if (statusMsg != null) {
            snackbarHostState.showSnackbar(statusMsg!!)
            vm.clearStatusMessage()
        }
    }

    FitPilotTheme(isRtl = activeLang.isRtl) {
        val profile = snapshot.profile
        if (profile == null || !profile.ageConfirmed18Plus) {
            OnboardingScreen(
                activeLang = activeLang,
                strings = strings,
                onLanguageChange = { vm.setOnboardingLanguage(it) },
                onComplete = { name, age, goal, exp, life, act, mins, meas ->
                    vm.completeOnboarding(name, age, goal, exp, life, act, mins, meas)
                }
            )
            return@FitPilotTheme
        }

        var currentSection by rememberSaveable { mutableStateOf(MainSection.HOME) }
        var showFitoCoach by rememberSaveable { mutableStateOf(false) }
        var planToRun by remember { mutableStateOf<WorkoutPlanEntity?>(null) }

        if (showFitoCoach) {
            BackHandler { showFitoCoach = false }
        } else if (currentSection != MainSection.HOME) {
            BackHandler { currentSection = MainSection.HOME }
        }

        val currentTitle = when {
            showFitoCoach -> strings.askFito
            currentSection == MainSection.HOME -> strings.appTitle
            currentSection == MainSection.WORKOUT -> strings.navWorkout
            currentSection == MainSection.NUTRITION -> strings.navNutrition
            else -> strings.navProfile
        }

        val navItems = remember(strings) {
            listOf(
                NavTabSpec(MainSection.HOME, Icons.Filled.Home, Icons.Outlined.Home, strings.navHome),
                NavTabSpec(MainSection.WORKOUT, Icons.Filled.FitnessCenter, Icons.Outlined.FitnessCenter, strings.navWorkout),
                NavTabSpec(MainSection.NUTRITION, Icons.Filled.Restaurant, Icons.Outlined.Restaurant, strings.navNutrition),
                NavTabSpec(MainSection.PROFILE, Icons.Filled.Person, Icons.Outlined.Person, strings.navProfile)
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = BackgroundLight,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = SurfaceWhite,
                            titleContentColor = DarkNavyText
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (!showFitoCoach) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(PrimaryBlue),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = currentTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryBlue
                                    )
                                    if (currentSection == MainSection.HOME && !showFitoCoach) {
                                        Text(
                                            text = if (strings.isFa) "Fit Pilot • همراه ورزشی خانگی" else "فیت پایلوت • Home Wellness",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MutedNavyText
                                        )
                                    }
                                }
                            }
                        },
                        navigationIcon = {
                            if (showFitoCoach) {
                                IconButton(onClick = { showFitoCoach = false }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backBtn)
                                }
                            }
                        },
                        actions = {
                            if (!showFitoCoach) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = PrimaryBlueSoft,
                                    border = BorderStroke(1.dp, BorderBlueTint),
                                    modifier = Modifier
                                        .padding(end = 10.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { showFitoCoach = true }
                                        .testTag("topbar_fito_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        FitoAnimatedAvatar(
                                            size = 28.dp,
                                            mood = FitoMood.HAPPY_WAVE,
                                            animateJumpWave = false
                                        )
                                        Text(
                                            text = strings.fitoName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = PrimaryBlue
                                        )
                                    }
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!showFitoCoach && !useNavigationRail) {
                        NavigationBar(
                            containerColor = SurfaceWhite,
                            tonalElevation = 3.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = currentSection == item.section
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentSection = item.section },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = PrimaryBlue,
                                        selectedTextColor = PrimaryBlue,
                                        indicatorColor = PrimaryBlueSoft,
                                        unselectedIconColor = MutedNavyText,
                                        unselectedTextColor = MutedNavyText
                                    ),
                                    modifier = Modifier.testTag("nav_${item.section.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (!showFitoCoach && useNavigationRail) {
                        NavigationRail(
                            containerColor = SurfaceWhite,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(Modifier.height(12.dp))
                            navItems.forEach { item ->
                                val selected = currentSection == item.section
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentSection = item.section },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.activeIcon else item.inactiveIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = PrimaryBlue,
                                        selectedTextColor = PrimaryBlue,
                                        indicatorColor = PrimaryBlueSoft,
                                        unselectedIconColor = MutedNavyText,
                                        unselectedTextColor = MutedNavyText
                                    ),
                                    modifier = Modifier.testTag("nav_${item.section.name.lowercase()}")
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (showFitoCoach) {
                            FitoCoachScreen(
                                isOnline = vm.gemini.isOnline(),
                                chatHistory = chatHistory,
                                aiState = aiState,
                                voiceSettings = snapshot.voiceSettings,
                                voiceCoach = vm.voiceCoach,
                                strings = strings,
                                onAskFito = { prompt -> vm.requestGeminiConsent(prompt) },
                                onUpdateVoiceSettings = { vm.updateVoiceSettings(it) }
                            )
                        } else {
                    when (currentSection) {
                        MainSection.HOME -> HomeScreen(
                            snapshot = snapshot,
                            stepReading = stepReading,
                            strings = strings,
                            onStartWorkout = { plan ->
                                planToRun = plan
                                currentSection = MainSection.WORKOUT
                            },
                            onQuickWater = { ml -> vm.logWater(ml) },
                            onOpenNutrition = { currentSection = MainSection.NUTRITION },
                            onOpenFitoCoach = { showFitoCoach = true },
                            onOpenReports = { currentSection = MainSection.PROFILE },
                            onStepPermissionGranted = { vm.startStepTrackingIfPermitted() }
                        )
                        MainSection.WORKOUT -> WorkoutsScreen(
                            snapshot = snapshot,
                            stepReading = stepReading,
                            repo = vm.repo,
                            strings = strings,
                            scheduleApproved = scheduleApproved,
                            initialPlanToRun = planToRun,
                            onConsumeInitialPlan = { planToRun = null },
                            onSavePlan = { id, tFa, tEn, cat, diff, mins, exIds ->
                                vm.saveCustomPlan(id, tFa, tEn, cat, diff, mins, exIds)
                            },
                            onDuplicatePlan = { vm.duplicatePlan(it) },
                            onDeletePlan = { vm.deletePlan(it) },
                            onSaveSchedule = { vm.saveApprovedWeeklySchedule(it) },
                            onCompleteWorkout = { pid, tFa, tEn, cat, sec, json, fat, res ->
                                vm.completeWorkout(pid, tFa, tEn, cat, sec, json, fat, res)
                            },
                            onLogCardio = { name, min, cal -> vm.logCardioSession(name, min, cal) },
                            onAskFito = { prompt ->
                                showFitoCoach = true
                                vm.requestGeminiConsent(prompt)
                            }
                        )
                        MainSection.NUTRITION -> NutritionScreen(
                            snapshot = snapshot,
                            foodEstimateState = foodEstimateState,
                            strings = strings,
                            onLogWater = { vm.logWater(it) },
                            onLogMeal = { type, name, cal, p, c, f, uri, est ->
                                vm.logMeal(type, name, cal, p, c, f, uri, est)
                            },
                            onDeleteMeal = { vm.deleteMeal(it) },
                            onAnalyzeFoodPhoto = { bmp, uri -> vm.requestFoodPhotoConsent(bmp, uri) },
                            onClearFoodEstimate = { vm.clearFoodEstimate() },
                            onAskFitoMeals = { prompt ->
                                showFitoCoach = true
                                vm.requestGeminiConsent(prompt)
                            }
                        )
                        MainSection.PROFILE -> ProfileScreen(
                            snapshot = snapshot,
                            activeLang = activeLang,
                            strings = strings,
                            onSwitchLanguage = { vm.switchLanguage(it) },
                            onSaveProfile = { name, goal, exp, life, mins, kcal, water, steps, meas ->
                                vm.updateProfile(name, goal, exp, life, mins, kcal, water, steps, meas)
                            },
                            onSaveInjury = { id, z, s, sev, onset, dur, ctx, notes, cleared ->
                                vm.saveInjury(id, z, s, sev, onset, dur, ctx, notes, cleared)
                            },
                            onDeleteInjury = { vm.deleteInjury(it) },
                            onUpdateNotifications = { vm.updateNotificationSettings(it) },
                            onSendTestReminder = { vm.sendTestReminderIfAllowed() },
                            onExportPlainJson = { vm.exportPlainJson() },
                            onExportEncrypted = { pwd -> vm.exportEncryptedBackup(pwd) },
                            onRestoreEncrypted = { pay, pwd -> vm.restoreEncryptedBackup(pay, pwd) },
                            onDeleteAllData = { vm.deleteAllData() }
                        )
                    }
                        }
                    }
                }
            }
        }

        // Explicit Per-Request Gemini Data Consent Dialog
        if (pendingConsent != null) {
            AiConsentDialog(
                pending = pendingConsent!!,
                snapshot = snapshot,
                gemini = vm.gemini,
                strings = strings,
                onDismiss = { vm.dismissConsent() },
                onApprove = { selections -> vm.approveAndSendConsent(selections) }
            )
        }
    }
}

private data class NavTabSpec(
    val section: MainSection,
    val activeIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val inactiveIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String
)
