package com.sunsafe.app.domain.model

/**
 * Represents current UV conditions at a location.
 * This is the core domain model used throughout the app.
 */
data class UvData(
    val uvIndex: Double,          // Raw UV index value (0–11+)
    val uvCategory: UvCategory,   // Human-readable category
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val timestamp: Long,          // Unix epoch millis
    val hourlyForecast: List<HourlyUv> = emptyList()
)

/**
 * Represents a single hour's UV forecast.
 */
data class HourlyUv(
    val hour: Int,           // Hour of day (0–23)
    val uvIndex: Double,
    val timestamp: Long
)

/**
 * UV index severity categories following WHO guidelines.
 */
enum class UvCategory(val label: String, val description: String, val colorHex: String) {
    LOW("Low", "No protection needed", "#4CAF50"),
    MODERATE("Moderate", "Seek shade during midday", "#FFC107"),
    HIGH("High", "Protection required", "#FF9800"),
    VERY_HIGH("Very High", "Extra protection needed", "#F44336"),
    EXTREME("Extreme", "Avoid sun exposure", "#9C27B0");

    companion object {
        /**
         * Map a raw UV index value to its WHO category.
         * @param uvIndex The raw UV index (0–11+)
         */
        fun fromUvIndex(uvIndex: Double): UvCategory = when {
            uvIndex < 3 -> LOW
            uvIndex < 6 -> MODERATE
            uvIndex < 8 -> HIGH
            uvIndex < 11 -> VERY_HIGH
            else -> EXTREME
        }
    }
}

/**
 * Fitzpatrick skin type scale (I–VI).
 * Used to calculate safe sun exposure time.
 */
enum class SkinType(
    val label: String,
    val description: String,
    val baseMinutesAtUv1: Int   // Minutes safe at UV index 1; scales inversely with UV
) {
    TYPE_I("Type I", "Always burns, never tans (very fair)", 67),
    TYPE_II("Type II", "Usually burns, sometimes tans (fair)", 100),
    TYPE_III("Type III", "Sometimes burns, usually tans (medium)", 200),
    TYPE_IV("Type IV", "Rarely burns, always tans (olive)", 300),
    TYPE_V("Type V", "Very rarely burns (brown)", 400),
    TYPE_VI("Type VI", "Never burns (dark brown/black)", 500);

    /**
     * Calculate safe sun exposure in minutes for a given UV index.
     * Formula: SafeMinutes = (baseMinutes / uvIndex) × SPF factor
     * Reference: Diffey (2001) model for minimal erythema dose (MED).
     */
    fun safeExposureMinutes(uvIndex: Double, spfFactor: Double = 1.0): Int {
        if (uvIndex <= 0) return Int.MAX_VALUE
        return ((baseMinutesAtUv1 / uvIndex) * spfFactor).toInt().coerceAtMost(480) // max 8h
    }
}

/**
 * A single sun exposure session logged by the user or tracked automatically.
 */
data class ExposureSession(
    val id: Long = 0,
    val startTime: Long,          // Unix epoch millis
    val endTime: Long,            // Unix epoch millis; 0 if ongoing
    val durationMinutes: Int,
    val uvIndex: Double,          // UV at time of exposure
    val isAutoTracked: Boolean,   // true = light sensor; false = manual
    val date: String              // "yyyy-MM-dd" for grouping
)

/**
 * Aggregated daily exposure summary for the history screen.
 */
data class DailyExposureSummary(
    val date: String,             // "yyyy-MM-dd"
    val totalMinutes: Int,
    val maxUvIndex: Double,
    val avgUvIndex: Double,
    val sessionCount: Int
)

/**
 * User preferences stored in DataStore.
 */
data class UserPreferences(
    val skinType: SkinType = SkinType.TYPE_II,
    val spfFactor: Double = 1.0,          // 1.0 = no sunscreen; e.g., SPF30 → ~30.0
    val notificationsEnabled: Boolean = true,
    val dailyReminderHour: Int = 9,       // 9 AM default
    val dailyReminderMinute: Int = 0,
    val uvAlertThreshold: Double = 6.0,  // Alert at UV 6+ by default
    val autoTrackingEnabled: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val lastKnownLatitude: Double = 0.0,
    val lastKnownLongitude: Double = 0.0
)
