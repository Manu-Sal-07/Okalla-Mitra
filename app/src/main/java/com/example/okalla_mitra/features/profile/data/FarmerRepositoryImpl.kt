package com.example.okalla_mitra.features.profile.data

import android.util.Log
import com.example.okalla_mitra.features.profile.data.model.FarmerProfile
import com.example.okalla_mitra.features.profile.domain.FarmerRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

class FarmerRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : FarmerRepository {

    private val TAG = "FarmerRepositoryImpl"

    override fun getFarmerProfile(uid: String): Flow<Result<FarmerProfile?>> = callbackFlow {
        Log.d(TAG, "Fetching farmer profile for UID: $uid")
        firestore.collection("farmers").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val profile = document.toObject(FarmerProfile::class.java)
                    Log.d(TAG, "Farmer profile found: $profile")
                    trySend(Result.success(profile))
                } else {
                    Log.d(TAG, "No farmer profile found for UID: $uid")
                    trySend(Result.success(null))
                }
                close()
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Error fetching farmer profile for UID: $uid", exception)
                trySend(Result.failure(exception))
                close()
            }
        awaitClose()
    }

    override fun saveFarmerProfile(profile: FarmerProfile): Flow<Result<Unit>> = callbackFlow {
        val collectionPath = "farmers"
        val docId = profile.uid
        Log.d(TAG, "STEP 2 - Attempting write to path: $collectionPath/$docId")
        Log.d(TAG, "STEP 2 PAYLOAD: $profile")
        firestore.collection(collectionPath).document(docId).set(profile)
            .addOnSuccessListener {
                Log.d(TAG, "STEP 2 SUCCESS: path=$collectionPath/$docId")
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener { exception ->
                if (exception is FirebaseFirestoreException) {
                    Log.e(TAG, "STEP 2 ERROR: FirebaseFirestoreException code=${exception.code.name} (${exception.code.value()}), message=${exception.message}", exception)
                } else {
                    Log.e(TAG, "STEP 2 ERROR: General exception message=${exception.message}", exception)
                }
                trySend(Result.failure(exception))
                close()
            }
        awaitClose()
    }
}
