package com.okallamitra.app.features.jobs.ui

import com.okallamitra.app.i18n.label
import com.okallamitra.app.i18n.tr
import android.location.Location
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.auth.domain.AuthRepository
import com.okallamitra.app.features.jobs.data.model.Job
import com.okallamitra.app.features.jobs.data.model.VoiceJob
import com.okallamitra.app.features.jobs.domain.JobRepository
import com.okallamitra.app.features.location.LocationService
import com.okallamitra.app.features.profile.data.model.FarmerProfile
import com.okallamitra.app.features.profile.domain.FarmerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.*
import javax.inject.Inject

sealed interface CreateJobUiState {
    object Idle : CreateJobUiState
    object Loading : CreateJobUiState
    object Success : CreateJobUiState
    data class Error(val message: String) : CreateJobUiState
}

@HiltViewModel
class CreateJobViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val farmerRepository: FarmerRepository,
    private val jobRepository: JobRepository,
    private val locationService: LocationService
) : ViewModel() {

    private val TAG = "CreateJobViewModel"

    var farmerProfile by mutableStateOf<FarmerProfile?>(null)
        private set

    // Form Fields
    var title by mutableStateOf("")
    var category by mutableStateOf("")
    var description by mutableStateOf("")
    var wagePerDay by mutableStateOf("")
    var workersNeeded by mutableStateOf("")
    
    var district by mutableStateOf("")
    var taluk by mutableStateOf("")
    var village by mutableStateOf("")
    var latitude by mutableStateOf(0.0)
    var longitude by mutableStateOf(0.0)

    var jobDate by mutableStateOf<Date?>(null)
    var durationSelection by mutableStateOf("1 Day") // "1 Day", "2 Days", "3 Days", "5 Days", "1 Week", "Custom"
    var customDurationDays by mutableStateOf("")

    // Errors
    var titleError by mutableStateOf<String?>(null)
    var categoryError by mutableStateOf<String?>(null)
    var descriptionError by mutableStateOf<String?>(null)
    var wageError by mutableStateOf<String?>(null)
    var workersError by mutableStateOf<String?>(null)
    var locationError by mutableStateOf<String?>(null)
    var dateError by mutableStateOf<String?>(null)
    var durationError by mutableStateOf<String?>(null)

    var isLocationLoading by mutableStateOf(false)
        private set

    private val _uiState = MutableStateFlow<CreateJobUiState>(CreateJobUiState.Idle)
    val uiState: StateFlow<CreateJobUiState> = _uiState.asStateFlow()

    init {
        loadFarmerProfile()
    }

    fun loadFarmerProfile() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        viewModelScope.launch {
            farmerRepository.getFarmerProfile(uid).collect { result ->
                result.onSuccess { profile ->
                    farmerProfile = profile
                    if (profile != null) {
                        Log.d(TAG, "Loaded farmer profile: $profile")
                        // Default to farm location initially
                        useFarmLocation()
                    }
                }
            }
        }
    }

    fun useFarmLocation() {
        farmerProfile?.let {
            district = it.district
            taluk = it.taluk
            village = it.village
            latitude = it.latitude
            longitude = it.longitude
            locationError = null
            Log.d(TAG, "Auto-filled farm location: $village, $taluk, $district")
        }
    }

    fun useCurrentLocation() {
        isLocationLoading = true
        locationError = null
        viewModelScope.launch {
            val loc = locationService.getCurrentLocation()
            if (loc != null) {
                latitude = loc.latitude
                longitude = loc.longitude
                val addr = locationService.getAddressFromCoordinates(loc.latitude, loc.longitude)
                if (addr != null) {
                    village = addr.village
                    taluk = addr.taluk
                    district = addr.district
                } else {
                    locationError = tr("ಸ್ಥಳದ ವಿಳಾಸ ಪಡೆಯಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ", "Could not resolve address text.")
                }
            } else {
                locationError = tr("ಸ್ಥಳ ಪತ್ತೆ ಹಚ್ಚಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ", "Could not retrieve GPS coordinates.")
            }
            isLocationLoading = false
        }
    }

    /** Puts what the farmer said into the form. Things not said keep their current value. */
    fun fillFrom(job: VoiceJob) {
        job.category?.let { category = it; categoryError = null }
        job.workers?.let { workersNeeded = it.toString(); workersError = null }
        job.wage?.let { wagePerDay = it.toString(); wageError = null }
        job.date?.let(::voiceDate)?.let { jobDate = it; dateError = null }
        job.days?.let {
            val option = if (it == 1) "1 Day" else "$it Days"
            durationSelection = if (it in listOf(1, 2, 3, 5)) option else "Custom"
            customDurationDays = if (durationSelection == "Custom") it.toString() else ""
            durationError = null
        }
        val work = job.category?.let { if (it == "Other") tr("ಕೃಷಿ ಕೆಲಸ", "Farm work") else label(it) }
        (job.title ?: work.takeIf { title.isBlank() })?.let { title = it; titleError = null }
        (job.details ?: title.takeIf { description.isBlank() && it.isNotBlank() })?.let { description = it; descriptionError = null }
    }

    fun createJob() {
        if (!validateForm()) {
            return
        }

        val uid = authRepository.getCurrentUser()?.uid ?: ""
        val fName = farmerProfile?.name ?: "Farmer"
        val fPhone = farmerProfile?.phone ?: authRepository.getCurrentUser()?.phoneNumber ?: ""

        val finalDuration = if (durationSelection == "Custom") {
            customDurationDays.toIntOrNull() ?: 1
        } else {
            when (durationSelection) {
                "1 Day" -> 1
                "2 Days" -> 2
                "3 Days" -> 3
                "5 Days" -> 5
                "1 Week" -> 7
                else -> 1
            }
        }

        val job = Job(
            farmerId = uid,
            farmerName = fName,
            farmerPhone = fPhone,
            title = title.trim(),
            category = category.trim(),
            description = description.trim(),
            wagePerDay = wagePerDay.toDoubleOrNull() ?: 0.0,
            workersNeeded = workersNeeded.toIntOrNull() ?: 1,
            workersApplied = 0,
            district = district.trim(),
            taluk = taluk.trim(),
            village = village.trim(),
            latitude = latitude,
            longitude = longitude,
            jobDate = jobDate,
            durationDays = finalDuration,
            createdAt = Date(),
            updatedAt = Date(),
            status = Job.STATUS_OPEN
        )

        _uiState.value = CreateJobUiState.Loading
        viewModelScope.launch {
            jobRepository.createJob(job).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "Job created successfully!")
                    _uiState.value = CreateJobUiState.Success
                    resetForm()
                }
                result.onFailure {
                    Log.e(TAG, "Failed to create job", it)
                    _uiState.value = CreateJobUiState.Error(it.message ?: tr("ಕೆಲಸ ಪೋಸ್ಟ್ ಆಗಲಿಲ್ಲ. ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.", "Failed to post job. Please try again."))
                }
            }
        }
    }

    fun resetState() {
        _uiState.value = CreateJobUiState.Idle
    }

    private fun validateForm(): Boolean {
        var isValid = true

        if (title.isBlank()) {
            titleError = tr("ಕೆಲಸದ ಹೆಸರು ಅಗತ್ಯವಿದೆ", "Title is required")
            isValid = false
        } else {
            titleError = null
        }

        if (category.isBlank()) {
            categoryError = tr("ವರ್ಗವನ್ನು ಆಯ್ಕೆ ಮಾಡಿ", "Category is required")
            isValid = false
        } else {
            categoryError = null
        }

        if (description.isBlank()) {
            descriptionError = tr("ವಿವರಣೆ ಅಗತ್ಯವಿದೆ", "Description is required")
            isValid = false
        } else {
            descriptionError = null
        }

        val wage = wagePerDay.toDoubleOrNull()
        if (wage == null || wage <= 0) {
            wageError = tr("ಸರಿಯಾದ ದಿನಗೂಲಿ ದರ ನಮೂದಿಸಿ", "Enter a valid wage (> 0)")
            isValid = false
        } else {
            wageError = null
        }

        val workers = workersNeeded.toIntOrNull()
        if (workers == null || workers <= 0) {
            workersError = tr("ಕಾರ್ಮಿಕರ ಸಂಖ್ಯೆ ನಮೂದಿಸಿ", "Enter workers needed (> 0)")
            isValid = false
        } else {
            workersError = null
        }

        if (village.isBlank() || district.isBlank()) {
            locationError = tr("ಸ್ಥಳ ವಿವರಗಳು ಅಗತ್ಯವಿದೆ", "Location details are required")
            isValid = false
        } else {
            locationError = null
        }

        val date = jobDate
        if (date == null) {
            dateError = tr("ಕೆಲಸದ ದಿನಾಂಕ ಅಗತ್ಯವಿದೆ", "Job date is required")
            isValid = false
        } else {
            // Check for past dates (allow today)
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.time
            if (date.before(today)) {
                dateError = tr("ಹಳೆಯ ದಿನಾಂಕವನ್ನು ಆಯ್ಕೆ ಮಾಡಲು ಸಾಧ್ಯವಿಲ್ಲ", "Cannot select a past date")
                isValid = false
            } else {
                dateError = null
            }
        }

        if (durationSelection == "Custom") {
            val customDays = customDurationDays.toIntOrNull()
            if (customDays == null || customDays <= 0) {
                durationError = tr("ಸರಿಯಾದ ಅವಧಿ ನಮೂದಿಸಿ", "Enter a valid duration (> 0)")
                isValid = false
            } else {
                durationError = null
            }
        } else {
            durationError = null
        }

        return isValid
    }

    private fun resetForm() {
        title = ""
        category = ""
        description = ""
        wagePerDay = ""
        workersNeeded = ""
        jobDate = null
        durationSelection = "1 Day"
        customDurationDays = ""
        useFarmLocation()
    }
}
