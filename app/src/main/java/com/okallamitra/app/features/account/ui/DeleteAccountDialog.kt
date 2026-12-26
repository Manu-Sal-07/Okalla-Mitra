package com.okallamitra.app.features.account.ui

import com.okallamitra.app.i18n.tr
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

private val Danger = Color(0xFFC62828)

/**
 * Renders whatever step of account deletion the [viewModel] is in.
 * [onDeleted] runs once the account is gone (navigate to login).
 */
@Composable
fun DeleteAccountDialog(viewModel: DeleteAccountViewModel, onDeleted: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(state) {
        if (state == DeleteAccountState.Deleted) onDeleted()
    }

    when (val s = state) {
        DeleteAccountState.Hidden, DeleteAccountState.Deleted -> Unit

        DeleteAccountState.Checking, DeleteAccountState.SendingOtp, DeleteAccountState.Deleting -> AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            title = { Text(tr("ಖಾತೆ ಅಳಿಸಿ", "Delete account")) },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(16.dp))
                    Text(
                        when (s) {
                            DeleteAccountState.SendingOtp -> tr("OTP ಕಳುಹಿಸಲಾಗುತ್ತಿದೆ…", "Sending OTP…")
                            DeleteAccountState.Deleting -> tr("ಅಳಿಸಲಾಗುತ್ತಿದೆ…", "Deleting your data…")
                            else -> tr("ಪರಿಶೀಲಿಸಲಾಗುತ್ತಿದೆ…", "Checking…")
                        }
                    )
                }
            }
        )

        is DeleteAccountState.Blocked -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text(tr("ಈಗ ಅಳಿಸಲು ಸಾಧ್ಯವಿಲ್ಲ", "Can't delete yet")) },
            text = {
                Text(
                    tr(
                        "ನಿಮ್ಮ ${s.openContracts} ಒಪ್ಪಂದ(ಗಳು) ಇನ್ನೂ ಪೂರ್ಣಗೊಂಡಿಲ್ಲ. ಕೆಲಸ ಮತ್ತು ಪಾವತಿ ಮುಗಿಸಿದ ನಂತರ ಖಾತೆ ಅಳಿಸಿ.",
                        "You have ${s.openContracts} contract(s) still in progress. Finish the work and settle the payment " +
                            "(see the Contracts tab), then delete your account."
                    )
                )
            },
            confirmButton = { TextButton(onClick = viewModel::dismiss) { Text(tr("ಸರಿ", "OK")) } }
        )

        DeleteAccountState.Confirm -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text(tr("ಖಾತೆ ಶಾಶ್ವತವಾಗಿ ಅಳಿಸಬೇಕೆ?", "Delete your account permanently?")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("ಇವು ಅಳಿಸಲಾಗುತ್ತವೆ", "This deletes:"), fontWeight = FontWeight.Bold)
                    Text(tr("• ನಿಮ್ಮ ಲಾಗಿನ್ ಮತ್ತು ಪ್ರೊಫೈಲ್\n• ಕೆಲಸದ ಪೋಸ್ಟ್‌ಗಳು ಮತ್ತು ಅರ್ಜಿಗಳು\n• ಅಧಿಸೂಚನೆಗಳು\n• ನೀವು ಬರೆದ ವಿಮರ್ಶೆಗಳು", "• Your login and profile\n• Job posts and applications\n• Your alerts\n• Reviews you wrote"))
                    Text(
                        tr("ಪೂರ್ಣಗೊಂಡ ಒಪ್ಪಂದ ಮತ್ತು ಪಾವತಿ ದಾಖಲೆಗಳನ್ನು ಇನ್ನೊಬ್ಬ ಪಕ್ಷದವರಿಗಾಗಿ ಗರಿಷ್ಠ 3 ವರ್ಷ ಇಡಲಾಗುತ್ತದೆ. ಇತರರು ನಿಮ್ಮ ಬಗ್ಗೆ ಬರೆದ ವಿಮರ್ಶೆಗಳು ಉಳಿಯುತ್ತವೆ.", "Completed contract and payment records are kept for up to 3 years for the other party. Reviews others wrote about you stay."),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(tr("ಇದನ್ನು ರದ್ದುಗೊಳಿಸಲು ಸಾಧ್ಯವಿಲ್ಲ.", "This cannot be undone."), color = Danger, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { LegalLinks.open(context, LegalLinks.PRIVACY_POLICY) }) {
                        Text(tr("ಗೌಪ್ಯತಾ ನೀತಿ", "Privacy Policy"))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val activity = context.findActivity()
                    if (activity != null) viewModel.confirm(activity)
                }) { Text(tr("ಅಳಿಸಿ", "Delete"), color = Danger, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = viewModel::dismiss) { Text(tr("ರದ್ದು", "Cancel")) } }
        )

        is DeleteAccountState.EnterOtp -> {
            var code by remember(s) { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = viewModel::dismiss,
                title = { Text(tr("OTP ನಮೂದಿಸಿ", "Enter OTP")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("ದೃಢೀಕರಿಸಲು ${s.phone} ಗೆ ಕಳುಹಿಸಿದ OTP ನಮೂದಿಸಿ.", "To confirm it's you, enter the OTP sent to ${s.phone}."))
                        OutlinedTextField(
                            value = code,
                            onValueChange = { code = it.filter(Char::isDigit).take(6) },
                            label = { Text(tr("6-ಅಂಕಿಯ OTP", "6-digit OTP")) },
                            isError = s.error != null,
                            supportingText = { s.error?.let { Text(it) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.submitOtp(code) }, enabled = code.length == 6) {
                        Text(tr("ದೃಢೀಕರಿಸಿ ಮತ್ತು ಅಳಿಸಿ", "Confirm & delete"), color = Danger)
                    }
                },
                dismissButton = { TextButton(onClick = viewModel::dismiss) { Text(tr("ರದ್ದು", "Cancel")) } }
            )
        }

        is DeleteAccountState.Error -> AlertDialog(
            onDismissRequest = viewModel::dismiss,
            title = { Text(tr("ಖಾತೆ ಅಳಿಸಲಾಗಲಿಲ್ಲ", "Couldn't delete account")) },
            text = { Text(s.message) },
            confirmButton = { TextButton(onClick = viewModel::dismiss) { Text(tr("ಸರಿ", "OK")) } }
        )
    }
}

private fun Context.findActivity(): Activity? {
    var c: Context = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
