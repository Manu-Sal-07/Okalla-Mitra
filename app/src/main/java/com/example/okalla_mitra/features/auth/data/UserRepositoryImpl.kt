package com.example.okalla_mitra.features.auth.data

import android.util.Log
import com.example.okalla_mitra.features.auth.data.model.UserProfile
import com.example.okalla_mitra.features.auth.domain.UserRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : UserRepository {

    private val TAG = "UserRepositoryImpl"

    override fun getUserProfile(uid: String): Flow<Result<UserProfile?>> = callbackFlow {
        Log.d(TAG, "Fetching user profile for UID: $uid")
        val docRef = firestore.collection("users").document(uid)
        docRef.get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val profile = document.toObject(UserProfile::class.java)
                    trySend(Result.success(profile))
                } else {
                    Log.d(TAG, "No user profile found for UID: $uid")
                    trySend(Result.success(null))
                }
                close()
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Error fetching user profile for UID: $uid", exception)
                trySend(Result.failure(exception))
                close()
            }
        awaitClose()
    }

    override fun createUserProfile(profile: UserProfile): Flow<Result<Unit>> = callbackFlow {
        val collectionPath = "users"
        val docId = profile.uid
        val docRef = firestore.collection(collectionPath).document(docId)
        // Transactional create-if-absent: never clobber an existing user (role, profileCompleted, fcmToken).
        firestore.runTransaction { tx ->
            if (!tx.get(docRef).exists()) tx.set(docRef, profile)
        }
            .addOnSuccessListener {
                Log.d(TAG, "STEP 1 SUCCESS: path=$collectionPath/$docId")
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener { exception ->
                if (exception is FirebaseFirestoreException) {
                    Log.e(TAG, "STEP 1 ERROR: FirebaseFirestoreException code=${exception.code.name} (${exception.code.value()}), message=${exception.message}", exception)
                } else {
                    Log.e(TAG, "STEP 1 ERROR: General exception message=${exception.message}", exception)
                }
                trySend(Result.failure(exception))
                close()
            }
        awaitClose()
    }

    override fun updateProfileCompleted(uid: String, completed: Boolean): Flow<Result<Unit>> = callbackFlow {
        val collectionPath = "users"
        val docId = uid
        Log.d(TAG, "STEP 3 - Attempting update to path: $collectionPath/$docId")
        Log.d(TAG, "STEP 3 PAYLOAD: profileCompleted=$completed")
        firestore.collection(collectionPath).document(docId)
            .update("profileCompleted", completed)
            .addOnSuccessListener {
                Log.d(TAG, "STEP 3 SUCCESS: path=$collectionPath/$docId")
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener { exception ->
                if (exception is FirebaseFirestoreException) {
                    Log.e(TAG, "STEP 3 ERROR: FirebaseFirestoreException code=${exception.code.name} (${exception.code.value()}), message=${exception.message}", exception)
                } else {
                    Log.e(TAG, "STEP 3 ERROR: General exception message=${exception.message}", exception)
                }
                trySend(Result.failure(exception))
                close()
            }
        awaitClose()
    }
}
