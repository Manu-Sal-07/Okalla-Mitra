package com.example.okalla_mitra.features.auth.ui

import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.okalla_mitra.features.auth.data.model.UserProfile
import com.example.okalla_mitra.features.auth.domain.AuthRepository
import com.example.okalla_mitra.features.auth.domain.UserRepository
import com.google.firebase.FirebaseException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AuthState {
    object Idle : AuthState
    object Loading : AuthState
    data class OtpSent(val verificationId: String, val resendToken: PhoneAuthProvider.ForceResendingToken?) : AuthState
    data class Success(val isNewUser: Boolean, val profileCompleted: Boolean, val role: String) : AuthState
    data class Error(val message: String) : AuthState
}

sealed interface ProfileSaveState {
    object Idle : ProfileSaveState
    object Loading : ProfileSaveState
    object Success : ProfileSaveState
    data class Error(val message: String) : ProfileSaveState
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val TAG = "AuthViewModel"

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _profileSaveState = MutableStateFlow<ProfileSaveState>(ProfileSaveState.Idle)
    val profileSaveState: StateFlow<ProfileSaveState> = _profileSaveState.asStateFlow()

    var phoneNumber: String = ""
        private set

    private var verificationId: String? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null

    fun sendOtp(phone: String, activity: Activity) {
        phoneNumber = phone
        _authState.value = AuthState.Loading
        Log.d(TAG, "Requesting OTP for phone: $phone")

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Log.d(TAG, "onVerificationCompleted: Auto-verification completed or credential generated")
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.e(TAG, "onVerificationFailed: OTP send failed", e)
                _authState.value = AuthState.Error(e.localizedMessage ?: "OTP verification failed")
            }

            override fun onCodeSent(
                id: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                Log.d(TAG, "onCodeSent: verificationId = $id")
                verificationId = id
                resendToken = token
                _authState.value = AuthState.OtpSent(id, token)
            }
        }

        val fullPhoneNumber = if (phone.startsWith("+91")) phone else "+91$phone"
        authRepository.sendOtp(fullPhoneNumber, activity, callbacks)
    }

    fun verifyOtp(otpCode: String) {
        val id = verificationId
        if (id == null) {
            Log.e(TAG, "verifyOtp failed: Verification ID is null")
            _authState.value = AuthState.Error("Verification ID is missing. Please resend OTP.")
            return
        }

        _authState.value = AuthState.Loading
        Log.d(TAG, "Verifying OTP: $otpCode")

        viewModelScope.launch {
            authRepository.verifyOtp(id, otpCode).collect { result ->
                result.onSuccess { user ->
                    Log.d(TAG, "verifyOtp: Success. Checking Firestore profile for UID: ${user.uid}")
                    checkUserExists(user.uid)
                }
                result.onFailure { error ->
                    Log.e(TAG, "verifyOtp: Failure", error)
                    _authState.value = AuthState.Error(error.localizedMessage ?: "OTP verification failed")
                }
            }
        }
    }

    private fun checkUserExists(uid: String) {
        viewModelScope.launch {
            userRepository.getUserProfile(uid).collect { result ->
                result.onSuccess { profile ->
                    if (profile != null) {
                        Log.d(TAG, "checkUserExists: Profile found. completed = ${profile.profileCompleted}, role = ${profile.role}")
                        _authState.value = AuthState.Success(
                            isNewUser = false,
                            profileCompleted = profile.profileCompleted,
                            role = profile.role
                        )
                    } else {
                        Log.d(TAG, "checkUserExists: Profile does not exist, routing to Role Selection")
                        _authState.value = AuthState.Success(isNewUser = true, profileCompleted = false, role = "")
                    }
                }
                result.onFailure { error ->
                    Log.e(TAG, "checkUserExists: Failed to check user profile", error)
                    _authState.value = AuthState.Success(isNewUser = true, profileCompleted = false, role = "")
                }
            }
        }
    }

    fun checkSessionAndRoute(
        onNavigateToDashboard: () -> Unit,
        onNavigateToRoleSelection: () -> Unit,
        onNavigateToFarmerProfile: () -> Unit,
        onNavigateToLabourerProfile: () -> Unit,
        onNavigateToLogin: () -> Unit
    ) {
        val currentUser = authRepository.getCurrentUser()
        if (currentUser == null) {
            onNavigateToLogin()
            return
        }

        viewModelScope.launch {
            userRepository.getUserProfile(currentUser.uid).collect { result ->
                result.onSuccess { profile ->
                    if (profile != null) {
                        if (profile.profileCompleted) {
                            onNavigateToDashboard()
                        } else {
                            when (profile.role.lowercase()) {
                                "farmer" -> onNavigateToFarmerProfile()
                                "labourer" -> onNavigateToLabourerProfile()
                                else -> onNavigateToRoleSelection()
                            }
                        }
                    } else {
                        onNavigateToRoleSelection()
                    }
                }
                result.onFailure {
                    onNavigateToRoleSelection()
                }
            }
        }
    }

    fun saveUserProfile(role: String, language: String = "kn") {
        val currentUser = authRepository.getCurrentUser()
        if (currentUser == null) {
            Log.e(TAG, "saveUserProfile failed: Current authenticated user is null")
            _profileSaveState.value = ProfileSaveState.Error("User not authenticated")
            return
        }

        _profileSaveState.value = ProfileSaveState.Loading
        val profile = UserProfile(
            uid = currentUser.uid,
            phone = currentUser.phoneNumber ?: phoneNumber,
            role = role,
            language = language,
            createdAt = System.currentTimeMillis(),
            profileCompleted = false
        )

        Log.d(TAG, "Saving user profile to Firestore: $profile")
        viewModelScope.launch {
            userRepository.createUserProfile(profile).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "saveUserProfile: Success")
                    _profileSaveState.value = ProfileSaveState.Success
                }
                result.onFailure { error ->
                    Log.e(TAG, "saveUserProfile: Failure", error)
                    _profileSaveState.value = ProfileSaveState.Error(error.localizedMessage ?: "Failed to save profile")
                }
            }
        }
    }

    fun logout() {
        Log.d(TAG, "Logging out")
        authRepository.signOut()
        _authState.value = AuthState.Idle
        _profileSaveState.value = ProfileSaveState.Idle
    }
}
