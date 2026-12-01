package com.firmtrack.pro.ui.graphics

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext

data class TiltVector(val pitchDeg: Float = 0f, val rollDeg: Float = 0f)

/**
 * Streams smooth device orientation tilt (gravity/accelerometer fallback) for 3D holographic cards.
 */
@Composable
fun rememberDeviceTilt(enabled: Boolean = true): State<TiltVector> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(TiltVector()) }

    DisposableEffect(context, enabled) {
        if (!enabled) {
            state.value = TiltVector()
            return@DisposableEffect onDispose {}
        }

        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || sensor == null) {
            return@DisposableEffect onDispose {}
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val gx = event.values.getOrNull(0) ?: 0f
                val gy = event.values.getOrNull(1) ?: 0f
                // Clamp tilt angles softly to [-7.5 deg, +7.5 deg] for refined Apple/OneUI-grade depth
                val roll = (-gx * 0.9f).coerceIn(-7.5f, 7.5f)
                val pitch = ((gy - 5.0f) * 0.75f).coerceIn(-6.5f, 6.5f)
                state.value = TiltVector(pitchDeg = pitch, rollDeg = roll)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    return state
}

/**
 * Applies physical 3D perspective rotation driven by the phone's live gyroscope/gravity sensor.
 */
fun Modifier.gyro3DTilt(
    enabled: Boolean,
    intensity: Float = 1f
): Modifier = composed {
    val tilt by rememberDeviceTilt(enabled = enabled)

    val smoothRotX by animateFloatAsState(
        targetValue = if (enabled) tilt.pitchDeg * intensity else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "gyro_rx"
    )
    val smoothRotY by animateFloatAsState(
        targetValue = if (enabled) tilt.rollDeg * intensity else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "gyro_ry"
    )

    this.graphicsLayer {
        rotationX = smoothRotX
        rotationY = smoothRotY
        cameraDistance = 14f * density
    }
}
