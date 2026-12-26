package com.okallamitra.app.features.dashboard.ui

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.auth.data.model.UserProfile
import com.okallamitra.app.features.auth.domain.AuthRepository
import com.okallamitra.app.features.auth.domain.UserRepository
import com.okallamitra.app.features.notifications.fcm.FcmTokenManager
import com.okallamitra.app.features.profile.data.model.FarmerProfile
import com.okallamitra.app.features.profile.domain.FarmerRepository
import com.okallamitra.app.features.profile.domain.LabourerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val farmerRepository: FarmerRepository,
    private val labourerRepository: LabourerRepository,
    private val fcmTokenManager: FcmTokenManager
) : ViewModel() {

    private val TAG = "DashboardViewModel"

    var userProfile by mutableStateOf<UserProfile?>(null)
        private set

    var farmerProfile by mutableStateOf<FarmerProfile?>(null)
        private set

    var isProfileLoading by mutableStateOf(false)
        private set

    init {
        // Register FCM token on dashboard initialization (user is authenticated at this point)
        fcmTokenManager.registerToken()
    }

    fun loadUserProfileAndData() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        isProfileLoading = true
        viewModelScope.launch {
            userRepository.getUserProfile(uid).collect { result ->
                result.onSuccess { profile ->
                    userProfile = profile
                    Log.d(TAG, "User profile loaded: $profile")
                    if (profile?.role?.lowercase() == "farmer") {
                        loadFarmerProfile(uid)
                    } else {
                        isProfileLoading = false
                        loadLabourerName(uid)
                    }
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load user profile", error)
                    isProfileLoading = false
                }
            }
        }
    }

    private fun loadFarmerProfile(uid: String) {
        viewModelScope.launch {
            farmerRepository.getFarmerProfile(uid).collect { result ->
                result.onSuccess { profile ->
                    farmerProfile = profile
                    Log.d(TAG, "Farmer profile loaded on dashboard: $profile")
                }
                result.onFailure { error ->
                    Log.e(TAG, "Failed to load farmer profile on dashboard", error)
                }
                isProfileLoading = false
            }
        }
    }

    /** Name shown in the Profile header (falls back to the phone number). */
    var labourerName by mutableStateOf<String?>(null)
        private set

    /** Reloads the name shown on the Profile tab, e.g. after the user edits their profile. */
    fun refreshDisplayName() {
        val uid = authRepository.getCurrentUser()?.uid ?: return
        if (userProfile?.role?.lowercase() == "farmer") loadFarmerProfile(uid) else loadLabourerName(uid)
    }

    private fun loadLabourerName(uid: String) {
        viewModelScope.launch {
            labourerRepository.getLabourerProfile(uid).collect { result ->
                result.onSuccess { labourerName = it?.name?.takeIf { n -> n.isNotBlank() } }
            }
        }
    }

    fun onLogout() {
        fcmTokenManager.removeToken()
    }
}
