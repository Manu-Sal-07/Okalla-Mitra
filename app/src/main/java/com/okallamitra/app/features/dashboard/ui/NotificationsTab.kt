package com.okallamitra.app.features.dashboard.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.okallamitra.app.features.notifications.data.model.AppNotification
import com.okallamitra.app.features.notifications.ui.NotificationUiState
import com.okallamitra.app.features.notifications.ui.NotificationViewModel
import com.okallamitra.app.i18n.AppLanguage
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.i18n.trSaved
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.*
import java.text.SimpleDateFormat

@Composable
fun NotificationsTab(viewModel: NotificationViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val unread by viewModel.unreadCount.collectAsState()
    val dateFormatter = remember(AppLanguage.isKannada) { SimpleDateFormat("dd MMM, h:mm a", AppLanguage.locale) }

    Column(Modifier.fillMaxSize()) {
        ScreenTitle(tr("ಸೂಚನೆಗಳು", "Alerts")) {
            AnimatedVisibility(unread > 0, exit = fadeOut()) {
                TextButton(onClick = viewModel::markAllAsRead) { Text(tr("ಎಲ್ಲಾ ಓದಿದೆ", "Mark all read")) }
            }
        }
        StateFade(uiState, Modifier.weight(1f)) { state ->
            when (state) {
                is NotificationUiState.Loading -> LoadingCards(4, Modifier.padding(horizontal = 20.dp))
                is NotificationUiState.Empty -> EmptyState(
                    Icons.Rounded.NotificationsNone,
                    tr("ಯಾವುದೇ ಸೂಚನೆಗಳಿಲ್ಲ", "No alerts yet"),
                    hint = tr("ಅರ್ಜಿ ಮತ್ತು ಕೆಲಸದ ಸುದ್ದಿ ಇಲ್ಲಿ ಬರುತ್ತದೆ.", "News about your jobs and applications comes here.")
                )
                is NotificationUiState.Error -> ErrorState(state.message)
                is NotificationUiState.Success -> LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.notifications, key = { it.notificationId }) { item ->
                        NotificationCard(item, item.createdAt?.let(dateFormatter::format).orEmpty(), Modifier.animateItem()) {
                            if (!item.isRead) viewModel.markAsRead(item.notificationId)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(item: AppNotification, time: String, modifier: Modifier, onClick: () -> Unit) {
    val (icon, tone) = when (item.type) {
        AppNotification.TYPE_APPLICATION_RECEIVED -> Icons.Rounded.PersonAdd to Tone.Pond
        AppNotification.TYPE_APPLICATION_ACCEPTED -> Icons.Rounded.CheckCircle to Tone.Leaf
        AppNotification.TYPE_APPLICATION_REJECTED -> Icons.Rounded.Cancel to Tone.Kumkum
        AppNotification.TYPE_JOB_FILLED -> Icons.Rounded.Groups to Tone.Turmeric
        else -> Icons.Rounded.Notifications to Tone.Quiet
    }
    val fill by animateColorAsState(if (item.isRead) BackgroundGreenTint else SurfaceWhite, label = "read")
    AppCard(modifier, onClick = onClick, color = fill) {
        Row(Modifier.padding(14.dp)) {
            IconTile(icon, tone, size = 44.dp, shape = CircleShape)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    trSaved(item.title), color = TextPrimary,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = if (item.isRead) FontWeight.Medium else FontWeight.Bold)
                )
                Text(trSaved(item.message), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                Text(time, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Box(Modifier.padding(start = 8.dp, top = 6.dp).size(10.dp)) {
                androidx.compose.animation.AnimatedVisibility(!item.isRead, exit = scaleOut() + fadeOut()) {
                    Box(Modifier.size(10.dp).background(PaddyGreen, CircleShape))
                }
            }
        }
    }
}
