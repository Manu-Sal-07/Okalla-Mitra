package com.okallamitra.app.features.dashboard.ui

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.okallamitra.app.features.account.ui.LegalLinks
import com.okallamitra.app.features.applications.ui.LabourerApplicationsUiState
import com.okallamitra.app.features.applications.ui.LabourerApplicationsViewModel
import com.okallamitra.app.features.blocks.ui.BlockedUsersDialog
import com.okallamitra.app.features.contracts.data.model.Contract
import com.okallamitra.app.features.contracts.ui.ContractUiState
import com.okallamitra.app.features.contracts.ui.ContractViewModel
import com.okallamitra.app.features.jobs.data.model.Job
import com.okallamitra.app.features.jobs.ui.FarmerJobsUiState
import com.okallamitra.app.features.jobs.ui.FarmerJobsViewModel
import com.okallamitra.app.features.reviews.ui.RatingBadge
import com.okallamitra.app.i18n.AppLanguage
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.*
import kotlin.math.roundToInt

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
    val context = LocalContext.current
    var showBlocked by remember { mutableStateOf(false) }
    if (showBlocked) BlockedUsersDialog(onDismiss = { showBlocked = false })

    Column(Modifier.fillMaxSize()) {
        // Stays put while the rest scrolls, so the status bar is always over the sky.
        Box(Modifier.fillMaxWidth()) {
            FieldScene(Modifier.matchParentSize(), horizon = 0.76f)
            Row(
                Modifier.statusBarsPadding().padding(start = 20.dp, end = SunRoom, top = 18.dp, bottom = 64.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.background(SurfaceWhite, CircleShape).padding(4.dp)) { Avatar(userName, size = 76.dp) }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(userName, style = MaterialTheme.typography.headlineSmall, color = SurfaceWhite, maxLines = 2)
                    Text(userRole, style = MaterialTheme.typography.bodyMedium, color = SurfaceWhite)
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (userId != null) RatingBadge(userId = userId)
            if (stats.isNotEmpty()) AppCard {
                Row(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                    stats.forEach { (label, value) ->
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            CountUp(value)
                            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
            AppCard {
                Option(Icons.Rounded.Edit, tr("ಪ್ರೊಫೈಲ್ ಸಂಪಾದಿಸಿ", "Edit Profile"), Tone.Leaf, onEditProfile)
                // Written in the language it switches to, so its reader can find it.
                Option(Icons.Rounded.Language, tr("Switch to English", "ಕನ್ನಡಕ್ಕೆ ಬದಲಿಸಿ"), Tone.Pond) { AppLanguage.toggle(context) }
                Option(Icons.Rounded.Share, tr("ಸ್ನೇಹಿತರಿಗೆ ಹಂಚಿ", "Share App"), Tone.Turmeric) {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "ಒಕ್ಕಲ ಮಿತ್ರ: ಹತ್ತಿರದ ಕೃಷಿ ಕೆಲಸ ಮತ್ತು ಕಾರ್ಮಿಕರನ್ನು ಹುಡುಕಿ.\n" +
                                "Okalla Mitra: find farm work and farm workers near you.\n" +
                                "https://okkala-mitra.web.app"
                        )
                    }
                    context.startActivity(Intent.createChooser(share, tr("ಒಕ್ಕಲ ಮಿತ್ರ ಹಂಚಿ", "Share Okalla Mitra")))
                }
            }
            AppCard {
                Option(Icons.Rounded.Block, tr("ನಿರ್ಬಂಧಿಸಿದವರು", "Blocked people"), Tone.Quiet) { showBlocked = true }
                Option(Icons.Rounded.Policy, tr("ಗೌಪ್ಯತಾ ನೀತಿ", "Privacy Policy"), Tone.Quiet) { LegalLinks.open(context, LegalLinks.PRIVACY_POLICY) }
            }
            AppCard {
                Option(Icons.AutoMirrored.Rounded.Logout, tr("ಲಾಗ್ ಔಟ್", "Log Out"), Tone.Kumkum, onLogout)
                Option(Icons.Rounded.DeleteForever, tr("ಖಾತೆ ಅಳಿಸಿ", "Delete my account"), Tone.Kumkum, onDeleteAccount)
            }
        }
    }
}

/** Counts up to [value] when it first appears, and on from there when it changes. */
@Composable
private fun CountUp(value: Int) {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(value) { shown.animateTo(value.toFloat(), tween(700, easing = Glide)) }
    Text(shown.value.roundToInt().toString(), style = MaterialTheme.typography.headlineMedium, color = PrimaryGreen)
}

@Composable
private fun Option(icon: ImageVector, title: String, tone: Tone, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon, tone, size = 40.dp)
        Spacer(Modifier.width(14.dp))
        Text(
            title, style = MaterialTheme.typography.titleSmall,
            color = if (tone == Tone.Kumkum) AlertRed else TextPrimary, modifier = Modifier.weight(1f)
        )
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
    }
}

/** Real profile numbers, computed from the same ViewModels the tabs use. */
@Composable
fun profileStats(isFarmer: Boolean): List<Pair<String, Int>> {
    val contractState by hiltViewModel<ContractViewModel>().uiState.collectAsState()
    val contracts = (contractState as? ContractUiState.Success)?.contracts.orEmpty()
    val completed = contracts.count { it.contractStatus == Contract.STATUS_COMPLETED }
    return if (isFarmer) {
        val jobsState by hiltViewModel<FarmerJobsViewModel>().uiState.collectAsState()
        val jobs = (jobsState as? FarmerJobsUiState.Success)?.jobs.orEmpty()
        listOf(
            tr("ತೆರೆದ ಕೆಲಸ", "Open jobs") to jobs.count { it.status == Job.STATUS_OPEN && !it.isExpired() },
            tr("ನೇಮಕ", "Workers hired") to contracts.size,
            tr("ಮುಕ್ತಾಯ", "Completed") to completed
        )
    } else {
        val appsState by hiltViewModel<LabourerApplicationsViewModel>().uiState.collectAsState()
        val apps = (appsState as? LabourerApplicationsUiState.Success)?.applications.orEmpty()
        listOf(
            tr("ಅರ್ಜಿಗಳು", "Applied") to apps.size,
            tr("ಸಿಕ್ಕ ಕೆಲಸ", "Jobs got") to contracts.size,
            tr("ಮುಕ್ತಾಯ", "Completed") to completed
        )
    }
}
