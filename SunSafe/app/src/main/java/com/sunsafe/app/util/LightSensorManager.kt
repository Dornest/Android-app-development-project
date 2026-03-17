package com.sunsafe.app.util

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages the device's ambient light sensor (TYPE_LIGHT).
 *
 * HOW IT WORKS:
 * - Android's light sensor measures illuminance in lux (lumens/m²).
 * - Typical outdoor sunlight: 10,000–100,000 lux
 * - Typical indoor lighting: 300–1,000 lux
 * - We use a threshold (~10,000 lux) to determine if the user is in direct sunlight.
 *
 * WHY LIGHT SENSOR FOR SUN DETECTION:
 * - The light sensor can detect when a user moves from shade to sun.
 * - Combined with a running timer, it enables automatic exposure tracking.
 * - It's a best-effort approximation; the sensor may be covered by a pocket.
 *
 * NOTE: The light sensor is optional hardware (many tablets/wearables lack it).
 * Always check isAvailable() before using.
 */
@Singleton
class LightSensorManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lightSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    /** Returns true if the device has a light sensor. */
    val isAvailable: Boolean get() = lightSensor != null

    /**
     * Emits current lux readings as a Flow.
     * Collects only while there is an active collector (cold flow).
     *
     * The SensorManager callback runs on the main thread by default.
     * We use callbackFlow to bridge the callback → coroutine world.
     *
     * @param samplingPeriodUs Sensor sampling rate in microseconds.
     *   SENSOR_DELAY_NORMAL = ~200ms, SENSOR_DELAY_UI = ~60ms
     */
    fun luxReadingsFlow(samplingPeriodUs: Int = SensorManager.SENSOR_DELAY_NORMAL): Flow<Float> =
        callbackFlow {
            val sensor = lightSensor ?: run {
                close() // No sensor available; close the flow immediately
                return@callbackFlow
            }

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    // event.values[0] is the illuminance in lux
                    if (event.sensor.type == Sensor.TYPE_LIGHT) {
                        trySend(event.values[0])
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                    // Not needed for light sensor
                }
            }

            sensorManager.registerListener(listener, sensor, samplingPeriodUs)

            // Unregister when the Flow collector is cancelled
            awaitClose {
                sensorManager.unregisterListener(listener)
            }
        }

    companion object {
        /**
         * Lux threshold for "outdoor sunlight" detection.
         * Values above this indicate the user is likely in direct or indirect sunlight.
         * Adjust based on testing: overcast sky ~10,000 lux; bright sun ~50,000+ lux.
         */
        const val OUTDOOR_LIGHT_THRESHOLD_LUX = 10_000f

        /**
         * Returns true if the given lux value suggests outdoor sunlight exposure.
         */
        fun isOutdoorSunlight(lux: Float): Boolean = lux >= OUTDOOR_LIGHT_THRESHOLD_LUX
    }
}
