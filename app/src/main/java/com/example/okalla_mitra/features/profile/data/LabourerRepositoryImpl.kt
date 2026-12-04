package com.example.okalla_mitra.features.profile.data

import android.util.Log
import com.example.okalla_mitra.features.profile.data.model.LabourerProfile
import com.example.okalla_mitra.features.profile.domain.LabourerRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

class LabourerRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : LabourerRepository {

    private val TAG = "LabourerRepositoryImpl"

    override fun getLabourerProfile(uid: String): Flow<Result<LabourerProfile?>> = callbackFlow {
        Log.d(TAG, "Fetching labourer profile for UID: $uid")
        firestore.collection("labourers").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val profile = document.toObject(LabourerProfile::class.java)
                    Log.d(TAG, "Labourer profile found: $profile")
                    trySend(Result.success(profile))
                } else {
                    Log.d(TAG, "No labourer profile found for UID: $uid")
                    trySend(Result.success(null))
                }
                close()
            }
            .addOnFailureListener { exception ->
                Log.e(TAG, "Error fetching labourer profile for UID: $uid", exception)
                trySend(Result.failure(exception))
                close()
            }
        awaitClose()
    }

    override fun saveLabourerProfile(profile: LabourerProfile): Flow<Result<Unit>> = callbackFlow {
        val collectionPath = "labourers"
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
