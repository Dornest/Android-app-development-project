package com.sunsafe.app.data.remote.api

import com.sunsafe.app.data.remote.models.GeocodingResponse
import com.sunsafe.app.data.remote.models.OneCallResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit interface for OpenWeatherMap APIs.
 *
 * API Key Setup:
 * 1. Go to https://openweathermap.org/api
 * 2. Create a free account
 * 3. Navigate to API Keys section
 * 4. Copy your default API key
 * 5. Paste it in app/build.gradle.kts → buildConfigField("String", "OWM_API_KEY", ...)
 *
 * Note: One Call API 3.0 requires subscription but has a free tier (1000 calls/day).
 */
interface OpenWeatherMapService {

    /**
     * Fetch current weather + hourly forecast using One Call API 3.0.
     * This provides the UV index for both current and hourly data.
     *
     * @param lat     Latitude of the location
     * @param lon     Longitude of the location
     * @param exclude Parts to exclude (we don't need minutely, daily, or alerts)
     * @param units   "metric" or "imperial"
     * @param apiKey  Your OWM API key
     */
    @GET("data/3.0/onecall")
    suspend fun getOneCallData(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("exclude") exclude: String = "minutely,daily,alerts",
        @Query("units") units: String = "metric",
        @Query("appid") apiKey: String
    ): OneCallResponse

    /**
     * Reverse geocoding: convert coordinates to city name.
     * Used to display the location name on the dashboard.
     *
     * @param lat   Latitude
     * @param lon   Longitude
     * @param limit Number of results (1 is sufficient)
     * @param apiKey Your OWM API key
     */
    @GET("geo/1.0/reverse")
    suspend fun reverseGeocode(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("limit") limit: Int = 1,
        @Query("appid") apiKey: String
    ): List<GeocodingResponse>
}
