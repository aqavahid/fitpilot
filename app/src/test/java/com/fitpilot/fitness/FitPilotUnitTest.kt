package com.fitpilot.fitness

import com.fitpilot.fitness.data.local.NotificationSettings
import com.fitpilot.fitness.domain.BodyZone
import com.fitpilot.fitness.domain.CardioActivity
import com.fitpilot.fitness.domain.ExerciseCatalog
import com.fitpilot.fitness.domain.FitnessProgressionCatalog
import com.fitpilot.fitness.domain.PoseKey
import com.fitpilot.fitness.domain.WorkoutCategory
import com.fitpilot.fitness.notifications.ReminderScheduler
import com.fitpilot.fitness.ui.components.computeFitoExercisePose
import com.fitpilot.fitness.ui.components.lerpPose
import com.fitpilot.fitness.ui.components.sportswearForCategory
import com.fitpilot.fitness.ui.components.FitoProportions
import com.fitpilot.fitness.ui.components.scalePoseForProportions
import org.junit.Assert.*
import org.junit.Test

class FitPilotUnitTest {

    @Test
    fun `natural Persian sentence search filters knee-safe core workouts`() {
        val results = ExerciseCatalog.searchNatural("تمرین شکم بدون فشار به زانو")
        assertTrue(results.isNotEmpty())
        assertTrue(results.none { BodyZone.KNEES in it.affectedZones })
        assertTrue(results.any { it.id == "bird_dog" || it.id == "dead_bug_crunch" })
    }

    @Test
    fun `natural Persian search finds yoga and low-impact moves`() {
        val yoga = ExerciseCatalog.searchNatural("یوگا برای کمر")
        assertTrue(yoga.any { it.id == "yoga_cat_cow" })

        val noJump = ExerciseCatalog.searchNatural("کاردیو بدون پرش")
        assertTrue(noJump.none { it.id == "jumping_jacks" })
        assertTrue(noJump.any { it.id == "step_touch_cardio" })
    }

    @Test
    fun `cardio MET calorie estimation scales with duration and weight`() {
        val kcal = CardioActivity.WALKING.estimateCalories(minutes = 30, weightKg = 70f)
        assertTrue(kcal in 110..150)
        assertEquals(0, CardioActivity.RUNNING.estimateCalories(0, 70f))
    }

    @Test
    fun `fitness progression levels and generic studio rewards scale with XP`() {
        assertEquals(1, FitnessProgressionCatalog.levelForXp(0))
        assertEquals(2, FitnessProgressionCatalog.levelForXp(100))
        assertEquals(5, FitnessProgressionCatalog.levelForXp(450))
        assertEquals(1, FitnessProgressionCatalog.levelForXp(-10))

        assertTrue(FitnessProgressionCatalog.gymAreas.any { it.id == "studio_core" && it.requiredXp == 0 })
        assertTrue(FitnessProgressionCatalog.gymAreas.any { it.id == "yoga_corner" && it.requiredXp == 150 })
        assertTrue(FitnessProgressionCatalog.gymEquipment.any { it.id == "yoga_mat" && it.requiredXp == 0 })
        assertTrue(FitnessProgressionCatalog.gymEquipment.any { it.id == "step_box" && it.requiredXp == 100 })
        assertTrue(FitnessProgressionCatalog.badges.any { it.id == "first_workout" })
    }

    @Test
    fun `quiet hours handles both overnight and daytime intervals accurately`() {
        val overnight = NotificationSettings(quietStartHour = 22, quietEndHour = 7)
        assertTrue(ReminderScheduler.isQuietHour(overnight, 22))
        assertTrue(ReminderScheduler.isQuietHour(overnight, 0))
        assertTrue(ReminderScheduler.isQuietHour(overnight, 6))
        assertFalse(ReminderScheduler.isQuietHour(overnight, 7))
        assertFalse(ReminderScheduler.isQuietHour(overnight, 14))

        val daytime = NotificationSettings(quietStartHour = 13, quietEndHour = 15)
        assertTrue(ReminderScheduler.isQuietHour(daytime, 13))
        assertTrue(ReminderScheduler.isQuietHour(daytime, 14))
        assertFalse(ReminderScheduler.isQuietHour(daytime, 15))
        assertFalse(ReminderScheduler.isQuietHour(daytime, 12))
    }

    @Test
    fun `3D Fito skeletal pose solver produces finite biomechanics across all exercises`() {
        PoseKey.entries.forEach { poseKey ->
            val startPose = computeFitoExercisePose(poseKey, phase = 0f, isMistake = false)
            val peakPose = computeFitoExercisePose(poseKey, phase = 1f, isMistake = false)
            val mistakePose = computeFitoExercisePose(poseKey, phase = 1f, isMistake = true)
            val midPose = lerpPose(startPose, peakPose, 0.5f)

            listOf(startPose, peakPose, mistakePose, midPose).forEach { p ->
                val joints = listOf(
                    p.pelvis, p.waist, p.chest, p.neck, p.head,
                    p.shoulderL, p.elbowL, p.wristL,
                    p.shoulderR, p.elbowR, p.wristR,
                    p.hipL, p.kneeL, p.ankleL, p.toeL,
                    p.hipR, p.kneeR, p.ankleR, p.toeR
                )
                joints.forEach { v ->
                    assertTrue("Non-finite X for $poseKey", v.x.isFinite())
                    assertTrue("Non-finite Y for $poseKey", v.y.isFinite())
                    assertTrue("Non-finite Z for $poseKey", v.z.isFinite())
                }
            }
        }
        val squatStart = computeFitoExercisePose(PoseKey.SQUAT, phase = 0f, isMistake = false)
        val squatDeep = computeFitoExercisePose(PoseKey.SQUAT, phase = 1f, isMistake = false)
        assertTrue(squatDeep.pelvis.y < squatStart.pelvis.y - 0.3f)
    }

    @Test
    fun `sportswear adapts appropriately to workout category`() {
        val yogaKit = sportswearForCategory(WorkoutCategory.YOGA)
        assertTrue(yogaKit.isFullLeggings)
        assertTrue(yogaKit.isBarefootStudio)

        val cardioKit = sportswearForCategory(WorkoutCategory.CARDIO)
        assertTrue(cardioKit.isSleeveless)
        assertFalse(cardioKit.isBarefootStudio)

        val strengthKit = sportswearForCategory(WorkoutCategory.STRENGTH)
        assertFalse(strengthKit.isSleeveless)
        assertFalse(strengthKit.isFullLeggings)
    }

    @Test
    fun `Fito coach rig keeps natural adult proportions across exercise poses`() {
        PoseKey.entries.forEach { key ->
            val pose = computeFitoExercisePose(key, phase = 0.65f, isMistake = false)
            val scaled = scalePoseForProportions(pose, FitoProportions.ADULT_FITO)
            assertEquals(pose.head.y, scaled.head.y, 0.0001f)
            assertEquals(pose.pelvis.y, scaled.pelvis.y, 0.0001f)
        }
    }

}
