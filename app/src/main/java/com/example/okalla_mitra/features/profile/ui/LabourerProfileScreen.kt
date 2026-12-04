package com.example.okalla_mitra.features.profile.ui

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material.icons.filled.Groups
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.okalla_mitra.ui.components.ProfileSkeleton
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.okalla_mitra.ui.theme.MintGreen
import com.example.okalla_mitra.ui.theme.PrimaryGreen
import com.example.okalla_mitra.ui.theme.TextPrimary
import com.example.okalla_mitra.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LabourerProfileScreen(
    viewModel: LabourerProfileViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDashboard: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineLocationGranted = permissions[android.Manifest.permission.ACCESS_FINE_LOCATION] ?: false
        val coarseLocationGranted = permissions[android.Manifest.permission.ACCESS_COARSE_LOCATION] ?: false
        if (fineLocationGranted || coarseLocationGranted) {
            viewModel.detectLocation()
        } else {
            Toast.makeText(context, "ಸ್ಥಳ ಅನುಮತಿ ನಿರಾಕರಿಸಲಾಗಿದೆ / Location permission denied", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadProfile()
    }

    LaunchedEffect(uiState) {
        if (uiState is LabourerUiState.Success) {
            onNavigateToDashboard()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "ಕಾರ್ಮಿಕರ ಪ್ರೊಫೈಲ್ / Labourer Profile",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBackIosNew,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (uiState is LabourerUiState.Loading && viewModel.name.isEmpty()) {
            ProfileSkeleton(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp)
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(MintGreen, shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = "Labourer Icon",
                        tint = PrimaryGreen,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = viewModel.name,
                    onValueChange = { viewModel.name = it; viewModel.nameError = null },
                    label = { Text("ಹೆಸರು / Full Name") },
                    isError = viewModel.nameError != null,
                    supportingText = { viewModel.nameError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = viewModel.phone,
                    onValueChange = { viewModel.phone = it; viewModel.phoneError = null },
                    label = { Text("ಮೊಬೈಲ್ ಸಂಖ್ಯೆ / Mobile Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = viewModel.phoneError != null,
                    supportingText = { viewModel.phoneError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = viewModel.age,
                    onValueChange = { viewModel.age = it; viewModel.ageError = null },
                    label = { Text("ವಯಸ್ಸು / Age") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = viewModel.ageError != null,
                    supportingText = { viewModel.ageError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Gender Selection
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "ಲಿಂಗ / Gender",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        listOf("Male", "Female", "Other").forEach { g ->
                            val selected = viewModel.gender == g
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .background(
                                        if (selected) MintGreen else Color.White,
                                        shape = MaterialTheme.shapes.small
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) PrimaryGreen else Color.LightGray,
                                        shape = MaterialTheme.shapes.small
                                    )
                                    .clickable { viewModel.gender = g },
                                contentAlignment = Alignment.Center
                            ) {
                                  Text(
                                    text = when (g) {
                                        "Male" -> "ಪುರುಷ / Male"
                                        "Female" -> "ಮಹಿಳೆ / Female"
                                        else -> "ಇತರ / Other"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) PrimaryGreen else TextPrimary
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Location detection button
                Button(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                android.Manifest.permission.ACCESS_FINE_LOCATION,
                                android.Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MintGreen),
                    shape = MaterialTheme.shapes.medium
                ) {
                    if (viewModel.isLocationLoading) {
                        CircularProgressIndicator(
                            color = PrimaryGreen,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("ಪತ್ತೆ ಮಾಡಲಾಗುತ್ತಿದೆ... / Detecting...", color = PrimaryGreen)
                    } else {
                        Text("📍 ಪ್ರಸ್ತುತ ಸ್ಥಳವನ್ನು ಬಳಸಿ / Use Current Location", color = PrimaryGreen)
                    }
                }

                if (viewModel.latitude != 0.0 && viewModel.longitude != 0.0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "📍 ಪ್ರಸ್ತುತ ಸ್ಥಳ ಪತ್ತೆಯಾಗಿದೆ / Current Location Detected: (${"%.4f".format(viewModel.latitude)}, ${"%.4f".format(viewModel.longitude)})",
                        color = PrimaryGreen,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = viewModel.district,
                    onValueChange = { viewModel.district = it; viewModel.districtError = null },
                    label = { Text("ಜಿಲ್ಲೆ / District") },
                    isError = viewModel.districtError != null,
                    supportingText = { viewModel.districtError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = viewModel.taluk,
                    onValueChange = { viewModel.taluk = it; viewModel.talukError = null },
                    label = { Text("ತಾಲ್ಲೂಕು / Taluk") },
                    isError = viewModel.talukError != null,
                    supportingText = { viewModel.talukError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = viewModel.village,
                    onValueChange = { viewModel.village = it; viewModel.villageError = null },
                    label = { Text("ಗ್ರಾಮ / Village") },
                    isError = viewModel.villageError != null,
                    supportingText = { viewModel.villageError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Skills Multi-Select
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "ಕೌಶಲ್ಯಗಳು / Skills",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        viewModel.availableSkills.forEach { skill ->
                            val isSelected = viewModel.selectedSkills.contains(skill)
                            FilterChip(
                                selected = isSelected,
                                onClick = { viewModel.toggleSkill(skill) },
                                label = { Text(skill) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MintGreen,
                                    selectedLabelColor = PrimaryGreen
                                )
                            )
                        }
                    }
                    viewModel.skillsError?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = viewModel.expectedWage,
                    onValueChange = { viewModel.expectedWage = it; viewModel.expectedWageError = null },
                    label = { Text("ದಿನಗೂಲಿ ನಿರೀಕ್ಷೆ / Expected Daily Wage (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = viewModel.expectedWageError != null,
                    supportingText = { viewModel.expectedWageError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = viewModel.experience,
                    onValueChange = { viewModel.experience = it; viewModel.experienceError = null },
                    label = { Text("ಅನುಭವ (ವರ್ಷಗಳು) / Experience (in Years)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = viewModel.experienceError != null,
                    supportingText = { viewModel.experienceError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = viewModel.upiId,
                    onValueChange = { viewModel.upiId = it.trim(); viewModel.upiIdError = null },
                    label = { Text("UPI ID (ಐಚ್ಛಿಕ / optional)") },
                    placeholder = { Text("9876543210@ybl") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    isError = viewModel.upiIdError != null,
                    supportingText = {
                        Text(viewModel.upiIdError ?: "ರೈತರು ನೇರವಾಗಿ ನಿಮಗೆ ಪಾವತಿಸಬಹುದು / Farmers can pay you directly")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Availability Status Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.LightGray.copy(alpha = 0.1f), shape = MaterialTheme.shapes.small)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "ಕೆಲಸಕ್ಕೆ ಲಭ್ಯವಿದ್ದೀರಾ?",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Available for work?",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = viewModel.isAvailable,
                        onCheckedChange = { viewModel.isAvailable = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = PrimaryGreen
                        )
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (uiState is LabourerUiState.Error) {
                    Text(
                        text = (uiState as LabourerUiState.Error).message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }

                Button(
                    onClick = { viewModel.saveProfile() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen),
                    shape = MaterialTheme.shapes.medium
                ) {
                    if (uiState is LabourerUiState.Loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = "ಉಳಿಸಿ ಮತ್ತು ಮುಂದುವರಿಯಿರಿ / Save & Continue",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
