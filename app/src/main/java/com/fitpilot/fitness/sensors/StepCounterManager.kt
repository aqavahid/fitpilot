package com.fitpilot.fitness.sensors

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

enum class StepSensorStatus {
    ACTIVE,
    PERMISSION_REQUIRED,
    SENSOR_UNAVAILABLE
}

data class StepSensorReading(
    val status: StepSensorStatus,
    val totalStepsSinceBoot: Int = 0
)

class StepCounterManager(private val context: Context) {

    private val sensorManager: SensorManager? by lazy {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }

    fun hasActivityPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isStepSensorAvailable(): Boolean {
        return sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    }

    fun observeSteps(): Flow<StepSensorReading> = callbackFlow {
        if (!hasActivityPermission()) {
            trySend(StepSensorReading(StepSensorStatus.PERMISSION_REQUIRED))
            close()
            return@callbackFlow
        }
        val manager = sensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (manager == null || sensor == null) {
            trySend(StepSensorReading(StepSensorStatus.SENSOR_UNAVAILABLE))
            close()
            return@callbackFlow
        }

        trySend(StepSensorReading(StepSensorStatus.ACTIVE, 0))

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val total = event?.values?.firstOrNull()?.toInt() ?: return
                trySend(StepSensorReading(StepSensorStatus.ACTIVE, total))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { manager.unregisterListener(listener) }
    }
}
