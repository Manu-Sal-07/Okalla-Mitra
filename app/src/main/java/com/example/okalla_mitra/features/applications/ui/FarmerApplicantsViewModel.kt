package com.example.okalla_mitra.features.applications.ui

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.okalla_mitra.features.applications.data.model.JobApplication
import com.example.okalla_mitra.features.applications.domain.ApplicationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface FarmerApplicantsUiState {
    object Idle : FarmerApplicantsUiState
    object Loading : FarmerApplicantsUiState
    data class Success(val applicants: List<JobApplication>) : FarmerApplicantsUiState
    data class Error(val message: String) : FarmerApplicantsUiState
    object Empty : FarmerApplicantsUiState
}

@HiltViewModel
class FarmerApplicantsViewModel @Inject constructor(
    private val applicationRepository: ApplicationRepository
) : ViewModel() {

    private val TAG = "FarmerApplicantsViewModel"

    private val _uiState = MutableStateFlow<FarmerApplicantsUiState>(FarmerApplicantsUiState.Idle)
    val uiState: StateFlow<FarmerApplicantsUiState> = _uiState.asStateFlow()

    private var currentJobId = ""

    fun loadApplicantsForJob(jobId: String) {
        if (jobId.isBlank() || jobId == currentJobId) return
        currentJobId = jobId
        _uiState.value = FarmerApplicantsUiState.Loading
        viewModelScope.launch {
            applicationRepository.getApplicationsForJob(jobId).collect { result ->
                result.onSuccess { list ->
                    if (list.isEmpty()) {
                        _uiState.value = FarmerApplicantsUiState.Empty
                    } else {
                        val sorted = list.sortedByDescending { it.appliedAt }
                        _uiState.value = FarmerApplicantsUiState.Success(sorted)
                    }
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load applicants for job: $jobId", error)
                    _uiState.value = FarmerApplicantsUiState.Error(error.message ?: "ಅರ್ಜಿದಾರರನ್ನು ಲೋಡ್ ಮಾಡಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ / Failed to load applicants.")
                }
            }
        }
    }

    fun acceptApplicant(applicationId: String, jobId: String) {
        viewModelScope.launch {
            applicationRepository.acceptApplication(applicationId, jobId).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "Successfully accepted applicant: $applicationId")
                }
                result.onFailure {
                    Log.e(TAG, "Failed to accept applicant: $applicationId", it)
                }
            }
        }
    }

    fun rejectApplicant(applicationId: String) {
        viewModelScope.launch {
            applicationRepository.rejectApplication(applicationId).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "Successfully rejected applicant: $applicationId")
                }
                result.onFailure {
                    Log.e(TAG, "Failed to reject applicant: $applicationId", it)
                }
            }
        }
    }
}
