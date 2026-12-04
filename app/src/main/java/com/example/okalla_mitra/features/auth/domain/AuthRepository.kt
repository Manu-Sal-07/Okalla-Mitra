package com.example.okalla_mitra.features.auth.domain

import android.app.Activity
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun getCurrentUser(): FirebaseUser?
    fun signOut()
    fun verifyOtp(verificationId: String, otpCode: String): Flow<Result<FirebaseUser>>
    fun signInWithCredential(credential: PhoneAuthCredential): Flow<Result<FirebaseUser>>
    fun sendOtp(
        phoneNumber: String,
        activity: Activity,
        callbacks: PhoneAuthProvider.OnVerificationStateChangedCallbacks
    )
}
