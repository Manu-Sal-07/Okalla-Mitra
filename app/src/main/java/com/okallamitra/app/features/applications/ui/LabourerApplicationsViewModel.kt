package com.okallamitra.app.features.applications.ui

import com.okallamitra.app.i18n.tr
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.applications.data.model.JobApplication
import com.okallamitra.app.features.applications.domain.ApplicationRepository
import com.okallamitra.app.features.auth.domain.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LabourerApplicationsUiState {
    object Loading : LabourerApplicationsUiState
    data class Success(val applications: List<JobApplication>) : LabourerApplicationsUiState
    data class Error(val message: String) : LabourerApplicationsUiState
    object Empty : LabourerApplicationsUiState
}

@HiltViewModel
class LabourerApplicationsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val applicationRepository: ApplicationRepository
) : ViewModel() {

    private val TAG = "LabourerApplicationsViewModel"

    private val _uiState = MutableStateFlow<LabourerApplicationsUiState>(LabourerApplicationsUiState.Loading)
    val uiState: StateFlow<LabourerApplicationsUiState> = _uiState.asStateFlow()

    init {
        loadLabourerApplications()
    }

    fun loadLabourerApplications() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        _uiState.value = LabourerApplicationsUiState.Loading
        viewModelScope.launch {
            applicationRepository.getApplicationsForLabourer(uid).collect { result ->
                result.onSuccess { list ->
                    if (list.isEmpty()) {
                        _uiState.value = LabourerApplicationsUiState.Empty
                    } else {
                        // Sort by latest applied
                        val sorted = list.sortedByDescending { it.appliedAt }
                        _uiState.value = LabourerApplicationsUiState.Success(sorted)
                    }
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load applications for labourer: $uid", error)
                    _uiState.value = LabourerApplicationsUiState.Error(error.message ?: tr("ಅರ್ಜಿಗಳನ್ನು ಲೋಡ್ ಮಾಡಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ", "Failed to load applications."))
                }
            }
        }
    }

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    var busyApplicationId by mutableStateOf<String?>(null)
        private set

    fun withdraw(applicationId: String) {
        if (busyApplicationId != null) return
        busyApplicationId = applicationId
        viewModelScope.launch {
            val result = applicationRepository.withdrawApplication(applicationId).first()
            busyApplicationId = null
            result.onSuccess { _messages.tryEmit(tr("ಅರ್ಜಿ ಹಿಂಪಡೆಯಲಾಗಿದೆ", "Application withdrawn")) }
            result.onFailure { _messages.tryEmit(it.message ?: tr("ಏನೋ ತಪ್ಪಾಗಿದೆ", "Something went wrong")) }
        }
    }
}
