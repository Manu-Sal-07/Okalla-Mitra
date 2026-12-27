package com.okallamitra.app.features.dashboard.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.okallamitra.app.features.applications.data.model.JobApplication
import com.okallamitra.app.features.applications.ui.FarmerApplicantsUiState
import com.okallamitra.app.features.applications.ui.FarmerApplicantsViewModel
import com.okallamitra.app.features.blocks.ui.BlockButton
import com.okallamitra.app.features.blocks.ui.BlockViewModel
import com.okallamitra.app.features.jobs.data.model.Job
import com.okallamitra.app.features.jobs.ui.FarmerJobsUiState
import com.okallamitra.app.features.jobs.ui.FarmerJobsViewModel
import com.okallamitra.app.features.reports.data.model.Report
import com.okallamitra.app.features.reports.ui.ReportButton
import com.okallamitra.app.features.reviews.ui.RatingBadge
import com.okallamitra.app.i18n.AppLanguage
import com.okallamitra.app.i18n.label
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.*
import java.text.SimpleDateFormat

@Composable
fun FarmerJobsTab(
    userName: String?,
    viewModel: FarmerJobsViewModel,
    applicantsViewModel: FarmerApplicantsViewModel,
    onPostJob: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val dateFormatter = remember(AppLanguage.isKannada) { SimpleDateFormat("dd MMM", AppLanguage.locale) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var openJob by remember { mutableStateOf<Job?>(null) }

    Column(Modifier.fillMaxSize()) {
        SceneHeader(userName, tr("ನೀವು ಹಾಕಿದ ಕೆಲಸಗಳು", "Your job posts")) {
            Surface(shape = RoundedCornerShape(18.dp), color = SurfaceWhite, shadowElevation = 6.dp) {
                Segmented(
                    listOf(false to tr("ಸಕ್ರಿಯ", "Active"), true to tr("ಇತಿಹಾಸ", "History")),
                    showHistory, { showHistory = it }
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        val listState = rememberLazyListState()
        StateFade(uiState, Modifier.weight(1f)) { state ->
            when (state) {
                is FarmerJobsUiState.Loading -> LoadingCards(3, Modifier.padding(horizontal = 20.dp))
                is FarmerJobsUiState.Empty -> EmptyState(
                    Icons.Rounded.PostAdd,
                    tr("ಇನ್ನೂ ಕೆಲಸ ಹಾಕಿಲ್ಲ", "No jobs posted yet"),
                    hint = tr("ಕೆಲಸ ಹಾಕಿದರೆ ಹತ್ತಿರದ ಕಾರ್ಮಿಕರಿಗೆ ಕಾಣಿಸುತ್ತದೆ.", "Post a job and workers near you will see it."),
                    action = { AppButton(tr("ಕೆಲಸ ಹಾಕಿ", "Post a job"), onPostJob) }
                )
                is FarmerJobsUiState.Error -> ErrorState(state.message)
                is FarmerJobsUiState.Success -> {
                    val ended = listOf(Job.STATUS_COMPLETED, Job.STATUS_CANCELLED)
                    val jobs = state.jobs.filter { (it.status in ended) == showHistory }
                    if (jobs.isEmpty()) {
                        EmptyState(
                            Icons.Rounded.Inbox,
                            if (showHistory) tr("ಮುಗಿದ ಕೆಲಸಗಳಿಲ್ಲ", "No finished jobs") else tr("ಸಕ್ರಿಯ ಕೆಲಸಗಳಿಲ್ಲ", "No active jobs"),
                            action = if (showHistory) null else ({ AppButton(tr("ಕೆಲಸ ಹಾಕಿ", "Post a job"), onPostJob) })
                        )
                    } else LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(jobs, key = { it.jobId }) { job ->
                            FarmerJobCard(job, job.jobDate?.let(dateFormatter::format), viewModel, Modifier.animateItem()) { openJob = job }
                        }
                    }
                }
            }
        }
    }

    openJob?.let { job -> ApplicantsSheet(job, applicantsViewModel, onDismiss = { openJob = null }) }
}

@Composable
private fun FarmerJobCard(job: Job, date: String?, viewModel: FarmerJobsViewModel, modifier: Modifier, onOpen: () -> Unit) {
    val expired = job.status == Job.STATUS_OPEN && job.isExpired()
    val active = job.status == Job.STATUS_OPEN || job.status == Job.STATUS_FILLED
    var confirming by remember { mutableStateOf(false) }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(if (active) tr("ಕೆಲಸ ರದ್ದುಮಾಡಬೇಕೆ?", "Cancel this job?") else tr("ಪೋಸ್ಟ್ ಅಳಿಸಬೇಕೆ?", "Delete this post?")) },
            text = { Text(tr("\"${job.title}\": ಇದನ್ನು ಹಿಂತಿರುಗಿಸಲು ಸಾಧ್ಯವಿಲ್ಲ.", "\"${job.title}\": you can't undo this.")) },
            confirmButton = {
                TextButton(onClick = {
                    confirming = false
                    if (active) viewModel.updateJobStatus(job.jobId, Job.STATUS_CANCELLED) else viewModel.deleteJob(job.jobId)
                }) { Text(if (active) tr("ರದ್ದುಮಾಡಿ", "Cancel job") else tr("ಅಳಿಸಿ", "Delete"), color = AlertRed) }
            },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text(tr("ಬೇಡ", "Keep it")) } }
        )
    }
    AppCard(modifier, onClick = onOpen) {
        Column(Modifier.padding(16.dp)) {
            Row {
                IconTile(categoryIcon(job.category), categoryTone(job.category), size = 52.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(job.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        tr("${rupees(job.wagePerDay)} ದಿನಕ್ಕೆ", "${rupees(job.wagePerDay)} a day"),
                        style = MaterialTheme.typography.titleSmall, color = PrimaryGreen
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusChip(
                    // OPEN jobs whose date has passed are shown as expired (hidden from the labour feed).
                    label(if (expired) "EXPIRED" else job.status),
                    when {
                        expired || job.status == Job.STATUS_CANCELLED -> Tone.Quiet
                        job.status == Job.STATUS_FILLED -> Tone.Turmeric
                        job.status == Job.STATUS_COMPLETED -> Tone.Pond
                        else -> Tone.Leaf
                    }
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                IconLine(Icons.Rounded.LocationOn, job.village, Modifier.weight(1f, fill = false))
                if (date != null) IconLine(Icons.Rounded.CalendarToday, date)
            }
            Spacer(Modifier.height(14.dp))
            HiredBar(job.workersApplied, job.workersNeeded)
            Spacer(Modifier.height(14.dp))
            if (active) {
                AppButton(
                    tr("ಅರ್ಜಿದಾರರನ್ನು ನೋಡಿ", "See applicants"), onOpen, icon = Icons.Rounded.Groups,
                    height = 48.dp, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val next = if (job.status == Job.STATUS_OPEN) Job.STATUS_FILLED else Job.STATUS_COMPLETED
                    AppButton(
                        if (next == Job.STATUS_FILLED) tr("ಭರ್ತಿಯಾಗಿದೆ", "Mark filled") else tr("ಕೆಲಸ ಮುಗಿದಿದೆ", "Work is done"),
                        { viewModel.updateJobStatus(job.jobId, next) },
                        kind = ButtonKind.Soft, height = 46.dp, modifier = Modifier.weight(1f)
                    )
                    AppButton(
                        tr("ರದ್ದುಮಾಡಿ", "Cancel job"), { confirming = true },
                        kind = ButtonKind.Danger, height = 46.dp, modifier = Modifier.weight(1f)
                    )
                }
            } else {
                AppButton(
                    tr("ಪೋಸ್ಟ್ ಅಳಿಸಿ", "Delete post"), { confirming = true },
                    kind = ButtonKind.Danger, height = 46.dp, modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** How many of the needed workers are hired, as a bar that fills. */
@Composable
private fun HiredBar(hired: Int, needed: Int) {
    val share = animateFloatAsState(if (needed > 0) (hired.toFloat() / needed).coerceIn(0f, 1f) else 0f, tween(700, easing = Glide), label = "hired")
    Row(Modifier.fillMaxWidth()) {
        Text(tr("ನೇಮಕವಾದವರು", "Hired"), style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f))
        Text(tr("$needed ರಲ್ಲಿ $hired", "$hired of $needed"), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    }
    Spacer(Modifier.height(6.dp))
    Box(
        Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).drawBehind {
            drawRect(QuietTint)
            drawRoundRect(PaddyGreen, size = Size(size.width * share.value, size.height), cornerRadius = CornerRadius(size.height / 2))
        }
    )
}

@Composable
private fun ApplicantsSheet(job: Job, viewModel: FarmerApplicantsViewModel, onDismiss: () -> Unit) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val blockViewModel: BlockViewModel = hiltViewModel()
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }
    LaunchedEffect(job.jobId) { viewModel.loadApplicantsForJob(job.jobId) }

    AppSheet(onDismiss, scrolls = false) {
        Text(tr("ಅರ್ಜಿದಾರರು", "Applicants"), style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
        Text(job.title, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Spacer(Modifier.height(16.dp))
        // A minimum height, so the sheet doesn't jump when the list arrives.
        Box(Modifier.fillMaxWidth().heightIn(min = 260.dp)) {
            StateFade(uiState) { state ->
                when (state) {
                    is FarmerApplicantsUiState.Error -> Text(state.message, color = AlertRed)
                    is FarmerApplicantsUiState.Success -> {
                        // Hired workers stay listed after a block: that contract still has to be settled.
                        val applicants = state.applicants.filter {
                            it.status == JobApplication.STATUS_ACCEPTED || !blockViewModel.isBlocked(it.labourerId)
                        }
                        if (applicants.isEmpty()) NoApplicants()
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(applicants, key = { it.applicationId }) { app -> ApplicantCard(app, viewModel, Modifier.animateItem()) }
                        }
                    }
                    is FarmerApplicantsUiState.Empty -> NoApplicants()
                    else -> LoadingCards(2)
                }
            }
        }
    }
}

@Composable
private fun NoApplicants() = EmptyState(
    Icons.Rounded.Groups,
    tr("ಯಾರೂ ಇನ್ನೂ ಅರ್ಜಿ ಹಾಕಿಲ್ಲ", "No applicants yet"),
    hint = tr("ಯಾರಾದರೂ ಅರ್ಜಿ ಹಾಕಿದರೆ ಸೂಚನೆ ಬರುತ್ತದೆ.", "You'll get an alert when someone applies.")
)

@Composable
private fun ApplicantCard(app: JobApplication, viewModel: FarmerApplicantsViewModel, modifier: Modifier) {
    val context = LocalContext.current
    var showMore by remember { mutableStateOf(false) }
    AppCard(modifier, color = BackgroundGreenTint) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(app.labourerName, size = 52.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.labourerName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    RatingBadge(userId = app.labourerId)
                }
                StatusChip(label(app.status), applicationTone(app.status))
                IconButton(onClick = { showMore = !showMore }, modifier = Modifier.offset(x = 10.dp)) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = tr("ಇನ್ನಷ್ಟು", "More"), tint = TextSecondary)
                }
            }
            if (app.status == JobApplication.STATUS_PENDING) {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppButton(
                        tr("ತಿರಸ್ಕರಿಸಿ", "Reject"), { viewModel.rejectApplicant(app.applicationId) },
                        kind = ButtonKind.Danger, enabled = viewModel.busyApplicationId == null, height = 48.dp, modifier = Modifier.weight(1f)
                    )
                    AppButton(
                        tr("ಅಂಗೀಕರಿಸಿ", "Accept"), { viewModel.acceptApplicant(app.applicationId, app.jobId) },
                        enabled = viewModel.busyApplicationId == null, loading = viewModel.busyApplicationId == app.applicationId,
                        height = 48.dp, modifier = Modifier.weight(1f)
                    )
                }
            }
            // Phone numbers are shared only once the applicant is accepted.
            if (app.status == JobApplication.STATUS_ACCEPTED && app.labourerPhone.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                AppButton(
                    tr("ಕಾರ್ಮಿಕರಿಗೆ ಕರೆ ಮಾಡಿ", "Call Labourer"), { context.dial(app.labourerPhone) },
                    icon = Icons.Rounded.Phone, height = 48.dp, modifier = Modifier.fillMaxWidth()
                )
            }
            AnimatedVisibility(showMore) {
                Column(Modifier.padding(top = 6.dp)) {
                    ReportButton(Report.TYPE_USER, app.labourerId, tr("${app.labourerName} ಅವರ ಬಗ್ಗೆ ವರದಿ ಮಾಡಿ", "Report ${app.labourerName}"), Modifier.fillMaxWidth())
                    BlockButton(app.labourerId, app.labourerName, Modifier.fillMaxWidth())
                }
            }
        }
    }
}
