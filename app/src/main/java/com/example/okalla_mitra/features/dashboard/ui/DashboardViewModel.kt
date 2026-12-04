package com.example.okalla_mitra.features.dashboard.ui

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.okalla_mitra.features.auth.data.model.UserProfile
import com.example.okalla_mitra.features.auth.domain.AuthRepository
import com.example.okalla_mitra.features.auth.domain.UserRepository
import com.example.okalla_mitra.features.notifications.fcm.FcmTokenManager
import com.example.okalla_mitra.features.profile.data.model.FarmerProfile
import com.example.okalla_mitra.features.profile.domain.FarmerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository,
    private val farmerRepository: FarmerRepository,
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

    fun onLogout() {
        fcmTokenManager.removeToken()
    }
}
