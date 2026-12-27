package com.okallamitra.app.features.auth.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okallamitra.app.features.account.ui.LegalLinks
import com.okallamitra.app.i18n.LanguageToggle
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.*
import kotlin.math.PI

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhoneInputScreen(
    authState: AuthState,
    onSendOtp: (String) -> Unit,
    onNavigateToOtp: (String) -> Unit
) {
    var phone by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    // Only a request made from this screen opens the OTP page. The state stays "sent" afterwards,
    // so without this, going back from the OTP page would bounce straight to it again.
    var requested by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(authState) {
        if (!requested) return@LaunchedEffect
        if (authState is AuthState.Error) {
            requested = false
            error = authState.message
            haptics.performHapticFeedback(HapticFeedbackType.Reject)
        } else if (authState is AuthState.OtpSent) {
            requested = false
            onNavigateToOtp(phone)
        }
    }

    val send = {
        if (phone.length == 10) {
            requested = true
            onSendOtp(phone)
        } else {
            error = tr("ಸರಿಯಾದ ಸಂಖ್ಯೆಯನ್ನು ನಮೂದಿಸಿ", "Enter a valid 10-digit number")
            haptics.performHapticFeedback(HapticFeedbackType.Reject)
        }
    }

    StatusBarIcons(dark = false)

    // The one staged moment: the sun comes up as the form settles in.
    val rise = remember { Animatable(0f) }
    val settle = remember { Animatable(1f) }
    LaunchedEffect(Unit) { rise.animateTo(1f, tween(1600, easing = Glide)) }
    LaunchedEffect(Unit) { settle.animateTo(0f, spring(dampingRatio = 0.85f, stiffness = 180f)) }
    val wind = rememberInfiniteTransition(label = "wind").animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "wind"
    )

    BoxWithConstraints(Modifier.fillMaxSize().background(SurfaceWhite)) {
        val typing = WindowInsets.isImeVisible
        val sceneHeight by animateDpAsState(maxHeight * if (typing) 0.27f else 0.5f, spring(stiffness = 300f), label = "scene")

        Box(Modifier.fillMaxWidth().height(sceneHeight + 32.dp)) {
            FieldScene(Modifier.fillMaxSize(), rise = { rise.value }, wind = { wind.value })
            Row(
                Modifier.statusBarsPadding().padding(start = 20.dp, end = 12.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrandMark(56.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("ಒಕ್ಕಲ ಮಿತ್ರ", style = MaterialTheme.typography.headlineMedium, color = SurfaceWhite)
                    Text("Okkala Mitra", style = MaterialTheme.typography.titleSmall, color = SurfaceWhite.copy(alpha = 0.9f))
                }
                LanguageToggle(Modifier.background(PrimaryDark.copy(alpha = 0.35f), CircleShape), color = SurfaceWhite)
            }
        }

        Column(
            Modifier
                .padding(top = sceneHeight)
                .fillMaxSize()
                .graphicsLayer { translationY = settle.value * 120.dp.toPx() }
                .background(SurfaceWhite, RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                .imePadding()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(24.dp)
        ) {
            Text(tr("ನಿಮ್ಮ ಮೊಬೈಲ್ ಸಂಖ್ಯೆ", "Your mobile number"), style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Text(
                tr("ಈ ಸಂಖ್ಯೆಗೆ ಒಂದು ಒಟಿಪಿ ಕಳುಹಿಸುತ್ತೇವೆ.", "We'll send a one-time code to it."),
                style = MaterialTheme.typography.bodyMedium, color = TextSecondary
            )
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = {
                    if (it.length <= 10 && it.all(Char::isDigit)) {
                        phone = it
                        error = null
                    }
                },
                enabled = authState !is AuthState.Loading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { send() }),
                prefix = { Text("+91  ", style = MaterialTheme.typography.titleLarge, color = TextSecondary) },
                placeholder = { Text("98765 43210", style = MaterialTheme.typography.titleLarge, color = TextSecondary.copy(alpha = 0.35f)) },
                isError = error != null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = appFieldColors(),
                textStyle = MaterialTheme.typography.titleLarge.copy(letterSpacing = 1.5.sp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            ErrorLine(error)
            Spacer(Modifier.height(10.dp))
            AppButton(
                tr("ಒಟಿಪಿ ಕಳುಹಿಸಿ", "Send OTP"), onClick = send,
                loading = authState is AuthState.Loading, height = 56.dp, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
            Text(
                tr("ಮುಂದುವರಿಯುವ ಮೂಲಕ ನೀವು 18+ ವಯಸ್ಸಿನವರು ಮತ್ತು ಗೌಪ್ಯತಾ ನೀತಿಗೆ ಒಪ್ಪುತ್ತೀರಿ.", "By continuing you confirm you are 18+ and agree to our Privacy Policy."),
                style = MaterialTheme.typography.bodySmall, color = TextSecondary
            )
            val context = LocalContext.current
            TextButton(
                onClick = { LegalLinks.open(context, LegalLinks.PRIVACY_POLICY) },
                contentPadding = PaddingValues(0.dp)
            ) { Text(tr("ಗೌಪ್ಯತಾ ನೀತಿ ಓದಿ", "Read Privacy Policy"), style = MaterialTheme.typography.titleSmall) }
        }
    }
}
