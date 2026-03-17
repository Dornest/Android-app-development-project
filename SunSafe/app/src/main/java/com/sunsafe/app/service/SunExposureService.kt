package com.sunsafe.app.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.sunsafe.app.domain.model.ExposureSession
import com.sunsafe.app.domain.repository.ExposureRepository
import com.sunsafe.app.domain.repository.UvRepository
import com.sunsafe.app.util.LightSensorManager
import com.sunsafe.app.util.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * Foreground Service for background sun exposure tracking.
 *
 * HOW IT WORKS:
 * 1. User enables "Auto Tracking" in Settings
 * 2. This service starts and runs in the foreground (required by Android for background work)
 * 3. It reads the light sensor every 30 seconds
 * 4. If lux > OUTDOOR_LIGHT_THRESHOLD_LUX, it increments the exposure timer
 * 5. When lux drops (shade/indoor), it pauses the timer
 * 6. The session is saved to Room database
 * 7. If the safe exposure limit is reached, a warning notification is posted
 *
 * FOREGROUND SERVICE REQUIREMENT:
 * Android requires a persistent notification while the service runs.
 * This is shown as a low-priority "Tracking Sun Exposure" notification.
 *
 * BATTERY CONSIDERATION:
 * - The light sensor is polled every 30 seconds (SENSOR_DELAY_NORMAL)
 * - Location is not requested in this service (it's already in the ViewModel)
 * - The service stops automatically when auto-tracking is disabled
 */
@AndroidEntryPoint
class SunExposureService : Service() {

    @Inject lateinit var lightSensorManager: LightSensorManager
    @Inject lateinit var exposureRepository: ExposureRepository
    @Inject lateinit var uvRepository: UvRepository
    @Inject lateinit var notificationHelper: NotificationHelper

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private var trackingJob: Job? = null
    private var currentSessionId: Long = -1L
    private var sessionStartTime: Long = 0L
    private var exposedMinutes: Int = 0
    private var isCurrentlyInSun: Boolean = false

    // Timer that fires every 60 seconds to increment the counter
    private var timerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null  // Not a bound service

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTracking()
            ACTION_STOP -> stopTracking()
        }
        return START_STICKY  // Restart if killed by system
    }

    private fun startTracking() {
        // Post the required foreground notification immediately
        startForeground(
            NotificationHelper.NOTIFICATION_ID_TRACKING_SERVICE,
            notificationHelper.buildTrackingServiceNotification(exposedMinutes)
        )

        // Start listening to the light sensor
        trackingJob = serviceScope.launch {
            if (!lightSensorManager.isAvailable) {
                // No light sensor: fall back to always-on timer
                startFallbackTimer()
                return@launch
            }

            // Collect lux readings; process each one
            lightSensorManager.luxReadingsFlow().collect { lux ->
                val inSun = LightSensorManager.isOutdoorSunlight(lux)
                handleSunStateChange(inSun)
            }
        }
    }

    /**
     * React to the user moving in/out of sunlight.
     * - Entering sun: start a new session or resume existing one
     * - Leaving sun: stop the session timer
     */
    private suspend fun handleSunStateChange(nowInSun: Boolean) {
        if (nowInSun && !isCurrentlyInSun) {
            // Transitioned: shade → sun
            isCurrentlyInSun = true
            sessionStartTime = System.currentTimeMillis()
            startMinuteTimer()
        } else if (!nowInSun && isCurrentlyInSun) {
            // Transitioned: sun → shade
            isCurrentlyInSun = false
            timerJob?.cancel()
            saveCurrentSession()
        }
    }

    /** Fallback timer when no light sensor is present (always increments). */
    private suspend fun startFallbackTimer() {
        isCurrentlyInSun = true
        sessionStartTime = System.currentTimeMillis()
        startMinuteTimer()
    }

    /** Increment the exposure counter every 60 seconds while in sun. */
    private fun startMinuteTimer() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive && isCurrentlyInSun) {
                delay(60_000L)  // Wait 1 minute
                exposedMinutes++

                // Update the foreground notification with current exposure
                notificationHelper.updateTrackingNotification(exposedMinutes)

                // Check if exposure has exceeded the safe limit
                checkExposureLimit()
            }
        }
    }

    /** Check cached UV data vs safe exposure limit; notify if exceeded. */
    private suspend fun checkExposureLimit() {
        val cachedUv = uvRepository.getCachedUvData().first()
        if (cachedUv != null) {
            val uvIndex = cachedUv.uvIndex
            // Basic check: if exposed > 30 min at UV > 6, warn
            // In production, use the full CalculateSafeExposureUseCase
            val roughSafeMinutes = if (uvIndex > 0) (200 / uvIndex).toInt() else Int.MAX_VALUE
            if (exposedMinutes > roughSafeMinutes) {
                notificationHelper.postExposureWarning(exposedMinutes, roughSafeMinutes)
            }
        }
    }

    /** Persist the current session to Room database. */
    private suspend fun saveCurrentSession() {
        if (sessionStartTime == 0L || exposedMinutes == 0) return

        val uvIndex = uvRepository.getCachedUvData().first()?.uvIndex ?: 3.0
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            .format(Date(sessionStartTime))

        val session = ExposureSession(
            startTime = sessionStartTime,
            endTime = System.currentTimeMillis(),
            durationMinutes = exposedMinutes,
            uvIndex = uvIndex,
            isAutoTracked = true,
            date = dateStr
        )

        if (currentSessionId == -1L) {
            currentSessionId = exposureRepository.insertSession(session)
        } else {
            exposureRepository.updateSession(session.copy(id = currentSessionId))
        }
    }

    private fun stopTracking() {
        serviceScope.launch {
            saveCurrentSession()
            timerJob?.cancel()
            trackingJob?.cancel()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        const val ACTION_START = "com.sunsafe.app.action.START_TRACKING"
        const val ACTION_STOP = "com.sunsafe.app.action.STOP_TRACKING"
    }
}
