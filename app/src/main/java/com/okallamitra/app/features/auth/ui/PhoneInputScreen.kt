package com.okallamitra.app.features.auth.ui

import com.okallamitra.app.i18n.LanguageToggle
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
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import com.okallamitra.app.features.account.ui.LegalLinks
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okallamitra.app.ui.theme.MintGreen
import com.okallamitra.app.ui.theme.PrimaryGreen
import com.okallamitra.app.ui.theme.TextPrimary
import com.okallamitra.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneInputScreen(
    authState: AuthState,
    onSendOtp: (String) -> Unit,
    onNavigateToOtp: (String) -> Unit
) {
    var phoneVal by remember { mutableStateOf("") }
    var errorVal by remember { mutableStateOf<String?>(null) }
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

    LaunchedEffect(authState) {
        when (authState) {
            is AuthState.Error -> {
                errorVal = authState.message
            }
            is AuthState.OtpSent -> {
                onNavigateToOtp(phoneVal)
            }
            else -> {}
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val buttonScale by animateFloatAsState(if (isPressed) 0.95f else 1f)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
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
                LanguageToggle(modifier = Modifier.align(Alignment.End))

                // Brand Icon Circle with subtle inner border and shadow
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .shadow(4.dp, CircleShape)
                        .background(Color.White, shape = CircleShape)
                        .border(1.5.dp, MintGreen, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .background(MintGreen, shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Agriculture,
                            contentDescription = "App Logo",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "ಒಕ್ಕಲ ಮಿತ್ರ",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        color = PrimaryGreen,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Okkala Mitra",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.sp
                    ),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Main card container for inputs
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text(
                            text = tr("ಮೊಬೈಲ್ ಸಂಖ್ಯೆ ಪರಿಶೀಲನೆ", "Phone Verification"),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = tr("ಮುಂದುವರಿಯಲು ನಿಮ್ಮ 10 ಅಂಕಿಯ ಮೊಬೈಲ್ ಸಂಖ್ಯೆಯನ್ನು ನಮೂದಿಸಿ", "Enter your 10-digit mobile number to proceed."),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = TextSecondary,
                                lineHeight = 18.sp
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // Phone Field
                        OutlinedTextField(
                            value = phoneVal,
                            onValueChange = {
                                if (it.length <= 10 && it.all { char -> char.isDigit() }) {
                                    phoneVal = it
                                    errorVal = null
                                }
                            },
                            enabled = !isLoading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            prefix = {
                                Text(
                                    text = "+91 ",
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    fontSize = 18.sp
                                )
                            },
                            placeholder = {
                                Text(
                                    text = "9876543210",
                                    color = TextSecondary.copy(alpha = 0.4f)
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
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryGreen,
                                focusedLabelColor = PrimaryGreen,
                                cursorColor = PrimaryGreen
                            ),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Submit Button
                        Button(
                            onClick = {
                                if (phoneVal.length == 10) {
                                    onSendOtp(phoneVal)
                                } else {
                                    errorVal = tr("ಸರಿಯಾದ ಸಂಖ್ಯೆಯನ್ನು ನಮೂದಿಸಿ", "Enter a valid 10-digit number")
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
                                    text = tr("ಒಟಿಪಿ ಕಳುಹಿಸಿ", "Send OTP"),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        val legalContext = LocalContext.current
                        Text(
                            text = tr("ಮುಂದುವರಿಯುವ ಮೂಲಕ ನೀವು 18+ ವಯಸ್ಸಿನವರು ಮತ್ತು ಗೌಪ್ಯತಾ ನೀತಿಗೆ ಒಪ್ಪುತ್ತೀರಿ.", "By continuing you confirm you are 18+ and agree to our Privacy Policy."),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TextButton(
                            onClick = { LegalLinks.open(legalContext, LegalLinks.PRIVACY_POLICY) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(tr("ಗೌಪ್ಯತಾ ನೀತಿ ಓದಿ", "Read Privacy Policy"), color = PrimaryGreen)
                        }
                    }
                }
            }
        }
    }
}
