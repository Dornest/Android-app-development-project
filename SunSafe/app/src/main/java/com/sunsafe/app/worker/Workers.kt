package com.sunsafe.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.sunsafe.app.domain.repository.PreferencesRepository
import com.sunsafe.app.domain.repository.UvRepository
import com.sunsafe.app.util.LocationHelper
import com.sunsafe.app.util.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker that posts the daily sunscreen reminder notification.
 *
 * Scheduled using PeriodicWorkRequest (repeats daily).
 * Uses @HiltWorker so Hilt can inject dependencies.
 *
 * SCHEDULING:
 * - Scheduled from SettingsViewModel whenever reminder time changes
 * - Re-scheduled after boot via BootReceiver
 */
@HiltWorker
class DailyReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val notificationHelper: NotificationHelper,
    private val preferencesRepository: PreferencesRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val prefs = preferencesRepository.getUserPreferences().first()
            if (prefs.notificationsEnabled) {
                notificationHelper.postDailySunscreenReminder()
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "daily_sunscreen_reminder"

        /**
         * Enqueue the daily reminder.
         * Uses ExistingPeriodicWorkPolicy.UPDATE to replace any existing schedule.
         *
         * @param context  Application context
         * @param hour     Hour of day (0–23) for the reminder
         * @param minute   Minute (0–59) for the reminder
         */
        fun schedule(context: Context, hour: Int, minute: Int) {
            val workManager = WorkManager.getInstance(context)

            // Calculate delay until next occurrence of the specified time
            val delayMs = calculateDelayUntilTime(hour, minute)

            val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                        .build()
                )
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        private fun calculateDelayUntilTime(hour: Int, minute: Int): Long {
            val now = java.util.Calendar.getInstance()
            val target = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, hour)
                set(java.util.Calendar.MINUTE, minute)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            // If target time has already passed today, schedule for tomorrow
            if (target.before(now)) {
                target.add(java.util.Calendar.DAY_OF_YEAR, 1)
            }
            return target.timeInMillis - now.timeInMillis
        }
    }
}

/**
 * Worker that periodically checks the UV index and posts an alert
 * if the index exceeds the user's configured threshold.
 *
 * Runs every 30 minutes when the device has network access.
 */
@HiltWorker
class UvCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val notificationHelper: NotificationHelper,
    private val uvRepository: UvRepository,
    private val preferencesRepository: PreferencesRepository,
    private val locationHelper: LocationHelper
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val prefs = preferencesRepository.getUserPreferences().first()
            if (!prefs.notificationsEnabled) return Result.success()

            // Use last known location from DataStore (avoids GPS permission in background)
            val lat = prefs.lastKnownLatitude
            val lon = prefs.lastKnownLongitude
            if (lat == 0.0 && lon == 0.0) return Result.success() // No location yet

            val result = uvRepository.getCurrentUvData(lat, lon)
            result.onSuccess { uvData ->
                if (uvData.uvIndex >= prefs.uvAlertThreshold) {
                    notificationHelper.postUvAlert(uvData.uvIndex, uvData.uvCategory.label)
                }
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "uv_check_worker"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<UvCheckWorker>(30, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
