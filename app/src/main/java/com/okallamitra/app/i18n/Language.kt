package com.okallamitra.app.i18n

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/** The app's language (Kannada unless the user switches). Compose state, so a switch redraws every screen. */
object AppLanguage {
    private const val PREFS = "settings"
    private const val KEY = "language"

    var isKannada by mutableStateOf(true)
        private set

    /** For date formatting. */
    val locale: Locale get() = Locale.forLanguageTag(if (isKannada) "kn-IN" else "en-IN")

    fun load(context: Context) {
        isKannada = prefs(context).getString(KEY, "kn") == "kn"
    }

    fun toggle(context: Context) {
        isKannada = !isKannada
        prefs(context).edit().putString(KEY, if (isKannada) "kn" else "en").apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

// shortcut: both languages sit side by side in code; move to strings.xml when a third language is added.
fun tr(kn: String, en: String): String = if (AppLanguage.isKannada) kn else en

/**
 * Picks one half of text saved in Firestore as "ಕನ್ನಡ / English" (alerts, skills), which stays bilingual
 * because the reader's language isn't known when it is written. Names and job titles appear in both
 * halves, so the middle " / " is the divider even if a title contains one itself.
 */
fun trSaved(text: String): String {
    val parts = text.split(" / ")
    if (parts.size % 2 != 0) return text
    val half = parts.size / 2
    return tr(parts.take(half).joinToString(" / "), parts.drop(half).joinToString(" / "))
}

/** Display text for fixed English values the app stores or compares (statuses, categories, options). */
fun label(value: String): String = if (AppLanguage.isKannada) KANNADA_LABELS[value] ?: value else englishLabel(value)

/** Stored statuses are in capitals ("PAYMENT_PENDING"); people get plain words. */
internal fun englishLabel(value: String): String = when (value) {
    "UPI" -> value
    "COMPLETION_REQUESTED" -> "Awaiting approval"
    "PAYMENT_PENDING" -> "Payment due"
    "MARKED_PAID" -> "Paid"
    "DISPUTED" -> "Not received"
    "RAZORPAY_TEST" -> "Online test"
    value.uppercase() -> value.lowercase().replace('_', ' ').replaceFirstChar(Char::uppercase)
    else -> value
}

private val KANNADA_LABELS = mapOf(
    // Filters and job options
    "All" to "ಎಲ್ಲಾ", "Other" to "ಇತರ", "Custom" to "ಬೇರೆ",
    "Transplanting" to "ನಾಟಿ", "Harvesting" to "ಕಟಾವು", "Weeding" to "ಕಳೆ", "Spraying" to "ಸಿಂಪಡಣೆ",
    "5 km" to "5 ಕಿ.ಮೀ", "10 km" to "10 ಕಿ.ಮೀ", "25 km" to "25 ಕಿ.ಮೀ", "50 km" to "50 ಕಿ.ಮೀ",
    "1 Day" to "1 ದಿನ", "2 Days" to "2 ದಿನ", "3 Days" to "3 ದಿನ", "5 Days" to "5 ದಿನ",
    // Job, application, contract and payment statuses
    "OPEN" to "ತೆರೆದಿದೆ", "FILLED" to "ಭರ್ತಿಯಾಗಿದೆ", "EXPIRED" to "ಅವಧಿ ಮುಗಿದಿದೆ",
    "COMPLETED" to "ಪೂರ್ಣಗೊಂಡಿದೆ", "CANCELLED" to "ರದ್ದಾಗಿದೆ",
    "PENDING" to "ಬಾಕಿ ಇದೆ", "ACCEPTED" to "ಅಂಗೀಕೃತ", "REJECTED" to "ತಿರಸ್ಕೃತ", "WITHDRAWN" to "ಹಿಂಪಡೆಯಲಾಗಿದೆ",
    "ACTIVE" to "ಸಕ್ರಿಯ", "COMPLETION_REQUESTED" to "ಅನುಮೋದನೆ ಬಾಕಿ", "PAYMENT_PENDING" to "ಪಾವತಿ ಬಾಕಿ",
    "PAID" to "ಪಾವತಿಸಲಾಗಿದೆ", "MARKED_PAID" to "ಪಾವತಿ ದಾಖಲಾಗಿದೆ", "CONFIRMED" to "ದೃಢೀಕರಿಸಲಾಗಿದೆ",
    "DISPUTED" to "ಹಣ ಬಂದಿಲ್ಲ", "SUCCESS" to "ಯಶಸ್ವಿ", "FAILED" to "ವಿಫಲ", "CASH" to "ನಗದು", "RAZORPAY_TEST" to "ಆನ್‌ಲೈನ್ ಪರೀಕ್ಷೆ"
)

/** Shows the other language's own name, so people who can't read the current one can still find it. */
@Composable
fun LanguageToggle(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    val context = LocalContext.current
    TextButton(onClick = { AppLanguage.toggle(context) }, modifier = modifier) {
        Icon(Icons.Rounded.Language, contentDescription = null, tint = color)
        Text(" " + tr("English", "ಕನ್ನಡ"), color = color)
    }
}
