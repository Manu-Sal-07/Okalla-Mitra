package com.okallamitra.app.features.profile.ui

import com.okallamitra.app.i18n.tr
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.auth.domain.AuthRepository
import com.okallamitra.app.features.auth.domain.UserRepository
import com.okallamitra.app.features.profile.data.model.FarmerProfile
import com.okallamitra.app.features.profile.domain.FarmerRepository
import com.okallamitra.app.features.location.LocationService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface FarmerUiState {
    object Idle : FarmerUiState
    object Loading : FarmerUiState
    object Success : FarmerUiState
    data class Error(val message: String) : FarmerUiState
}

@HiltViewModel
class FarmerProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val farmerRepository: FarmerRepository,
    private val locationService: LocationService
) : ViewModel() {

    private val TAG = "FarmerProfileViewModel"

    private val _uiState = MutableStateFlow<FarmerUiState>(FarmerUiState.Idle)
    val uiState: StateFlow<FarmerUiState> = _uiState.asStateFlow()

    // Form inputs state variables
    var name by mutableStateOf("")
    var phone by mutableStateOf("")
    var district by mutableStateOf("")
    var taluk by mutableStateOf("")
    var village by mutableStateOf("")
    var farmSize by mutableStateOf("")
    var primaryCrop by mutableStateOf("")
    
    // GPS Coordinates
    var latitude by mutableStateOf(0.0)
    var longitude by mutableStateOf(0.0)
    var isLocationLoading by mutableStateOf(false)

    // Validation error state variables
    var nameError by mutableStateOf<String?>(null)
    var phoneError by mutableStateOf<String?>(null)
    var districtError by mutableStateOf<String?>(null)
    var talukError by mutableStateOf<String?>(null)
    var villageError by mutableStateOf<String?>(null)
    var farmSizeError by mutableStateOf<String?>(null)
    var primaryCropError by mutableStateOf<String?>(null)

    fun loadProfile() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        _uiState.value = FarmerUiState.Loading
        viewModelScope.launch {
            farmerRepository.getFarmerProfile(uid).collect { result ->
                result.onSuccess { profile ->
                    if (profile != null) {
                        name = profile.name
                        phone = profile.phone
                        district = profile.district
                        taluk = profile.taluk
                        village = profile.village
                        farmSize = profile.farmSize.toString().removeSuffix(".0")
                        primaryCrop = profile.primaryCrop
                        latitude = profile.latitude
                        longitude = profile.longitude
                    } else {
                        phone = authRepository.getCurrentUser()?.phoneNumber?.replace("+91", "") ?: ""
                    }
                    _uiState.value = FarmerUiState.Idle
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load farmer profile", error)
                    _uiState.value = FarmerUiState.Error(error.localizedMessage ?: tr("ಪ್ರೊಫೈಲ್ ಲೋಡ್ ಆಗಲಿಲ್ಲ", "Failed to load profile"))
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
            _uiState.value = FarmerUiState.Error(tr("ದಯವಿಟ್ಟು ಮತ್ತೆ ಲಾಗಿನ್ ಆಗಿ", "Please log in again"))
            return
        }

        _uiState.value = FarmerUiState.Loading
        val parsedFarmSize = farmSize.toDoubleOrNull() ?: 0.0
        val profile = FarmerProfile(
            uid = uid,
            name = name,
            phone = phone,
            district = district,
            taluk = taluk,
            village = village,
            farmSize = parsedFarmSize,
            primaryCrop = primaryCrop,
            latitude = latitude,
            longitude = longitude
        )

        viewModelScope.launch {
            farmerRepository.saveFarmerProfile(profile).collect { result ->
                result.onSuccess {
                    userRepository.updateProfileCompleted(uid, true).collect { userUpdateResult ->
                        userUpdateResult.onSuccess {
                            Log.d(TAG, "Farmer profile onboarding complete!")
                            _uiState.value = FarmerUiState.Success
                        }
                        userUpdateResult.onFailure { error ->
                            Log.e(TAG, "Failed to update user profile flag", error)
                            _uiState.value = FarmerUiState.Error(error.localizedMessage ?: tr("ಪ್ರೊಫೈಲ್ ಉಳಿಸಲಾಗಲಿಲ್ಲ", "Failed to complete onboarding"))
                        }
                    }
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to save farmer profile", error)
                    _uiState.value = FarmerUiState.Error(error.localizedMessage ?: tr("ಪ್ರೊಫೈಲ್ ಉಳಿಸಲಾಗಲಿಲ್ಲ", "Failed to save profile"))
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

        val size = farmSize.toDoubleOrNull()
        if (size == null || size <= 0) {
            farmSizeError = tr("ಸರಿಯಾದ ಸಂಖ್ಯೆಯನ್ನು ನಮೂದಿಸಿ (ಎಕರೆಗಳಲ್ಲಿ)", "Enter a valid farm size (in acres)")
            isValid = false
        } else {
            farmSizeError = null
        }

        if (primaryCrop.trim().isEmpty()) {
            primaryCropError = tr("ಮುಖ್ಯ ಬೆಳೆ ಅಗತ್ಯವಿದೆ", "Primary crop is required")
            isValid = false
        } else {
            primaryCropError = null
        }

        return isValid
    }
}
