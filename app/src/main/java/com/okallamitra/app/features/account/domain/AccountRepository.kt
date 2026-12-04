package com.okallamitra.app.features.account.domain

import com.google.firebase.auth.PhoneAuthCredential

interface AccountRepository {
    /** Phone number of the signed-in user, e.g. "+919876543210" (null if signed out). */
    fun currentPhoneNumber(): String?

    /** True if Firebase will demand a fresh sign-in before deleting the login. */
    fun needsRecentLogin(): Boolean

    /** Re-confirm identity with a fresh OTP credential. */
    suspend fun reauthenticate(credential: PhoneAuthCredential)

    /** Contracts that are still in progress (work or payment not settled). */
    suspend fun openContractCount(): Int

    /** Deletes the user's data from Firestore, then the Firebase login itself. */
    suspend fun deleteAccount()
}
