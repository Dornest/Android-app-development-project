package com.sunsafe.app.presentation.ui.history

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sunsafe.app.domain.model.DailyExposureSummary
import com.sunsafe.app.domain.model.ExposureSession
import com.sunsafe.app.domain.repository.ExposureRepository
import com.sunsafe.app.domain.repository.PreferencesRepository
import com.sunsafe.app.domain.usecase.GetExposureHistoryUseCase
import com.sunsafe.app.util.PdfReportGenerator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val getExposureHistoryUseCase: GetExposureHistoryUseCase,
    private val exposureRepository: ExposureRepository,
    private val preferencesRepository: PreferencesRepository,
    private val pdfReportGenerator: PdfReportGenerator
) : ViewModel() {

    val dailySummaries: StateFlow<List<DailyExposureSummary>> =
        getExposureHistoryUseCase.invoke()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _pdfShareIntent = MutableSharedFlow<Intent>()
    val pdfShareIntent: SharedFlow<Intent> = _pdfShareIntent.asSharedFlow()

    private val _isGeneratingPdf = MutableStateFlow(false)
    val isGeneratingPdf: StateFlow<Boolean> = _isGeneratingPdf.asStateFlow()

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            exposureRepository.deleteSession(sessionId)
        }
    }

    fun generateAndSharePdf() {
        viewModelScope.launch {
            _isGeneratingPdf.value = true
            try {
                val sessions = exposureRepository.getAllSessions()
                val summaries = dailySummaries.value
                val prefs = preferencesRepository.getUserPreferences().first()

                val file = pdfReportGenerator.generateReport(sessions, summaries, prefs)
                val intent = pdfReportGenerator.shareReport(file)
                _pdfShareIntent.emit(intent)
            } finally {
                _isGeneratingPdf.value = false
            }
        }
    }
}
