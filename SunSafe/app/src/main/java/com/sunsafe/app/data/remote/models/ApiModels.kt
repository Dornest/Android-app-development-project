package com.sunsafe.app.data.remote.models

import com.google.gson.annotations.SerializedName

// ============================================================
// OpenWeatherMap UV Index API Response Models
// API Docs: https://openweathermap.org/api/one-call-3
// ============================================================

/**
 * Response from OpenWeatherMap One Call API 3.0
 * Endpoint: GET /data/3.0/onecall?lat={lat}&lon={lon}&appid={key}
 */
data class OneCallResponse(
    @SerializedName("lat") val lat: Double,
    @SerializedName("lon") val lon: Double,
    @SerializedName("timezone") val timezone: String,
    @SerializedName("current") val current: CurrentWeather,
    @SerializedName("hourly") val hourly: List<HourlyWeather>? = null
)

/**
 * Current weather data including UV index.
 */
data class CurrentWeather(
    @SerializedName("dt") val dt: Long,             // Unix timestamp
    @SerializedName("uvi") val uvi: Double,         // UV index — primary field we need
    @SerializedName("temp") val temp: Double,
    @SerializedName("feels_like") val feelsLike: Double,
    @SerializedName("humidity") val humidity: Int,
    @SerializedName("weather") val weather: List<WeatherCondition>
)

/**
 * Hourly forecast data (next 48 hours).
 */
data class HourlyWeather(
    @SerializedName("dt") val dt: Long,
    @SerializedName("uvi") val uvi: Double,         // UV index per hour
    @SerializedName("temp") val temp: Double,
    @SerializedName("pop") val pop: Double? = null  // Probability of precipitation
)

data class WeatherCondition(
    @SerializedName("id") val id: Int,
    @SerializedName("main") val main: String,
    @SerializedName("description") val description: String,
    @SerializedName("icon") val icon: String
)

/**
 * Response from Geocoding API to get city name from coordinates.
 * Endpoint: GET /geo/1.0/reverse?lat={lat}&lon={lon}&limit=1&appid={key}
 */
data class GeocodingResponse(
    @SerializedName("name") val name: String,
    @SerializedName("local_names") val localNames: Map<String, String>? = null,
    @SerializedName("lat") val lat: Double,
    @SerializedName("lon") val lon: Double,
    @SerializedName("country") val country: String,
    @SerializedName("state") val state: String? = null
)
