package com.okallamitra.app.features.jobs.ui

import com.okallamitra.app.i18n.tr
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.auth.domain.AuthRepository
import com.okallamitra.app.features.jobs.data.model.Job
import com.okallamitra.app.features.jobs.domain.JobRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface FarmerJobsUiState {
    object Loading : FarmerJobsUiState
    data class Success(val jobs: List<Job>) : FarmerJobsUiState
    data class Error(val message: String) : FarmerJobsUiState
    object Empty : FarmerJobsUiState
}

@HiltViewModel
class FarmerJobsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val jobRepository: JobRepository
) : ViewModel() {

    private val TAG = "FarmerJobsViewModel"

    private val _uiState = MutableStateFlow<FarmerJobsUiState>(FarmerJobsUiState.Loading)
    val uiState: StateFlow<FarmerJobsUiState> = _uiState.asStateFlow()

    init {
        loadFarmerJobs()
    }

    fun loadFarmerJobs() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        _uiState.value = FarmerJobsUiState.Loading
        viewModelScope.launch {
            jobRepository.getJobsByFarmer(uid).collect { result ->
                result.onSuccess { list ->
                    if (list.isEmpty()) {
                        _uiState.value = FarmerJobsUiState.Empty
                    } else {
                        // Sort by latest posted
                        val sorted = list.sortedByDescending { it.createdAt }
                        _uiState.value = FarmerJobsUiState.Success(sorted)
                    }
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load jobs for farmer: $uid", error)
                    _uiState.value = FarmerJobsUiState.Error(error.message ?: tr("ಕೆಲಸಗಳನ್ನು ಲೋಡ್ ಮಾಡಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ", "Failed to load jobs."))
                }
            }
        }
    }

    fun updateJobStatus(jobId: String, status: String) {
        viewModelScope.launch {
            jobRepository.updateJobStatus(jobId, status).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "Job status updated successfully: $jobId -> $status")
                }
                result.onFailure {
                    Log.e(TAG, "Failed to update status for job: $jobId", it)
                }
            }
        }
    }

    fun deleteJob(jobId: String) {
        viewModelScope.launch {
            jobRepository.deleteJob(jobId).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "Job deleted successfully: $jobId")
                }
                result.onFailure {
                    Log.e(TAG, "Failed to delete job: $jobId", it)
                }
            }
        }
    }
}
