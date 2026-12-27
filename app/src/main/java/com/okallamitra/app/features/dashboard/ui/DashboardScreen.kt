package com.okallamitra.app.features.dashboard.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.okallamitra.app.features.account.ui.DeleteAccountDialog
import com.okallamitra.app.features.account.ui.DeleteAccountViewModel
import com.okallamitra.app.features.notifications.ui.NotificationViewModel
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.*

enum class DashboardTab {
    MY_JOBS, CREATE_JOB, JOB_FEED, MY_APPLICATIONS, CONTRACTS, NOTIFICATIONS, PROFILE
}

/** Tabs whose top is the field scene, so the status bar needs light icons over it. */
private val SceneTabs = setOf(DashboardTab.MY_JOBS, DashboardTab.JOB_FEED, DashboardTab.PROFILE)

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

    LaunchedEffect(Unit) { dashboardViewModel.loadUserProfileAndData() }

    // Android 13+ needs a runtime grant before any push notification can be shown.
    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* No-op: in-app Alerts tab still works if denied */ }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val unreadCount by notificationViewModel.unreadCount.collectAsState()
    DeleteAccountDialog(viewModel = deleteAccountViewModel, onDeleted = onAccountDeleted)

    val tabs = if (isFarmer) {
        listOf(DashboardTab.MY_JOBS, DashboardTab.CREATE_JOB, DashboardTab.CONTRACTS, DashboardTab.NOTIFICATIONS, DashboardTab.PROFILE)
    } else {
        listOf(DashboardTab.JOB_FEED, DashboardTab.MY_APPLICATIONS, DashboardTab.CONTRACTS, DashboardTab.NOTIFICATIONS, DashboardTab.PROFILE)
    }
    val name = (if (isFarmer) dashboardViewModel.farmerProfile?.name else dashboardViewModel.labourerName)
        ?.takeIf { it.isNotBlank() }

    // Only the first load blanks the screen; coming back from "Edit profile" refreshes quietly.
    if (dashboardViewModel.isProfileLoading && userProfile == null) {
        StatusBarIcons(dark = true)
        LoadingCards(count = 5, modifier = Modifier.safeDrawingPadding().padding(16.dp))
        return
    }

    StatusBarIcons(dark = activeTab !in SceneTabs)
    Column(Modifier.fillMaxSize()) {
        // Keeps each tab's scroll position and half-filled fields while another tab is open.
        val saved = rememberSaveableStateHolder()
        AnimatedContent(
            targetState = activeTab,
            modifier = Modifier.weight(1f).fillMaxWidth().consumeWindowInsets(WindowInsets.navigationBars),
            transitionSpec = {
                // Moves the way the indicator moves.
                val direction = if (tabs.indexOf(targetState) >= tabs.indexOf(initialState)) 1 else -1
                (slideInHorizontally(tween(300, easing = Glide)) { direction * it / 6 } + fadeIn(tween(200, 60))) togetherWith
                    (slideOutHorizontally(tween(300, easing = Glide)) { -direction * it / 6 } + fadeOut(tween(110)))
            },
            label = "tab"
        ) { tab ->
            saved.SaveableStateProvider(tab) {
                // Each tab creates its ViewModel on first open, so a farmer never runs the labourer's
                // feed, location request or listeners (and vice versa).
                when (tab) {
                    DashboardTab.MY_JOBS -> FarmerJobsTab(
                        userName = name,
                        viewModel = hiltViewModel(),
                        applicantsViewModel = hiltViewModel(),
                        onPostJob = { selectedTab = DashboardTab.CREATE_JOB }
                    )
                    DashboardTab.CREATE_JOB -> CreateJobTab(viewModel = hiltViewModel(), voice = hiltViewModel(), onJobCreated = { selectedTab = DashboardTab.MY_JOBS })
                    DashboardTab.JOB_FEED -> JobFeedTab(userName = name, viewModel = hiltViewModel())
                    DashboardTab.MY_APPLICATIONS -> LabourerApplicationsTab(
                        viewModel = hiltViewModel(),
                        onFindJobs = { selectedTab = DashboardTab.JOB_FEED }
                    )
                    DashboardTab.CONTRACTS -> ContractsTab(viewModel = hiltViewModel(), isFarmer = isFarmer)
                    DashboardTab.NOTIFICATIONS -> NotificationsTab(viewModel = notificationViewModel)
                    DashboardTab.PROFILE -> {
                        LaunchedEffect(Unit) { dashboardViewModel.refreshDisplayName() }
                        ProfileTab(
                            userId = userProfile?.uid,
                            userName = name ?: userProfile?.phone ?: "User",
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
        if (userProfile != null) TabBar(tabs, activeTab, unreadCount) { selectedTab = it }
    }
}

private fun tabLook(tab: DashboardTab): Triple<ImageVector, ImageVector, String> = when (tab) {
    DashboardTab.MY_JOBS -> Triple(Icons.Outlined.Agriculture, Icons.Rounded.Agriculture, tr("ನನ್ನ ಕೆಲಸ", "My Jobs"))
    DashboardTab.CREATE_JOB -> Triple(Icons.Outlined.AddCircleOutline, Icons.Rounded.AddCircle, tr("ಕೆಲಸ ಹಾಕಿ", "Post"))
    DashboardTab.JOB_FEED -> Triple(Icons.Outlined.WorkOutline, Icons.Rounded.Work, tr("ಕೆಲಸಗಳು", "Jobs"))
    DashboardTab.MY_APPLICATIONS -> Triple(Icons.Outlined.AssignmentTurnedIn, Icons.Rounded.AssignmentTurnedIn, tr("ಅರ್ಜಿಗಳು", "Applied"))
    DashboardTab.CONTRACTS -> Triple(Icons.Outlined.Handshake, Icons.Rounded.Handshake, tr("ಒಪ್ಪಂದ", "Contracts"))
    DashboardTab.NOTIFICATIONS -> Triple(Icons.Outlined.Notifications, Icons.Rounded.Notifications, tr("ಸೂಚನೆ", "Alerts"))
    DashboardTab.PROFILE -> Triple(Icons.Outlined.AccountCircle, Icons.Rounded.AccountCircle, tr("ಪ್ರೊಫೈಲ್", "Profile"))
}

/** Bottom bar with one pill that springs along to the open tab. */
@Composable
private fun TabBar(tabs: List<DashboardTab>, active: DashboardTab, unread: Int, onSelect: (DashboardTab) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val position = animateFloatAsState(
        tabs.indexOf(active).coerceAtLeast(0).toFloat(), spring(dampingRatio = 0.72f, stiffness = 420f), label = "pill"
    )
    Surface(color = SurfaceWhite, shadowElevation = 12.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(68.dp)
                .selectableGroup()
                .drawBehind {
                    val slot = size.width / tabs.size
                    val pill = Size(58.dp.toPx(), 32.dp.toPx())
                    drawRoundRect(
                        MintGreen, Offset(slot * (position.value + 0.5f) - pill.width / 2, 8.dp.toPx()), pill, CornerRadius(pill.height / 2)
                    )
                }
        ) {
            tabs.forEach { tab ->
                val selected = tab == active
                val (outlined, filled, text) = tabLook(tab)
                val ink by animateColorAsState(if (selected) PrimaryGreen else TextSecondary, label = "tabInk")
                val lift = animateFloatAsState(if (selected) 1.1f else 1f, spring(dampingRatio = 0.4f, stiffness = 600f), label = "lift")
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected, role = Role.Tab, indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            if (!selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(tab)
                        }
                        .padding(top = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BadgedBox(
                        badge = {
                            if (tab == DashboardTab.NOTIFICATIONS && unread > 0) {
                                Badge(containerColor = AlertRed, contentColor = SurfaceWhite) { Text(if (unread > 9) "9+" else "$unread") }
                            }
                        },
                        modifier = Modifier.graphicsLayer { scaleX = lift.value; scaleY = lift.value }
                    ) {
                        Crossfade(selected, label = "tabIcon") {
                            Icon(if (it) filled else outlined, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
                        }
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(
                        text, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    )
                }
            }
        }
    }
}

/** The field at this hour, behind a greeting. Tops the two home tabs. */
@Composable
fun SceneHeader(userName: String?, subtitle: String, modifier: Modifier = Modifier, below: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxWidth()) {
        FieldScene(Modifier.matchParentSize().padding(bottom = 26.dp), horizon = 0.76f)
        Column(Modifier.statusBarsPadding().padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(14.dp))
            Text(
                tr("ನಮಸ್ಕಾರ", "Namaskara") + (userName?.let { ", ${it.substringBefore(' ')}" } ?: ""),
                style = MaterialTheme.typography.headlineMedium, color = SurfaceWhite, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = SunRoom - 20.dp)
            )
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SurfaceWhite)
            Spacer(Modifier.height(64.dp))
            below()
        }
    }
}
