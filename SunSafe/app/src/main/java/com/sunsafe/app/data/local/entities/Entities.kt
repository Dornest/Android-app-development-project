package com.sunsafe.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

// ============================================================
// Room Database Entities
// ============================================================

/**
 * Database entity for storing sun exposure sessions.
 * Maps directly to the "exposure_sessions" table.
 */
@Entity(tableName = "exposure_sessions")
data class ExposureSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** Unix epoch millis when the session started */
    val startTime: Long,

    /** Unix epoch millis when the session ended; 0 = ongoing */
    val endTime: Long = 0,

    /** Total duration in minutes */
    val durationMinutes: Int,

    /** UV index at time of exposure */
    val uvIndex: Double,

    /** true = tracked by light sensor; false = manually entered */
    val isAutoTracked: Boolean,

    /** Date string "yyyy-MM-dd" for easy grouping */
    val date: String
)

/**
 * Database entity for caching UV data for offline support.
 * Only ever contains one row (id = 1), replaced on each successful API call.
 */
@Entity(tableName = "uv_cache")
data class UvCacheEntity(
    @PrimaryKey
    val id: Int = 1,                // Singleton row

    val uvIndex: Double,
    val uvCategory: String,         // Stored as enum name string
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val timestamp: Long,

    /** JSON-encoded list of hourly UV forecasts */
    val hourlyForecastJson: String = "[]"
)

/**
 * Room TypeConverters for types not natively supported by SQLite.
 */
class Converters {
    @TypeConverter
    fun fromBoolean(value: Boolean): Int = if (value) 1 else 0

    @TypeConverter
    fun toBoolean(value: Int): Boolean = value == 1
}
