package com.okallamitra.app.features.dashboard.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.okallamitra.app.features.blocks.ui.BlockButton
import com.okallamitra.app.features.jobs.data.model.Job
import com.okallamitra.app.features.jobs.ui.JobFeedUiState
import com.okallamitra.app.features.jobs.ui.JobFeedViewModel
import com.okallamitra.app.features.reports.data.model.Report
import com.okallamitra.app.features.reports.ui.ReportButton
import com.okallamitra.app.features.reviews.ui.RatingBadge
import com.okallamitra.app.i18n.AppLanguage
import com.okallamitra.app.i18n.label
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.*
import java.text.SimpleDateFormat

val JobCategories = listOf("Transplanting", "Harvesting", "Weeding", "Spraying", "Other")

@Composable
fun JobFeedTab(userName: String?, viewModel: JobFeedViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var openJob by remember { mutableStateOf<Job?>(null) }
    var showFilters by remember { mutableStateOf(false) }
    val dateFormatter = remember(AppLanguage.isKannada) { SimpleDateFormat("dd MMM", AppLanguage.locale) }
    val filtersOn = viewModel.selectedDistrict != "All" || viewModel.wageMinFilter.isNotBlank() || viewModel.distanceMaxFilter != "All"

    Column(Modifier.fillMaxSize()) {
        SceneHeader(userName, tr("ನಿಮ್ಮ ಹತ್ತಿರದ ಕೃಷಿ ಕೆಲಸಗಳು", "Farm work near you")) {
            Surface(shape = RoundedCornerShape(18.dp), color = SurfaceWhite, shadowElevation = 6.dp) {
                TextField(
                    value = viewModel.searchVal,
                    onValueChange = { viewModel.searchVal = it; viewModel.applyFiltersAndSearch() },
                    placeholder = { Text(tr("ಕೆಲಸ, ಗ್ರಾಮ ಹುಡುಕಿ", "Search work or village"), color = TextSecondary, maxLines = 1) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = PrimaryGreen) },
                    trailingIcon = {
                        IconButton(onClick = { showFilters = true }) {
                            BadgedBox(badge = { if (filtersOn) Badge(containerColor = Turmeric) }) {
                                Icon(Icons.Rounded.Tune, contentDescription = tr("ಫಿಲ್ಟರ್‌ಗಳು", "Filters"), tint = PrimaryGreen)
                            }
                        }
                    },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = SurfaceWhite, unfocusedContainerColor = SurfaceWhite,
                        focusedIndicatorColor = SurfaceWhite, unfocusedIndicatorColor = SurfaceWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (listOf("All") + JobCategories).forEach { category ->
                PickChip(
                    label(category), viewModel.selectedCategory == category, icon = categoryIcon(category),
                    onClick = { viewModel.selectedCategory = category; viewModel.applyFiltersAndSearch() }
                )
            }
        }

        val listState = rememberLazyListState()
        StateFade(uiState, Modifier.weight(1f)) { state ->
            when (state) {
                is JobFeedUiState.Loading -> LoadingCards(4, Modifier.padding(horizontal = 20.dp))
                is JobFeedUiState.Empty -> EmptyState(
                    Icons.Rounded.SearchOff,
                    tr("ಯಾವುದೇ ಕೆಲಸಗಳು ಸಿಗಲಿಲ್ಲ", "No jobs found"),
                    hint = tr("ಹೊಸ ಕೆಲಸಗಳು ಇಲ್ಲಿ ತಾನಾಗಿಯೇ ಕಾಣಿಸುತ್ತವೆ.", "New jobs appear here on their own.")
                )
                is JobFeedUiState.Error -> ErrorState(state.message, onRetry = viewModel::loadOpenJobs)
                is JobFeedUiState.Success -> LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.jobs, key = { it.jobId }, contentType = { "job" }) { job ->
                        JobCard(
                            job, Modifier.animateItem(),
                            distanceKm = viewModel.calculateJobDistance(job.latitude, job.longitude),
                            date = job.jobDate?.let(dateFormatter::format),
                            applied = job.jobId in viewModel.appliedJobIds,
                            onClick = { openJob = job }
                        )
                    }
                    if (viewModel.hasMore) {
                        item {
                            // Reaching the end of the list asks for the next page.
                            LaunchedEffect(viewModel.feedLimit) { viewModel.loadMore() }
                            Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                        }
                    }
                }
            }
        }
    }

    if (showFilters) FilterSheet(viewModel) { showFilters = false }
    openJob?.let { job -> JobDetailsSheet(job, viewModel, onDismiss = { openJob = null }) }
}

@Composable
private fun JobCard(job: Job, modifier: Modifier, distanceKm: Double?, date: String?, applied: Boolean, onClick: () -> Unit) {
    AppCard(modifier, onClick = onClick) {
        Row(Modifier.padding(16.dp)) {
            IconTile(categoryIcon(job.category), categoryTone(job.category), size = 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        job.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary,
                        maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(rupees(job.wagePerDay), style = MaterialTheme.typography.titleLarge, color = PrimaryGreen)
                        Text(tr("ದಿನಕ್ಕೆ", "a day"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
                Spacer(Modifier.height(4.dp))
                IconLine(
                    Icons.Rounded.LocationOn,
                    listOfNotNull(
                        "${job.village}, ${job.taluk}".trim(',', ' '),
                        distanceKm?.let { "%.1f ".format(it) + tr("ಕಿ.ಮೀ", "km") }
                    ).joinToString("  ")
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (date != null) IconLine(Icons.Rounded.CalendarToday, date)
                    IconLine(Icons.Rounded.Groups, tr("${job.workersNeeded} ಜನ", "${job.workersNeeded} needed"))
                    if (applied) {
                        Spacer(Modifier.weight(1f))
                        StatusChip(tr("ಅರ್ಜಿ ಹಾಕಿದ್ದೀರಿ", "Applied"), Tone.Leaf)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(viewModel: JobFeedViewModel, onDismiss: () -> Unit) = AppSheet(onDismiss) { close ->
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(tr("ಫಿಲ್ಟರ್‌ಗಳು", "Filters"), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
        TextButton(onClick = {
            viewModel.selectedDistrict = "All"
            viewModel.wageMinFilter = ""
            viewModel.distanceMaxFilter = "All"
            viewModel.applyFiltersAndSearch()
        }) { Text(tr("ಅಳಿಸಿ", "Clear")) }
    }
    Spacer(Modifier.height(12.dp))
    FormSection(tr("ಜಿಲ್ಲೆ", "District")) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            viewModel.getDistrictsList().forEach { district ->
                PickChip(label(district), viewModel.selectedDistrict == district, onClick = {
                    viewModel.selectedDistrict = district
                    viewModel.applyFiltersAndSearch()
                })
            }
        }
    }
    if (viewModel.currentLatitude != 0.0) {
        Spacer(Modifier.height(20.dp))
        FormSection(tr("ಗರಿಷ್ಠ ದೂರ", "Max distance")) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("All", "5 km", "10 km", "25 km", "50 km").forEach { distance ->
                    PickChip(label(distance), viewModel.distanceMaxFilter == distance, onClick = {
                        viewModel.distanceMaxFilter = distance
                        viewModel.applyFiltersAndSearch()
                    })
                }
            }
        }
    }
    Spacer(Modifier.height(20.dp))
    FormField(
        viewModel.wageMinFilter, { viewModel.wageMinFilter = it.filter(Char::isDigit).take(5); viewModel.applyFiltersAndSearch() },
        tr("ಕನಿಷ್ಠ ದಿನಗೂಲಿ (₹)", "Minimum wage a day (₹)"), keyboard = KeyboardType.Number, icon = Icons.Rounded.Payments
    )
    Spacer(Modifier.height(20.dp))
    val found = (viewModel.uiState.collectAsState().value as? JobFeedUiState.Success)?.jobs?.size ?: 0
    AppButton(tr("$found ಕೆಲಸ ತೋರಿಸಿ", "Show $found jobs"), onClick = close, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun JobDetailsSheet(job: Job, viewModel: JobFeedViewModel, onDismiss: () -> Unit) = AppSheet(onDismiss) { close ->
    val context = LocalContext.current
    var applying by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    val applied = job.jobId in viewModel.appliedJobIds
    val ownJob = job.farmerId == viewModel.authRepository.getCurrentUser()?.uid
    val dateFormatter = remember { SimpleDateFormat("EEE, dd MMM", AppLanguage.locale) }

    AnimatedVisibility(sent, enter = expandVertically() + fadeIn()) {
        SuccessMoment(tr("ಅರ್ಜಿ ಸಲ್ಲಿಸಲಾಗಿದೆ!", "Application sent!"), onDone = close)
    }
    AnimatedVisibility(!sent, exit = shrinkVertically() + fadeOut()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(categoryIcon(job.category), categoryTone(job.category), size = 60.dp)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(job.title, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                    Text(label(job.category), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
            Spacer(Modifier.height(18.dp))
            Surface(color = MintGreen, shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(rupees(job.wagePerDay), style = MaterialTheme.typography.headlineLarge, color = PrimaryGreen)
                        Text(tr("ದಿನಕ್ಕೆ", "a day"), style = MaterialTheme.typography.bodyMedium, color = PrimaryGreen)
                    }
                    if (job.durationDays > 1) Column(horizontalAlignment = Alignment.End) {
                        Text(rupees(job.wagePerDay * job.durationDays), style = MaterialTheme.typography.titleLarge, color = PrimaryGreen)
                        Text(tr("${job.durationDays} ದಿನಕ್ಕೆ", "for ${job.durationDays} days"), style = MaterialTheme.typography.bodyMedium, color = PrimaryGreen)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Row {
                Fact(tr("ದಿನಾಂಕ", "Date"), job.jobDate?.let(dateFormatter::format) ?: "—", Modifier.weight(1.3f))
                Fact(tr("ಕಾಲಾವಧಿ", "Duration"), tr("${job.durationDays} ದಿನ", if (job.durationDays == 1) "1 day" else "${job.durationDays} days"), Modifier.weight(1f))
                Fact(tr("ಬೇಕಾದವರು", "Needed"), tr("${job.workersNeeded} ಜನ", "${job.workersNeeded}"), Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Fact(tr("ಸ್ಥಳ", "Location"), listOf(job.village, job.taluk, job.district).filter { it.isNotBlank() }.joinToString(", "))
            Spacer(Modifier.height(14.dp))
            Text(job.description, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(job.farmerName)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(job.farmerName, style = MaterialTheme.typography.titleSmall)
                    RatingBadge(userId = job.farmerId)
                }
            }
            Spacer(Modifier.height(20.dp))
            AppButton(
                when {
                    ownJob -> tr("ನಿಮ್ಮ ಸ್ವಂತ ಕೆಲಸ", "Your own job post")
                    applied -> tr("ಈಗಾಗಲೇ ಅರ್ಜಿ ಸಲ್ಲಿಸಲಾಗಿದೆ", "Already applied")
                    else -> tr("ಅರ್ಜಿ ಹಾಕಿ", "Apply Now")
                },
                enabled = !applied && !ownJob, loading = applying, height = 56.dp, modifier = Modifier.fillMaxWidth(),
                onClick = {
                    applying = true
                    viewModel.applyForJob(job) { result ->
                        applying = false
                        result.onSuccess { sent = true }
                        result.onFailure {
                            Toast.makeText(context, it.message ?: tr("ಅರ್ಜಿ ಸಲ್ಲಿಸಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ", "Failed to apply"), Toast.LENGTH_LONG).show()
                        }
                    }
                }
            )
            if (!ownJob) {
                Spacer(Modifier.height(8.dp))
                ReportButton(Report.TYPE_JOB, job.jobId, tr("ಈ ಕೆಲಸವನ್ನು ವರದಿ ಮಾಡಿ", "Report this job"), Modifier.fillMaxWidth())
                BlockButton(job.farmerId, job.farmerName, Modifier.fillMaxWidth(), onBlocked = close)
            }
        }
    }
}
