package com.example.okalla_mitra.features.auth.data

import android.app.Activity
import android.util.Log
import com.example.okalla_mitra.features.auth.domain.AuthRepository
import com.google.firebase.auth.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : AuthRepository {

    private val TAG = "AuthRepositoryImpl"

    override fun getCurrentUser(): FirebaseUser? = firebaseAuth.currentUser

    override fun signOut() {
        Log.d(TAG, "Signing out user: ${firebaseAuth.currentUser?.uid}")
        firebaseAuth.signOut()
    }

    override fun verifyOtp(verificationId: String, otpCode: String): Flow<Result<FirebaseUser>> = callbackFlow {
        val credential = PhoneAuthProvider.getCredential(verificationId, otpCode)
        firebaseAuth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val user = task.result?.user
                    if (user != null) {
                        Log.d(TAG, "OTP verification successful for UID: ${user.uid}")
                        trySend(Result.success(user))
                    } else {
                        Log.e(TAG, "OTP verification succeeded but FirebaseUser is null")
                        trySend(Result.failure(Exception("User is null")))
                    }
                } else {
                    val exception = task.exception ?: Exception("Verification failed")
                    Log.e(TAG, "OTP verification failed", exception)
                    trySend(Result.failure(exception))
                }
                close()
            }
        awaitClose()
    }

    override fun sendOtp(
        phoneNumber: String,
        activity: Activity,
        callbacks: PhoneAuthProvider.OnVerificationStateChangedCallbacks
    ) {
        Log.d(TAG, "Sending OTP to phone number: $phoneNumber")
        val options = PhoneAuthOptions.newBuilder(firebaseAuth)
            .setPhoneNumber(phoneNumber)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }
}
