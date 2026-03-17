package com.sunsafe.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Application class — Entry point for Hilt dependency injection.
 * Also creates notification channels required for Android 8.0+.
 */
@HiltAndroidApp
class SunSafeApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    /**
     * WorkManager configuration using Hilt-injected worker factory.
     * This allows Hilt to inject dependencies into Worker classes.
     */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    /**
     * Create notification channels for Android 8.0 (API 26)+.
     * All channels must be registered before posting any notification.
     */
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NotificationManager::class.java)

            // Channel 1: UV Alerts — high-priority warnings when UV is dangerous
            val uvAlertChannel = NotificationChannel(
                CHANNEL_UV_ALERT,
                "UV Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when UV index reaches dangerous levels"
                enableVibration(true)
            }

            // Channel 2: Daily Reminders — sunscreen application reminders
            val dailyReminderChannel = NotificationChannel(
                CHANNEL_DAILY_REMINDER,
                "Daily Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily reminders to apply sunscreen"
            }

            // Channel 3: Exposure Warning — when safe exposure time is exceeded
            val exposureWarningChannel = NotificationChannel(
                CHANNEL_EXPOSURE_WARNING,
                "Exposure Warnings",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Warnings when safe sun exposure time is exceeded"
                enableVibration(true)
            }

            // Channel 4: Tracking Service — foreground service notification (required)
            val trackingServiceChannel = NotificationChannel(
                CHANNEL_TRACKING_SERVICE,
                "Sun Tracking",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background sun exposure tracking"
            }

            notificationManager.createNotificationChannels(
                listOf(
                    uvAlertChannel,
                    dailyReminderChannel,
                    exposureWarningChannel,
                    trackingServiceChannel
                )
            )
        }
    }

    companion object {
        const val CHANNEL_UV_ALERT = "channel_uv_alert"
        const val CHANNEL_DAILY_REMINDER = "channel_daily_reminder"
        const val CHANNEL_EXPOSURE_WARNING = "channel_exposure_warning"
        const val CHANNEL_TRACKING_SERVICE = "channel_tracking_service"
    }
}
