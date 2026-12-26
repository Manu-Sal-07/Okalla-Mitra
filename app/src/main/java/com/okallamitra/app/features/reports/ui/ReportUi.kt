package com.okallamitra.app.features.reports.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.hilt.navigation.compose.hiltViewModel
import com.okallamitra.app.features.reports.data.model.Report
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.theme.TextSecondary

/** Opens a form that asks why, then sends the report. [text] says what is being reported. */
@Composable
fun ReportButton(
    targetType: String,
    targetId: String,
    text: String,
    modifier: Modifier = Modifier,
    viewModel: ReportViewModel = hiltViewModel()
) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }, modifier = modifier) { Text(text, color = TextSecondary) }
    if (!open) return

    val context = LocalContext.current
    var reason by remember { mutableStateOf<String?>(null) }
    var details by remember { mutableStateOf("") }
    val reasons = listOf(
        Report.REASON_FRAUD to tr("ಮೋಸ ಅಥವಾ ಮುಂಗಡ ಹಣ ಕೇಳುವುದು", "Fraud, or asking for money first"),
        Report.REASON_ABUSE to tr("ನಿಂದನೆ, ಬೆದರಿಕೆ ಅಥವಾ ಕಿರುಕುಳ", "Abuse, threats or harassment"),
        Report.REASON_FALSE_INFO to tr("ಸುಳ್ಳು ಅಥವಾ ತಪ್ಪು ಮಾಹಿತಿ", "False or wrong information"),
        Report.REASON_UNDERAGE to tr("18 ವರ್ಷಕ್ಕಿಂತ ಕಡಿಮೆ ವಯಸ್ಸಿನವರು", "Someone under 18"),
        Report.REASON_OTHER to tr("ಇತರೆ", "Something else")
    )
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(text) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(tr("ಏನು ಸಮಸ್ಯೆ? ನೀವು ವರದಿ ಮಾಡಿದ್ದು ಅವರಿಗೆ ತಿಳಿಸುವುದಿಲ್ಲ.", "What's wrong? We won't tell them you reported this."))
                reasons.forEach { (value, reasonText) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = reason == value, role = Role.RadioButton) { reason = value }
                            .minimumInteractiveComponentSize()
                    ) {
                        RadioButton(selected = reason == value, onClick = null)
                        Text(" $reasonText", modifier = Modifier.weight(1f))
                    }
                }
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(Report.MAX_DETAILS) },
                    label = { Text(tr("ವಿವರ (ಐಚ್ಛಿಕ)", "Details (optional)")) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = reason != null && !viewModel.isSending,
                onClick = {
                    viewModel.send(targetType, targetId, reason.orEmpty(), details) { ok ->
                        if (ok) open = false
                        val message = if (ok) tr("ವರದಿ ಮಾಡಲಾಗಿದೆ. ನಾವು ಪರಿಶೀಲಿಸುತ್ತೇವೆ.", "Reported. We will look into it.")
                        else tr("ವರದಿ ಕಳುಹಿಸಲಾಗಲಿಲ್ಲ. ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ.", "Couldn't send the report. Please try again.")
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
                }
            ) { Text(tr("ವರದಿ ಕಳುಹಿಸಿ", "Send report")) }
        },
        dismissButton = { TextButton(onClick = { open = false }) { Text(tr("ರದ್ದು", "Cancel")) } }
    )
}
