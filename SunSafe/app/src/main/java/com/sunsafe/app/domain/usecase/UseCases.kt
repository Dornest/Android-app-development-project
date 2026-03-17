package com.sunsafe.app.domain.usecase

import com.sunsafe.app.domain.model.DailyExposureSummary
import com.sunsafe.app.domain.model.ExposureSession
import com.sunsafe.app.domain.model.SkinType
import com.sunsafe.app.domain.model.UvData
import com.sunsafe.app.domain.model.UserPreferences
import com.sunsafe.app.domain.repository.ExposureRepository
import com.sunsafe.app.domain.repository.PreferencesRepository
import com.sunsafe.app.domain.repository.UvRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * Use case: Fetch current UV data for user's location.
 * Wraps the repository and centralizes error handling.
 */
class GetCurrentUvDataUseCase @Inject constructor(
    private val uvRepository: UvRepository
) {
    suspend operator fun invoke(lat: Double, lon: Double): Result<UvData> =
        uvRepository.getCurrentUvData(lat, lon)
}

/**
 * Use case: Calculate safe sun exposure time given skin type and UV index.
 * Central business logic for the core feature of the app.
 */
class CalculateSafeExposureUseCase @Inject constructor() {
    /**
     * @param skinType  User's Fitzpatrick skin type
     * @param uvIndex   Current UV index
     * @param spfFactor SPF of sunscreen (1.0 = no sunscreen)
     * @return Safe exposure in minutes, or Int.MAX_VALUE if UV is 0
     */
    operator fun invoke(skinType: SkinType, uvIndex: Double, spfFactor: Double = 1.0): Int =
        skinType.safeExposureMinutes(uvIndex, spfFactor)
}

/**
 * Use case: Log a manual sun exposure session.
 */
class LogExposureSessionUseCase @Inject constructor(
    private val exposureRepository: ExposureRepository
) {
    suspend operator fun invoke(session: ExposureSession): Long =
        exposureRepository.insertSession(session)
}

/**
 * Use case: Get all sessions for today and compute remaining safe time.
 * This is the primary data for the dashboard.
 */
class GetTodayExposureUseCase @Inject constructor(
    private val exposureRepository: ExposureRepository,
    private val preferencesRepository: PreferencesRepository,
    private val calculateSafeExposureUseCase: CalculateSafeExposureUseCase
) {
    /**
     * Returns a flow of TodayExposureState that updates whenever
     * sessions or preferences change.
     */
    fun invoke(currentUvIndex: Double): Flow<TodayExposureState> {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            .format(java.util.Date())

        return combine(
            exposureRepository.getSessionsForDate(today),
            preferencesRepository.getUserPreferences()
        ) { sessions, prefs ->
            val totalMinutes = sessions.sumOf { it.durationMinutes }
            val safeMinutes = calculateSafeExposureUseCase(prefs.skinType, currentUvIndex, prefs.spfFactor)
            val remainingMinutes = (safeMinutes - totalMinutes).coerceAtLeast(0)
            val percentage = if (safeMinutes > 0 && safeMinutes != Int.MAX_VALUE) {
                (totalMinutes.toFloat() / safeMinutes.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }

            TodayExposureState(
                totalExposedMinutes = totalMinutes,
                safeExposureMinutes = safeMinutes,
                remainingMinutes = remainingMinutes,
                exposurePercentage = percentage,
                sessions = sessions,
                skinType = prefs.skinType,
                isOverLimit = totalMinutes >= safeMinutes
            )
        }
    }
}

/**
 * Data class representing the current day's exposure state.
 */
data class TodayExposureState(
    val totalExposedMinutes: Int,
    val safeExposureMinutes: Int,
    val remainingMinutes: Int,
    val exposurePercentage: Float,  // 0.0–1.0
    val sessions: List<ExposureSession>,
    val skinType: SkinType,
    val isOverLimit: Boolean
)

/**
 * Use case: Get 30-day history summaries for charts.
 */
class GetExposureHistoryUseCase @Inject constructor(
    private val exposureRepository: ExposureRepository
) {
    fun invoke(): Flow<List<DailyExposureSummary>> =
        exposureRepository.getDailySummaries(30)
}

/**
 * Use case: Get user preferences as a flow.
 */
class GetUserPreferencesUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository
) {
    operator fun invoke(): Flow<UserPreferences> =
        preferencesRepository.getUserPreferences()
}

/**
 * Use case: Update user preferences.
 */
class UpdatePreferencesUseCase @Inject constructor(
    private val preferencesRepository: PreferencesRepository
) {
    suspend fun updateSkinType(skinType: SkinType) =
        preferencesRepository.updateSkinType(skinType)

    suspend fun updateSpf(spf: Double) =
        preferencesRepository.updateSpfFactor(spf)

    suspend fun updateNotifications(enabled: Boolean) =
        preferencesRepository.updateNotificationsEnabled(enabled)

    suspend fun updateReminderTime(hour: Int, minute: Int) =
        preferencesRepository.updateDailyReminderTime(hour, minute)

    suspend fun updateUvThreshold(threshold: Double) =
        preferencesRepository.updateUvAlertThreshold(threshold)

    suspend fun updateAutoTracking(enabled: Boolean) =
        preferencesRepository.updateAutoTracking(enabled)

    suspend fun setOnboardingComplete() =
        preferencesRepository.setOnboardingComplete()
}
