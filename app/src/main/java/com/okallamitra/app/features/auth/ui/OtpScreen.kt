package com.okallamitra.app.features.auth.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.*
import kotlinx.coroutines.delay

private const val OTP_LENGTH = 6

@Composable
fun OtpScreen(
    phoneNumber: String,
    authState: AuthState,
    onVerifyOtp: (String) -> Unit,
    onResendOtp: () -> Unit,
    onNavigateBack: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var seconds by remember { mutableIntStateOf(30) }
    val loading = authState is AuthState.Loading
    val haptics = LocalHapticFeedback.current
    val shake = remember { Animatable(0f) }
    val focus = remember { FocusRequester() }

    LaunchedEffect(seconds) {
        if (seconds > 0) {
            delay(1000L)
            seconds--
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(authState) {
        if (authState is AuthState.Error) {
            error = authState.message
            code = ""
            haptics.performHapticFeedback(HapticFeedbackType.Reject)
            // Pushed sideways, then a loose spring does the shaking.
            shake.snapTo(1f)
            shake.animateTo(0f, spring(dampingRatio = 0.2f, stiffness = 900f))
            focus.requestFocus()
        }
    }

    StatusBarIcons(dark = true)
    Column(
        Modifier.fillMaxSize().background(SurfaceWhite).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)
    ) {
        IconButton(onClick = onNavigateBack, enabled = !loading, modifier = Modifier.offset(x = (-12).dp).padding(vertical = 8.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr("ಹಿಂದೆ", "Back"))
        }
        Text(tr("ಒಟಿಪಿ ನಮೂದಿಸಿ", "Enter the code"), style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(
            tr("+91 $phoneNumber ಗೆ ಕಳುಹಿಸಿದ 6 ಅಂಕಿಗಳು", "6 digits, sent to +91 $phoneNumber"),
            style = MaterialTheme.typography.bodyLarge, color = TextSecondary
        )
        Spacer(Modifier.height(32.dp))
        BasicTextField(
            value = code,
            onValueChange = {
                val digits = it.filter(Char::isDigit).take(OTP_LENGTH)
                if (digits == code) return@BasicTextField
                code = digits
                error = null
                // The last digit sends it: no button to find.
                if (digits.length == OTP_LENGTH) onVerifyOtp(digits)
            },
            enabled = !loading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focus)
                .semantics { contentType = ContentType.SmsOtpCode }
                .graphicsLayer { translationX = shake.value * 18.dp.toPx() },
            decorationBox = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(OTP_LENGTH) { i -> Digit(code.getOrNull(i), active = i == code.length && !loading, failed = error != null, Modifier.weight(1f)) }
                }
            }
        )
        Spacer(Modifier.height(10.dp))
        ErrorLine(error)
        Spacer(Modifier.height(20.dp))
        AppButton(
            tr("ದೃಢೀಕರಿಸಿ", "Verify & Continue"), onClick = { onVerifyOtp(code) },
            enabled = code.length == OTP_LENGTH, loading = loading, height = 56.dp, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        AnimatedContent(seconds > 0, label = "resend", modifier = Modifier.align(Alignment.CenterHorizontally)) { waiting ->
            Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
                if (waiting) {
                    Text(
                        tr("ಕೋಡ್ ಮರುಕಳುಹಿಸಲು $seconds ಸೆಕೆಂಡು ಕಾಯಿರಿ", "Resend OTP in ${seconds}s"),
                        style = MaterialTheme.typography.bodyMedium, color = TextSecondary
                    )
                } else {
                    TextButton(onClick = { seconds = 30; onResendOtp() }, enabled = !loading) {
                        Text(tr("ಒಟಿಪಿ ಮರುಕಳುಹಿಸಿ", "Resend OTP"), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun Digit(digit: Char?, active: Boolean, failed: Boolean, modifier: Modifier) {
    val edge by animateColorAsState(
        when {
            failed -> AlertRed
            active || digit != null -> PrimaryGreen
            else -> DividerGrey
        }, label = "edge"
    )
    val pop = animateFloatAsState(if (digit != null) 1f else 0.4f, spring(dampingRatio = 0.5f, stiffness = 700f), label = "pop")
    Box(
        modifier
            .height(60.dp)
            .background(if (digit != null) MintGreen else SurfaceWhite, RoundedCornerShape(16.dp))
            .border(if (active) 2.dp else 1.dp, edge, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (digit != null) Text(
            digit.toString(), style = MaterialTheme.typography.headlineSmall, color = PrimaryGreen,
            modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value }
        )
    }
}
