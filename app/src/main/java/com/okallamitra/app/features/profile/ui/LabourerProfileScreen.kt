package com.okallamitra.app.features.profile.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.i18n.trSaved
import com.okallamitra.app.ui.components.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabourerProfileScreen(
    viewModel: LabourerProfileViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDashboard: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadProfile() }
    LaunchedEffect(uiState) { if (uiState is LabourerUiState.Success) onNavigateToDashboard() }

    ProfileForm(
        title = tr("ಕಾರ್ಮಿಕರ ಪ್ರೊಫೈಲ್", "Labourer Profile"),
        loading = uiState is LabourerUiState.Loading && viewModel.name.isEmpty(),
        saving = uiState is LabourerUiState.Loading,
        error = (uiState as? LabourerUiState.Error)?.message,
        onBack = onNavigateBack,
        onSave = viewModel::saveProfile
    ) {
        AppCard {
            Row(
                Modifier
                    .toggleable(viewModel.isAvailable, role = Role.Switch) { viewModel.isAvailable = it }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("ಕೆಲಸಕ್ಕೆ ಲಭ್ಯವಿದ್ದೀರಾ?", "Available for work?"), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Switch(checked = viewModel.isAvailable, onCheckedChange = null)
            }
        }
        FormSection(tr("ನಿಮ್ಮ ಬಗ್ಗೆ", "About you")) {
            FormField(viewModel.name, { viewModel.name = it; viewModel.nameError = null }, tr("ಹೆಸರು", "Full Name"), error = viewModel.nameError)
            FormField(
                viewModel.phone, { viewModel.phone = it; viewModel.phoneError = null }, tr("ಮೊಬೈಲ್ ಸಂಖ್ಯೆ", "Mobile Number"),
                error = viewModel.phoneError, keyboard = KeyboardType.Phone
            )
            FormField(
                viewModel.age, { viewModel.age = it; viewModel.ageError = null }, tr("ವಯಸ್ಸು", "Age"),
                error = viewModel.ageError, keyboard = KeyboardType.Number
            )
            Segmented(
                listOf("Male" to tr("ಪುರುಷ", "Male"), "Female" to tr("ಮಹಿಳೆ", "Female"), "Other" to tr("ಇತರ", "Other")),
                viewModel.gender, { viewModel.gender = it }
            )
        }
        FormSection(tr("ನಿಮ್ಮ ಊರು", "Where you live")) {
            UseLocationButton(viewModel.isLocationLoading, viewModel.latitude != 0.0 && viewModel.longitude != 0.0, viewModel::detectLocation)
            FormField(viewModel.village, { viewModel.village = it; viewModel.villageError = null }, tr("ಗ್ರಾಮ", "Village"), error = viewModel.villageError)
            FormField(viewModel.taluk, { viewModel.taluk = it; viewModel.talukError = null }, tr("ತಾಲ್ಲೂಕು", "Taluk"), error = viewModel.talukError)
            FormField(viewModel.district, { viewModel.district = it; viewModel.districtError = null }, tr("ಜಿಲ್ಲೆ", "District"), error = viewModel.districtError)
        }
        FormSection(tr("ನಿಮಗೆ ಯಾವ ಕೆಲಸ ಗೊತ್ತು?", "What work can you do?")) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                viewModel.availableSkills.forEach { skill ->
                    PickChip(trSaved(skill), skill in viewModel.selectedSkills, { viewModel.toggleSkill(skill) })
                }
            }
            ErrorLine(viewModel.skillsError)
            FormField(
                viewModel.experience, { viewModel.experience = it; viewModel.experienceError = null }, tr("ಅನುಭವ (ವರ್ಷಗಳು)", "Experience (years)"),
                error = viewModel.experienceError, keyboard = KeyboardType.Number
            )
        }
        FormSection(tr("ಕೂಲಿ", "Pay")) {
            FormField(
                viewModel.expectedWage, { viewModel.expectedWage = it; viewModel.expectedWageError = null },
                tr("ದಿನಗೂಲಿ ನಿರೀಕ್ಷೆ (₹)", "Expected Daily Wage (₹)"), error = viewModel.expectedWageError, keyboard = KeyboardType.Number
            )
            FormField(
                viewModel.upiId, { viewModel.upiId = it.trim(); viewModel.upiIdError = null }, tr("UPI ID (ಐಚ್ಛಿಕ)", "UPI ID (optional)"),
                error = viewModel.upiIdError, hint = tr("ರೈತರು ನೇರವಾಗಿ ನಿಮಗೆ ಪಾವತಿಸಬಹುದು", "Farmers can pay you directly"),
                placeholder = "9876543210@ybl", keyboard = KeyboardType.Email
            )
        }
    }
}
