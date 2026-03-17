package com.sunsafe.app.data.local.dao

import androidx.room.*
import com.sunsafe.app.data.local.entities.ExposureSessionEntity
import com.sunsafe.app.data.local.entities.UvCacheEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for sun exposure sessions.
 * All queries that return Flow<> update automatically when the database changes.
 */
@Dao
interface ExposureSessionDao {

    /** Insert a new session. Returns the auto-generated row ID. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: ExposureSessionEntity): Long

    /** Update an existing session (used when auto-tracking stops). */
    @Update
    suspend fun update(session: ExposureSessionEntity)

    /** Delete a session by its ID. */
    @Query("DELETE FROM exposure_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    /**
     * Get all sessions for a specific date, ordered by start time.
     * Returns a Flow so the UI reacts to database changes immediately.
     */
    @Query("SELECT * FROM exposure_sessions WHERE date = :date ORDER BY startTime DESC")
    fun getSessionsByDate(date: String): Flow<List<ExposureSessionEntity>>

    /**
     * Get sessions within a date range (inclusive).
     * Used for weekly/monthly history views.
     */
    @Query("SELECT * FROM exposure_sessions WHERE date >= :startDate AND date <= :endDate ORDER BY startTime DESC")
    fun getSessionsInRange(startDate: String, endDate: String): Flow<List<ExposureSessionEntity>>

    /**
     * Get all sessions for PDF report generation.
     * Suspend (one-shot query) since we need all data at once.
     */
    @Query("SELECT * FROM exposure_sessions ORDER BY startTime DESC")
    suspend fun getAllSessions(): List<ExposureSessionEntity>

    /**
     * Get the active (ongoing) session, i.e., endTime == 0.
     * Used to resume tracking if the app restarts.
     */
    @Query("SELECT * FROM exposure_sessions WHERE endTime = 0 LIMIT 1")
    suspend fun getActiveSession(): ExposureSessionEntity?

    /**
     * Get sum of exposure minutes for a specific date.
     * Returns 0 if no sessions exist for that date.
     */
    @Query("SELECT COALESCE(SUM(durationMinutes), 0) FROM exposure_sessions WHERE date = :date")
    fun getTotalMinutesForDate(date: String): Flow<Int>

    /**
     * Aggregated daily summary query.
     * Returns daily totals, averages, and counts for charting.
     *
     * Results are sorted most-recent-first, limited for performance.
     */
    @Query("""
        SELECT 
            date,
            SUM(durationMinutes) as totalMinutes,
            MAX(uvIndex) as maxUvIndex,
            AVG(uvIndex) as avgUvIndex,
            COUNT(*) as sessionCount
        FROM exposure_sessions
        GROUP BY date
        ORDER BY date DESC
        LIMIT :limit
    """)
    fun getDailySummaries(limit: Int): Flow<List<DailySummaryResult>>
}

/**
 * Projection class for the aggregated daily summary query.
 * Room maps @Query results to this data class automatically.
 */
data class DailySummaryResult(
    val date: String,
    val totalMinutes: Int,
    val maxUvIndex: Double,
    val avgUvIndex: Double,
    val sessionCount: Int
)

/**
 * Data Access Object for UV data cache.
 */
@Dao
interface UvCacheDao {

    /** Insert or replace the cached UV data (singleton row, id=1). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(cache: UvCacheEntity)

    /** Get the cached UV data as a Flow. Emits null if no cache exists yet. */
    @Query("SELECT * FROM uv_cache WHERE id = 1")
    fun getCachedData(): Flow<UvCacheEntity?>

    /** Get the cached UV data as a suspend (one-shot) query. */
    @Query("SELECT * FROM uv_cache WHERE id = 1")
    suspend fun getCachedDataOnce(): UvCacheEntity?
}
