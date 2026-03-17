package com.sunsafe.app.data.repository

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sunsafe.app.BuildConfig
import com.sunsafe.app.data.local.dao.ExposureSessionDao
import com.sunsafe.app.data.local.dao.UvCacheDao
import com.sunsafe.app.data.local.entities.ExposureSessionEntity
import com.sunsafe.app.data.local.entities.UvCacheEntity
import com.sunsafe.app.data.remote.api.OpenWeatherMapService
import com.sunsafe.app.domain.model.*
import com.sunsafe.app.domain.repository.ExposureRepository
import com.sunsafe.app.domain.repository.UvRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import com.sunsafe.app.data.local.dao.DailySummaryResult

// ============================================================
// UV Repository Implementation
// ============================================================

/**
 * Implements UvRepository by fetching data from OpenWeatherMap API
 * and caching results in Room for offline support.
 */
@Singleton
class UvRepositoryImpl @Inject constructor(
    private val weatherService: OpenWeatherMapService,
    private val uvCacheDao: UvCacheDao,
    private val gson: Gson
) : UvRepository {

    override suspend fun getCurrentUvData(latitude: Double, longitude: Double): Result<UvData> {
        return try {
            // 1. Fetch from API
            val oneCallResponse = weatherService.getOneCallData(
                lat = latitude,
                lon = longitude,
                apiKey = BuildConfig.OWM_API_KEY
            )

            // 2. Attempt reverse geocoding for city name
            val cityName = try {
                val geoResult = weatherService.reverseGeocode(
                    lat = latitude,
                    lon = longitude,
                    apiKey = BuildConfig.OWM_API_KEY
                )
                geoResult.firstOrNull()?.name ?: "Unknown Location"
            } catch (e: Exception) {
                "Unknown Location"
            }

            // 3. Map API response → domain model
            val uvIndex = oneCallResponse.current.uvi
            val hourlyForecast = oneCallResponse.hourly?.take(24)?.map { hourly ->
                val calendar = java.util.Calendar.getInstance().apply {
                    timeInMillis = hourly.dt * 1000
                }
                HourlyUv(
                    hour = calendar.get(java.util.Calendar.HOUR_OF_DAY),
                    uvIndex = hourly.uvi,
                    timestamp = hourly.dt * 1000
                )
            } ?: emptyList()

            val uvData = UvData(
                uvIndex = uvIndex,
                uvCategory = UvCategory.fromUvIndex(uvIndex),
                latitude = latitude,
                longitude = longitude,
                cityName = cityName,
                timestamp = System.currentTimeMillis(),
                hourlyForecast = hourlyForecast
            )

            // 4. Cache the result for offline use
            cacheUvData(uvData)

            Result.success(uvData)
        } catch (e: Exception) {
            // Network failed — try to return cached data
            val cached = uvCacheDao.getCachedDataOnce()
            if (cached != null) {
                Result.success(mapCacheToUvData(cached))
            } else {
                Result.failure(e)
            }
        }
    }

    override fun getCachedUvData(): Flow<UvData?> =
        uvCacheDao.getCachedData().map { entity ->
            entity?.let { mapCacheToUvData(it) }
        }

    private suspend fun cacheUvData(uvData: UvData) {
        val hourlyJson = gson.toJson(uvData.hourlyForecast)
        uvCacheDao.insertOrReplace(
            UvCacheEntity(
                uvIndex = uvData.uvIndex,
                uvCategory = uvData.uvCategory.name,
                latitude = uvData.latitude,
                longitude = uvData.longitude,
                cityName = uvData.cityName,
                timestamp = uvData.timestamp,
                hourlyForecastJson = hourlyJson
            )
        )
    }

    private fun mapCacheToUvData(entity: UvCacheEntity): UvData {
        val hourlyType = object : TypeToken<List<HourlyUv>>() {}.type
        val hourly: List<HourlyUv> = try {
            gson.fromJson(entity.hourlyForecastJson, hourlyType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        return UvData(
            uvIndex = entity.uvIndex,
            uvCategory = UvCategory.valueOf(entity.uvCategory),
            latitude = entity.latitude,
            longitude = entity.longitude,
            cityName = entity.cityName,
            timestamp = entity.timestamp,
            hourlyForecast = hourly
        )
    }
}

// ============================================================
// Exposure Repository Implementation
// ============================================================

/**
 * Implements ExposureRepository using Room database.
 * All flows are reactive — any database change triggers recomposition.
 */
@Singleton
class ExposureRepositoryImpl @Inject constructor(
    private val sessionDao: ExposureSessionDao
) : ExposureRepository {

    override suspend fun insertSession(session: ExposureSession): Long =
        sessionDao.insert(session.toEntity())

    override suspend fun updateSession(session: ExposureSession) =
        sessionDao.update(session.toEntity())

    override suspend fun deleteSession(id: Long) =
        sessionDao.deleteById(id)

    override fun getSessionsForDate(date: String): Flow<List<ExposureSession>> =
        sessionDao.getSessionsByDate(date).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun getSessionsInRange(startDate: String, endDate: String): Flow<List<ExposureSession>> =
        sessionDao.getSessionsInRange(startDate, endDate).map { entities ->
            entities.map { it.toDomain() }
        }

    override fun getDailySummaries(limit: Int): Flow<List<DailyExposureSummary>> =
        sessionDao.getDailySummaries(limit).map { results ->
            results.map { it.toDomain() }
        }

    override fun getTodayTotalMinutes(): Flow<Int> {
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault())
            .format(java.util.Date())
        return sessionDao.getTotalMinutesForDate(today)
    }

    override suspend fun getActiveSession(): ExposureSession? =
        sessionDao.getActiveSession()?.toDomain()

    override suspend fun getAllSessions(): List<ExposureSession> =
        sessionDao.getAllSessions().map { it.toDomain() }

    // ---- Mapping functions ----

    private fun ExposureSession.toEntity() = ExposureSessionEntity(
        id = id,
        startTime = startTime,
        endTime = endTime,
        durationMinutes = durationMinutes,
        uvIndex = uvIndex,
        isAutoTracked = isAutoTracked,
        date = date
    )

    private fun ExposureSessionEntity.toDomain() = ExposureSession(
        id = id,
        startTime = startTime,
        endTime = endTime,
        durationMinutes = durationMinutes,
        uvIndex = uvIndex,
        isAutoTracked = isAutoTracked,
        date = date
    )

    private fun DailySummaryResult.toDomain() = DailyExposureSummary(
        date = date,
        totalMinutes = totalMinutes,
        maxUvIndex = maxUvIndex,
        avgUvIndex = avgUvIndex,
        sessionCount = sessionCount
    )
}
