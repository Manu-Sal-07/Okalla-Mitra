package com.okallamitra.app.features.account.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/** Public pages served from Firebase Hosting (see /website and firebase.json). */
object LegalLinks {
    const val PRIVACY_POLICY = "https://okkala-mitra.web.app/privacy"
    const val DELETE_ACCOUNT = "https://okkala-mitra.web.app/delete-account"

    fun open(context: Context, url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: android.content.ActivityNotFoundException) {
            Toast.makeText(context, url, Toast.LENGTH_LONG).show()
        }
    }
}
