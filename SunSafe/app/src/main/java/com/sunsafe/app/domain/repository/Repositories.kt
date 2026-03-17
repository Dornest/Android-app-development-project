package com.sunsafe.app.domain.repository

import com.sunsafe.app.domain.model.DailyExposureSummary
import com.sunsafe.app.domain.model.ExposureSession
import com.sunsafe.app.domain.model.UvData
import com.sunsafe.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for UV data from the weather API.
 * Implementation lives in the data layer; this interface keeps domain clean.
 */
interface UvRepository {
    /**
     * Fetch current UV index for a given location.
     * Returns cached data if network is unavailable.
     */
    suspend fun getCurrentUvData(latitude: Double, longitude: Double): Result<UvData>

    /**
     * Get the last cached UV data (for offline support).
     */
    fun getCachedUvData(): Flow<UvData?>
}

/**
 * Repository contract for sun exposure sessions.
 */
interface ExposureRepository {
    /** Insert a new exposure session and return its ID. */
    suspend fun insertSession(session: ExposureSession): Long

    /** Update an existing session (e.g., when auto-tracking ends). */
    suspend fun updateSession(session: ExposureSession)

    /** Delete a session by ID. */
    suspend fun deleteSession(id: Long)

    /** Get all sessions for a specific date (yyyy-MM-dd). */
    fun getSessionsForDate(date: String): Flow<List<ExposureSession>>

    /** Get all sessions in a date range. */
    fun getSessionsInRange(startDate: String, endDate: String): Flow<List<ExposureSession>>

    /** Get daily summaries for charting. */
    fun getDailySummaries(limit: Int = 30): Flow<List<DailyExposureSummary>>

    /** Get total exposure minutes today. */
    fun getTodayTotalMinutes(): Flow<Int>

    /** Get the currently active (ongoing) session if any. */
    suspend fun getActiveSession(): ExposureSession?

    /** Get all sessions (for PDF report generation). */
    suspend fun getAllSessions(): List<ExposureSession>
}

/**
 * Repository contract for user preferences stored in DataStore.
 */
interface PreferencesRepository {
    fun getUserPreferences(): Flow<UserPreferences>
    suspend fun updateSkinType(skinType: com.sunsafe.app.domain.model.SkinType)
    suspend fun updateSpfFactor(spf: Double)
    suspend fun updateNotificationsEnabled(enabled: Boolean)
    suspend fun updateDailyReminderTime(hour: Int, minute: Int)
    suspend fun updateUvAlertThreshold(threshold: Double)
    suspend fun updateAutoTracking(enabled: Boolean)
    suspend fun setOnboardingComplete()
    suspend fun updateLastLocation(latitude: Double, longitude: Double)
}
