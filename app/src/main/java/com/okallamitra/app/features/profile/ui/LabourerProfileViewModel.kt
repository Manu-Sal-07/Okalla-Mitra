package com.okallamitra.app.features.profile.ui

import com.okallamitra.app.i18n.tr
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.auth.domain.AuthRepository
import com.okallamitra.app.features.auth.domain.UserRepository
import com.okallamitra.app.features.profile.data.model.LabourerProfile
import com.okallamitra.app.features.profile.domain.LabourerRepository
import com.okallamitra.app.features.location.LocationService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface LabourerUiState {
    object Idle : LabourerUiState
    object Loading : LabourerUiState
    object Success : LabourerUiState
    data class Error(val message: String) : LabourerUiState
}

@HiltViewModel
class LabourerProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val labourerRepository: LabourerRepository,
    private val locationService: LocationService
) : ViewModel() {

    private val TAG = "LabourerProfileViewModel"

    private val _uiState = MutableStateFlow<LabourerUiState>(LabourerUiState.Idle)
    val uiState: StateFlow<LabourerUiState> = _uiState.asStateFlow()

    // Form inputs state variables
    var name by mutableStateOf("")
    var phone by mutableStateOf("")
    var age by mutableStateOf("")
    var gender by mutableStateOf("Male")
    var district by mutableStateOf("")
    var taluk by mutableStateOf("")
    var village by mutableStateOf("")
    val selectedSkills = mutableStateListOf<String>()
    var expectedWage by mutableStateOf("")
    var experience by mutableStateOf("")
    var upiId by mutableStateOf("")
    var isAvailable by mutableStateOf(true)
    
    // GPS Coordinates
    var latitude by mutableStateOf(0.0)
    var longitude by mutableStateOf(0.0)
    var isLocationLoading by mutableStateOf(false)

    // Validation error state variables
    var nameError by mutableStateOf<String?>(null)
    var phoneError by mutableStateOf<String?>(null)
    var ageError by mutableStateOf<String?>(null)
    var districtError by mutableStateOf<String?>(null)
    var talukError by mutableStateOf<String?>(null)
    var villageError by mutableStateOf<String?>(null)
    var skillsError by mutableStateOf<String?>(null)
    var expectedWageError by mutableStateOf<String?>(null)
    var experienceError by mutableStateOf<String?>(null)
    var upiIdError by mutableStateOf<String?>(null)

    // Available skills preset
    val availableSkills = listOf(
        "ಕಟಾವು / Harvesting",
        "ನಾಟಿ / Planting",
        "ಕಳೆ ಕೀಳುವುದು / Weeding",
        "ಉಳುಮೆ / Ploughing",
        "ಕೀಟನಾಶಕ ಸಿಂಪಡಣೆ / Pesticide Spraying",
        "ತೆಂಗು ಹತ್ತುವುದು / Coconut Climbing",
        "ಪ್ಯಾಕಿಂಗ್ / Packing & Loading",
        "ನೀರಾವರಿ ಕೆಲಸ / Irrigation Management"
    )

    fun toggleSkill(skill: String) {
        if (selectedSkills.contains(skill)) {
            selectedSkills.remove(skill)
        } else {
            selectedSkills.add(skill)
        }
        skillsError = null
    }

    fun loadProfile() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        _uiState.value = LabourerUiState.Loading
        viewModelScope.launch {
            labourerRepository.getLabourerProfile(uid).collect { result ->
                result.onSuccess { profile ->
                    if (profile != null) {
                        name = profile.name
                        phone = profile.phone
                        age = profile.age.toString()
                        gender = profile.gender
                        district = profile.district
                        taluk = profile.taluk
                        village = profile.village
                        selectedSkills.clear()
                        selectedSkills.addAll(profile.skills)
                        expectedWage = profile.expectedWage.toString().removeSuffix(".0")
                        experience = profile.experience.toString()
                        upiId = profile.upiId
                        isAvailable = profile.isAvailable
                        latitude = profile.latitude
                        longitude = profile.longitude
                    } else {
                        phone = authRepository.getCurrentUser()?.phoneNumber?.replace("+91", "") ?: ""
                    }
                    _uiState.value = LabourerUiState.Idle
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load labourer profile", error)
                    _uiState.value = LabourerUiState.Error(error.localizedMessage ?: tr("ಪ್ರೊಫೈಲ್ ಲೋಡ್ ಆಗಲಿಲ್ಲ", "Failed to load profile"))
                }
            }
        }
    }

    fun detectLocation() {
        isLocationLoading = true
        viewModelScope.launch {
            try {
                val loc = locationService.getCurrentLocation()
                if (loc != null) {
                    latitude = loc.latitude
                    longitude = loc.longitude
                    val addr = locationService.getAddressFromCoordinates(loc.latitude, loc.longitude)
                    if (addr != null) {
                        village = addr.village
                        taluk = addr.taluk
                        district = addr.district
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in detectLocation", e)
            } finally {
                isLocationLoading = false
            }
        }
    }

    fun saveProfile() {
        if (!validateInputs()) return

        val uid = authRepository.getCurrentUser()?.uid
        if (uid == null) {
            _uiState.value = LabourerUiState.Error(tr("ದಯವಿಟ್ಟು ಮತ್ತೆ ಲಾಗಿನ್ ಆಗಿ", "Please log in again"))
            return
        }

        _uiState.value = LabourerUiState.Loading
        val parsedAge = age.toIntOrNull() ?: 0
        val parsedWage = expectedWage.toDoubleOrNull() ?: 0.0
        val parsedExperience = experience.toIntOrNull() ?: 0
        val profile = LabourerProfile(
            uid = uid,
            name = name,
            phone = phone,
            age = parsedAge,
            gender = gender,
            district = district,
            taluk = taluk,
            village = village,
            skills = selectedSkills.toList(),
            expectedWage = parsedWage,
            experience = parsedExperience,
            upiId = upiId.trim(),
            isAvailable = isAvailable,
            latitude = latitude,
            longitude = longitude
        )

        viewModelScope.launch {
            labourerRepository.saveLabourerProfile(profile).collect { result ->
                result.onSuccess {
                    userRepository.updateProfileCompleted(uid, true).collect { userUpdateResult ->
                        userUpdateResult.onSuccess {
                            Log.d(TAG, "Labourer profile onboarding complete!")
                            _uiState.value = LabourerUiState.Success
                        }
                        userUpdateResult.onFailure { error ->
                            Log.e(TAG, "Failed to update user profile flag", error)
                            _uiState.value = LabourerUiState.Error(error.localizedMessage ?: tr("ಪ್ರೊಫೈಲ್ ಉಳಿಸಲಾಗಲಿಲ್ಲ", "Failed to complete onboarding"))
                        }
                    }
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to save labourer profile", error)
                    _uiState.value = LabourerUiState.Error(error.localizedMessage ?: tr("ಪ್ರೊಫೈಲ್ ಉಳಿಸಲಾಗಲಿಲ್ಲ", "Failed to save profile"))
                }
            }
        }
    }

    private fun validateInputs(): Boolean {
        var isValid = true

        if (name.trim().isEmpty()) {
            nameError = tr("ಹೆಸರು ಅಗತ್ಯವಿದೆ", "Name is required")
            isValid = false
        } else {
            nameError = null
        }

        if (phone.length != 10 || !phone.all { it.isDigit() }) {
            phoneError = tr("ಸರಿಯಾದ 10-ಅಂಕಿಯ ಮೊಬೈಲ್ ಸಂಖ್ಯೆ ನಮೂದಿಸಿ", "Enter a valid 10-digit number")
            isValid = false
        } else {
            phoneError = null
        }

        val ageInt = age.toIntOrNull()
        if (ageInt == null || ageInt < 18 || ageInt > 100) {
            ageError = tr("ಸರಿಯಾದ ವಯಸ್ಸನ್ನು ನಮೂದಿಸಿ (18+)", "Enter a valid age (18+)")
            isValid = false
        } else {
            ageError = null
        }

        if (district.trim().isEmpty()) {
            districtError = tr("ಜಿಲ್ಲೆ ಅಗತ್ಯವಿದೆ", "District is required")
            isValid = false
        } else {
            districtError = null
        }

        if (taluk.trim().isEmpty()) {
            talukError = tr("ತಾಲ್ಲೂಕು ಅಗತ್ಯವಿದೆ", "Taluk is required")
            isValid = false
        } else {
            talukError = null
        }

        if (village.trim().isEmpty()) {
            villageError = tr("ಗ್ರಾಮ ಅಗತ್ಯವಿದೆ", "Village is required")
            isValid = false
        } else {
            villageError = null
        }

        if (selectedSkills.isEmpty()) {
            skillsError = tr("ಕನಿಷ್ಠ ಒಂದು ಕೌಶಲ್ಯವನ್ನು ಆಯ್ಕೆಮಾಡಿ", "Select at least one skill")
            isValid = false
        } else {
            skillsError = null
        }

        val wage = expectedWage.toDoubleOrNull()
        if (wage == null || wage <= 0) {
            expectedWageError = tr("ಸರಿಯಾದ ಮೊತ್ತ ನಮೂದಿಸಿ", "Enter a valid wage amount")
            isValid = false
        } else {
            expectedWageError = null
        }

        // UPI ID is optional, but if given it must look like name@bank
        if (upiId.isNotBlank() && !Regex("^[A-Za-z0-9._-]{2,256}@[A-Za-z][A-Za-z0-9]{1,64}$").matches(upiId.trim())) {
            upiIdError = tr("ಸರಿಯಾದ UPI ID ನಮೂದಿಸಿ (ಉದಾ: name@ybl)", "Enter a valid UPI ID (e.g. name@ybl)")
            isValid = false
        } else {
            upiIdError = null
        }

        val exp = experience.toIntOrNull()
        if (exp == null || exp < 0) {
            experienceError = tr("ಅನುಭವ ನಮೂದಿಸಿ", "Enter valid years of experience")
            isValid = false
        } else {
            experienceError = null
        }

        return isValid
    }
}
