package com.example.okalla_mitra.features.auth.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.animateColorAsState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.okalla_mitra.ui.theme.MintGreen
import com.example.okalla_mitra.ui.theme.PrimaryGreen
import com.example.okalla_mitra.ui.theme.TextPrimary
import com.example.okalla_mitra.ui.theme.TextSecondary

@Composable
fun RoleSelectionScreen(
    profileSaveState: ProfileSaveState,
    onSaveRole: (String) -> Unit,
    onNavigateToProfile: (String) -> Unit
) {
    var selectedRole by remember { mutableStateOf<String?>(null) }
    val isLoading = profileSaveState is ProfileSaveState.Loading
    val errorMessage = (profileSaveState as? ProfileSaveState.Error)?.message

    LaunchedEffect(profileSaveState) {
        if (profileSaveState is ProfileSaveState.Success) {
            selectedRole?.let { onNavigateToProfile(it) }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Language Bar Indicator
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.TopEnd
            ) {
                Row(
                    modifier = Modifier
                        .background(MintGreen, shape = RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = "Language",
                        tint = PrimaryGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ಕನ್ನಡ / EN",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = PrimaryGreen
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "ನಿಮ್ಮ ಪಾತ್ರವನ್ನು ಆಯ್ಕೆಮಾಡಿ\nSelect Your Role",
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = PrimaryGreen,
                    fontWeight = FontWeight.Bold
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "ನೀವು ಆಪ್ ಅನ್ನು ಹೇಗೆ ಬಳಸಲು ಬಯಸುತ್ತೀರಿ?\nHow would you like to use this app?",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = TextSecondary,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(36.dp))

            // Cards section
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                RoleCard(
                    titleKn = "ರೈತ",
                    titleEn = "Farmer",
                    descKn = "ನಾನು ಕೆಲಸ ನೀಡಲು ಮತ್ತು ಕೂಲಿ ಕಾರ್ಮಿಕರನ್ನು ಹುಡುಕಲು ಬಯಸುತ್ತೇನೆ.",
                    descEn = "I want to offer work and find agricultural labourers.",
                    icon = Icons.Default.Agriculture,
                    isSelected = selectedRole == "farmer",
                    enabled = !isLoading,
                    onClick = { selectedRole = "farmer" },
                    modifier = Modifier.weight(1f)
                )

                RoleCard(
                    titleKn = "ಕಾರ್ಮಿಕ",
                    titleEn = "Labourer",
                    descKn = "ನಾನು ಕೃಷಿ ಕೆಲಸಗಳನ್ನು ಹುಡುಕಲು ಮತ್ತು ದಿನಗೂಲಿ ಗಳಿಸಲು ಬಯಸುತ್ತೇನೆ.",
                    descEn = "I want to search for farming jobs and earn daily wages.",
                    icon = Icons.Default.Groups,
                    isSelected = selectedRole == "labourer",
                    enabled = !isLoading,
                    onClick = { selectedRole = "labourer" },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action Button
            Button(
                onClick = {
                    selectedRole?.let { role ->
                        onSaveRole(role)
                    }
                },
                enabled = selectedRole != null && !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryGreen,
                    disabledContainerColor = TextSecondary.copy(alpha = 0.3f)
                ),
                shape = MaterialTheme.shapes.medium
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "ಮುಂದುವರಿಯಿರಿ / Continue",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun RoleCard(
    titleKn: String,
    titleEn: String,
    descKn: String,
    descEn: String,
    icon: ImageVector,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedCardColor by animateColorAsState(
        targetValue = if (isSelected) MintGreen else Color.White,
        label = "cardColor"
    )
    val animatedBorderColor by animateColorAsState(
        targetValue = if (isSelected) PrimaryGreen else Color(0xFFE0E0E0),
        label = "borderColor"
    )
    val animatedIconTint by animateColorAsState(
        targetValue = if (isSelected) PrimaryGreen else TextSecondary,
        label = "iconTint"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onClick() },
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, animatedBorderColor),
        colors = CardDefaults.cardColors(containerColor = animatedCardColor),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Premium circular icon badge
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(
                        color = if (isSelected) PrimaryGreen.copy(alpha = 0.12f) else Color(0xFFF4F4F4),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = titleEn,
                    tint = animatedIconTint,
                    modifier = Modifier.size(38.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "$titleKn / $titleEn",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = if (isSelected) PrimaryGreen else TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = descKn,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium,
                    color = if (isSelected) PrimaryGreen.copy(alpha = 0.8f) else TextPrimary
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = descEn,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = TextSecondary
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}
