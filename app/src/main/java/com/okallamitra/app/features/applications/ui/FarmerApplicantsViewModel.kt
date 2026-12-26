package com.okallamitra.app.features.applications.ui

import com.okallamitra.app.i18n.tr
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.applications.data.model.JobApplication
import com.okallamitra.app.features.applications.domain.ApplicationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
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
                    _uiState.value = FarmerApplicantsUiState.Error(error.message ?: tr("ಅರ್ಜಿದಾರರನ್ನು ಲೋಡ್ ಮಾಡಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ", "Failed to load applicants."))
                }
            }
        }
    }

    /** One-shot feedback for accept/reject (shown as a toast). */
    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    /** Application currently being accepted/rejected, so its buttons can be disabled. */
    var busyApplicationId by mutableStateOf<String?>(null)
        private set

    private fun runAction(applicationId: String, successMsg: String, action: () -> Flow<Result<Unit>>) {
        if (busyApplicationId != null) return
        busyApplicationId = applicationId
        viewModelScope.launch {
            val result = action().first()
            busyApplicationId = null
            result.onSuccess { _messages.tryEmit(successMsg) }
            result.onFailure {
                Log.e(TAG, "Applicant action failed: $applicationId", it)
                _messages.tryEmit(it.message ?: tr("ಏನೋ ತಪ್ಪಾಗಿದೆ", "Something went wrong. Please try again."))
            }
        }
    }

    fun acceptApplicant(applicationId: String, jobId: String) = runAction(
        applicationId, tr("ಅಂಗೀಕರಿಸಲಾಗಿದೆ. ಒಪ್ಪಂದ ರಚಿಸಲಾಗಿದೆ", "Accepted. A contract was created.")
    ) { applicationRepository.acceptApplication(applicationId, jobId) }

    fun rejectApplicant(applicationId: String) = runAction(
        applicationId, tr("ತಿರಸ್ಕರಿಸಲಾಗಿದೆ", "Application rejected")
    ) { applicationRepository.rejectApplication(applicationId) }
}
