package com.okallamitra.app.features.dashboard.ui

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.okallamitra.app.features.jobs.data.model.VoiceJob
import com.okallamitra.app.features.jobs.ui.VoiceJobViewModel
import com.okallamitra.app.features.jobs.ui.VoiceJobViewModel.Phase
import com.okallamitra.app.features.jobs.ui.voiceDate
import com.okallamitra.app.i18n.AppLanguage
import com.okallamitra.app.i18n.label
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.TimeZone

/** Top of the job form: say the job instead of typing it. */
@Composable
fun VoiceJobCard(onStart: () -> Unit) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onStart()
        else Toast.makeText(context, tr("ಮೈಕ್ ಅನುಮತಿ ಬೇಕು. ನೀವು ಟೈಪ್ ಕೂಡ ಮಾಡಬಹುದು.", "The microphone needs your permission. You can also type."), Toast.LENGTH_LONG).show()
    }
    val source = remember { MutableInteractionSource() }
    Surface(
        onClick = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) onStart()
            else launcher.launch(Manifest.permission.RECORD_AUDIO)
        },
        color = PrimaryGreen, contentColor = SurfaceWhite, shape = RoundedCornerShape(24.dp), interactionSource = source,
        modifier = Modifier.fillMaxWidth().pressScale(source)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = CircleShape, color = Turmeric, contentColor = PrimaryDark) {
                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.padding(14.dp).size(28.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("ಮಾತಾಡಿ, ಸಾಕು", "Just say it"), style = MaterialTheme.typography.titleLarge)
                Text(
                    tr("“ನಾಳೆ ಕಟಾವಿಗೆ ಐದು ಜನ ಬೇಕು”", "“I need five people for harvesting tomorrow”"),
                    style = MaterialTheme.typography.bodyMedium, color = SurfaceWhite.copy(alpha = 0.85f)
                )
            }
        }
    }
}

/** The conversation. [onUse] gets the finished job; `post` says whether to post it right away. */
@Composable
fun VoiceJobSheet(viewModel: VoiceJobViewModel, onDismiss: () -> Unit, onUse: (job: VoiceJob, post: Boolean) -> Unit) {
    DisposableEffect(Unit) {
        viewModel.start()
        onDispose(viewModel::stop)
    }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(viewModel.phase) {
        if (viewModel.phase == Phase.LISTENING) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
    val draft = viewModel.draft
    val complete = draft.nextMissing() == null

    AppSheet(onDismiss) { close ->
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            AnimatedContent(viewModel.question, label = "question") { question ->
                Text(
                    question, style = MaterialTheme.typography.headlineSmall, color = TextPrimary, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).wrapContentHeight()
                )
            }
            Spacer(Modifier.height(16.dp))
            MicButton(viewModel.phase, viewModel.level, viewModel::onMicTap)
            Text(
                viewModel.problem ?: viewModel.heard.takeIf(String::isNotBlank)?.let { "“$it”" } ?: when (viewModel.phase) {
                    Phase.LISTENING -> tr("ಕೇಳುತ್ತಿದ್ದೇನೆ…", "Listening…")
                    Phase.WAITING -> if (complete) tr("ಬದಲಿಸಲು ಮೈಕ್ ಒತ್ತಿ ಹೇಳಿ", "To change something, tap and say it") else tr("ಮೈಕ್ ಒತ್ತಿ ಮಾತಾಡಿ", "Tap and speak")
                    else -> ""
                },
                style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                color = if (viewModel.problem != null) AlertRed else TextSecondary,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).wrapContentHeight()
            )
        }
        Spacer(Modifier.height(12.dp))
        Understood(draft)
        AnimatedVisibility(complete) {
            Column(Modifier.padding(top = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppButton(tr("ಕೆಲಸ ಪೋಸ್ಟ್ ಮಾಡಿ", "Post job"), { close(); onUse(draft, true) }, height = 56.dp, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(10.dp))
        AppButton(
            tr("ಟೈಪ್ ಮಾಡಿ ಬದಲಿಸುತ್ತೇನೆ", "I'll type the rest"), { close(); onUse(draft, false) },
            kind = ButtonKind.Soft, modifier = Modifier.fillMaxWidth()
        )
        Text(
            tr("ನಿಮ್ಮ ಮಾತನ್ನು ಅರ್ಥಮಾಡಿಕೊಳ್ಳಲು ಫೋನ್‌ನ ಧ್ವನಿ ಸೇವೆ ಮತ್ತು Sarvam AI ಬಳಸುತ್ತೇವೆ.", "Your phone's voice service and Sarvam AI are used to understand what you say."),
            style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        )
    }
}

/** The five things a job needs; each lights up as it is understood. */
@Composable
private fun Understood(job: VoiceJob) {
    val day = remember(job.date, AppLanguage.isKannada) {
        job.date?.let(::voiceDate)?.let {
            SimpleDateFormat("EEE, d MMM", AppLanguage.locale).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(it)
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Piece(tr("ಕೆಲಸ", "Work"), job.category?.let(::label), Modifier.weight(1.3f))
            Piece(tr("ಜನ", "People"), job.workers?.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Piece(tr("ಯಾವಾಗ", "When"), day, Modifier.weight(1.3f))
            Piece(tr("ದಿನ", "Days"), job.days?.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Piece(tr("ಒಬ್ಬರಿಗೆ ದಿನಕ್ಕೆ", "Each, a day"), job.wage?.let { rupees(it.toDouble()) }, Modifier.weight(1.3f))
            Piece(tr("ಒಟ್ಟು", "Total"), job.totalWages()?.let(::rupees), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Piece(label: String, value: String?, modifier: Modifier) {
    val fill by androidx.compose.animation.animateColorAsState(if (value == null) QuietTint else MintGreen, label = "piece")
    Surface(modifier, color = fill, shape = RoundedCornerShape(16.dp)) {
        Fact(label, value ?: "–", Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
    }
}

/** Rings follow the voice while listening. */
@Composable
private fun MicButton(phase: Phase, level: Float, onTap: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val loud = animateFloatAsState(if (phase == Phase.LISTENING) 0.25f + level * 0.75f else 0f, spring(stiffness = Spring.StiffnessLow), label = "voice")
    Box(Modifier.size(176.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val button = 48.dp.toPx()
            val room = size.minDimension / 2 - button
            drawCircle(Turmeric.copy(alpha = 0.18f), button + room * loud.value)
            drawCircle(Turmeric.copy(alpha = 0.35f), button + room * loud.value * 0.55f)
        }
        Surface(
            onClick = onTap, enabled = phase != Phase.THINKING, shape = CircleShape, interactionSource = source,
            color = if (phase == Phase.LISTENING) Turmeric else PrimaryGreen,
            contentColor = if (phase == Phase.LISTENING) PrimaryDark else SurfaceWhite,
            modifier = Modifier.size(96.dp).pressScale(source, 0.92f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                when (phase) {
                    Phase.THINKING -> CircularProgressIndicator(color = SurfaceWhite, strokeWidth = 3.dp, modifier = Modifier.size(36.dp))
                    Phase.SPEAKING -> Icon(Icons.Rounded.GraphicEq, tr("ಮಾತಾಡುತ್ತಿದೆ", "Speaking"), Modifier.size(44.dp))
                    Phase.LISTENING -> Icon(Icons.Rounded.Mic, tr("ಮಾತು ಮುಗಿಸಿ", "Finish speaking"), Modifier.size(44.dp))
                    Phase.WAITING -> Icon(Icons.Rounded.Mic, tr("ಮಾತಾಡಿ", "Speak"), Modifier.size(44.dp))
                }
            }
        }
    }
}
