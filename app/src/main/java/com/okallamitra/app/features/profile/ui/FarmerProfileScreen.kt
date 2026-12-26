package com.okallamitra.app.features.profile.ui

import com.okallamitra.app.i18n.tr
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.okallamitra.app.ui.components.ProfileSkeleton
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
import com.okallamitra.app.ui.theme.MintGreen
import com.okallamitra.app.ui.theme.PrimaryGreen
import com.okallamitra.app.ui.theme.TextPrimary
import com.okallamitra.app.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarmerProfileScreen(
    viewModel: FarmerProfileViewModel,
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
            Toast.makeText(context, tr("ಸ್ಥಳ ಅನುಮತಿ ನಿರಾಕರಿಸಲಾಗಿದೆ", "Location permission denied"), Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadProfile()
    }

    LaunchedEffect(uiState) {
        if (uiState is FarmerUiState.Success) {
            onNavigateToDashboard()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = tr("ರೈತರ ಪ್ರೊಫೈಲ್", "Farmer Profile"),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBackIosNew,
                            contentDescription = tr("ಹಿಂದೆ", "Back")
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        if (uiState is FarmerUiState.Loading && viewModel.name.isEmpty()) {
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
                        imageVector = Icons.Default.Agriculture,
                        contentDescription = "Farmer Icon",
                        tint = PrimaryGreen,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                OutlinedTextField(
                    value = viewModel.name,
                    onValueChange = { viewModel.name = it; viewModel.nameError = null },
                    label = { Text(tr("ಹೆಸರು", "Full Name")) },
                    isError = viewModel.nameError != null,
                    supportingText = { viewModel.nameError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = viewModel.phone,
                    onValueChange = { viewModel.phone = it; viewModel.phoneError = null },
                    label = { Text(tr("ಮೊಬೈಲ್ ಸಂಖ್ಯೆ", "Mobile Number")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    isError = viewModel.phoneError != null,
                    supportingText = { viewModel.phoneError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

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
                        Text(tr("ಪತ್ತೆ ಮಾಡಲಾಗುತ್ತಿದೆ...", "Detecting..."), color = PrimaryGreen)
                    } else {
                        Text(tr("📍 ಪ್ರಸ್ತುತ ಸ್ಥಳವನ್ನು ಬಳಸಿ", "📍 Use Current Location"), color = PrimaryGreen)
                    }
                }

                if (viewModel.latitude != 0.0 && viewModel.longitude != 0.0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tr("📍 ಪ್ರಸ್ತುತ ಸ್ಥಳ ಪತ್ತೆಯಾಗಿದೆ", "📍 Current Location Detected") + ": (${"%.4f".format(viewModel.latitude)}, ${"%.4f".format(viewModel.longitude)})",
                        color = PrimaryGreen,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = viewModel.district,
                    onValueChange = { viewModel.district = it; viewModel.districtError = null },
                    label = { Text(tr("ಜಿಲ್ಲೆ", "District")) },
                    isError = viewModel.districtError != null,
                    supportingText = { viewModel.districtError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = viewModel.taluk,
                    onValueChange = { viewModel.taluk = it; viewModel.talukError = null },
                    label = { Text(tr("ತಾಲ್ಲೂಕು", "Taluk")) },
                    isError = viewModel.talukError != null,
                    supportingText = { viewModel.talukError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = viewModel.village,
                    onValueChange = { viewModel.village = it; viewModel.villageError = null },
                    label = { Text(tr("ಗ್ರಾಮ", "Village")) },
                    isError = viewModel.villageError != null,
                    supportingText = { viewModel.villageError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = viewModel.farmSize,
                    onValueChange = { viewModel.farmSize = it; viewModel.farmSizeError = null },
                    label = { Text(tr("ಜಮೀನಿನ ಗಾತ್ರ (ಎಕರೆಗಳಲ್ಲಿ)", "Farm Size (in Acres)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = viewModel.farmSizeError != null,
                    supportingText = { viewModel.farmSizeError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = viewModel.primaryCrop,
                    onValueChange = { viewModel.primaryCrop = it; viewModel.primaryCropError = null },
                    label = { Text(tr("ಮುಖ್ಯ ಬೆಳೆ", "Primary Crop")) },
                    isError = viewModel.primaryCropError != null,
                    supportingText = { viewModel.primaryCropError?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                if (uiState is FarmerUiState.Error) {
                    Text(
                        text = (uiState as FarmerUiState.Error).message,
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
                    if (uiState is FarmerUiState.Loading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = tr("ಉಳಿಸಿ ಮತ್ತು ಮುಂದುವರಿಯಿರಿ", "Save & Continue"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
