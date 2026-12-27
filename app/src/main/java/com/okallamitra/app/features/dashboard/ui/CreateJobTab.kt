package com.okallamitra.app.features.dashboard.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.okallamitra.app.features.jobs.ui.CreateJobUiState
import com.okallamitra.app.features.jobs.ui.CreateJobViewModel
import com.okallamitra.app.features.jobs.ui.VoiceJobViewModel
import com.okallamitra.app.i18n.AppLanguage
import com.okallamitra.app.i18n.label
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import kotlinx.coroutines.launch

/** Midnight UTC of the local date [daysAhead] from now: the same value the date picker gives. */
private fun pickerDate(daysAhead: Int): Date {
    val local = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, daysAhead) }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.time
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateJobTab(viewModel: CreateJobViewModel, voice: VoiceJobViewModel, onJobCreated: () -> Unit) {
    var talking by remember { mutableStateOf(false) }
    val uiState by viewModel.uiState.collectAsState()
    val haptics = LocalHapticFeedback.current
    val dateFormatter = remember(AppLanguage.isKannada) { SimpleDateFormat("EEE, dd MMM", AppLanguage.locale) }

    if (uiState is CreateJobUiState.Success) {
        Box(Modifier.fillMaxSize().background(SurfaceWhite), contentAlignment = Alignment.Center) {
            SuccessMoment(tr("ಕೆಲಸ ಪೋಸ್ಟ್ ಆಗಿದೆ!", "Your job is live!")) {
                viewModel.resetState()
                onJobCreated()
            }
        }
        return
    }

    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val sectionTops = remember { IntArray(4) }
    fun section(index: Int) = Modifier.onPlaced { sectionTops[index] = it.positionInParent().y.toInt() }

    val post = {
        viewModel.createJob()
        val wrong = firstSectionWithError(viewModel)
        if (wrong >= 0) {
            haptics.performHapticFeedback(HapticFeedbackType.Reject)
            scope.launch { scroll.animateScrollTo(sectionTops[wrong]) }
        }
    }

    if (talking) VoiceJobSheet(voice, onDismiss = { talking = false }) { job, postNow ->
        viewModel.fillFrom(job)
        if (postNow) {
            talking = false
            post()
        }
    }

    Column(Modifier.fillMaxSize().background(SurfaceWhite).imePadding()) {
        ScreenTitle(tr("ಹೊಸ ಕೆಲಸ ಹಾಕಿ", "Post a job"))
        Column(
            Modifier.weight(1f).verticalScroll(scroll).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            VoiceJobCard { talking = true }
            FormSection(tr("ಯಾವ ಕೆಲಸ?", "What work is it?"), section(0)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JobCategories.forEach { category ->
                        CategoryTile(category, viewModel.category == category, Modifier.weight(1f)) {
                            viewModel.category = category
                            viewModel.categoryError = null
                        }
                    }
                }
                ErrorLine(viewModel.categoryError)
                FormField(
                    viewModel.title, { viewModel.title = it; viewModel.titleError = null },
                    tr("ಕೆಲಸದ ಹೆಸರು", "Job title"), error = viewModel.titleError
                )
                FormField(
                    viewModel.description, { viewModel.description = it; viewModel.descriptionError = null },
                    tr("ವಿವರಣೆ", "Description"), error = viewModel.descriptionError, maxLines = 4,
                    hint = tr("ಸಮಯ, ಊಟ, ತರಬೇಕಾದ ಸಾಮಾನು", "Timings, food, tools to bring")
                )
            }

            FormSection(tr("ಕೂಲಿ ಮತ್ತು ಕಾರ್ಮಿಕರು", "Pay and workers"), section(1)) {
                FormField(
                    viewModel.wagePerDay, { viewModel.wagePerDay = it.filter(Char::isDigit).take(5); viewModel.wageError = null },
                    tr("ಒಬ್ಬರಿಗೆ ದಿನಗೂಲಿ (₹)", "Wage per person a day (₹)"), error = viewModel.wageError,
                    keyboard = KeyboardType.Number, icon = Icons.Rounded.Payments
                )
                Stepper(tr("ಎಷ್ಟು ಜನ ಬೇಕು?", "Workers needed"), viewModel.workersNeeded, max = 500) {
                    viewModel.workersNeeded = it
                    viewModel.workersError = null
                }
                ErrorLine(viewModel.workersError)
            }

            FormSection(tr("ಯಾವಾಗ?", "When?"), section(2)) {
                var picking by remember { mutableStateOf(false) }
                val today = remember { pickerDate(0) }
                val tomorrow = remember { pickerDate(1) }
                val other = viewModel.jobDate?.takeIf { it != today && it != tomorrow }
                val pick = { date: Date -> viewModel.jobDate = date; viewModel.dateError = null }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PickChip(tr("ಇಂದು", "Today"), viewModel.jobDate == today, { pick(today) })
                    PickChip(tr("ನಾಳೆ", "Tomorrow"), viewModel.jobDate == tomorrow, { pick(tomorrow) })
                    PickChip(
                        other?.let(dateFormatter::format) ?: tr("ಬೇರೆ ದಿನ", "Another day"), other != null,
                        { picking = true }, icon = Icons.Rounded.CalendarToday
                    )
                }
                ErrorLine(viewModel.dateError)
                if (picking) JobDatePicker(viewModel.jobDate, onPick = pick, onDismiss = { picking = false })

                Text(tr("ಎಷ್ಟು ದಿನ?", "For how long?"), style = MaterialTheme.typography.titleSmall, color = TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("1 Day", "2 Days", "3 Days", "5 Days", "Custom").forEach { option ->
                        PickChip(label(option), viewModel.durationSelection == option, { viewModel.durationSelection = option })
                    }
                }
                AnimatedVisibility(viewModel.durationSelection == "Custom") {
                    FormField(
                        viewModel.customDurationDays, { viewModel.customDurationDays = it.filter(Char::isDigit).take(3); viewModel.durationError = null },
                        tr("ದಿನಗಳು", "Number of days"), error = viewModel.durationError, keyboard = KeyboardType.Number
                    )
                }
            }

            FormSection(tr("ಎಲ್ಲಿ?", "Where?"), section(3)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppButton(
                        tr("ನನ್ನ ಜಮೀನು", "My farm"), viewModel::useFarmLocation, kind = ButtonKind.Soft,
                        icon = Icons.Rounded.Home, modifier = Modifier.weight(1f)
                    )
                    AppButton(
                        tr("ಈಗಿನ ಸ್ಥಳ", "Where I am"), viewModel::useCurrentLocation, kind = ButtonKind.Soft,
                        icon = Icons.Rounded.MyLocation, loading = viewModel.isLocationLoading, modifier = Modifier.weight(1f)
                    )
                }
                ErrorLine(viewModel.locationError)
                FormField(viewModel.village, { viewModel.village = it }, tr("ಗ್ರಾಮ", "Village"))
                FormField(viewModel.taluk, { viewModel.taluk = it }, tr("ತಾಲೂಕು", "Taluk"))
                FormField(viewModel.district, { viewModel.district = it }, tr("ಜಿಲ್ಲೆ", "District"))
            }
        }

        BottomAction {
            ErrorLine(
                (uiState as? CreateJobUiState.Error)?.message
                    ?: if (firstSectionWithError(viewModel) >= 0) tr("ಕೆಂಪು ಬಣ್ಣದಲ್ಲಿರುವುದನ್ನು ಸರಿಪಡಿಸಿ", "Fix the parts marked in red") else null
            )
            totalCost(viewModel)?.let { total ->
                Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("ಒಟ್ಟು ಕೂಲಿ", "Total wages"), style = MaterialTheme.typography.bodyMedium, color = TextSecondary, modifier = Modifier.weight(1f))
                    Text(rupees(total), style = MaterialTheme.typography.titleLarge, color = PrimaryGreen)
                }
            }
            AppButton(
                tr("ಕೆಲಸ ಪೋಸ್ಟ್ ಮಾಡಿ", "Post job"), loading = uiState is CreateJobUiState.Loading, height = 56.dp, modifier = Modifier.fillMaxWidth(),
                onClick = post
            )
        }
    }
}

/** Which of the four form sections has the first mistake, or -1. */
private fun firstSectionWithError(viewModel: CreateJobViewModel): Int = with(viewModel) {
    listOf(
        categoryError ?: titleError ?: descriptionError,
        wageError ?: workersError,
        dateError ?: durationError,
        locationError
    ).indexOfFirst { it != null }
}

/** Wage × workers × days, once all three are filled in. */
private fun totalCost(viewModel: CreateJobViewModel): Double? {
    val wage = viewModel.wagePerDay.toDoubleOrNull() ?: return null
    val workers = viewModel.workersNeeded.toIntOrNull() ?: return null
    val days = (if (viewModel.durationSelection == "Custom") viewModel.customDurationDays else viewModel.durationSelection.substringBefore(' '))
        .toIntOrNull() ?: return null
    return (wage * workers * days).takeIf { it > 0 }
}

@Composable
private fun CategoryTile(category: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val tone = categoryTone(category)
    val fill by animateColorAsState(if (selected) PrimaryGreen else tone.tint, label = "tile")
    val ink by animateColorAsState(if (selected) SurfaceWhite else tone.ink, label = "tileInk")
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            selected = selected, onClick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onClick() },
            shape = RoundedCornerShape(18.dp), color = fill, contentColor = ink, interactionSource = source,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).pressScale(source, 0.92f)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(categoryIcon(category), contentDescription = label(category), modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label(category), maxLines = 1, softWrap = false, textAlign = TextAlign.Center,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 12.sp, stepSize = 0.5.sp),
            style = MaterialTheme.typography.labelSmall, color = if (selected) PrimaryGreen else TextSecondary
        )
    }
}

/** Minus, the number, plus. The number itself can also be typed. */
@Composable
private fun Stepper(label: String, value: String, max: Int, onChange: (String) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val number = value.toIntOrNull() ?: 0
    val step = { by: Int ->
        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
        onChange((number + by).coerceIn(1, max).toString())
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FormField(value, { onChange(it.filter(Char::isDigit).take(3)) }, label, Modifier.weight(1f), keyboard = KeyboardType.Number)
        StepButton(Icons.Rounded.Remove, tr("ಕಡಿಮೆ", "Fewer"), number > 1) { step(-1) }
        StepButton(Icons.Rounded.Add, tr("ಹೆಚ್ಚು", "More"), number < max) { step(1) }
    }
}

@Composable
private fun StepButton(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    FilledTonalIconButton(
        onClick = onClick, enabled = enabled, interactionSource = source, shape = RoundedCornerShape(16.dp),
        modifier = Modifier.padding(top = 8.dp).size(56.dp).pressScale(source, 0.88f)
    ) { Icon(icon, contentDescription = description) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JobDatePicker(current: Date?, onPick: (Date) -> Unit, onDismiss: () -> Unit) {
    val today = remember { pickerDate(0).time }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = current?.time,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= today
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { state.selectedDateMillis?.let { onPick(Date(it)) }; onDismiss() }) { Text(tr("ಸರಿ", "OK")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("ರದ್ದು", "Cancel")) } }
    ) { DatePicker(state) }
}
