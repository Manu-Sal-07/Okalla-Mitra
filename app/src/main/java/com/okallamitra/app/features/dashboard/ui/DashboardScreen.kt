package com.okallamitra.app.features.dashboard.ui

import com.okallamitra.app.i18n.AppLanguage
import com.okallamitra.app.i18n.label
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.i18n.trSaved
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.okallamitra.app.features.applications.data.model.JobApplication
import com.okallamitra.app.features.applications.ui.*
import com.okallamitra.app.features.jobs.data.model.Job
import com.okallamitra.app.features.jobs.ui.*
import com.okallamitra.app.features.notifications.data.model.AppNotification
import com.okallamitra.app.features.notifications.ui.NotificationUiState
import com.okallamitra.app.features.notifications.ui.NotificationViewModel
import com.okallamitra.app.features.contracts.ui.ContractViewModel
import com.okallamitra.app.features.contracts.ui.ContractUiState
import com.okallamitra.app.features.contracts.data.model.Contract
import com.okallamitra.app.features.account.ui.DeleteAccountDialog
import com.okallamitra.app.features.account.ui.DeleteAccountViewModel
import com.okallamitra.app.features.account.ui.LegalLinks
import com.okallamitra.app.features.blocks.ui.BlockButton
import com.okallamitra.app.features.blocks.ui.BlockViewModel
import com.okallamitra.app.features.blocks.ui.BlockedUsersDialog
import com.okallamitra.app.features.reports.data.model.Report
import com.okallamitra.app.features.reports.ui.ReportButton
import com.okallamitra.app.features.reviews.ui.RateContractSection
import com.okallamitra.app.features.reviews.ui.RatingBadge
import com.okallamitra.app.ui.theme.*
import com.okallamitra.app.ui.components.ShimmerListPlaceholder
import com.okallamitra.app.ui.components.EmptyStateWidget
import com.okallamitra.app.ui.components.JobSkeleton
import com.okallamitra.app.ui.components.NotificationSkeleton
import com.okallamitra.app.ui.components.ApplicationSkeleton
import com.okallamitra.app.ui.components.ProfileSkeleton
import java.text.SimpleDateFormat
import java.util.*
import android.app.Activity
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun CompactScreenHeader(
    title: String,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = PrimaryGreen
                )
            )
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = TextSecondary,
                        lineHeight = 14.sp
                    )
                )
            }
        }
        if (action != null) {
            Box(modifier = Modifier.padding(start = 8.dp)) {
                action()
            }
        }
    }
}

enum class DashboardTab {
    MY_JOBS, CREATE_JOB, JOB_FEED, MY_APPLICATIONS, CONTRACTS, NOTIFICATIONS, PROFILE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    dashboardViewModel: DashboardViewModel,
    notificationViewModel: NotificationViewModel,
    deleteAccountViewModel: DeleteAccountViewModel,
    onEditProfile: () -> Unit,
    onLogout: () -> Unit,
    onAccountDeleted: () -> Unit
) {
    val userProfile = dashboardViewModel.userProfile
    val isFarmer = userProfile?.role?.lowercase() == "farmer"

    val homeTab = when {
        userProfile == null -> DashboardTab.PROFILE
        isFarmer -> DashboardTab.MY_JOBS
        else -> DashboardTab.JOB_FEED
    }
    // null = the role's home tab. Saved, so rotation or "Edit profile" returns to the same tab.
    var selectedTab by rememberSaveable { mutableStateOf<DashboardTab?>(null) }
    val activeTab = selectedTab ?: homeTab
    BackHandler(enabled = activeTab != homeTab) { selectedTab = null }

    LaunchedEffect(Unit) {
        dashboardViewModel.loadUserProfileAndData()
    }

    // Android 13+ needs a runtime grant before any push notification can be shown.
    val dashContext = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* No-op: in-app Alerts tab still works if denied */ }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(dashContext, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val unreadCount by notificationViewModel.unreadCount.collectAsState()

    DeleteAccountDialog(viewModel = deleteAccountViewModel, onDeleted = onAccountDeleted)

    val tabsList = if (isFarmer) {
        listOf(DashboardTab.MY_JOBS, DashboardTab.CREATE_JOB, DashboardTab.CONTRACTS, DashboardTab.NOTIFICATIONS, DashboardTab.PROFILE)
    } else {
        listOf(DashboardTab.JOB_FEED, DashboardTab.MY_APPLICATIONS, DashboardTab.CONTRACTS, DashboardTab.NOTIFICATIONS, DashboardTab.PROFILE)
    }

    Scaffold(
        bottomBar = {
            if (userProfile != null) {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 12.dp,
                    modifier = Modifier.shadow(8.dp)
                ) {
                    tabsList.forEach { tab ->
                        val selected = activeTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTab = tab },
                            icon = {
                                if (tab == DashboardTab.NOTIFICATIONS && unreadCount > 0) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                containerColor = Color.Red,
                                                contentColor = Color.White
                                            ) {
                                                Text(if (unreadCount > 9) "9+" else unreadCount.toString(), fontSize = 9.sp)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Notifications, contentDescription = tr("ಅಧಿಸೂಚನೆಗಳು", "Notifications"))
                                    }
                                } else {
                                    Icon(
                                        imageVector = when (tab) {
                                            DashboardTab.MY_JOBS -> Icons.Default.List
                                            DashboardTab.CREATE_JOB -> Icons.Default.AddCircle
                                            DashboardTab.JOB_FEED -> Icons.Default.Feed
                                            DashboardTab.MY_APPLICATIONS -> Icons.Default.AssignmentTurnedIn
                                            DashboardTab.CONTRACTS -> Icons.Default.ReceiptLong
                                            DashboardTab.NOTIFICATIONS -> Icons.Default.Notifications
                                            DashboardTab.PROFILE -> Icons.Default.AccountCircle
                                        },
                                        contentDescription = tab.name
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = when (tab) {
                                        DashboardTab.MY_JOBS -> tr("ನನ್ನ ಕೆಲಸಗಳು", "My Jobs")
                                        DashboardTab.CREATE_JOB -> tr("ಕೆಲಸ ಹಾಕಿ", "Post")
                                        DashboardTab.JOB_FEED -> tr("ಕೆಲಸಗಳು", "Feed")
                                        DashboardTab.MY_APPLICATIONS -> tr("ಅರ್ಜಿಗಳು", "Applied")
                                        DashboardTab.CONTRACTS -> tr("ಒಪ್ಪಂದಗಳು", "Contracts")
                                        DashboardTab.NOTIFICATIONS -> tr("ಅಧಿಸೂಚನೆ", "Alerts")
                                        DashboardTab.PROFILE -> tr("ಪ್ರೊಫೈಲ್", "Profile")
                                    },
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = PrimaryGreen,
                                selectedTextColor = PrimaryGreen,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary,
                                indicatorColor = MintGreen
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (dashboardViewModel.isProfileLoading) {
                ShimmerListPlaceholder(count = 5, modifier = Modifier.padding(16.dp))
            } else {
                // Each tab creates its ViewModel on first open, so a farmer never runs the labourer's
                // feed, location request or listeners (and vice versa).
                when (activeTab) {
                    DashboardTab.MY_JOBS -> FarmerJobsTab(
                        viewModel = hiltViewModel(),
                        applicantsViewModel = hiltViewModel()
                    )
                    DashboardTab.CREATE_JOB -> CreateJobTab(viewModel = hiltViewModel(), onJobCreated = {
                        selectedTab = DashboardTab.MY_JOBS
                    })
                    DashboardTab.JOB_FEED -> JobFeedTab(viewModel = hiltViewModel())
                    DashboardTab.MY_APPLICATIONS -> LabourerApplicationsTab(viewModel = hiltViewModel())
                    DashboardTab.CONTRACTS -> ContractsTab(viewModel = hiltViewModel(), isFarmer = isFarmer, dashboardViewModel = dashboardViewModel)
                    DashboardTab.NOTIFICATIONS -> NotificationsTab(viewModel = notificationViewModel)
                    DashboardTab.PROFILE -> {
                        LaunchedEffect(Unit) { dashboardViewModel.refreshDisplayName() }
                        ProfileTab(
                        userId = userProfile?.uid,
                        userName = (if (isFarmer) dashboardViewModel.farmerProfile?.name else dashboardViewModel.labourerName)
                            ?.takeIf { it.isNotBlank() } ?: userProfile?.phone ?: "User",
                        userRole = if (isFarmer) tr("ರೈತ", "Farmer") else tr("ಕಾರ್ಮಿಕ", "Labourer"),
                        stats = if (userProfile == null) emptyList() else profileStats(isFarmer),
                        onEditProfile = onEditProfile,
                        onLogout = onLogout,
                        onDeleteAccount = { deleteAccountViewModel.start() }
                    )
                    }
                }
            }
        }
    }
}

// --- TAB 1 (LABOURER): REALTIME JOB FEED ---
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun JobFeedTab(viewModel: JobFeedViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedJobForDetails by remember { mutableStateOf<Job?>(null) }
    var showFilters by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        CompactScreenHeader(
            title = tr("ಕೆಲಸದ ವಿವರಗಳು", "Available Jobs"),
            subtitle = tr("ನಿಮ್ಮ ಹತ್ತಿರದ ಕೃಷಿ ಕೆಲಸಗಳು", "Agriculture jobs near you")
        )

        // Search Bar and Filter Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = viewModel.searchVal,
                onValueChange = { viewModel.searchVal = it; viewModel.applyFiltersAndSearch() },
                placeholder = { Text(tr("ಕೆಲಸ, ಗ್ರಾಮ ಹುಡುಕಿ...", "Search title, village...")) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = tr("ಹುಡುಕಿ", "Search")) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            IconButton(
                onClick = { showFilters = !showFilters },
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = if (showFilters) PrimaryGreen else MintGreen
                )
            ) {
                Icon(
                    imageVector = Icons.Default.FilterList,
                    contentDescription = tr("ಫಿಲ್ಟರ್‌ಗಳು", "Filters"),
                    tint = if (showFilters) Color.White else PrimaryGreen
                )
            }
        }

        if (showFilters) {
            Spacer(modifier = Modifier.height(12.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        tr("ಫಿಲ್ಟರ್‌ಗಳು", "Search Filters"),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                    )

                    var districtDropdownOpen by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = label(viewModel.selectedDistrict),
                            onValueChange = {},
                            label = { Text(tr("ಜಿಲ್ಲೆ", "District")) },
                            readOnly = true,
                            trailingIcon = {
                                IconButton(onClick = { districtDropdownOpen = true }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = tr("ತೆರೆಯಿರಿ", "Open"))
                                }
                            },
                            modifier = Modifier.fillMaxWidth().clickable { districtDropdownOpen = true }
                        )
                        DropdownMenu(
                            expanded = districtDropdownOpen,
                            onDismissRequest = { districtDropdownOpen = false }
                        ) {
                            viewModel.getDistrictsList().forEach { dist ->
                                DropdownMenuItem(
                                    text = { Text(label(dist)) },
                                    onClick = {
                                        viewModel.selectedDistrict = dist
                                        viewModel.applyFiltersAndSearch()
                                        districtDropdownOpen = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = viewModel.wageMinFilter,
                        onValueChange = { viewModel.wageMinFilter = it; viewModel.applyFiltersAndSearch() },
                        label = { Text(tr("ಕನಿಷ್ಠ ವೇತನ (₹)", "Min Wage (₹)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (viewModel.currentLatitude != 0.0) {
                        Text(
                            tr("ಗರಿಷ್ಠ ದೂರ", "Max Distance"),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = TextSecondary)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("All", "5 km", "10 km", "25 km", "50 km").forEach { distOpt ->
                                val selected = viewModel.distanceMaxFilter == distOpt
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) PrimaryGreen else MintGreen)
                                        .clickable {
                                            viewModel.distanceMaxFilter = distOpt
                                            viewModel.applyFiltersAndSearch()
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        label(distOpt),
                                        color = if (selected) Color.White else PrimaryGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Category Selection
        val categories = listOf("All", "Transplanting", "Harvesting", "Weeding", "Spraying", "Other")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { cat ->
                val isSelected = viewModel.selectedCategory == cat
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) PrimaryGreen else MintGreen)
                        .clickable { viewModel.selectedCategory = cat; viewModel.applyFiltersAndSearch() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = label(cat),
                        color = if (isSelected) Color.White else PrimaryGreen,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (val state = uiState) {
            is JobFeedUiState.Loading -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    repeat(4) { JobSkeleton() }
                }
            }
            is JobFeedUiState.Empty -> {
                EmptyStateWidget(
                    icon = Icons.Default.SearchOff,
                    kannadaText = "ಯಾವುದೇ ಕೆಲಸಗಳು ಲಭ್ಯವಿಲ್ಲ",
                    englishText = "No matching jobs found."
                )
            }
            is JobFeedUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }
            }
            is JobFeedUiState.Success -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(state.jobs) { index, job ->
                        var visible by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            visible = true
                        }
                        AnimatedVisibility(
                            visible = visible,
                            enter = fadeIn(animationSpec = tween(300 + index * 80)) +
                                    slideInVertically(
                                        initialOffsetY = { 40 },
                                        animationSpec = tween(300 + index * 80)
                                    )
                        ) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedJobForDetails = job },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = job.title,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = TextPrimary)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .background(MintGreen, shape = RoundedCornerShape(12.dp))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                label(job.category),
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, color = PrimaryGreen, fontWeight = FontWeight.SemiBold)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = job.description,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                                        maxLines = 2
                                    )

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.LocationOn,
                                                contentDescription = tr("ಸ್ಥಳ", "Location"),
                                                tint = PrimaryGreen.copy(alpha = 0.7f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${job.village}, ${job.taluk}",
                                                style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .background(MintGreen, shape = RoundedCornerShape(8.dp))
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Payments,
                                                    contentDescription = tr("ಕೂಲಿ", "Wage"),
                                                    tint = PrimaryGreen,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = tr("₹${job.wagePerDay.toInt()}/ದಿನ", "₹${job.wagePerDay.toInt()}/day"),
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = PrimaryGreen
                                                    ),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    val distance = viewModel.calculateJobDistance(job.latitude, job.longitude)
                                    if (distance != null) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "📍 ${"%.1f".format(distance)} " + tr("ಕಿ.ಮೀ ದೂರ", "km away"),
                                            color = PrimaryGreen,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (viewModel.hasMore) {
                        item {
                            // Reaching the end of the list asks for the next page.
                            LaunchedEffect(viewModel.feedLimit) { viewModel.loadMore() }
                            Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = PrimaryGreen)
                            }
                        }
                    }
                }
            }
        }
    }

    // Job Details Dialog Overlay
    selectedJobForDetails?.let { job ->
        JobDetailsDialog(
            job = job,
            viewModel = viewModel,
            onDismiss = { selectedJobForDetails = null },
            onAppliedSuccess = { selectedJobForDetails = null }
        )
    }
}

// --- JOB DETAILS DIALOG ---
@Composable
fun JobDetailsDialog(
    job: Job,
    viewModel: JobFeedViewModel,
    onDismiss: () -> Unit,
    onAppliedSuccess: () -> Unit
) {
    val context = LocalContext.current
    var isApplying by remember { mutableStateOf(false) }
    val isApplied = viewModel.appliedJobIds.contains(job.jobId)
    val isOwnJob = job.farmerId == viewModel.authRepository.getCurrentUser()?.uid
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", AppLanguage.locale) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        job.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = tr("ಮುಚ್ಚಿ", "Close"))
                    }
                }

                Box(
                    modifier = Modifier
                        .background(MintGreen, shape = RoundedCornerShape(4.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(label(job.category), color = PrimaryGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Text(job.description, style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("ರೈತ", "Farmer") + ": ${job.farmerName}", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false))
                    RatingBadge(userId = job.farmerId)
                }

                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))

                // Logistics details
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(tr("ದಿನಗೂಲಿ", "wage"), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(tr("₹${job.wagePerDay.toInt()} / ದಿನ", "₹${job.wagePerDay.toInt()} / Day"), fontWeight = FontWeight.Bold, color = PrimaryGreen)
                    }
                    Column {
                        Text(tr("ಕಾಲಾವಧಿ", "Duration"), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(tr("${job.durationDays} ದಿನ", "${job.durationDays} Days"), fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text(tr("ಬೇಕಾದವರು", "Needed"), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(tr("${job.workersNeeded} ಜನ", "${job.workersNeeded} workers"), fontWeight = FontWeight.Bold)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(tr("ದಿನಾಂಕ", "Date"), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text(job.jobDate?.let { dateFormatter.format(it) } ?: "—", fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text(tr("ಸ್ಥಳ", "Location"), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        Text("${job.village}, ${job.district}", fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Apply button with validation checks
                Button(
                    onClick = {
                        isApplying = true
                        viewModel.applyForJob(job) { result ->
                            isApplying = false
                            result.onSuccess {
                                Toast.makeText(context, tr("ಅರ್ಜಿಯನ್ನು ಯಶಸ್ವಿಯಾಗಿ ಸಲ್ಲಿಸಲಾಗಿದೆ!", "Application submitted!"), Toast.LENGTH_SHORT).show()
                                onAppliedSuccess()
                            }
                            result.onFailure {
                                Toast.makeText(context, it.message ?: tr("ಅರ್ಜಿ ಸಲ್ಲಿಸಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ", "Failed to apply"), Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isApplied && !isOwnJob && !isApplying,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isApplied) Color.Gray else PrimaryGreen
                    )
                ) {
                    if (isApplying) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        Text(
                            text = when {
                                isOwnJob -> tr("ನಿಮ್ಮ ಸ್ವಂತ ಕೆಲಸ", "Your own job post")
                                isApplied -> tr("ಈಗಾಗಲೇ ಅರ್ಜಿ ಸಲ್ಲಿಸಲಾಗಿದೆ", "Applied")
                                else -> tr("ಅರ್ಜಿ ಹಾಕಿ", "Apply Now")
                            }
                        )
                    }
                }
                if (!isOwnJob) {
                    ReportButton(Report.TYPE_JOB, job.jobId, tr("ಈ ಕೆಲಸವನ್ನು ವರದಿ ಮಾಡಿ", "Report this job"), Modifier.fillMaxWidth())
                    BlockButton(job.farmerId, job.farmerName, Modifier.fillMaxWidth(), onBlocked = onDismiss)
                }
            }
        }
    }
}

// --- TAB 2 (LABOURER): MY SUBMITTED APPLICATIONS ---
@Composable
fun LabourerApplicationsTab(viewModel: LabourerApplicationsViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val withdrawContext = LocalContext.current
    var confirmWithdraw by remember { mutableStateOf<JobApplication?>(null) }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(withdrawContext, it, Toast.LENGTH_LONG).show() }
    }
    confirmWithdraw?.let { app ->
        AlertDialog(
            onDismissRequest = { confirmWithdraw = null },
            title = { Text(tr("ಅರ್ಜಿ ಹಿಂಪಡೆಯಬೇಕೆ?", "Withdraw application?")) },
            text = { Text(tr("\"${app.jobTitle}\" ಕೆಲಸಕ್ಕೆ ನೀವು ಮತ್ತೆ ಅರ್ಜಿ ಹಾಕಲು ಸಾಧ್ಯವಿಲ್ಲ.", "You won't be able to apply to \"${app.jobTitle}\" again.")) },
            confirmButton = {
                TextButton(onClick = { viewModel.withdraw(app.applicationId); confirmWithdraw = null }) {
                    Text(tr("ಹಿಂಪಡೆಯಿರಿ", "Withdraw"), color = Color.Red)
                }
            },
            dismissButton = { TextButton(onClick = { confirmWithdraw = null }) { Text(tr("ರದ್ದು", "Cancel")) } }
        )
    }
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", AppLanguage.locale) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        CompactScreenHeader(
            title = tr("ನನ್ನ ಅರ್ಜಿಗಳು", "My Applications"),
            subtitle = tr("ಅರ್ಜಿಗಳ ವಿವರ ಮತ್ತು ಸ್ಥಿತಿ", "Applied jobs status")
        )

        when (val state = uiState) {
            is LabourerApplicationsUiState.Loading -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    repeat(3) { ApplicationSkeleton() }
                }
            }
            is LabourerApplicationsUiState.Empty -> {
                EmptyStateWidget(
                    icon = Icons.Default.AssignmentTurnedIn,
                    kannadaText = "ನೀವು ಇನ್ನು ಯಾವುದೇ ಕೆಲಸಕ್ಕೆ ಅರ್ಜಿ ಸಲ್ಲಿಸಿಲ್ಲ",
                    englishText = "You have not applied to any jobs yet."
                )
            }
            is LabourerApplicationsUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }
            }
            is LabourerApplicationsUiState.Success -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(state.applications) { index, app ->
                        var visible by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) {
                            visible = true
                        }
                        AnimatedVisibility(
                            visible = visible,
                            enter = fadeIn(animationSpec = tween(300 + index * 80)) +
                                    slideInVertically(
                                        initialOffsetY = { 40 },
                                        animationSpec = tween(300 + index * 80)
                                    )
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = app.jobTitle,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    when (app.status) {
                                                        JobApplication.STATUS_ACCEPTED -> Color.Green.copy(alpha = 0.2f)
                                                        JobApplication.STATUS_REJECTED -> Color.Red.copy(alpha = 0.1f)
                                                        else -> Color.Yellow.copy(alpha = 0.3f)
                                                    },
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = label(app.status),
                                                color = when (app.status) {
                                                    JobApplication.STATUS_ACCEPTED -> Color(0xFF2E7D32)
                                                    JobApplication.STATUS_REJECTED -> Color.Red
                                                    else -> Color.DarkGray
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = tr("ರೈತರು", "Farmer") + ": ${app.farmerName}",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = TextPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = tr("ಕೆಲಸದ ದಿನಾಂಕ", "Job Date") + ": ${app.jobDate?.let { dateFormatter.format(it) } ?: "—"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                        Text(
                                            text = tr("ಅರ್ಜಿ ಹಾಕಿದ್ದು", "Applied") + ": ${app.appliedAt?.let { dateFormatter.format(it) } ?: "—"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }

                                    if (app.status == JobApplication.STATUS_PENDING) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        OutlinedButton(
                                            onClick = { confirmWithdraw = app },
                                            enabled = viewModel.busyApplicationId == null,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(tr("ಅರ್ಜಿ ಹಿಂಪಡೆಯಿರಿ", "Withdraw application"), fontSize = 13.sp, color = Color.Red)
                                        }
                                    }

                                    if (app.status == JobApplication.STATUS_ACCEPTED && app.farmerPhone.isNotBlank()) {
                                        val context = LocalContext.current
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Button(
                                            onClick = {
                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${app.farmerPhone}"))
                                                context.startActivity(intent)
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.Phone, contentDescription = tr("ಕರೆ ಮಾಡಿ", "Call"), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(tr("ರೈತರಿಗೆ ಕರೆ ಮಾಡಿ", "Call Farmer"), fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- TAB 3 (FARMER): MY POSTED JOBS ---
@Composable
fun FarmerJobsTab(
    viewModel: FarmerJobsViewModel,
    applicantsViewModel: FarmerApplicantsViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", AppLanguage.locale) }

    var selectedSection by remember { mutableStateOf("Active") } // "Active", "History"
    var selectedJobForApplicants by remember { mutableStateOf<Job?>(null) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        CompactScreenHeader(
            title = tr("ನನ್ನ ಕೆಲಸಗಳು", "My Jobs"),
            subtitle = tr("ನಿಮ್ಮ ಪೋಸ್ಟ್ ಮಾಡಿದ ಕೆಲಸಗಳು", "Your job postings")
        )

        // Section Tabs
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            listOf("Active", "History").forEach { section ->
                val selected = selectedSection == section
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .background(if (selected) PrimaryGreen else MintGreen, shape = RoundedCornerShape(8.dp))
                        .clickable { selectedSection = section }
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (section == "Active") tr("ಸಕ್ರಿಯ", "Active") else tr("ಇತಿಹಾಸ", "History"),
                        color = if (selected) Color.White else PrimaryGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (val state = uiState) {
            is FarmerJobsUiState.Loading -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    repeat(3) { JobSkeleton() }
                }
            }
            is FarmerJobsUiState.Empty -> {
                EmptyStateWidget(
                    icon = Icons.Default.PostAdd,
                    kannadaText = "ಯಾವುದೇ ಕೆಲಸಗಳನ್ನು ಪೋಸ್ಟ್ ಮಾಡಿಲ್ಲ",
                    englishText = "No jobs posted yet."
                )
            }
            is FarmerJobsUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }
            }
            is FarmerJobsUiState.Success -> {
                val filteredJobs = state.jobs.filter { job ->
                    if (selectedSection == "Active") {
                        job.status == Job.STATUS_OPEN || job.status == Job.STATUS_FILLED
                    } else {
                        job.status == Job.STATUS_COMPLETED || job.status == Job.STATUS_CANCELLED
                    }
                }

                if (filteredJobs.isEmpty()) {
                    EmptyStateWidget(
                        icon = Icons.Default.Inbox,
                        kannadaText = "ಯಾವುದೇ ಪಟ್ಟಿ ಕಂಡುಬಂದಿಲ್ಲ",
                        englishText = "No posts found here."
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(filteredJobs) { index, job ->
                            var visible by remember { mutableStateOf(false) }
                            LaunchedEffect(Unit) {
                                visible = true
                            }
                            AnimatedVisibility(
                                visible = visible,
                                enter = fadeIn(animationSpec = tween(300 + index * 80)) +
                                        slideInVertically(
                                            initialOffsetY = { 40 },
                                            animationSpec = tween(300 + index * 80)
                                        )
                            ) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedJobForApplicants = job },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = job.title,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = TextPrimary)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .background(
                                                        when (job.status) {
                                                            Job.STATUS_OPEN -> MintGreen
                                                            Job.STATUS_FILLED -> Color.Yellow.copy(alpha = 0.3f)
                                                            Job.STATUS_COMPLETED -> Color.Green.copy(alpha = 0.2f)
                                                            else -> Color.Red.copy(alpha = 0.1f)
                                                        },
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    // OPEN jobs whose date has passed are shown as expired (hidden from the labour feed).
                                                    text = label(if (job.status == Job.STATUS_OPEN && job.isExpired()) "EXPIRED" else job.status),
                                                    color = when (job.status) {
                                                        Job.STATUS_OPEN -> PrimaryGreen
                                                        Job.STATUS_FILLED -> Color.DarkGray
                                                        Job.STATUS_COMPLETED -> Color(0xFF2E7D32)
                                                        else -> Color.Red
                                                    },
                                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.LocationOn,
                                                    contentDescription = tr("ಸ್ಥಳ", "Location"),
                                                    tint = PrimaryGreen.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "${job.village}, ${job.taluk}",
                                                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .background(MintGreen, shape = RoundedCornerShape(8.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Payments,
                                                        contentDescription = tr("ಕೂಲಿ", "Wage"),
                                                        tint = PrimaryGreen,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = tr("₹${job.wagePerDay.toInt()}/ದಿನ", "₹${job.wagePerDay.toInt()}/Day"),
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            color = PrimaryGreen
                                                        ),
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            Text("📅 ${job.jobDate?.let { dateFormatter.format(it) } ?: "—"}", style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                                            Text("👥 ${job.workersApplied}/${job.workersNeeded} " + tr("ಕಾರ್ಮಿಕರು ಸಿಕ್ಕಿದ್ದಾರೆ", "workers accepted"), style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        // Guide Text
                                        if (selectedSection == "Active") {
                                            Text(
                                                tr("👉 ಕ್ಲಿಕ್ ಮಾಡಿ ಮತ್ತು ಅಭ್ಯರ್ಥಿಗಳನ್ನು ವೀಕ್ಷಿಸಿ", "👉 Click to view applicants"),
                                                style = MaterialTheme.typography.bodySmall.copy(color = PrimaryGreen, fontWeight = FontWeight.Bold)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        // Action buttons depending on state
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            if (job.status == Job.STATUS_OPEN) {
                                                Button(
                                                    onClick = { viewModel.updateJobStatus(job.jobId, Job.STATUS_FILLED) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(tr("ಭರ್ತಿಯಾಗಿದೆ", "Mark Filled"), fontSize = 12.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = { viewModel.updateJobStatus(job.jobId, Job.STATUS_CANCELLED) },
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(tr("ರದ್ದು", "Cancel"), fontSize = 12.sp)
                                                }
                                            } else if (job.status == Job.STATUS_FILLED) {
                                                Button(
                                                    onClick = { viewModel.updateJobStatus(job.jobId, Job.STATUS_COMPLETED) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(tr("ಪೂರ್ಣಗೊಂಡಿದೆ", "Complete"), fontSize = 12.sp)
                                                }
                                                OutlinedButton(
                                                    onClick = { viewModel.updateJobStatus(job.jobId, Job.STATUS_CANCELLED) },
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(tr("ರದ್ದು", "Cancel"), fontSize = 12.sp)
                                                }
                                            } else {
                                                Button(
                                                    onClick = { viewModel.deleteJob(job.jobId) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(tr("ಪೋಸ್ಟ್ ಅಳಿಸಿ", "Delete Post"), color = Color.White, fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Job Applicants overlay
    selectedJobForApplicants?.let { job ->
        JobApplicantsDialog(
            job = job,
            viewModel = applicantsViewModel,
            onDismiss = { selectedJobForApplicants = null }
        )
    }
}

// --- JOB APPLICANTS DIALOG ---
@Composable
fun JobApplicantsDialog(
    job: Job,
    viewModel: FarmerApplicantsViewModel,
    onDismiss: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val applicantsContext = LocalContext.current
    val blockViewModel: BlockViewModel = hiltViewModel()
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(applicantsContext, it, Toast.LENGTH_LONG).show() }
    }

    LaunchedEffect(job.jobId) {
        viewModel.loadApplicantsForJob(job.jobId)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier.padding(20.dp).heightIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            tr("ಅರ್ಜಿದಾರರು", "Applicants"),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = PrimaryGreen)
                        )
                        Text(job.title, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = tr("ಮುಚ್ಚಿ", "Close"))
                    }
                }

                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))

                when (val state = uiState) {
                    is FarmerApplicantsUiState.Loading -> {
                        Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = PrimaryGreen)
                        }
                    }
                    is FarmerApplicantsUiState.Empty -> {
                        Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                            Text(tr("ಯಾರೂ ಇನ್ನು ಅರ್ಜಿ ಸಲ್ಲಿಸಿಲ್ಲ", "No applicants yet."), textAlign = TextAlign.Center, color = TextSecondary)
                        }
                    }
                    is FarmerApplicantsUiState.Error -> {
                        Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                            Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                        }
                    }
                    is FarmerApplicantsUiState.Success -> {
                        // Hired workers stay listed after a block: that contract still has to be settled.
                        val applicants = state.applicants.filter {
                            it.status == JobApplication.STATUS_ACCEPTED || !blockViewModel.isBlocked(it.labourerId)
                        }
                        if (applicants.isEmpty()) {
                            Text(tr("ತೋರಿಸಲು ಅರ್ಜಿದಾರರಿಲ್ಲ", "No applicants to show."), color = TextSecondary)
                        }
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                        ) {
                            itemsIndexed(applicants, key = { _, app -> app.applicationId }) { index, app ->
                                var visible by remember { mutableStateOf(false) }
                                LaunchedEffect(Unit) {
                                    visible = true
                                }
                                AnimatedVisibility(
                                    visible = visible,
                                    enter = fadeIn(animationSpec = tween(300 + index * 80)) +
                                            slideInVertically(
                                                initialOffsetY = { 30 },
                                                animationSpec = tween(300 + index * 80)
                                            )
                                ) {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = MintGreen.copy(alpha = 0.5f)),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = app.labourerName,
                                                        fontWeight = FontWeight.Bold,
                                                        style = MaterialTheme.typography.bodyLarge
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .background(
                                                            when (app.status) {
                                                                JobApplication.STATUS_ACCEPTED -> Color.Green.copy(alpha = 0.2f)
                                                                JobApplication.STATUS_REJECTED -> Color.Red.copy(alpha = 0.1f)
                                                                else -> Color.Yellow.copy(alpha = 0.4f)
                                                            },
                                                            shape = RoundedCornerShape(8.dp)
                                                        )
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = label(app.status),
                                                        color = when (app.status) {
                                                            JobApplication.STATUS_ACCEPTED -> Color(0xFF2E7D32)
                                                            JobApplication.STATUS_REJECTED -> Color.Red
                                                            else -> Color.DarkGray
                                                        },
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }

                                            RatingBadge(userId = app.labourerId)
                                            Spacer(modifier = Modifier.height(12.dp))

                                            if (app.status == JobApplication.STATUS_PENDING) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Button(
                                                        onClick = { viewModel.acceptApplicant(app.applicationId, app.jobId) },
                                                        enabled = viewModel.busyApplicationId == null,
                                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                                        modifier = Modifier.weight(1f),
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(vertical = 8.dp)
                                                    ) {
                                                        Text(tr("ಅಂಗೀಕರಿಸಿ", "Accept"), fontSize = 12.sp)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { viewModel.rejectApplicant(app.applicationId) },
                                                        enabled = viewModel.busyApplicationId == null,
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                                                        modifier = Modifier.weight(1f),
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(vertical = 8.dp)
                                                    ) {
                                                        Text(tr("ತಿರಸ್ಕರಿಸಿ", "Reject"), fontSize = 12.sp)
                                                    }
                                                }
                                            }

                                            // Contact sharing: Call Labourer button for accepted applicants
                                            if (app.status == JobApplication.STATUS_ACCEPTED && app.labourerPhone.isNotBlank()) {
                                                val context = LocalContext.current
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Button(
                                                    onClick = {
                                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${app.labourerPhone}"))
                                                        context.startActivity(intent)
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.fillMaxWidth(),
                                                    contentPadding = PaddingValues(vertical = 8.dp)
                                                ) {
                                                    Icon(Icons.Default.Phone, contentDescription = tr("ಕರೆ ಮಾಡಿ", "Call"), modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(tr("ಕಾರ್ಮಿಕರಿಗೆ ಕರೆ ಮಾಡಿ", "Call Labourer"), fontSize = 12.sp)
                                                }
                                            }
                                            ReportButton(Report.TYPE_USER, app.labourerId, tr("${app.labourerName} ಅವರ ಬಗ್ಗೆ ವರದಿ ಮಾಡಿ", "Report ${app.labourerName}"), Modifier.fillMaxWidth())
                                            BlockButton(app.labourerId, app.labourerName, Modifier.fillMaxWidth())
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {}
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateJobTab(
    viewModel: CreateJobViewModel,
    onJobCreated: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", AppLanguage.locale) }

    LaunchedEffect(uiState) {
        if (uiState is CreateJobUiState.Success) {
            Toast.makeText(context, tr("ಕೆಲಸವನ್ನು ಯಶಸ್ವಿಯಾಗಿ ರಚಿಸಲಾಗಿದೆ!", "Job created successfully!"), Toast.LENGTH_SHORT).show()
            viewModel.resetState()
            onJobCreated()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CompactScreenHeader(
            title = tr("ಹೊಸ ಕೆಲಸ ಹಾಕಿ", "Post New Job"),
            subtitle = tr("ವಿವರಗಳನ್ನು ಭರ್ತಿ ಮಾಡಿ", "Enter details to find workers")
        )

        if (uiState is CreateJobUiState.Error) {
            Text(
                text = (uiState as CreateJobUiState.Error).message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        OutlinedTextField(
            value = viewModel.title,
            onValueChange = { viewModel.title = it },
            label = { Text(tr("ಕೆಲಸದ ಹೆಸರು *", "Job Title *")) },
            isError = viewModel.titleError != null,
            supportingText = viewModel.titleError?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth()
        )

        var categoryExpanded by remember { mutableStateOf(false) }
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = label(viewModel.category),
                onValueChange = {},
                label = { Text(tr("ಕೆಲಸದ ವರ್ಗ *", "Category *")) },
                readOnly = true,
                isError = viewModel.categoryError != null,
                supportingText = viewModel.categoryError?.let { { Text(it) } },
                trailingIcon = {
                    IconButton(onClick = { categoryExpanded = true }) {
                        Icon(Icons.Default.ArrowDropDown, contentDescription = tr("ತೆರೆಯಿರಿ", "Open"))
                    }
                },
                modifier = Modifier.fillMaxWidth().clickable { categoryExpanded = true }
            )
            DropdownMenu(
                expanded = categoryExpanded,
                onDismissRequest = { categoryExpanded = false }
            ) {
                listOf("Transplanting", "Harvesting", "Weeding", "Spraying", "Other").forEach { cat ->
                    DropdownMenuItem(
                        text = { Text(label(cat)) },
                        onClick = {
                            viewModel.category = cat
                            categoryExpanded = false
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = viewModel.description,
            onValueChange = { viewModel.description = it },
            label = { Text(tr("ವಿವರಣೆ *", "Description *")) },
            isError = viewModel.descriptionError != null,
            supportingText = viewModel.descriptionError?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 4
        )

        OutlinedTextField(
            value = viewModel.wagePerDay,
            onValueChange = { viewModel.wagePerDay = it },
            label = { Text(tr("ದಿನಗೂಲಿ (₹/ದಿನ) *", "Wage Per Day *")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = viewModel.wageError != null,
            supportingText = viewModel.wageError?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = viewModel.workersNeeded,
            onValueChange = { viewModel.workersNeeded = it },
            label = { Text(tr("ಬೇಕಾದ ಕಾರ್ಮಿಕರು *", "Workers Needed *")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = viewModel.workersError != null,
            supportingText = viewModel.workersError?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth()
        )

        var showDatePicker by remember { mutableStateOf(false) }
        val dateState = rememberDatePickerState(
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val today = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    return utcTimeMillis >= today
                }
            }
        )

        if (showDatePicker) {
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    Button(onClick = {
                        dateState.selectedDateMillis?.let {
                            viewModel.jobDate = Date(it)
                        }
                        showDatePicker = false
                    }) {
                        Text(tr("ಸರಿ", "Confirm"))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) {
                        Text(tr("ರದ್ದು", "Cancel"))
                    }
                }
            ) {
                DatePicker(state = dateState)
            }
        }

        OutlinedTextField(
            value = viewModel.jobDate?.let { dateFormatter.format(it) } ?: "",
            onValueChange = {},
            label = { Text(tr("ಕೆಲಸದ ದಿನಾಂಕ *", "Job Date *")) },
            readOnly = true,
            isError = viewModel.dateError != null,
            supportingText = viewModel.dateError?.let { { Text(it) } },
            trailingIcon = {
                IconButton(onClick = { showDatePicker = true }) {
                    Icon(Icons.Default.CalendarToday, contentDescription = tr("ದಿನಾಂಕ", "Date"))
                }
            },
            modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true }
        )

        Text(tr("ಅವಧಿ *", "Duration *"), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("1 Day", "2 Days", "3 Days", "5 Days", "Custom").forEach { opt ->
                val selected = viewModel.durationSelection == opt
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) PrimaryGreen else MintGreen)
                        .clickable { viewModel.durationSelection = opt }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label(opt),
                        color = if (selected) Color.White else PrimaryGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (viewModel.durationSelection == "Custom") {
            OutlinedTextField(
                value = viewModel.customDurationDays,
                onValueChange = { viewModel.customDurationDays = it },
                label = { Text(tr("ದಿನಗಳು", "Custom Duration (Days)")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = viewModel.durationError != null,
                supportingText = viewModel.durationError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text(tr("ಸ್ಥಳ *", "Job Location *"), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = { viewModel.useFarmLocation() },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = PrimaryGreen)
            ) {
                Text(tr("ಪ್ರೊಫೈಲ್ ಸ್ಥಳ", "Profile Location"), fontSize = 12.sp)
            }

            Button(
                onClick = { viewModel.useCurrentLocation() },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = MintGreen, contentColor = PrimaryGreen)
            ) {
                if (viewModel.isLocationLoading) {
                    CircularProgressIndicator(color = PrimaryGreen, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text(tr("📍 ಈಗಿನ ಸ್ಥಳ", "📍 Live GPS"), fontSize = 12.sp)
                }
            }
        }

        if (viewModel.locationError != null) {
            Text(viewModel.locationError ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }

        OutlinedTextField(
            value = viewModel.village,
            onValueChange = { viewModel.village = it },
            label = { Text(tr("ಗ್ರಾಮ *", "Village *")) },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = viewModel.taluk,
            onValueChange = { viewModel.taluk = it },
            label = { Text(tr("ತಾಲೂಕು *", "Taluk *")) },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = viewModel.district,
            onValueChange = { viewModel.district = it },
            label = { Text(tr("ಜಿಲ್ಲೆ *", "District *")) },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = { viewModel.createJob() },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
            enabled = uiState !is CreateJobUiState.Loading
        ) {
            if (uiState is CreateJobUiState.Loading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Text(tr("ಕೆಲಸವನ್ನು ಪೋಸ್ಟ್ ಮಾಡಿ", "Post Job"), fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// --- TAB 5: NOTIFICATIONS ---
@Composable
fun NotificationsTab(viewModel: NotificationViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val dateFormatter = remember { SimpleDateFormat("dd MMM, HH:mm", AppLanguage.locale) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        CompactScreenHeader(
            title = tr("ಅಧಿಸೂಚನೆಗಳು", "Notifications"),
            subtitle = tr("ಇತ್ತೀಚಿನ ಅಪ್ಡೇಟ್ಗಳು", "Latest updates"),
            action = {
                TextButton(
                    onClick = { viewModel.markAllAsRead() },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(tr("ಎಲ್ಲಾ ಓದಿದೆ", "Mark all read"), fontSize = 11.sp, color = PrimaryGreen, fontWeight = FontWeight.Bold)
                }
            }
        )

        when (val state = uiState) {
            is NotificationUiState.Loading -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    repeat(4) { NotificationSkeleton() }
                }
            }
            is NotificationUiState.Empty -> {
                EmptyStateWidget(
                    icon = Icons.Default.NotificationsNone,
                    kannadaText = "ಯಾವುದೇ ಅಧಿಸೂಚನೆಗಳಿಲ್ಲ",
                    englishText = "No notifications yet."
                )
            }
            is NotificationUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }
            }
            is NotificationUiState.Success -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(state.notifications) { index, notification ->
                        var visible by remember { mutableStateOf(false) }
                        LaunchedEffect(Unit) { visible = true }
                        AnimatedVisibility(
                            visible = visible,
                            enter = fadeIn(animationSpec = tween(280 + index * 60)) +
                                    slideInVertically(
                                        initialOffsetY = { 30 },
                                        animationSpec = tween(280 + index * 60)
                                    )
                        ) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!notification.isRead) {
                                            viewModel.markAsRead(notification.notificationId)
                                        }
                                    },
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (notification.isRead) Color.White else MintGreen.copy(alpha = 0.45f)
                                ),
                                elevation = CardDefaults.cardElevation(
                                    defaultElevation = if (notification.isRead) 1.dp else 4.dp
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    // Type-based icon
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(
                                                when (notification.type) {
                                                    AppNotification.TYPE_APPLICATION_RECEIVED -> Color(0xFF2196F3).copy(alpha = 0.15f)
                                                    AppNotification.TYPE_APPLICATION_ACCEPTED -> Color(0xFF4CAF50).copy(alpha = 0.15f)
                                                    AppNotification.TYPE_APPLICATION_REJECTED -> Color.Red.copy(alpha = 0.1f)
                                                    AppNotification.TYPE_JOB_FILLED -> Color(0xFFFF9800).copy(alpha = 0.15f)
                                                    else -> Color.Gray.copy(alpha = 0.1f)
                                                },
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when (notification.type) {
                                                AppNotification.TYPE_APPLICATION_RECEIVED -> Icons.Default.PersonAdd
                                                AppNotification.TYPE_APPLICATION_ACCEPTED -> Icons.Default.CheckCircle
                                                AppNotification.TYPE_APPLICATION_REJECTED -> Icons.Default.Cancel
                                                AppNotification.TYPE_JOB_FILLED -> Icons.Default.Groups
                                                else -> Icons.Default.Notifications
                                            },
                                            contentDescription = notification.type,
                                            tint = when (notification.type) {
                                                AppNotification.TYPE_APPLICATION_RECEIVED -> Color(0xFF2196F3)
                                                AppNotification.TYPE_APPLICATION_ACCEPTED -> Color(0xFF4CAF50)
                                                AppNotification.TYPE_APPLICATION_REJECTED -> Color.Red
                                                AppNotification.TYPE_JOB_FILLED -> Color(0xFFFF9800)
                                                else -> Color.Gray
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            trSaved(notification.title),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (notification.isRead) FontWeight.Normal else FontWeight.Bold
                                            )
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            trSaved(notification.message),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 2
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            notification.createdAt?.let { dateFormatter.format(it) } ?: "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary.copy(alpha = 0.7f)
                                        )
                                    }

                                    // Pulsing unread indicator dot
                                    if (!notification.isRead) {
                                        val infiniteTransition = rememberInfiniteTransition(label = "pulse_${notification.notificationId}")
                                        val pulseAlpha by infiniteTransition.animateFloat(
                                            initialValue = 1f,
                                            targetValue = 0.2f,
                                            animationSpec = infiniteRepeatable(
                                                animation = tween(800, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                                                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                                            ),
                                            label = "pulseAlpha"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 4.dp)
                                                .size(10.dp)
                                                .background(PrimaryGreen.copy(alpha = pulseAlpha), shape = CircleShape)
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
}

// --- TAB 6: GENERAL PROFILE TAB ---
@Composable
fun ProfileTab(
    userId: String?,
    userName: String,
    userRole: String,
    stats: List<Pair<String, Int>>,
    onEditProfile: () -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val profileContext = LocalContext.current
    var showBlocked by remember { mutableStateOf(false) }
    if (showBlocked) BlockedUsersDialog(onDismiss = { showBlocked = false })
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val initials = remember(userName) {
            userName.trim().split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
                .ifEmpty { userName.take(2).uppercase() }
        }

        // Gradient Hero Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PrimaryGreen, PrimaryGreen.copy(alpha = 0.75f))
                    )
                )
                .padding(top = 40.dp, bottom = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Initials Avatar with shadow ring
                var avatarVisible by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { avatarVisible = true }
                AnimatedVisibility(
                    visible = avatarVisible,
                    enter = fadeIn(animationSpec = tween(600))
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .shadow(8.dp, CircleShape)
                            .background(Color.White.copy(alpha = 0.15f), shape = CircleShape)
                            .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .background(Color.White.copy(alpha = 0.25f), shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = userName,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = userRole,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
                if (userId != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    RatingBadge(userId = userId, color = Color.White)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Stats Card: real numbers from the user's own jobs, applications and contracts
        if (stats.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    stats.forEachIndexed { index, (label, value) ->
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(44.dp)
                                    .background(Color.Gray.copy(alpha = 0.25f))
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(value.toString(), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = PrimaryGreen))
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(label, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, color = TextSecondary)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Options Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ProfileOptionItem(icon = Icons.Default.Edit, title = tr("ಪ್ರೊಫೈಲ್ ಸಂಪಾದಿಸಿ", "Edit Profile"), onClick = onEditProfile)
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.LightGray.copy(alpha = 0.5f)))
                ProfileOptionItem(
                    icon = Icons.Default.Language,
                    // Written in the language it switches to, so its reader can find it.
                    title = tr("Switch to English", "ಕನ್ನಡಕ್ಕೆ ಬದಲಿಸಿ"),
                    onClick = { AppLanguage.toggle(profileContext) }
                )
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.LightGray.copy(alpha = 0.5f)))
                ProfileOptionItem(
                    icon = Icons.Default.Share,
                    title = tr("ಸ್ನೇಹಿತರಿಗೆ ಹಂಚಿ", "Share App"),
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "ಒಕ್ಕಲ ಮಿತ್ರ: ಹತ್ತಿರದ ಕೃಷಿ ಕೆಲಸ ಮತ್ತು ಕಾರ್ಮಿಕರನ್ನು ಹುಡುಕಿ.\n" +
                                    "Okalla Mitra: find farm work and farm workers near you.\n" +
                                    "https://okkala-mitra.web.app"
                            )
                        }
                        profileContext.startActivity(Intent.createChooser(share, tr("ಒಕ್ಕಲ ಮಿತ್ರ ಹಂಚಿ", "Share Okalla Mitra")))
                    }
                )
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.LightGray.copy(alpha = 0.5f)))
                ProfileOptionItem(
                    icon = Icons.Default.Block,
                    title = tr("ನಿರ್ಬಂಧಿಸಿದವರು", "Blocked people"),
                    onClick = { showBlocked = true }
                )
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.LightGray.copy(alpha = 0.5f)))
                ProfileOptionItem(
                    icon = Icons.Default.Policy,
                    title = tr("ಗೌಪ್ಯತಾ ನೀತಿ", "Privacy Policy"),
                    onClick = { LegalLinks.open(profileContext, LegalLinks.PRIVACY_POLICY) }
                )
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.LightGray.copy(alpha = 0.5f)))
                ProfileOptionItem(
                    icon = Icons.Default.Logout,
                    title = tr("ಲಾಗ್ ಔಟ್", "Log Out"),
                    textColor = Color.Red,
                    onClick = onLogout
                )
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.LightGray.copy(alpha = 0.5f)))
                ProfileOptionItem(
                    icon = Icons.Default.DeleteForever,
                    title = tr("ಖಾತೆ ಅಳಿಸಿ", "Delete my account"),
                    textColor = Color.Red,
                    onClick = onDeleteAccount
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun ProfileOptionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    textColor: Color = TextPrimary,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = title, tint = if (textColor == Color.Red) Color.Red else PrimaryGreen)
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = title, color = textColor, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.weight(1f))
        Icon(Icons.Default.ChevronRight, contentDescription = "Next", tint = TextSecondary)
    }
}

@Composable
fun AuditStep(
    titleKannada: String,
    titleEnglish: String,
    timestamp: String?,
    isCompleted: Boolean,
    isPending: Boolean,
    isLast: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(
                        color = when {
                            isCompleted -> PrimaryGreen
                            isPending -> Color(0xFFFF9800).copy(alpha = 0.2f)
                            else -> Color.LightGray.copy(alpha = 0.3f)
                        },
                        shape = CircleShape
                    )
                    .border(
                        width = if (isPending) 2.dp else 0.dp,
                        color = if (isPending) Color(0xFFFF9800) else Color.Transparent,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isCompleted) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = tr("ಮುಗಿದಿದೆ", "Done"),
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                } else if (isPending) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(Color(0xFFFF9800), shape = CircleShape)
                    )
                }
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(30.dp)
                        .background(
                            if (isCompleted) PrimaryGreen else Color.LightGray.copy(alpha = 0.5f)
                        )
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tr(titleKannada, titleEnglish),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isCompleted || isPending) FontWeight.Bold else FontWeight.Normal,
                    color = if (isCompleted || isPending) TextPrimary else TextSecondary
                )
            )
            if (timestamp != null) {
                Text(
                    text = timestamp,
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                    fontSize = 11.sp
                )
            } else if (isPending) {
                Text(
                    text = tr("ಬಾಕಿ ಇದೆ", "Pending action"),
                    style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFFF9800)),
                    fontSize = 11.sp
                )
            } else {
                Text(
                    text = tr("ಕಾಯಲಾಗುತ್ತಿದೆ", "Waiting"),
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun ContractsTab(viewModel: ContractViewModel, isFarmer: Boolean, dashboardViewModel: DashboardViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedContract by remember { mutableStateOf<Contract?>(null) }
    val toastContext = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(toastContext, it, Toast.LENGTH_LONG).show() }
    }
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy HH:mm", AppLanguage.locale) }
    val shortDateFormatter = remember { SimpleDateFormat("dd MMM yyyy", AppLanguage.locale) }

    // When the state changes, update the dialog's current active contract to get the latest database fields
    LaunchedEffect(uiState) {
        if (uiState is ContractUiState.Success) {
            val list = (uiState as ContractUiState.Success).contracts
            selectedContract = list.find { it.contractId == selectedContract?.contractId }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        CompactScreenHeader(
            title = tr("ಒಪ್ಪಂದಗಳು", "Contracts"),
            subtitle = if (isFarmer) tr("ಸಕ್ರಿಯ ಕಾರ್ಮಿಕರು", "Active Workers") else tr("ಅಂಗೀಕೃತ ಕೆಲಸಗಳು", "Accepted Jobs")
        )

        when (val state = uiState) {
            is ContractUiState.Loading -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    repeat(3) { ApplicationSkeleton() }
                }
            }
            is ContractUiState.Empty -> {
                EmptyStateWidget(
                    icon = Icons.Default.Handshake,
                    kannadaText = if (isFarmer) "ಯಾವುದೇ ಸಕ್ರಿಯ ಒಪ್ಪಂದಗಳಿಲ್ಲ" else "ಯಾವುದೇ ಒಪ್ಪಂದಗಳಿಲ್ಲ",
                    englishText = if (isFarmer) "No active contracts found." else "No contracts found."
                )
            }
            is ContractUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(state.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }
            }
            is ContractUiState.Success -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.contracts) { contract ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedContract = contract },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = contract.jobTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (isFarmer) tr("ಕಾರ್ಮಿಕ", "Worker") + ": ${contract.labourerName}" else tr("ರೈತ", "Farmer") + ": ${contract.farmerName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = tr("ಕೂಲಿ", "Wage") + ": ₹${contract.agreedWage.toLong()}/${tr("ದಿನ", "day")} × ${contract.durationDays} = ₹${contract.payableAmount().toLong()}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = PrimaryGreen
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = contract.jobDate?.let { shortDateFormatter.format(it) } ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    // Status Badge
                                    val badgeColor = when (contract.contractStatus) {
                                        Contract.STATUS_ACTIVE -> MintGreen
                                        Contract.STATUS_COMPLETION_REQUESTED -> Color(0xFFFF9800).copy(alpha = 0.15f)
                                        Contract.STATUS_PAYMENT_PENDING -> Color(0xFFE91E63).copy(alpha = 0.15f)
                                        Contract.STATUS_PAID -> Color(0xFF4CAF50).copy(alpha = 0.15f)
                                        Contract.STATUS_COMPLETED -> Color(0xFF2196F3).copy(alpha = 0.15f)
                                        else -> Color.Gray.copy(alpha = 0.15f)
                                    }
                                    val badgeTextColor = when (contract.contractStatus) {
                                        Contract.STATUS_ACTIVE -> PrimaryGreen
                                        Contract.STATUS_COMPLETION_REQUESTED -> Color(0xFFFF9800)
                                        Contract.STATUS_PAYMENT_PENDING -> Color(0xFFE91E63)
                                        Contract.STATUS_PAID -> Color(0xFF4CAF50)
                                        Contract.STATUS_COMPLETED -> Color(0xFF2196F3)
                                        else -> Color.Gray
                                    }
                                    Box(
                                        modifier = Modifier
                                            .background(badgeColor, shape = RoundedCornerShape(4.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = label(contract.contractStatus),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = badgeTextColor
                                            )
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

    selectedContract?.let { contract ->
        // Detail Dialog
        Dialog(onDismissRequest = { selectedContract = null }) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp)) {
                    Text(
                        text = tr("ಒಪ್ಪಂದದ ವಿವರಗಳು", "Contract Details"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = PrimaryGreen)
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(tr("ಕೆಲಸ", "Job") + ": ${contract.jobTitle}", fontWeight = FontWeight.SemiBold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = tr("ರೈತ", "Farmer") + ": ${contract.farmerName}")
                    Text(text = tr("ಕಾರ್ಮಿಕ", "Labourer") + ": ${contract.labourerName}")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = tr("ಗೊತ್ತುಪಡಿಸಿದ ಕೂಲಿ", "Wage") + ": ₹${contract.agreedWage.toLong()}/${tr("ದಿನ", "day")} × ${contract.durationDays} ${tr("ದಿನ", "day(s)")}", color = PrimaryGreen, fontWeight = FontWeight.Bold)
                    Text(text = tr("ಒಟ್ಟು ಮೊತ್ತ", "Total") + ": ₹${contract.payableAmount().toLong()}", fontWeight = FontWeight.Bold)
                    Text(text = tr("ದಿನಾಂಕ", "Date") + ": ${contract.jobDate?.let { shortDateFormatter.format(it) } ?: ""}")
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))
                    Spacer(modifier = Modifier.height(16.dp))

                    Text(tr("ಒಪ್ಪಂದದ ಸ್ಥಿತಿ", "Contract Status") + ": ${label(contract.contractStatus)}", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))

                    Text(tr("ಆಡಿಟ್ ವಿವರಗಳು", "Audit Trail:"), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Spacer(modifier = Modifier.height(8.dp))

                    // Step 1: Created
                    AuditStep(
                        titleKannada = "ಒಪ್ಪಂದ ರಚಿಸಲಾಗಿದೆ",
                        titleEnglish = "Contract Created",
                        timestamp = contract.jobDate?.let { shortDateFormatter.format(it) },
                        isCompleted = true,
                        isPending = false
                    )

                    // Step 2: Work Done Request
                    val isStep2Completed = contract.labourerCompletionRequested
                    val isStep2Pending = !contract.labourerCompletionRequested && contract.contractStatus == Contract.STATUS_ACTIVE
                    AuditStep(
                        titleKannada = "ಕೆಲಸ ಪೂರ್ಣಗೊಳಿಸಲು ವಿನಂತಿ",
                        titleEnglish = "Work Completion Requested",
                        timestamp = contract.completionRequestedAt?.let { dateFormatter.format(it) },
                        isCompleted = isStep2Completed,
                        isPending = isStep2Pending
                    )

                    // Step 3: Approved & Paid
                    val isStep3Completed = contract.farmerApproved || contract.contractStatus == Contract.STATUS_COMPLETED || contract.contractStatus == Contract.STATUS_PAID
                    val isStep3Pending = !isStep3Completed && (contract.contractStatus == Contract.STATUS_COMPLETION_REQUESTED || contract.contractStatus == Contract.STATUS_PAYMENT_PENDING)
                    AuditStep(
                        titleKannada = "ಅನುಮೋದನೆ ಮತ್ತು ಪಾವತಿ",
                        titleEnglish = "Approved & Paid",
                        timestamp = (contract.paidAt ?: contract.farmerApprovedAt)?.let { dateFormatter.format(it) },
                        isCompleted = isStep3Completed,
                        isPending = isStep3Pending,
                        isLast = true
                    )

                    if (contract.paymentStatus.isNotEmpty() || contract.razorpayPaymentId.isNotEmpty() || contract.transactionId.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MintGreen, shape = RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (contract.paymentStatus.isNotEmpty()) {
                                    Text(
                                        text = tr("ಪಾವತಿ ಸ್ಥಿತಿ", "Payment Status") + ": ${label(contract.paymentStatus)}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (contract.paymentStatus == Contract.PAYMENT_CONFIRMED || contract.paymentStatus == "PAID" || contract.paymentStatus == "SUCCESS") PrimaryGreen else Color(0xFFE91E63)
                                        )
                                    )
                                }
                                if (contract.paymentMethod.isNotEmpty()) {
                                    Text(
                                        text = tr("ವಿಧಾನ", "Method") + ": ${label(contract.paymentMethod)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = TextSecondary)
                                    )
                                }
                                val txnId = if (contract.razorpayPaymentId.isNotEmpty()) contract.razorpayPaymentId else contract.transactionId
                                if (txnId.isNotEmpty()) {
                                    Text(
                                        text = tr("ವಹಿವಾಟು ಐಡಿ", "Transaction ID") + ": $txnId",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = TextSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Role-based Action Buttons
                    val busyId by viewModel.busyContractId.collectAsState()
                    val isBusy = busyId == contract.contractId
                    if (!isFarmer) {
                        LabourerContractActions(
                            contract = contract,
                            isBusy = isBusy,
                            onRequestCompletion = { viewModel.requestCompletion(contract.contractId, firstRequest = contract.workDoneAt == null) },
                            onConfirmReceived = { viewModel.confirmPaymentReceived(contract.contractId) },
                            onDispute = { viewModel.disputePayment(contract.contractId) }
                        )
                    } else {
                        FarmerContractActions(
                            contract = contract,
                            isBusy = isBusy,
                            viewModel = viewModel
                        )
                    }

                    val unpaidFrom = if (isFarmer) null else contract.unpaidRatingFrom()
                    val canRateUnpaid = unpaidFrom != null && unpaidFrom.before(Date())
                    if (unpaidFrom != null && !canRateUnpaid) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            tr("ಹಣ ಬರದಿದ್ದರೆ, ${dateFormatter.format(unpaidFrom)} ನಂತರ ರೈತರಿಗೆ ರೇಟಿಂಗ್ ನೀಡಬಹುದು.", "If you aren't paid, you can rate the farmer after ${dateFormatter.format(unpaidFrom)}."),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    if (contract.contractStatus == Contract.STATUS_COMPLETED || canRateUnpaid) {
                        Spacer(modifier = Modifier.height(16.dp))
                        RateContractSection(
                            contractId = contract.contractId,
                            targetId = if (isFarmer) contract.labourerId else contract.farmerId,
                            targetName = if (isFarmer) contract.labourerName else contract.farmerName,
                            unpaid = canRateUnpaid
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    val otherId = if (isFarmer) contract.labourerId else contract.farmerId
                    val otherName = if (isFarmer) contract.labourerName else contract.farmerName
                    ReportButton(Report.TYPE_USER, otherId, tr("$otherName ಅವರ ಬಗ್ಗೆ ವರದಿ ಮಾಡಿ", "Report $otherName"), Modifier.fillMaxWidth())
                    BlockButton(otherId, otherName, Modifier.fillMaxWidth())
                    TextButton(onClick = { selectedContract = null }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("ಮುಚ್ಚಿ", "Close"), color = TextSecondary)
                    }
                }
            }
        }
    }
}


// --- Contract actions (UPI / cash settlement, two-party confirmation) ---

@Composable
private fun StatusNote(text: String, background: Color = MintGreen, color: Color = PrimaryGreen) {
    Surface(modifier = Modifier.fillMaxWidth(), color = background, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = color,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun LabourerContractActions(
    contract: Contract,
    isBusy: Boolean,
    onRequestCompletion: () -> Unit,
    onConfirmReceived: () -> Unit,
    onDispute: () -> Unit
) {
    when (contract.contractStatus) {
        Contract.STATUS_ACTIVE -> Button(
            onClick = onRequestCompletion,
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
        ) { Text(tr("ಕೆಲಸ ಮುಗಿದಿದೆ ಎಂದು ವಿನಂತಿಸಿ", "Request Completion")) }

        Contract.STATUS_COMPLETION_REQUESTED -> StatusNote(
            tr("ವಿನಂತಿಯನ್ನು ಕಳುಹಿಸಲಾಗಿದೆ\n(ರೈತರ ಅನುಮೋದನೆಗಾಗಿ ಕಾಯಲಾಗುತ್ತಿದೆ)", "Completion Requested\n(Waiting for Farmer's Approval)")
        )

        Contract.STATUS_PAYMENT_PENDING -> StatusNote(
            tr("ರೈತರು ₹${contract.payableAmount().toLong()} ಪಾವತಿಸಬೇಕಿದೆ", "Waiting for the farmer to pay ₹${contract.payableAmount().toLong()}"),
            background = Color(0xFFFFF3E0), color = Color(0xFFE65100)
        )

        Contract.STATUS_PAID -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StatusNote(
                tr("ರೈತರು ₹${contract.payableAmount().toLong()} ಪಾವತಿಸಿದ್ದಾರೆ (${label(contract.paymentMethod)}). ಹಣ ಬಂದಿದೆಯೇ?", "The farmer says they paid ₹${contract.payableAmount().toLong()} (${label(contract.paymentMethod)}). Did you receive it?")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onDispute, enabled = !isBusy, modifier = Modifier.weight(1f)) {
                    Text(tr("ಬಂದಿಲ್ಲ", "Not received"))
                }
                Button(
                    onClick = onConfirmReceived,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text(tr("ಬಂದಿದೆ", "Received")) }
            }
        }

        Contract.STATUS_COMPLETED -> StatusNote(tr("ಪೂರ್ಣಗೊಂಡಿದೆ", "Completed and paid ✓"))
    }
}

@Composable
private fun FarmerContractActions(
    contract: Contract,
    isBusy: Boolean,
    viewModel: ContractViewModel
) {
    val context = LocalContext.current
    var upiId by remember(contract.labourerId) { mutableStateOf<String?>(null) }
    var showCashConfirm by remember { mutableStateOf(false) }
    var upiReference by remember { mutableStateOf("") }
    val amount = contract.payableAmount()

    LaunchedEffect(contract.labourerId, contract.contractStatus) {
        if (contract.contractStatus == Contract.STATUS_PAYMENT_PENDING) {
            upiId = viewModel.labourerUpiId(contract.labourerId)
        }
    }

    when (contract.contractStatus) {
        Contract.STATUS_ACTIVE -> StatusNote(tr("ಕೆಲಸ ನಡೆಯುತ್ತಿದೆ", "Work in progress"))

        Contract.STATUS_COMPLETION_REQUESTED -> Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.rejectCompletionRequest(contract.contractId) },
                enabled = !isBusy,
                modifier = Modifier.weight(1f)
            ) { Text(tr("ತಿರಸ್ಕರಿಸಿ", "Reject")) }
            Button(
                onClick = { viewModel.approveCompletion(contract.contractId) },
                enabled = !isBusy,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
            ) { Text(tr("ಅನುಮೋದಿಸಿ", "Approve")) }
        }

        Contract.STATUS_PAYMENT_PENDING -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (contract.paymentStatus == Contract.PAYMENT_DISPUTED) {
                StatusNote(
                    tr("ಕಾರ್ಮಿಕರು ಹಣ ಬಂದಿಲ್ಲ ಎಂದಿದ್ದಾರೆ. ಪರಿಶೀಲಿಸಿ ಮತ್ತೆ ಪಾವತಿಸಿ.", "The worker says the payment did not arrive. Please check and pay again."),
                    background = Color(0xFFFFEBEE), color = Color(0xFFC62828)
                )
            }
            StatusNote(
                tr("${contract.labourerName} ಅವರಿಗೆ ₹${amount.toLong()} ಪಾವತಿಸಿ", "Pay ₹${amount.toLong()} to ${contract.labourerName}"),
                background = Color(0xFFFFF3E0), color = Color(0xFFE65100)
            )
            val vpa = upiId
            if (!vpa.isNullOrBlank()) {
                Button(
                    onClick = {
                        val uri = Uri.parse("upi://pay").buildUpon()
                            .appendQueryParameter("pa", vpa)
                            .appendQueryParameter("pn", contract.labourerName)
                            .appendQueryParameter("am", String.format(Locale.US, "%.2f", amount))
                            .appendQueryParameter("cu", "INR")
                            .appendQueryParameter("tn", "Okalla Mitra: ${contract.jobTitle}".take(50))
                            .build()
                        try {
                            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW, uri), tr("UPI ಮೂಲಕ ಪಾವತಿಸಿ", "Pay with UPI")))
                        } catch (e: android.content.ActivityNotFoundException) {
                            Toast.makeText(context, tr("UPI ಆ್ಯಪ್ ಕಂಡುಬಂದಿಲ್ಲ", "No UPI app found"), Toast.LENGTH_LONG).show()
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) { Text(tr("UPI ಮೂಲಕ ಪಾವತಿಸಿ", "Pay via UPI")) }
                OutlinedTextField(
                    value = upiReference,
                    onValueChange = { upiReference = it.filter { ch -> ch.isLetterOrDigit() }.take(30) },
                    label = { Text(tr("UPI ಉಲ್ಲೇಖ ಸಂಖ್ಯೆ (ಐಚ್ಛಿಕ)", "UPI ref no. (optional)")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { viewModel.markPaid(contract.contractId, Contract.METHOD_UPI, upiReference) },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) { Text(tr("UPI ಮೂಲಕ ಪಾವತಿಸಿದ್ದೇನೆ", "I paid via UPI")) }
            } else if (vpa != null) {
                Text(
                    tr("ಈ ಕಾರ್ಮಿಕರು UPI ID ಸೇರಿಸಿಲ್ಲ", "This worker has not added a UPI ID."),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            OutlinedButton(
                onClick = { showCashConfirm = true },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) { Text(tr("ನಗದು ನೀಡಿದ್ದೇನೆ", "I paid in cash")) }
        }

        Contract.STATUS_PAID -> StatusNote(
            tr("ಪಾವತಿ ದಾಖಲಿಸಲಾಗಿದೆ. ಕಾರ್ಮಿಕರ ದೃಢೀಕರಣಕ್ಕಾಗಿ ಕಾಯಲಾಗುತ್ತಿದೆ", "Payment recorded. Waiting for the worker to confirm.")
        )

        Contract.STATUS_COMPLETED -> StatusNote(tr("ಪೂರ್ಣಗೊಂಡಿದೆ", "Completed and paid ✓"))
    }

    if (showCashConfirm) {
        AlertDialog(
            onDismissRequest = { showCashConfirm = false },
            title = { Text(tr("ನಗದು ಪಾವತಿ", "Cash payment")) },
            text = { Text(tr("${contract.labourerName} ಅವರಿಗೆ ₹${amount.toLong()} ನಗದು ನೀಡಿದ್ದೀರಾ?", "Did you hand ₹${amount.toLong()} in cash to ${contract.labourerName}?")) },
            confirmButton = {
                TextButton(onClick = {
                    showCashConfirm = false
                    viewModel.markPaid(contract.contractId, Contract.METHOD_CASH, "")
                }) { Text(tr("ಹೌದು", "Yes")) }
            },
            dismissButton = {
                TextButton(onClick = { showCashConfirm = false }) { Text(tr("ಇಲ್ಲ", "No")) }
            }
        )
    }
}

/** Real profile numbers, computed from the same ViewModels the tabs use. */
@Composable
private fun profileStats(isFarmer: Boolean): List<Pair<String, Int>> {
    val contractState by hiltViewModel<ContractViewModel>().uiState.collectAsState()
    val contractList = (contractState as? ContractUiState.Success)?.contracts.orEmpty()
    val completed = contractList.count { it.contractStatus == Contract.STATUS_COMPLETED }
    return if (isFarmer) {
        val jobsState by hiltViewModel<FarmerJobsViewModel>().uiState.collectAsState()
        val jobs = (jobsState as? FarmerJobsUiState.Success)?.jobs.orEmpty()
        listOf(
            tr("ತೆರೆದ ಕೆಲಸ", "Open jobs") to jobs.count { it.status == Job.STATUS_OPEN && !it.isExpired() },
            tr("ನೇಮಕ", "Workers hired") to contractList.size,
            tr("ಮುಕ್ತಾಯ", "Completed") to completed
        )
    } else {
        val appsState by hiltViewModel<LabourerApplicationsViewModel>().uiState.collectAsState()
        val apps = (appsState as? LabourerApplicationsUiState.Success)?.applications.orEmpty()
        listOf(
            tr("ಅರ್ಜಿಗಳು", "Applied") to apps.size,
            tr("ಸಿಕ್ಕ ಕೆಲಸ", "Jobs got") to contractList.size,
            tr("ಮುಕ್ತಾಯ", "Completed") to completed
        )
    }
}
