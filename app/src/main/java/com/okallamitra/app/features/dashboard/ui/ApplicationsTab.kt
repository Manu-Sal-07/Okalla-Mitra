package com.okallamitra.app.features.dashboard.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.okallamitra.app.features.applications.data.model.JobApplication
import com.okallamitra.app.features.applications.ui.LabourerApplicationsUiState
import com.okallamitra.app.features.applications.ui.LabourerApplicationsViewModel
import com.okallamitra.app.i18n.AppLanguage
import com.okallamitra.app.i18n.label
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.*
import java.text.SimpleDateFormat

fun applicationTone(status: String): Tone = when (status) {
    JobApplication.STATUS_ACCEPTED -> Tone.Leaf
    JobApplication.STATUS_REJECTED -> Tone.Kumkum
    JobApplication.STATUS_PENDING -> Tone.Turmeric
    else -> Tone.Quiet
}

fun Context.dial(phone: String) = startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))

@Composable
fun LabourerApplicationsTab(viewModel: LabourerApplicationsViewModel, onFindJobs: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val dateFormatter = remember(AppLanguage.isKannada) { SimpleDateFormat("dd MMM", AppLanguage.locale) }
    var confirmWithdraw by remember { mutableStateOf<JobApplication?>(null) }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }
    confirmWithdraw?.let { app ->
        AlertDialog(
            onDismissRequest = { confirmWithdraw = null },
            title = { Text(tr("ಅರ್ಜಿ ಹಿಂಪಡೆಯಬೇಕೆ?", "Withdraw application?")) },
            text = { Text(tr("\"${app.jobTitle}\" ಕೆಲಸಕ್ಕೆ ನೀವು ಮತ್ತೆ ಅರ್ಜಿ ಹಾಕಲು ಸಾಧ್ಯವಿಲ್ಲ.", "You won't be able to apply to \"${app.jobTitle}\" again.")) },
            confirmButton = {
                TextButton(onClick = { viewModel.withdraw(app.applicationId); confirmWithdraw = null }) {
                    Text(tr("ಹಿಂಪಡೆಯಿರಿ", "Withdraw"), color = AlertRed)
                }
            },
            dismissButton = { TextButton(onClick = { confirmWithdraw = null }) { Text(tr("ರದ್ದು", "Cancel")) } }
        )
    }

    Column(Modifier.fillMaxSize()) {
        ScreenTitle(tr("ನನ್ನ ಅರ್ಜಿಗಳು", "My Applications"))
        StateFade(uiState, Modifier.weight(1f)) { state ->
            when (state) {
                is LabourerApplicationsUiState.Loading -> LoadingCards(3, Modifier.padding(horizontal = 20.dp))
                is LabourerApplicationsUiState.Empty -> EmptyState(
                    Icons.Rounded.AssignmentTurnedIn,
                    tr("ನೀವು ಇನ್ನೂ ಅರ್ಜಿ ಹಾಕಿಲ್ಲ", "You haven't applied yet"),
                    hint = tr("ಇಷ್ಟವಾದ ಕೆಲಸಕ್ಕೆ ಅರ್ಜಿ ಹಾಕಿ. ಉತ್ತರ ಇಲ್ಲಿ ಕಾಣಿಸುತ್ತದೆ.", "Apply to a job you like. The answer shows up here."),
                    action = { AppButton(tr("ಕೆಲಸ ಹುಡುಕಿ", "Find work"), onFindJobs) }
                )
                is LabourerApplicationsUiState.Error -> ErrorState(state.message)
                is LabourerApplicationsUiState.Success -> LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.applications, key = { it.applicationId }) { app ->
                        AppCard(Modifier.animateItem()) {
                            Column(Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Avatar(app.farmerName)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(app.jobTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(app.farmerName, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    StatusChip(label(app.status), applicationTone(app.status))
                                }
                                Spacer(Modifier.height(12.dp))
                                IconLine(
                                    Icons.Rounded.CalendarToday,
                                    tr("ಕೆಲಸ", "Work") + " ${app.jobDate?.let(dateFormatter::format) ?: "—"}, " +
                                        tr("ಅರ್ಜಿ", "applied") + " ${app.appliedAt?.let(dateFormatter::format) ?: "—"}"
                                )
                                if (app.status == JobApplication.STATUS_PENDING) {
                                    Spacer(Modifier.height(12.dp))
                                    AppButton(
                                        tr("ಅರ್ಜಿ ಹಿಂಪಡೆಯಿರಿ", "Withdraw application"), { confirmWithdraw = app },
                                        kind = ButtonKind.Danger, height = 46.dp, modifier = Modifier.fillMaxWidth(),
                                        enabled = viewModel.busyApplicationId == null,
                                        loading = viewModel.busyApplicationId == app.applicationId
                                    )
                                }
                                if (app.status == JobApplication.STATUS_ACCEPTED && app.farmerPhone.isNotBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    AppButton(
                                        tr("ರೈತರಿಗೆ ಕರೆ ಮಾಡಿ", "Call Farmer"), { context.dial(app.farmerPhone) },
                                        icon = Icons.Rounded.Phone, modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
