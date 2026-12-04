package com.example.okalla_mitra.features.jobs.ui

import android.location.Location
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.okalla_mitra.features.applications.data.model.JobApplication
import com.example.okalla_mitra.features.applications.domain.ApplicationRepository
import com.example.okalla_mitra.features.auth.domain.AuthRepository
import com.example.okalla_mitra.features.jobs.data.model.Job
import com.example.okalla_mitra.features.jobs.domain.JobRepository
import com.example.okalla_mitra.features.location.LocationService
import com.example.okalla_mitra.features.profile.data.model.LabourerProfile
import com.example.okalla_mitra.features.profile.domain.LabourerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.util.Date
import javax.inject.Inject

sealed interface JobFeedUiState {
    object Loading : JobFeedUiState
    data class Success(val jobs: List<Job>) : JobFeedUiState
    data class Error(val message: String) : JobFeedUiState
    object Empty : JobFeedUiState
}

@HiltViewModel
class JobFeedViewModel @Inject constructor(
    val authRepository: AuthRepository,
    private val jobRepository: JobRepository,
    private val locationService: LocationService,
    private val applicationRepository: ApplicationRepository,
    private val labourerRepository: LabourerRepository
) : ViewModel() {

    private val TAG = "JobFeedViewModel"

    private val _uiState = MutableStateFlow<JobFeedUiState>(JobFeedUiState.Loading)
    val uiState: StateFlow<JobFeedUiState> = _uiState.asStateFlow()

    private var allJobsList = emptyList<Job>()

    // Filter properties
    var searchVal by mutableStateOf("")
    var selectedCategory by mutableStateOf("All")
    var selectedDistrict by mutableStateOf("All")
    var wageMinFilter by mutableStateOf("")
    var distanceMaxFilter by mutableStateOf("All")

    // Labourer location
    var currentLatitude by mutableStateOf(0.0)
    var currentLongitude by mutableStateOf(0.0)

    // Applied job status map for buttons
    var appliedJobIds by mutableStateOf<Set<String>>(emptySet())
        private set

    var labourerProfile by mutableStateOf<LabourerProfile?>(null)
        private set

    init {
        loadOpenJobs()
        requestLabourerLocation()
        loadAppliedJobs()
        loadLabourerProfile()
    }

    fun loadOpenJobs() {
        _uiState.value = JobFeedUiState.Loading
        viewModelScope.launch {
            jobRepository.getOpenJobs().collect { result ->
                result.onSuccess { list ->
                    allJobsList = list
                    applyFiltersAndSearch()
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load open jobs", error)
                    _uiState.value = JobFeedUiState.Error(error.message ?: "ಅಜ್ಞಾತ ದೋಷ ಸಂಭವಿಸಿದೆ / An unknown error occurred.")
                }
            }
        }
    }

    fun requestLabourerLocation() {
        viewModelScope.launch {
            val loc = locationService.getCurrentLocation()
            if (loc != null) {
                currentLatitude = loc.latitude
                currentLongitude = loc.longitude
                Log.d(TAG, "Labourer location resolved: $currentLatitude, $currentLongitude")
                applyFiltersAndSearch()
            }
        }
    }

    fun loadAppliedJobs() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        viewModelScope.launch {
            applicationRepository.getApplicationsForLabourer(uid).collect { result ->
                result.onSuccess { list ->
                    appliedJobIds = list.map { it.jobId }.toSet()
                }
            }
        }
    }

    private fun loadLabourerProfile() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        viewModelScope.launch {
            labourerRepository.getLabourerProfile(uid).collect { result ->
                result.onSuccess { profile ->
                    labourerProfile = profile
                }
            }
        }
    }

    fun applyForJob(job: Job, onResult: (Result<Unit>) -> Unit) {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        
        if (job.farmerId == uid) {
            onResult(Result.failure(Exception("ಸ್ವಂತ ಕೆಲಸಕ್ಕೆ ಅರ್ಜಿ ಸಲ್ಲಿಸಲು ಸಾಧ್ಯವಿಲ್ಲ / Cannot apply to own job")))
            return
        }

        if (appliedJobIds.contains(job.jobId)) {
            onResult(Result.failure(Exception("ಈಗಾಗಲೇ ಈ ಕೆಲಸಕ್ಕೆ ಅರ್ಜಿ ಸಲ್ಲಿಸಲಾಗಿದೆ / Already applied to this job")))
            return
        }

        val app = JobApplication(
            jobId = job.jobId,
            farmerId = job.farmerId,
            labourerId = uid,
            jobTitle = job.title,
            farmerName = job.farmerName,
            labourerName = labourerProfile?.name ?: "Labourer",
            // Phones power the "Call" buttons on both sides (were previously never set).
            farmerPhone = job.farmerPhone,
            labourerPhone = labourerProfile?.phone?.takeIf { it.isNotBlank() }
                ?: authRepository.getCurrentUser()?.phoneNumber.orEmpty(),
            jobDate = job.jobDate,
            status = JobApplication.STATUS_PENDING
        )

        viewModelScope.launch {
            applicationRepository.applyForJob(app).collect { result ->
                result.onSuccess {
                    appliedJobIds = appliedJobIds + job.jobId
                }
                onResult(result)
            }
        }
    }

    fun applyFiltersAndSearch() {
        viewModelScope.launch {
            val filtered = allJobsList.filter { job ->
                val matchesSearch = job.title.contains(searchVal, ignoreCase = true) ||
                        job.description.contains(searchVal, ignoreCase = true) ||
                        job.village.contains(searchVal, ignoreCase = true) ||
                        job.taluk.contains(searchVal, ignoreCase = true)

                val matchesCategory = selectedCategory == "All" || 
                        job.category.equals(selectedCategory, ignoreCase = true) ||
                        (selectedCategory.contains("Transplanting") && job.category.contains("transplanting", ignoreCase = true)) ||
                        (selectedCategory.contains("Harvesting") && job.category.contains("harvesting", ignoreCase = true))

                val matchesDistrict = selectedDistrict == "All" || 
                        job.district.equals(selectedDistrict, ignoreCase = true)

                val minWageVal = wageMinFilter.toDoubleOrNull() ?: 0.0
                val matchesWage = job.wagePerDay >= minWageVal

                val matchesDistance = if (distanceMaxFilter == "All" || currentLatitude == 0.0 || currentLongitude == 0.0) {
                    true
                } else {
                    val limit = when (distanceMaxFilter) {
                        "5 km" -> 5.0
                        "10 km" -> 10.0
                        "25 km" -> 25.0
                        "50 km" -> 50.0
                        else -> Double.MAX_VALUE
                    }
                    val distance = locationService.calculateDistance(
                        currentLatitude, currentLongitude,
                        job.latitude, job.longitude
                    )
                    distance <= limit
                }

                matchesSearch && matchesCategory && matchesDistrict && matchesWage && matchesDistance
            }

            if (filtered.isEmpty()) {
                _uiState.value = JobFeedUiState.Empty
            } else {
                _uiState.value = JobFeedUiState.Success(filtered)
            }
        }
    }

    fun calculateJobDistance(jobLat: Double, jobLon: Double): Double? {
        if (currentLatitude == 0.0 || currentLongitude == 0.0 || jobLat == 0.0 || jobLon == 0.0) {
            return null
        }
        return locationService.calculateDistance(currentLatitude, currentLongitude, jobLat, jobLon)
    }

    fun getDistrictsList(): List<String> {
        val list = allJobsList.map { it.district }.filter { it.isNotBlank() }.distinct().sorted()
        return listOf("All") + list
    }
}
