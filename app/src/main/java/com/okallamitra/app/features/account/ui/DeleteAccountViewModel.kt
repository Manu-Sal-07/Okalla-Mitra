package com.okallamitra.app.features.account.ui

import com.okallamitra.app.i18n.tr
import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import com.okallamitra.app.features.account.domain.AccountRepository
import com.okallamitra.app.features.auth.domain.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DeleteAccountState {
    object Hidden : DeleteAccountState
    object Checking : DeleteAccountState
    data class Blocked(val openContracts: Int) : DeleteAccountState
    object Confirm : DeleteAccountState
    object SendingOtp : DeleteAccountState
    data class EnterOtp(val phone: String, val error: String? = null) : DeleteAccountState
    object Deleting : DeleteAccountState
    object Deleted : DeleteAccountState
    data class Error(val message: String) : DeleteAccountState
}

@HiltViewModel
class DeleteAccountViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val TAG = "DeleteAccountViewModel"

    private val _state = MutableStateFlow<DeleteAccountState>(DeleteAccountState.Hidden)
    val state: StateFlow<DeleteAccountState> = _state.asStateFlow()

    private var verificationId: String? = null

    /** Step 1: user tapped "Delete my account". Refuse while a contract is still open. */
    fun start() {
        _state.value = DeleteAccountState.Checking
        viewModelScope.launch {
            runCatching { accountRepository.openContractCount() }
                .onSuccess { open ->
                    _state.value = if (open > 0) DeleteAccountState.Blocked(open) else DeleteAccountState.Confirm
                }
                .onFailure { fail(it) }
        }
    }

    fun dismiss() {
        if (_state.value != DeleteAccountState.Deleting) _state.value = DeleteAccountState.Hidden
    }

    /** Step 2: user confirmed. Re-verify by OTP only if Firebase would demand it. */
    fun confirm(activity: Activity) {
        if (accountRepository.needsRecentLogin()) sendOtp(activity) else performDelete()
    }

    private fun sendOtp(activity: Activity) {
        val phone = accountRepository.currentPhoneNumber()
        if (phone.isNullOrBlank()) {
            _state.value = DeleteAccountState.Error(tr("ಫೋನ್ ಸಂಖ್ಯೆ ಸಿಗಲಿಲ್ಲ. ಲಾಗ್ ಔಟ್ ಮಾಡಿ ಮತ್ತೆ ಲಾಗಿನ್ ಆಗಿ.", "Phone number not found. Please log out and log in again."))
            return
        }
        _state.value = DeleteAccountState.SendingOtp
        authRepository.sendOtp(phone, activity, object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                reauthThenDelete(credential)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                fail(e)
            }

            override fun onCodeSent(id: String, token: PhoneAuthProvider.ForceResendingToken) {
                verificationId = id
                _state.value = DeleteAccountState.EnterOtp(phone)
            }
        })
    }

    /** Step 3 (only when re-verification was needed): user typed the OTP. */
    fun submitOtp(code: String) {
        val id = verificationId ?: return
        reauthThenDelete(PhoneAuthProvider.getCredential(id, code.trim()))
    }

    private fun reauthThenDelete(credential: PhoneAuthCredential) {
        _state.value = DeleteAccountState.Deleting
        viewModelScope.launch {
            runCatching { accountRepository.reauthenticate(credential) }
                .onSuccess { performDelete() }
                .onFailure { e ->
                    val current = accountRepository.currentPhoneNumber().orEmpty()
                    if (e is FirebaseAuthInvalidCredentialsException) {
                        _state.value = DeleteAccountState.EnterOtp(current, tr("ತಪ್ಪಾದ OTP, ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ", "Wrong OTP, please try again"))
                    } else {
                        fail(e)
                    }
                }
        }
    }

    private fun performDelete() {
        _state.value = DeleteAccountState.Deleting
        viewModelScope.launch {
            runCatching { accountRepository.deleteAccount() }
                .onSuccess { _state.value = DeleteAccountState.Deleted }
                .onFailure { fail(it) }
        }
    }

    private fun fail(e: Throwable) {
        Log.e(TAG, "Account deletion failed", e)
        _state.value = DeleteAccountState.Error(
            when (e) {
                is FirebaseNetworkException -> tr("ಇಂಟರ್ನೆಟ್ ಇಲ್ಲ. ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.", "No internet. Please try again.")
                is FirebaseAuthRecentLoginRequiredException ->
                    tr("ದಯವಿಟ್ಟು ಲಾಗ್ ಔಟ್ ಮಾಡಿ ಮತ್ತೆ ಲಾಗಿನ್ ಆಗಿ, ನಂತರ ಪ್ರಯತ್ನಿಸಿ", "Please log out, log in again and retry.")
                else -> e.message ?: tr("ಏನೋ ತಪ್ಪಾಗಿದೆ", "Something went wrong. Please try again.")
            }
        )
    }
}
