package com.sunsafe.app.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.sunsafe.app.domain.model.SkinType
import com.sunsafe.app.domain.model.UserPreferences
import com.sunsafe.app.domain.repository.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

// DataStore instance — lazily created, backed by "user_preferences" file
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_preferences"
)

/**
 * Implements PreferencesRepository using Jetpack DataStore.
 * DataStore is the modern, coroutine-friendly replacement for SharedPreferences.
 *
 * All reads return Flow<> — they are reactive and will emit whenever
 * the underlying value changes.
 */
@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : PreferencesRepository {

    // ---- Preference Keys ----
    private object Keys {
        val SKIN_TYPE = stringPreferencesKey("skin_type")
        val SPF_FACTOR = doublePreferencesKey("spf_factor")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val UV_ALERT_THRESHOLD = doublePreferencesKey("uv_alert_threshold")
        val AUTO_TRACKING = booleanPreferencesKey("auto_tracking")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val LAST_LATITUDE = doublePreferencesKey("last_latitude")
        val LAST_LONGITUDE = doublePreferencesKey("last_longitude")
    }

    override fun getUserPreferences(): Flow<UserPreferences> =
        context.dataStore.data
            .catch { exception ->
                // If DataStore encounters an IOException, emit empty defaults
                if (exception is IOException) {
                    emit(emptyPreferences())
                } else {
                    throw exception
                }
            }
            .map { preferences ->
                UserPreferences(
                    skinType = preferences[Keys.SKIN_TYPE]?.let {
                        SkinType.valueOf(it)
                    } ?: SkinType.TYPE_II,
                    spfFactor = preferences[Keys.SPF_FACTOR] ?: 1.0,
                    notificationsEnabled = preferences[Keys.NOTIFICATIONS_ENABLED] ?: true,
                    dailyReminderHour = preferences[Keys.REMINDER_HOUR] ?: 9,
                    dailyReminderMinute = preferences[Keys.REMINDER_MINUTE] ?: 0,
                    uvAlertThreshold = preferences[Keys.UV_ALERT_THRESHOLD] ?: 6.0,
                    autoTrackingEnabled = preferences[Keys.AUTO_TRACKING] ?: false,
                    hasCompletedOnboarding = preferences[Keys.ONBOARDING_COMPLETE] ?: false,
                    lastKnownLatitude = preferences[Keys.LAST_LATITUDE] ?: 0.0,
                    lastKnownLongitude = preferences[Keys.LAST_LONGITUDE] ?: 0.0
                )
            }

    override suspend fun updateSkinType(skinType: SkinType) {
        context.dataStore.edit { it[Keys.SKIN_TYPE] = skinType.name }
    }

    override suspend fun updateSpfFactor(spf: Double) {
        context.dataStore.edit { it[Keys.SPF_FACTOR] = spf }
    }

    override suspend fun updateNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    override suspend fun updateDailyReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDER_HOUR] = hour
            it[Keys.REMINDER_MINUTE] = minute
        }
    }

    override suspend fun updateUvAlertThreshold(threshold: Double) {
        context.dataStore.edit { it[Keys.UV_ALERT_THRESHOLD] = threshold }
    }

    override suspend fun updateAutoTracking(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_TRACKING] = enabled }
    }

    override suspend fun setOnboardingComplete() {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = true }
    }

    override suspend fun updateLastLocation(latitude: Double, longitude: Double) {
        context.dataStore.edit {
            it[Keys.LAST_LATITUDE] = latitude
            it[Keys.LAST_LONGITUDE] = longitude
        }
    }
}
