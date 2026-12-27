package com.okallamitra.app.features.dashboard.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.okallamitra.app.BuildConfig
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.okallamitra.app.features.blocks.ui.BlockButton
import com.okallamitra.app.features.contracts.data.model.Contract
import com.okallamitra.app.features.contracts.ui.ContractUiState
import com.okallamitra.app.features.contracts.ui.ContractViewModel
import com.okallamitra.app.features.reports.data.model.Report
import com.okallamitra.app.features.reports.ui.ReportButton
import com.okallamitra.app.features.reviews.ui.RateContractSection
import com.okallamitra.app.i18n.AppLanguage
import com.okallamitra.app.i18n.label
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.components.*
import com.okallamitra.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun contractTone(contract: Contract, isFarmer: Boolean): Tone = when {
    contract.isWaitingFor(isFarmer) -> Tone.Turmeric
    contract.contractStatus == Contract.STATUS_COMPLETED -> Tone.Leaf
    contract.contractStatus == Contract.STATUS_CANCELLED -> Tone.Quiet
    else -> Tone.Pond
}

private fun Contract.otherName(isFarmer: Boolean) = if (isFarmer) labourerName else farmerName
private fun Contract.otherId(isFarmer: Boolean) = if (isFarmer) labourerId else farmerId

@Composable
fun ContractsTab(viewModel: ContractViewModel, isFarmer: Boolean) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val dateFormatter = remember(AppLanguage.isKannada) { SimpleDateFormat("dd MMM", AppLanguage.locale) }
    // Held by id, so the open sheet always shows the newest version from the list.
    var openId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenTitle(tr("ಒಪ್ಪಂದಗಳು", "Contracts"))
        StateFade(uiState, Modifier.weight(1f)) { state ->
            when (state) {
                is ContractUiState.Loading -> LoadingCards(3, Modifier.padding(horizontal = 20.dp))
                is ContractUiState.Empty -> EmptyState(
                    Icons.Rounded.Handshake,
                    tr("ಇನ್ನೂ ಒಪ್ಪಂದಗಳಿಲ್ಲ", "No contracts yet"),
                    hint = if (isFarmer) tr("ಅರ್ಜಿದಾರರನ್ನು ಅಂಗೀಕರಿಸಿದಾಗ ಒಪ್ಪಂದ ಇಲ್ಲಿ ಬರುತ್ತದೆ.", "One starts here when you accept an applicant.")
                    else tr("ರೈತರು ನಿಮ್ಮ ಅರ್ಜಿ ಅಂಗೀಕರಿಸಿದಾಗ ಒಪ್ಪಂದ ಇಲ್ಲಿ ಬರುತ್ತದೆ.", "One starts here when a farmer accepts you.")
                )
                is ContractUiState.Error -> ErrorState(state.message)
                is ContractUiState.Success -> LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.contracts, key = { it.contractId }) { contract ->
                        ContractCard(contract, isFarmer, contract.jobDate?.let(dateFormatter::format), Modifier.animateItem()) {
                            openId = contract.contractId
                        }
                    }
                }
            }
        }
    }

    (uiState as? ContractUiState.Success)?.contracts?.find { it.contractId == openId }?.let { contract ->
        ContractSheet(contract, isFarmer, viewModel, onDismiss = { openId = null })
    }
}

@Composable
private fun ContractCard(contract: Contract, isFarmer: Boolean, date: String?, modifier: Modifier, onClick: () -> Unit) {
    val myTurn = contract.isWaitingFor(isFarmer)
    AppCard(modifier, onClick = onClick, border = if (myTurn) Turmeric else DividerGrey) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(contract.otherName(isFarmer))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(contract.jobTitle, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(contract.otherName(isFarmer), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(rupees(contract.payableAmount()), style = MaterialTheme.typography.titleLarge, color = PrimaryGreen)
                    if (contract.durationDays > 1) Text(
                        tr("${contract.durationDays} ದಿನ", "${contract.durationDays} days"),
                        style = MaterialTheme.typography.labelSmall, color = TextSecondary
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            StageBar(contract)
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (date != null) IconLine(Icons.Rounded.CalendarToday, date)
                Spacer(Modifier.weight(1f))
                StatusChip(
                    if (myTurn) tr("ನಿಮ್ಮ ಸರದಿ", "Your turn") else label(contract.contractStatus),
                    contractTone(contract, isFarmer)
                )
            }
        }
    }
}

/** Work, approval, payment, receipt: four segments that fill as the contract moves on. */
@Composable
private fun StageBar(contract: Contract) {
    val done = animateFloatAsState(contract.stagesDone().toFloat(), tween(600, easing = Glide), label = "stages")
    Canvas(Modifier.fillMaxWidth().height(8.dp)) {
        val gap = 5.dp.toPx()
        val width = (size.width - gap * 3) / 4
        val corner = CornerRadius(size.height / 2)
        repeat(4) { i ->
            val start = Offset(i * (width + gap), 0f)
            drawRoundRect(QuietTint, start, Size(width, size.height), corner)
            val part = (done.value - i).coerceIn(0f, 1f)
            if (part > 0f) drawRoundRect(PaddyGreen, start, Size(width * part, size.height), corner)
        }
    }
}

@Composable
private fun ContractSheet(contract: Contract, isFarmer: Boolean, viewModel: ContractViewModel, onDismiss: () -> Unit) = AppSheet(onDismiss) { _ ->
    val timeFormatter = remember { SimpleDateFormat("dd MMM, h:mm a", AppLanguage.locale) }
    val dateFormatter = remember { SimpleDateFormat("EEE, dd MMM", AppLanguage.locale) }
    val otherName = contract.otherName(isFarmer)
    val otherId = contract.otherId(isFarmer)

    Row(verticalAlignment = Alignment.CenterVertically) {
        Avatar(otherName, size = 56.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(contract.jobTitle, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
            Text(
                (if (isFarmer) tr("ಕಾರ್ಮಿಕ", "Worker") else tr("ರೈತ", "Farmer")) + ": $otherName",
                style = MaterialTheme.typography.bodyMedium, color = TextSecondary
            )
        }
    }
    Spacer(Modifier.height(18.dp))
    Row {
        Fact(tr("ಒಟ್ಟು", "Total"), rupees(contract.payableAmount()), Modifier.weight(1f))
        Fact(
            tr("ದಿನಗೂಲಿ", "Wage"),
            "${rupees(contract.agreedWage)} × ${contract.durationDays}", Modifier.weight(1f)
        )
        Fact(tr("ದಿನಾಂಕ", "Date"), contract.jobDate?.let(dateFormatter::format) ?: "—", Modifier.weight(1.2f))
    }
    Spacer(Modifier.height(22.dp))

    val done = contract.stagesDone()
    val whens = listOf(contract.workDoneAt ?: contract.completionRequestedAt, contract.farmerApprovedAt, contract.paidAt, contract.paymentConfirmedAt)
    listOf(
        tr("ಕೆಲಸ", "Work"),
        tr("ರೈತರ ಅನುಮೋದನೆ", "Farmer's approval"),
        tr("ಪಾವತಿ", "Payment"),
        tr("ಹಣ ಬಂದ ಬಗ್ಗೆ ಕಾರ್ಮಿಕರ ದೃಢೀಕರಣ", "Worker confirms the money came")
    ).forEachIndexed { i, title ->
        Stage(
            title, whens[i]?.takeIf { i < done }?.let(timeFormatter::format),
            done = i < done, current = i == done && contract.contractStatus != Contract.STATUS_CANCELLED, last = i == 3
        )
    }

    if (contract.paymentMethod.isNotEmpty()) {
        val reference = contract.razorpayPaymentId.ifEmpty { contract.transactionId }
        Spacer(Modifier.height(16.dp))
        Text(
            tr("ಪಾವತಿ ವಿಧಾನ", "Paid by") + ": " + label(contract.paymentMethod) +
                if (reference.isEmpty()) "" else ", " + tr("ಉಲ್ಲೇಖ", "ref") + " $reference",
            style = MaterialTheme.typography.bodyMedium, color = TextSecondary
        )
    }
    Spacer(Modifier.height(16.dp))

    val busyId by viewModel.busyContractId.collectAsState()
    val busy = busyId == contract.contractId
    AnimatedContent(contract.contractStatus to contract.paymentStatus, label = "actions") { (status, payment) ->
        // The outgoing copy keeps showing its own status while it fades.
        val shown = contract.copy(contractStatus = status, paymentStatus = payment)
        if (isFarmer) FarmerActions(shown, busy, viewModel)
        else LabourerActions(
            shown, busy,
            onRequestCompletion = { viewModel.requestCompletion(contract.contractId, firstRequest = contract.workDoneAt == null) },
            onConfirmReceived = { viewModel.confirmPaymentReceived(contract.contractId) },
            onDispute = { viewModel.disputePayment(contract.contractId) }
        )
    }

    val unpaidFrom = if (isFarmer) null else contract.unpaidRatingFrom()
    val canRateUnpaid = unpaidFrom != null && unpaidFrom.before(Date())
    if (unpaidFrom != null && !canRateUnpaid) {
        Spacer(Modifier.height(10.dp))
        Text(
            tr("ಹಣ ಬರದಿದ್ದರೆ, ${timeFormatter.format(unpaidFrom)} ನಂತರ ರೈತರಿಗೆ ರೇಟಿಂಗ್ ನೀಡಬಹುದು.", "If you aren't paid, you can rate the farmer after ${timeFormatter.format(unpaidFrom)}."),
            style = MaterialTheme.typography.bodySmall, color = TextSecondary
        )
    }
    if (contract.contractStatus == Contract.STATUS_COMPLETED || canRateUnpaid) {
        Spacer(Modifier.height(20.dp))
        RateContractSection(contract.contractId, targetId = otherId, targetName = otherName, unpaid = canRateUnpaid)
    }
    Spacer(Modifier.height(12.dp))
    ReportButton(Report.TYPE_USER, otherId, tr("$otherName ಅವರ ಬಗ್ಗೆ ವರದಿ ಮಾಡಿ", "Report $otherName"), Modifier.fillMaxWidth())
    BlockButton(otherId, otherName, Modifier.fillMaxWidth())
}

@Composable
private fun Stage(title: String, time: String?, done: Boolean, current: Boolean, last: Boolean) {
    val fill = animateFloatAsState(if (done) 1f else 0f, tween(450, easing = Glide), label = "stage")
    Row(Modifier.height(IntrinsicSize.Min)) {
        Box(Modifier.width(28.dp).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            Canvas(Modifier.fillMaxSize()) {
                val r = 13.dp.toPx()
                val c = Offset(size.width / 2, r)
                if (!last) {
                    val line = 3.dp.toPx()
                    val length = size.height - 2 * r
                    drawRect(QuietTint, Offset(c.x - line / 2, 2 * r), Size(line, length))
                    drawRect(PrimaryGreen, Offset(c.x - line / 2, 2 * r), Size(line, length * fill.value))
                }
                drawCircle(if (current) TurmericTint else QuietTint, r, c)
                if (current) drawCircle(Turmeric, r * 0.42f, c)
                drawCircle(PrimaryGreen, r * fill.value, c)
            }
            if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.padding(top = 4.dp).size(18.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.padding(bottom = if (last) 0.dp else 16.dp).heightIn(min = 26.dp), verticalArrangement = Arrangement.Center) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = if (done || current) TextPrimary else TextSecondary)
            val note = time ?: if (current) tr("ಬಾಕಿ ಇದೆ", "Not done yet") else null
            if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = if (current) TurmericInk else TextSecondary)
        }
    }
}

// --- Contract actions (UPI / cash settlement, two-party confirmation) ---

@Composable
private fun StatusNote(text: String, tone: Tone = Tone.Leaf) {
    Surface(Modifier.fillMaxWidth(), color = tone.tint, shape = RoundedCornerShape(16.dp)) {
        Text(text, Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium, color = tone.ink, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LabourerActions(
    contract: Contract,
    busy: Boolean,
    onRequestCompletion: () -> Unit,
    onConfirmReceived: () -> Unit,
    onDispute: () -> Unit
) {
    val amount = rupees(contract.payableAmount())
    when (contract.contractStatus) {
        Contract.STATUS_ACTIVE -> AppButton(
            tr("ಕೆಲಸ ಮುಗಿದಿದೆ ಎಂದು ತಿಳಿಸಿ", "Tell the farmer it's done"), onRequestCompletion,
            loading = busy, height = 56.dp, modifier = Modifier.fillMaxWidth()
        )
        Contract.STATUS_COMPLETION_REQUESTED -> StatusNote(
            tr("ರೈತರಿಗೆ ತಿಳಿಸಲಾಗಿದೆ. ಅವರ ಅನುಮೋದನೆಗಾಗಿ ಕಾಯಲಾಗುತ್ತಿದೆ.", "The farmer has been told. Waiting for them to approve."), Tone.Pond
        )
        Contract.STATUS_PAYMENT_PENDING -> StatusNote(tr("ರೈತರು $amount ಪಾವತಿಸಬೇಕಿದೆ", "Waiting for the farmer to pay $amount"), Tone.Pond)
        Contract.STATUS_PAID -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (contract.paymentMethod == Contract.METHOD_TEST) StatusNote(
                tr("ಇದು ಪರೀಕ್ಷಾ ಪಾವತಿ. ನಿಜವಾದ ಹಣ ಕಳುಹಿಸಿಲ್ಲ.", "This was a test payment. No real money was sent."), Tone.Kumkum
            )
            StatusNote(
                tr("ರೈತರು $amount ಪಾವತಿಸಿದ್ದಾರೆ (${label(contract.paymentMethod)}). ಹಣ ಬಂದಿದೆಯೇ?", "The farmer says they paid $amount (${label(contract.paymentMethod)}). Did you receive it?"),
                Tone.Turmeric
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton(tr("ಬಂದಿಲ್ಲ", "Not received"), onDispute, kind = ButtonKind.Danger, enabled = !busy, modifier = Modifier.weight(1f))
                AppButton(tr("ಬಂದಿದೆ", "Received"), onConfirmReceived, loading = busy, modifier = Modifier.weight(1f))
            }
        }
        Contract.STATUS_COMPLETED -> StatusNote(tr("ಪೂರ್ಣಗೊಂಡಿದೆ, ಹಣ ಬಂದಿದೆ", "Completed and paid"))
    }
}

/** A sheet's context is a wrapper around the activity. */
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun FarmerActions(contract: Contract, busy: Boolean, viewModel: ContractViewModel) {
    val context = LocalContext.current
    var upiId by remember(contract.labourerId) { mutableStateOf<String?>(null) }
    var confirmCash by remember { mutableStateOf(false) }
    var reference by remember { mutableStateOf("") }
    val amount = contract.payableAmount()

    LaunchedEffect(contract.labourerId, contract.contractStatus) {
        if (contract.contractStatus == Contract.STATUS_PAYMENT_PENDING) upiId = viewModel.labourerUpiId(contract.labourerId)
    }

    when (contract.contractStatus) {
        Contract.STATUS_ACTIVE -> StatusNote(tr("ಕೆಲಸ ನಡೆಯುತ್ತಿದೆ", "Work in progress"), Tone.Pond)

        Contract.STATUS_COMPLETION_REQUESTED -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StatusNote(tr("${contract.labourerName} ಕೆಲಸ ಮುಗಿದಿದೆ ಎಂದಿದ್ದಾರೆ. ಸರಿಯೇ?", "${contract.labourerName} says the work is done. Is it?"), Tone.Turmeric)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton(tr("ಇನ್ನೂ ಇಲ್ಲ", "Not yet"), { viewModel.rejectCompletionRequest(contract.contractId) }, kind = ButtonKind.Danger, enabled = !busy, modifier = Modifier.weight(1f))
                AppButton(tr("ಅನುಮೋದಿಸಿ", "Approve"), { viewModel.approveCompletion(contract.contractId) }, loading = busy, modifier = Modifier.weight(1f))
            }
        }

        Contract.STATUS_PAYMENT_PENDING -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (contract.paymentStatus == Contract.PAYMENT_DISPUTED) StatusNote(
                tr("ಕಾರ್ಮಿಕರು ಹಣ ಬಂದಿಲ್ಲ ಎಂದಿದ್ದಾರೆ. ಪರಿಶೀಲಿಸಿ ಮತ್ತೆ ಪಾವತಿಸಿ.", "The worker says the payment did not arrive. Please check and pay again."), Tone.Kumkum
            )
            StatusNote(tr("${contract.labourerName} ಅವರಿಗೆ ${rupees(amount)} ಪಾವತಿಸಿ", "Pay ${rupees(amount)} to ${contract.labourerName}"), Tone.Turmeric)
            val vpa = upiId
            if (!vpa.isNullOrBlank()) {
                AppButton(tr("UPI ಮೂಲಕ ಪಾವತಿಸಿ", "Pay via UPI"), enabled = !busy, height = 56.dp, modifier = Modifier.fillMaxWidth(), onClick = {
                    val uri = Uri.parse("upi://pay").buildUpon()
                        .appendQueryParameter("pa", vpa)
                        .appendQueryParameter("pn", contract.labourerName)
                        .appendQueryParameter("am", String.format(Locale.US, "%.2f", amount))
                        .appendQueryParameter("cu", "INR")
                        .appendQueryParameter("tn", "Okalla Mitra: ${contract.jobTitle}".take(50))
                        .build()
                    try {
                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW, uri), tr("UPI ಮೂಲಕ ಪಾವತಿಸಿ", "Pay with UPI")))
                    } catch (e: ActivityNotFoundException) {
                        Toast.makeText(context, tr("UPI ಆ್ಯಪ್ ಕಂಡುಬಂದಿಲ್ಲ", "No UPI app found"), Toast.LENGTH_LONG).show()
                    }
                })
                FormField(
                    reference, { reference = it.filter { ch -> ch.isLetterOrDigit() }.take(30) },
                    tr("UPI ಉಲ್ಲೇಖ ಸಂಖ್ಯೆ (ಐಚ್ಛಿಕ)", "UPI ref no. (optional)")
                )
                AppButton(
                    tr("UPI ಮೂಲಕ ಪಾವತಿಸಿದ್ದೇನೆ", "I paid via UPI"), { viewModel.markPaid(contract.contractId, Contract.METHOD_UPI, reference) },
                    kind = ButtonKind.Soft, enabled = !busy, modifier = Modifier.fillMaxWidth()
                )
            } else if (vpa != null) {
                Text(tr("ಈ ಕಾರ್ಮಿಕರು UPI ID ಸೇರಿಸಿಲ್ಲ", "This worker has not added a UPI ID."), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            val activity = remember(context) { context.findActivity() }
            if (BuildConfig.TEST_PAYMENTS && activity != null) AppButton(
                tr("ಆನ್‌ಲೈನ್ ಪಾವತಿ (ಪರೀಕ್ಷೆ)", "Pay online (test)"), { viewModel.payOnlineTest(activity, contract) },
                kind = ButtonKind.Soft, loading = busy, modifier = Modifier.fillMaxWidth()
            )
            AppButton(
                tr("ನಗದು ನೀಡಿದ್ದೇನೆ", "I paid in cash"), { confirmCash = true },
                kind = ButtonKind.Soft, enabled = !busy, modifier = Modifier.fillMaxWidth()
            )
        }

        Contract.STATUS_PAID -> StatusNote(
            tr("ಪಾವತಿ ದಾಖಲಿಸಲಾಗಿದೆ. ಕಾರ್ಮಿಕರ ದೃಢೀಕರಣಕ್ಕಾಗಿ ಕಾಯಲಾಗುತ್ತಿದೆ", "Payment recorded. Waiting for the worker to confirm."), Tone.Pond
        )
        Contract.STATUS_COMPLETED -> StatusNote(tr("ಪೂರ್ಣಗೊಂಡಿದೆ, ಹಣ ತಲುಪಿದೆ", "Completed and paid"))
    }

    if (confirmCash) {
        AlertDialog(
            onDismissRequest = { confirmCash = false },
            title = { Text(tr("ನಗದು ಪಾವತಿ", "Cash payment")) },
            text = { Text(tr("${contract.labourerName} ಅವರಿಗೆ ${rupees(amount)} ನಗದು ನೀಡಿದ್ದೀರಾ?", "Did you hand ${rupees(amount)} in cash to ${contract.labourerName}?")) },
            confirmButton = {
                TextButton(onClick = {
                    confirmCash = false
                    viewModel.markPaid(contract.contractId, Contract.METHOD_CASH, "")
                }) { Text(tr("ಹೌದು", "Yes")) }
            },
            dismissButton = { TextButton(onClick = { confirmCash = false }) { Text(tr("ಇಲ್ಲ", "No")) } }
        )
    }
}
