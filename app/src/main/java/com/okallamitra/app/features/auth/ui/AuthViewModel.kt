package com.okallamitra.app.features.auth.ui

import com.okallamitra.app.i18n.tr
import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.okallamitra.app.features.auth.data.model.UserProfile
import com.okallamitra.app.features.auth.domain.AuthRepository
import com.okallamitra.app.features.auth.domain.UserRepository
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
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

/** Firebase's own messages are technical and English only. */
private fun authErrorText(error: Throwable, codeEntered: Boolean): String = when (error) {
    is FirebaseNetworkException -> tr("ಇಂಟರ್ನೆಟ್ ಇಲ್ಲ. ಪರಿಶೀಲಿಸಿ ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.", "No internet. Check it and try again.")
    is FirebaseTooManyRequestsException -> tr("ಹಲವು ಬಾರಿ ಪ್ರಯತ್ನಿಸಿದ್ದೀರಿ. ಸ್ವಲ್ಪ ಸಮಯದ ನಂತರ ಪ್ರಯತ್ನಿಸಿ.", "Too many tries. Please wait a while and try again.")
    is FirebaseAuthInvalidCredentialsException ->
        if (codeEntered) tr("ಕೋಡ್ ತಪ್ಪಾಗಿದೆ. ಮತ್ತೆ ನಮೂದಿಸಿ.", "That code is wrong. Please enter it again.")
        else tr("ಮೊಬೈಲ್ ಸಂಖ್ಯೆ ಸರಿಯಿಲ್ಲ", "That mobile number isn't valid")
    else -> error.localizedMessage ?: tr("OTP ಪರಿಶೀಲನೆ ವಿಫಲವಾಗಿದೆ", "OTP verification failed")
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

    /** Set when the splash screen can't load the signed-in user's profile (e.g. no network). */
    private val _sessionError = MutableStateFlow<String?>(null)
    val sessionError: StateFlow<String?> = _sessionError.asStateFlow()

    var phoneNumber: String = ""
        private set

    private var verificationId: String? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null

    fun sendOtp(phone: String, activity: Activity) {
        phoneNumber = phone
        _authState.value = AuthState.Loading

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                // Instant verification / SMS auto-retrieval: sign in directly, no manual code entry needed.
                signInWith(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.e(TAG, "onVerificationFailed: OTP send failed", e)
                _authState.value = AuthState.Error(authErrorText(e, codeEntered = false))
            }

            override fun onCodeSent(
                id: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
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
            _authState.value = AuthState.Error(tr("ದಯವಿಟ್ಟು OTP ಮರುಕಳುಹಿಸಿ.", "Verification ID is missing. Please resend OTP."))
            return
        }

        _authState.value = AuthState.Loading
        viewModelScope.launch {
            authRepository.verifyOtp(id, otpCode).collect { result ->
                result.onSuccess { user ->
                    Log.d(TAG, "verifyOtp: Success. Checking Firestore profile for UID: ${user.uid}")
                    checkUserExists(user.uid)
                }
                result.onFailure { error ->
                    Log.e(TAG, "verifyOtp: Failure", error)
                    _authState.value = AuthState.Error(authErrorText(error, codeEntered = true))
                }
            }
        }
    }

    private fun signInWith(credential: PhoneAuthCredential) {
        _authState.value = AuthState.Loading
        viewModelScope.launch {
            authRepository.signInWithCredential(credential).collect { result ->
                result.onSuccess { user -> checkUserExists(user.uid) }
                result.onFailure { error ->
                    Log.e(TAG, "Auto sign-in failed", error)
                    _authState.value = AuthState.Error(authErrorText(error, codeEntered = true))
                }
            }
        }
    }

    /** Fetch the user doc, retrying transient failures (rural networks are flaky). */
    private suspend fun fetchProfileWithRetry(uid: String, attempts: Int = 3): Result<UserProfile?> {
        var last: Result<UserProfile?> = Result.failure(IllegalStateException("not attempted"))
        repeat(attempts) { i ->
            last = userRepository.getUserProfile(uid).first()
            if (last.isSuccess) return last
            delay(1000L * (i + 1))
        }
        return last
    }

    private fun checkUserExists(uid: String) {
        viewModelScope.launch {
            fetchProfileWithRetry(uid).let { result ->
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
                    // Do NOT treat this as a new user: that previously led to overwriting real profiles.
                    Log.e(TAG, "checkUserExists: Failed to check user profile", error)
                    _authState.value = AuthState.Error(tr("ಪ್ರೊಫೈಲ್ ಲೋಡ್ ಆಗಲಿಲ್ಲ. ಇಂಟರ್ನೆಟ್ ಪರಿಶೀಲಿಸಿ", "Couldn't load your profile. Check your internet and try again."))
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

        _sessionError.value = null
        viewModelScope.launch {
            fetchProfileWithRetry(currentUser.uid).let { result ->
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
                    // Stay on splash with a Retry button instead of routing to role selection.
                    _sessionError.value = tr("ಸಂಪರ್ಕ ವಿಫಲವಾಗಿದೆ. ಇಂಟರ್ನೆಟ್ ಪರಿಶೀಲಿಸಿ.", "Couldn't connect. Check your internet.")
                }
            }
        }
    }

    fun saveUserProfile(role: String, language: String = "kn") {
        val currentUser = authRepository.getCurrentUser()
        if (currentUser == null) {
            Log.e(TAG, "saveUserProfile failed: Current authenticated user is null")
            _profileSaveState.value = ProfileSaveState.Error(tr("ದಯವಿಟ್ಟು ಮತ್ತೆ ಲಾಗಿನ್ ಆಗಿ", "Please log in again"))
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

        viewModelScope.launch {
            userRepository.createUserProfile(profile).collect { result ->
                result.onSuccess {
                    Log.d(TAG, "saveUserProfile: Success")
                    _profileSaveState.value = ProfileSaveState.Success
                }
                result.onFailure { error ->
                    Log.e(TAG, "saveUserProfile: Failure", error)
                    _profileSaveState.value = ProfileSaveState.Error(error.localizedMessage ?: tr("ಪ್ರೊಫೈಲ್ ಉಳಿಸಲಾಗಲಿಲ್ಲ", "Failed to save profile"))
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
