package com.okallamitra.app.features.auth.ui

import com.okallamitra.app.i18n.tr
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.okallamitra.app.ui.theme.PrimaryGreen
import com.okallamitra.app.ui.theme.TextSecondary
import com.okallamitra.app.ui.theme.MintGreen
import com.okallamitra.app.ui.theme.TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtpScreen(
    phoneNumber: String,
    authState: AuthState,
    onVerifyOtp: (String) -> Unit,
    onResendOtp: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToRoleSelection: () -> Unit,
    onNavigateToDashboard: () -> Unit
) {
    var otpVal by remember { mutableStateOf("") }
    var errorVal by remember { mutableStateOf<String?>(null) }
    var timerSeconds by remember { mutableStateOf(30) }
    val scrollState = rememberScrollState()
    val isLoading = authState is AuthState.Loading

    // Entrance Animation values
    val alphaAnim = remember { Animatable(0f) }
    val yOffsetAnim = remember { Animatable(50f) }

    LaunchedEffect(Unit) {
        alphaAnim.animateTo(1f, animationSpec = tween(600))
    }
    LaunchedEffect(Unit) {
        yOffsetAnim.animateTo(0f, animationSpec = tween(600))
    }

    // Countdown Timer
    LaunchedEffect(key1 = timerSeconds) {
        if (timerSeconds > 0) {
            delay(1000L)
            timerSeconds--
        }
    }

    LaunchedEffect(authState) {
        when (authState) {
            is AuthState.Success -> {
                if (authState.isNewUser) {
                    onNavigateToRoleSelection()
                } else {
                    onNavigateToDashboard()
                }
            }
            is AuthState.Error -> {
                errorVal = authState.message
            }
            else -> {}
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(if (isPressed) 0.95f else 1f)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, enabled = !isLoading) {
                        Icon(
                            imageVector = Icons.Default.ArrowBackIosNew,
                            contentDescription = tr("ಹಿಂದೆ", "Back"),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = Color.Transparent
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MintGreen.copy(alpha = 0.6f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .verticalScroll(scrollState)
                    .graphicsLayer(
                        alpha = alphaAnim.value,
                        translationY = yOffsetAnim.value
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // OTP icon badge
                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .shadow(4.dp, CircleShape)
                        .background(Color.White, shape = CircleShape)
                        .border(1.5.dp, MintGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .background(MintGreen, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LockOpen,
                            contentDescription = "OTP Lock",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = tr("ಒಟಿಪಿ ನಮೂದಿಸಿ", "Enter OTP"),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        color = PrimaryGreen,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.2).sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = tr("+91 $phoneNumber ಸಂಖ್ಯೆಗೆ ಕಳುಹಿಸಲಾದ 6-ಅಂಕಿಯ ಒಟಿಪಿ ಕೋಡ್ ನಮೂದಿಸಿ", "Enter the 6-digit OTP code sent to +91 $phoneNumber"),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    textAlign = TextAlign.Center,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Card Container
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // OTP Input
                        OutlinedTextField(
                            value = otpVal,
                            onValueChange = {
                                if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                                    otpVal = it
                                    errorVal = null
                                }
                            },
                            enabled = !isLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            placeholder = {
                                Text(
                                    text = "• • • • • •",
                                    color = TextSecondary.copy(alpha = 0.4f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            },
                            isError = errorVal != null,
                            supportingText = {
                                errorVal?.let {
                                    Text(
                                        text = it,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryGreen,
                                focusedLabelColor = PrimaryGreen,
                                cursorColor = PrimaryGreen
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            textStyle = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 8.sp,
                                textAlign = TextAlign.Center,
                                color = TextPrimary
                            )
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // Verify Button
                        Button(
                            onClick = {
                                if (otpVal.length == 6) {
                                    onVerifyOtp(otpVal)
                                } else {
                                    errorVal = tr("ಸರಿಯಾದ 6-ಅಂಕಿಯ ಕೋಡ್ ನಮೂದಿಸಿ", "Enter valid 6-digit OTP")
                                }
                            },
                            enabled = !isLoading,
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .graphicsLayer(scaleX = buttonScale, scaleY = buttonScale),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryGreen,
                                disabledContainerColor = PrimaryGreen.copy(alpha = 0.6f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Text(
                                    text = tr("ದೃಢೀಕರಿಸಿ", "Verify & Continue"),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Resend Timer Label
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (timerSeconds > 0) {
                                Text(
                                    text = tr("ಕೋಡ್ ಮರುಕಳುಹಿಸಲು ${timerSeconds} ಸೆಕೆಂಡು ಕಾಯಿರಿ", "Resend OTP in ${timerSeconds}s"),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            } else {
                                TextButton(
                                    onClick = {
                                        timerSeconds = 30
                                        onResendOtp()
                                    },
                                    enabled = !isLoading
                                ) {
                                    Text(
                                        text = tr("ಒಟಿಪಿ ಮರುಕಳುಹಿಸಿ", "Resend OTP"),
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryGreen,
                                        style = MaterialTheme.typography.bodyMedium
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
