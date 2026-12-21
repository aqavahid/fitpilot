package com.fitpilot.fitness.ui.screens

import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.fitpilot.fitness.data.local.MealLogEntity
import com.fitpilot.fitness.data.repository.FitPilotSnapshot
import com.fitpilot.fitness.i18n.Str
import com.fitpilot.fitness.ui.FoodEstimateUiState
import com.fitpilot.fitness.ui.components.*
import com.fitpilot.fitness.ui.theme.*
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionScreen(
    snapshot: FitPilotSnapshot,
    foodEstimateState: FoodEstimateUiState,
    strings: Str,
    onLogWater: (Int) -> Unit,
    onLogMeal: (String, String, Int, Int, Int, Int, String?, Boolean) -> Unit,
    onDeleteMeal: (Long) -> Unit,
    onAnalyzeFoodPhoto: (Bitmap, String?) -> Unit,
    onClearFoodEstimate: () -> Unit,
    onAskFitoMeals: (String) -> Unit
) {
    val isFa = strings.isFa
    val context = LocalContext.current
    val profile = snapshot.profile

    var mealName by rememberSaveable { mutableStateOf("") }
    var mealType by rememberSaveable { mutableStateOf("LUNCH") }
    var caloriesText by rememberSaveable { mutableStateOf("") }
    var proteinText by rememberSaveable { mutableStateOf("") }
    var carbsText by rememberSaveable { mutableStateOf("") }
    var fatText by rememberSaveable { mutableStateOf("") }
    var pendingPhotoUri by rememberSaveable { mutableStateOf<String?>(null) }
    var isEstimateFlag by rememberSaveable { mutableStateOf(false) }
    var estimateNote by rememberSaveable { mutableStateOf<String?>(null) }

    var cameraOutputUri by remember { mutableStateOf<Uri?>(null) }

    fun decodeAndPersistLowMemBitmap(uri: Uri): Pair<Bitmap, String?>? {
        return try {
            val maxDim = 1024
            val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width.coerceAtLeast(1)
                    val h = info.size.height.coerceAtLeast(1)
                    val scale = maxOf(w, h).toFloat() / maxDim.toFloat()
                    if (scale > 1f) {
                        decoder.setTargetSize((w / scale).toInt().coerceAtLeast(1), (h / scale).toInt().coerceAtLeast(1))
                    }
                }
            } else {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                var sampleSize = 1
                val maxSide = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                while (maxSide / sampleSize > maxDim * 2) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                }
            } ?: return null

            val persistedPath = try {
                val dir = File(context.filesDir, "meal_photos").apply { mkdirs() }
                val dest = File(dir, "meal_${System.currentTimeMillis()}.jpg")
                FileOutputStream(dest).use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                Uri.fromFile(dest).toString()
            } catch (_: Exception) {
                uri.toString()
            }
            bmp to persistedPath
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    // Zero-permission Android Photo Picker (Google Play policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                decodeAndPersistLowMemBitmap(uri)?.let { (bmp, persistedUri) ->
                    onAnalyzeFoodPhoto(bmp, persistedUri)
                }
            }
        }
    )

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            val uri = cameraOutputUri
            if (success && uri != null) {
                decodeAndPersistLowMemBitmap(uri)?.let { (bmp, persistedUri) ->
                    onAnalyzeFoodPhoto(bmp, persistedUri)
                }
            }
        }
    )

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) {
                val dir = File(context.cacheDir, "food_photos").apply { mkdirs() }
                val file = File(dir, "meal_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(context, "com.fitpilot.fitness.fileprovider", file)
                cameraOutputUri = uri
                takePictureLauncher.launch(uri)
            }
        }
    )

    LaunchedEffect(foodEstimateState) {
        if (foodEstimateState is FoodEstimateUiState.Ready) {
            val est = foodEstimateState.estimate
            mealName = est.foodName
            caloriesText = est.calories.toString()
            proteinText = est.proteinG.toString()
            carbsText = est.carbsG.toString()
            fatText = est.fatG.toString()
            pendingPhotoUri = foodEstimateState.photoUri
            isEstimateFlag = true
            estimateNote = est.disclaimer
        }
    }

    val todayMeals = snapshot.mealLogs.filter { it.epochDay == snapshot.todayEpochDay }
    val waterGoal = (profile?.dailyWaterGoalMl ?: 2200).coerceAtLeast(1)
    val calGoal = (profile?.dailyCalorieGoal ?: 2000).coerceAtLeast(1)

    ResponsiveContentContainer(modifier = Modifier.background(BackgroundLight)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Hydration Card + Chart
            item {
                FitPilotCard {
                    FitPilotSectionHeader(
                        title = strings.waterLabel,
                        icon = Icons.Default.WaterDrop,
                        tint = PrimaryBlueLight,
                        trailing = {
                            Surface(color = PrimaryBlueSoft, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "${snapshot.todayWaterMl} / $waterGoal ml",
                                    color = PrimaryBlue,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    )
                    LinearProgressIndicator(
                        progress = { (snapshot.todayWaterMl.toFloat() / waterGoal).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        color = PrimaryBlueLight,
                        trackColor = PrimaryBlueSoft
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { onLogWater(250) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("add_water_250")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("250 ml")
                        }
                        FilledTonalButton(
                            onClick = { onLogWater(500) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("500 ml")
                        }
                    }

                    val hydrationDays = (6 downTo 0).map { offset ->
                        val day = snapshot.todayEpochDay - offset
                        snapshot.waterLogs.filter { it.epochDay == day }.sumOf { it.amountMl }.toFloat()
                    }
                    SimpleBarComparisonChart(
                        labels = if (isFa) listOf("۶-", "۵-", "۴-", "۳-", "۲-", "دیروز", "امروز") else listOf("-6", "-5", "-4", "-3", "-2", "Yest", "Today"),
                        values = hydrationDays,
                        barColor = PrimaryBlueLight,
                        goalLine = waterGoal.toFloat()
                    )
                }
            }

            // 2. Nutrition Summary, Macro Breakdown & Food Photo Estimation
            item {
                FitPilotCard {
                    FitPilotSectionHeader(
                        title = strings.nutritionLabel,
                        icon = Icons.Default.Restaurant,
                        tint = GreenSuccess,
                        trailing = {
                            Surface(color = GreenSuccessSoft, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "${snapshot.todayCalories} / $calGoal kcal",
                                    color = GreenSuccess,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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

                    HorizontalDivider(color = PrimaryBlueSoft)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("food_photo_picker_btn")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isFa) "انتخاب عکس غذا" else "Pick Photo")
                        }
                        OutlinedButton(
                            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isFa) "دوربین" else "Camera")
                        }
                    }

                    FilledTonalButton(
                        onClick = {
                            onAskFitoMeals(
                                if (isFa) "با توجه به اهدافم یک وعده غذایی سالم و متعادل پیشنهاد بده."
                                else "Suggest a balanced, non-extreme meal aligned with my daily goal."
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isFa) "پیشنهاد وعده از فیتو (با رضایت شما)" else "Fito Meal Suggestion (With Consent)")
                    }

                    when (foodEstimateState) {
                        is FoodEstimateUiState.Loading -> {
                            FitPilotLoadingCard(
                                message = if (isFa) "در حال برآورد تقریبی غذا..." else "Estimating meal macros..."
                            )
                        }
                        is FoodEstimateUiState.Error -> {
                            FitPilotStatusBanner(
                                tone = BannerTone.ERROR,
                                message = foodEstimateState.message
                            )
                        }
                        else -> Unit
                    }

                    if (estimateNote != null) {
                        FitPilotStatusBanner(
                            tone = BannerTone.WARNING,
                            message = "${if (isFa) "تخمین تقریبی (قابل ویرایش):" else "Approximate estimate (review & edit):"} $estimateNote"
                        )
                    }

                    // Meal Form (Manual or Review-Adjusted Estimate)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "BREAKFAST" to (if (isFa) "صبحانه" else "Breakfast"),
                            "LUNCH" to (if (isFa) "ناهار" else "Lunch"),
                            "DINNER" to (if (isFa) "شام" else "Dinner"),
                            "SNACK" to (if (isFa) "میان‌وعده" else "Snack")
                        ).forEach { (id, lbl) ->
                            FilterChip(
                                selected = mealType == id,
                                onClick = { mealType = id },
                                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = mealName,
                        onValueChange = { mealName = it },
                        label = { Text(if (isFa) "نام غذا" else "Meal Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meal_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = caloriesText,
                            onValueChange = { caloriesText = it.filter(Char::isDigit).take(5) },
                            label = { Text(if (isFa) "کالری" else "kcal") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("meal_cal_input")
                        )
                        OutlinedTextField(
                            value = proteinText,
                            onValueChange = { proteinText = it.filter(Char::isDigit).take(4) },
                            label = { Text("P(g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = carbsText,
                            onValueChange = { carbsText = it.filter(Char::isDigit).take(4) },
                            label = { Text("C(g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = fatText,
                            onValueChange = { fatText = it.filter(Char::isDigit).take(4) },
                            label = { Text("F(g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            if (mealName.isNotBlank()) {
                                onLogMeal(
                                    mealType,
                                    mealName,
                                    caloriesText.toIntOrNull() ?: 0,
                                    proteinText.toIntOrNull() ?: 0,
                                    carbsText.toIntOrNull() ?: 0,
                                    fatText.toIntOrNull() ?: 0,
                                    pendingPhotoUri,
                                    isEstimateFlag
                                )
                                mealName = ""; caloriesText = ""; proteinText = ""; carbsText = ""; fatText = ""
                                pendingPhotoUri = null; isEstimateFlag = false; estimateNote = null
                                onClearFoodEstimate()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("save_meal_button")
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isFa) "ثبت وعده غذایی" else "Save Meal")
                    }
                }
            }

            // 3. Today's Logged Meals (or Empty State)
            if (todayMeals.isEmpty()) {
                item {
                    FitPilotEmptyState(
                        icon = Icons.Default.RestaurantMenu,
                        title = if (isFa) "امروز هنوز وعده‌ای ثبت نشده است" else "No Meals Logged Today",
                        message = if (isFa)
                            "می‌توانید وعده غذایی خود را دستی وارد کنید یا با عکس غذا برآورد تقریبی بگیرید."
                        else
                            "Log a meal manually above or scan a meal photo for an editable estimate."
                    )
                }
            } else {
                items(todayMeals, key = { it.id }) { meal ->
                    MealRowCard(meal = meal, isFa = isFa, onDelete = { onDeleteMeal(meal.id) })
                }
            }
        }
    }
}

@Composable
private fun MealRowCard(meal: MealLogEntity, isFa: Boolean, onDelete: () -> Unit) {
    FitPilotCard(contentPadding = PaddingValues(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!meal.photoUri.isNullOrBlank()) {
                AsyncImage(
                    model = meal.photoUri,
                    contentDescription = meal.name,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GreenSuccessSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Restaurant, contentDescription = null, tint = GreenSuccess, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(meal.name, style = MaterialTheme.typography.titleSmall, color = DarkNavyText)
                Text(
                    text = "${meal.calories} kcal • P:${meal.proteinG}g C:${meal.carbsG}g F:${meal.fatG}g" +
                        if (meal.isAiEstimate) (if (isFa) " (برآورد تقریبی)" else " (Est.)") else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedNavyText
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete meal", tint = RedDanger)
            }
        }
    }
}
