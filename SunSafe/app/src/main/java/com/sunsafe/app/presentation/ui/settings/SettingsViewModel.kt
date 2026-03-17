package com.sunsafe.app.presentation.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sunsafe.app.domain.model.SkinType
import com.sunsafe.app.domain.model.UserPreferences
import com.sunsafe.app.domain.usecase.GetUserPreferencesUseCase
import com.sunsafe.app.domain.usecase.UpdatePreferencesUseCase
import com.sunsafe.app.worker.DailyReminderWorker
import com.sunsafe.app.worker.UvCheckWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val getUserPreferencesUseCase: GetUserPreferencesUseCase,
    private val updatePreferencesUseCase: UpdatePreferencesUseCase
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = getUserPreferencesUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    fun updateSkinType(skinType: SkinType) {
        viewModelScope.launch { updatePreferencesUseCase.updateSkinType(skinType) }
    }

    fun updateSpf(spf: Double) {
        viewModelScope.launch { updatePreferencesUseCase.updateSpf(spf) }
    }

    fun updateNotifications(enabled: Boolean) {
        viewModelScope.launch {
            updatePreferencesUseCase.updateNotifications(enabled)
            if (enabled) {
                val prefs = preferences.value
                DailyReminderWorker.schedule(context, prefs.dailyReminderHour, prefs.dailyReminderMinute)
                UvCheckWorker.schedule(context)
            } else {
                DailyReminderWorker.cancel(context)
                UvCheckWorker.cancel(context)
            }
        }
    }

    fun updateReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            updatePreferencesUseCase.updateReminderTime(hour, minute)
            DailyReminderWorker.schedule(context, hour, minute)
        }
    }

    fun updateUvThreshold(threshold: Double) {
        viewModelScope.launch { updatePreferencesUseCase.updateUvThreshold(threshold) }
    }
}
