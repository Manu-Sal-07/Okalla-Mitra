package com.okallamitra.app.features.auth.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.okallamitra.app.i18n.LanguageToggle
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.*

@Composable
fun RoleSelectionScreen(
    profileSaveState: ProfileSaveState,
    onSaveRole: (String) -> Unit,
    onNavigateToProfile: (String) -> Unit
) {
    var role by rememberSaveable { mutableStateOf<String?>(null) }
    val loading = profileSaveState is ProfileSaveState.Loading

    LaunchedEffect(profileSaveState) {
        if (profileSaveState is ProfileSaveState.Success) role?.let(onNavigateToProfile)
    }

    StatusBarIcons(dark = true)
    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
        LanguageToggle(Modifier.align(Alignment.End))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(tr("ನೀವು ಯಾರು?", "Who are you?"), style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
            Text(
                tr("ಇದನ್ನು ನಂತರ ಬದಲಾಯಿಸಲು ಸಾಧ್ಯವಿಲ್ಲ.", "You can't change this later."),
                style = MaterialTheme.typography.bodyLarge, color = TextSecondary
            )
            Spacer(Modifier.height(4.dp))
            RoleCard(
                tr("ರೈತ", "Farmer"), tr("ನನ್ನ ಜಮೀನಿಗೆ ಕಾರ್ಮಿಕರು ಬೇಕು", "I need workers for my farm"),
                Icons.Rounded.Agriculture, Tone.Turmeric, role == "farmer", !loading
            ) { role = "farmer" }
            RoleCard(
                tr("ಕಾರ್ಮಿಕ", "Labourer"), tr("ನನಗೆ ದಿನಗೂಲಿ ಕೆಲಸ ಬೇಕು", "I want daily-wage work"),
                Icons.Rounded.Groups, Tone.Pond, role == "labourer", !loading
            ) { role = "labourer" }
            ErrorLine((profileSaveState as? ProfileSaveState.Error)?.message)
        }
        AppButton(
            tr("ಮುಂದುವರಿಯಿರಿ", "Continue"), onClick = { role?.let(onSaveRole) },
            enabled = role != null, loading = loading, height = 56.dp, modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun RoleCard(title: String, text: String, icon: ImageVector, tone: Tone, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val edge by animateColorAsState(if (selected) PrimaryGreen else DividerGrey, label = "edge")
    val fill by animateColorAsState(if (selected) MintGreen else SurfaceWhite, label = "fill")
    Surface(
        selected = selected, enabled = enabled, interactionSource = source,
        onClick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onClick() },
        shape = RoundedCornerShape(28.dp), color = fill, border = BorderStroke(if (selected) 2.dp else 1.dp, edge),
        modifier = Modifier.fillMaxWidth().pressScale(source)
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, tone, size = 88.dp, shape = RoundedCornerShape(24.dp))
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(text, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Box(Modifier.size(32.dp)) {
                androidx.compose.animation.AnimatedVisibility(selected, enter = scaleIn(spring(dampingRatio = 0.45f, stiffness = 500f)), exit = fadeOut()) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PrimaryGreen, modifier = Modifier.size(32.dp))
                }
            }
        }
    }
}
