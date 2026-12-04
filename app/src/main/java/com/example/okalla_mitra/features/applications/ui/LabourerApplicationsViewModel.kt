package com.example.okalla_mitra.features.applications.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.okalla_mitra.features.applications.data.model.JobApplication
import com.example.okalla_mitra.features.applications.domain.ApplicationRepository
import com.example.okalla_mitra.features.auth.domain.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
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
                    _uiState.value = LabourerApplicationsUiState.Error(error.message ?: "ಅರ್ಜಿಗಳನ್ನು ಲೋಡ್ ಮಾಡಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ / Failed to load applications.")
                }
            }
        }
    }
}
