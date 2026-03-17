package com.sunsafe.app.presentation.ui.home

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sunsafe.app.domain.model.ExposureSession
import com.sunsafe.app.domain.model.UvCategory
import com.sunsafe.app.domain.model.UvData
import com.sunsafe.app.domain.model.UserPreferences
import com.sunsafe.app.domain.repository.PreferencesRepository
import com.sunsafe.app.domain.repository.UvRepository
import com.sunsafe.app.domain.usecase.GetCurrentUvDataUseCase
import com.sunsafe.app.domain.usecase.GetTodayExposureUseCase
import com.sunsafe.app.domain.usecase.LogExposureSessionUseCase
import com.sunsafe.app.domain.usecase.TodayExposureState
import com.sunsafe.app.service.SunExposureService
import com.sunsafe.app.util.LocationHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * ViewModel for the Home / Dashboard screen.
 *
 * Responsibilities:
 * - Fetch user's GPS location
 * - Load current UV data from the API
 * - Combine UV data with today's exposure sessions
 * - Handle manual exposure logging
 * - Start/stop the background tracking service
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val getCurrentUvDataUseCase: GetCurrentUvDataUseCase,
    private val getTodayExposureUseCase: GetTodayExposureUseCase,
    private val logExposureSessionUseCase: LogExposureSessionUseCase,
    private val preferencesRepository: PreferencesRepository,
    private val uvRepository: UvRepository,
    private val locationHelper: LocationHelper
) : ViewModel() {

    // ---- UI State ----

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _currentUvData = MutableStateFlow<UvData?>(null)
    val currentUvData: StateFlow<UvData?> = _currentUvData.asStateFlow()

    val preferences: StateFlow<UserPreferences> = preferencesRepository.getUserPreferences()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    /** Today's exposure state — reactive to DB changes */
    val todayExposure: StateFlow<TodayExposureState?> = _currentUvData
        .filterNotNull()
        .flatMapLatest { uvData ->
            getTodayExposureUseCase.invoke(uvData.uvIndex)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Show cached UV data immediately while fetching fresh data
    val cachedUvData: StateFlow<UvData?> = uvRepository.getCachedUvData()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        loadData()
    }

    /**
     * Main data loading function.
     * 1. Gets last known GPS location (fast)
     * 2. Fetches UV data from API
     * 3. Updates UI state
     */
    fun loadData() {
        viewModelScope.launch {
            _uiState.value = HomeUiState.Loading
            try {
                // Step 1: Get location
                val location = locationHelper.getLastKnownLocation()
                    ?: locationHelper.getCurrentLocation()

                if (location == null) {
                    // No location — try using cached UV data
                    val cached = uvRepository.getCachedUvData().first()
                    if (cached != null) {
                        _currentUvData.value = cached
                        _uiState.value = HomeUiState.Success(isFromCache = true)
                    } else {
                        _uiState.value = HomeUiState.NoLocation
                    }
                    return@launch
                }

                // Save location for background workers
                preferencesRepository.updateLastLocation(location.latitude, location.longitude)

                // Step 2: Fetch UV data
                val result = getCurrentUvDataUseCase(location.latitude, location.longitude)
                result.fold(
                    onSuccess = { uvData ->
                        _currentUvData.value = uvData
                        _uiState.value = HomeUiState.Success(isFromCache = false)
                    },
                    onFailure = { error ->
                        // API failed; fall back to cache
                        val cached = uvRepository.getCachedUvData().first()
                        if (cached != null) {
                            _currentUvData.value = cached
                            _uiState.value = HomeUiState.Success(isFromCache = true)
                        } else {
                            _uiState.value = HomeUiState.Error(error.message ?: "Unknown error")
                        }
                    }
                )
            } catch (e: Exception) {
                _uiState.value = HomeUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    /**
     * Log a manual sun exposure session.
     * Called from the "Log Exposure" dialog on the Home screen.
     */
    fun logManualSession(durationMinutes: Int) {
        viewModelScope.launch {
            val uvIndex = _currentUvData.value?.uvIndex ?: 3.0
            val now = System.currentTimeMillis()
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(now))

            val session = ExposureSession(
                startTime = now - (durationMinutes * 60_000L),
                endTime = now,
                durationMinutes = durationMinutes,
                uvIndex = uvIndex,
                isAutoTracked = false,
                date = date
            )
            logExposureSessionUseCase(session)
        }
    }

    /** Start/stop the background auto-tracking foreground service. */
    fun toggleAutoTracking(enable: Boolean) {
        val intent = Intent(context, SunExposureService::class.java).apply {
            action = if (enable) SunExposureService.ACTION_START else SunExposureService.ACTION_STOP
        }
        if (enable) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }
}

/**
 * Sealed class representing all possible UI states for the Home screen.
 */
sealed class HomeUiState {
    object Loading : HomeUiState()
    object NoLocation : HomeUiState()
    data class Success(val isFromCache: Boolean = false) : HomeUiState()
    data class Error(val message: String) : HomeUiState()
}

/** Helper to map UV category to a color string for Compose. */
fun UvCategory.toColorHex(): String = this.colorHex
