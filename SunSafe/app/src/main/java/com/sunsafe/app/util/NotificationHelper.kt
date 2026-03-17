package com.sunsafe.app.util

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.sunsafe.app.R
import com.sunsafe.app.SunSafeApplication
import com.sunsafe.app.presentation.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Centralises all notification creation and posting logic.
 *
 * NOTIFICATION TYPES:
 * 1. UV Alert      — posted when UV index exceeds user's threshold
 * 2. Daily Reminder — morning reminder to apply sunscreen
 * 3. Exposure Warning — when safe exposure time is exceeded
 * 4. Foreground Service — required for background tracking service
 */
@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    /** PendingIntent that opens MainActivity when the user taps a notification */
    private fun mainActivityPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    // ---- UV Alert ----

    fun postUvAlert(uvIndex: Double, category: String) {
        val notification = NotificationCompat.Builder(context, SunSafeApplication.CHANNEL_UV_ALERT)
            .setSmallIcon(R.drawable.ic_sun_notification)
            .setContentTitle("⚠️ High UV Alert")
            .setContentText("UV index is ${"%.1f".format(uvIndex)} ($category). Protect your skin!")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        "Current UV index: ${"%.1f".format(uvIndex)} ($category)\n" +
                        "Apply SPF 30+ sunscreen, wear protective clothing, and seek shade."
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(mainActivityPendingIntent())
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_UV_ALERT, notification)
    }

    // ---- Daily Reminder ----

    fun postDailySunscreenReminder() {
        val notification = NotificationCompat.Builder(context, SunSafeApplication.CHANNEL_DAILY_REMINDER)
            .setSmallIcon(R.drawable.ic_sun_notification)
            .setContentTitle("☀️ Morning Sun Check")
            .setContentText("Don't forget to apply sunscreen before heading outside!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(mainActivityPendingIntent())
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_DAILY_REMINDER, notification)
    }

    // ---- Exposure Warning ----

    fun postExposureWarning(exposedMinutes: Int, safeMinutes: Int) {
        val overBy = exposedMinutes - safeMinutes
        val notification = NotificationCompat.Builder(context, SunSafeApplication.CHANNEL_EXPOSURE_WARNING)
            .setSmallIcon(R.drawable.ic_sun_notification)
            .setContentTitle("🔴 Safe Exposure Exceeded")
            .setContentText("You've exceeded your safe sun time by $overBy minutes.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(
                        "You've been in the sun for $exposedMinutes minutes.\n" +
                        "Your recommended safe limit is $safeMinutes minutes.\n" +
                        "Please seek shade and reapply sunscreen immediately."
                    )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(mainActivityPendingIntent())
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID_EXPOSURE_WARNING, notification)
    }

    // ---- Foreground Service Notification ----

    /**
     * Build the persistent notification required by Android for foreground services.
     * This CANNOT be dismissed by the user while the service is running.
     */
    fun buildTrackingServiceNotification(exposureMinutes: Int): Notification =
        NotificationCompat.Builder(context, SunSafeApplication.CHANNEL_TRACKING_SERVICE)
            .setSmallIcon(R.drawable.ic_sun_notification)
            .setContentTitle("Tracking Sun Exposure")
            .setContentText("Exposed: $exposureMinutes min | Tap to view details")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(mainActivityPendingIntent())
            .setOngoing(true)       // Cannot be dismissed
            .setSilent(true)        // No sound/vibration for service notification
            .build()

    /** Update the foreground service notification content (e.g., timer update). */
    fun updateTrackingNotification(exposureMinutes: Int) {
        val notification = buildTrackingServiceNotification(exposureMinutes)
        notificationManager.notify(NOTIFICATION_ID_TRACKING_SERVICE, notification)
    }

    companion object {
        const val NOTIFICATION_ID_UV_ALERT = 1001
        const val NOTIFICATION_ID_DAILY_REMINDER = 1002
        const val NOTIFICATION_ID_EXPOSURE_WARNING = 1003
        const val NOTIFICATION_ID_TRACKING_SERVICE = 1004
    }
}
