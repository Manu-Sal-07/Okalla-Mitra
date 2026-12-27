package com.okallamitra.app.features.profile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.text.input.KeyboardType
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.FormField
import com.okallamitra.app.ui.components.FormSection

@Composable
fun FarmerProfileScreen(
    viewModel: FarmerProfileViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDashboard: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadProfile() }
    LaunchedEffect(uiState) { if (uiState is FarmerUiState.Success) onNavigateToDashboard() }

    ProfileForm(
        title = tr("ರೈತರ ಪ್ರೊಫೈಲ್", "Farmer Profile"),
        loading = uiState is FarmerUiState.Loading && viewModel.name.isEmpty(),
        saving = uiState is FarmerUiState.Loading,
        error = (uiState as? FarmerUiState.Error)?.message,
        onBack = onNavigateBack,
        onSave = viewModel::saveProfile
    ) {
        FormSection(tr("ನಿಮ್ಮ ಬಗ್ಗೆ", "About you")) {
            FormField(viewModel.name, { viewModel.name = it; viewModel.nameError = null }, tr("ಹೆಸರು", "Full Name"), error = viewModel.nameError)
            FormField(
                viewModel.phone, { viewModel.phone = it; viewModel.phoneError = null }, tr("ಮೊಬೈಲ್ ಸಂಖ್ಯೆ", "Mobile Number"),
                error = viewModel.phoneError, keyboard = KeyboardType.Phone
            )
        }
        FormSection(tr("ನಿಮ್ಮ ಜಮೀನು", "Your farm")) {
            UseLocationButton(viewModel.isLocationLoading, viewModel.latitude != 0.0 && viewModel.longitude != 0.0, viewModel::detectLocation)
            FormField(viewModel.village, { viewModel.village = it; viewModel.villageError = null }, tr("ಗ್ರಾಮ", "Village"), error = viewModel.villageError)
            FormField(viewModel.taluk, { viewModel.taluk = it; viewModel.talukError = null }, tr("ತಾಲ್ಲೂಕು", "Taluk"), error = viewModel.talukError)
            FormField(viewModel.district, { viewModel.district = it; viewModel.districtError = null }, tr("ಜಿಲ್ಲೆ", "District"), error = viewModel.districtError)
            FormField(
                viewModel.farmSize, { viewModel.farmSize = it; viewModel.farmSizeError = null }, tr("ಜಮೀನಿನ ಗಾತ್ರ (ಎಕರೆ)", "Farm Size (acres)"),
                error = viewModel.farmSizeError, keyboard = KeyboardType.Decimal
            )
            FormField(
                viewModel.primaryCrop, { viewModel.primaryCrop = it; viewModel.primaryCropError = null },
                tr("ಮುಖ್ಯ ಬೆಳೆ", "Primary Crop"), error = viewModel.primaryCropError
            )
        }
    }
}
