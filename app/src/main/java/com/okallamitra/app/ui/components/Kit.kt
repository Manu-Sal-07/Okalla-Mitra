package com.okallamitra.app.ui.components

import android.view.ContextThemeWrapper
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.okallamitra.app.R
import com.okallamitra.app.i18n.tr
import com.okallamitra.app.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Quick start, soft landing: the curve for anything that travels across the screen. */
val Glide = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** "₹1,20,000": Indian grouping (last three digits, then pairs), whole rupees. */
fun rupees(amount: Double): String =
    "₹" + amount.toLong().toString().replace(Regex("(?<=\\d)(?=(\\d\\d)*\\d{3}$)"), ",")

// ---------- System bars ----------

/** Dark icons for light screens, light icons over the sky and the splash. */
@Composable
fun StatusBarIcons(dark: Boolean) {
    var context = LocalContext.current
    while (context !is ComponentActivity && context is ContextThemeWrapper) context = context.baseContext
    val window = (context as? ComponentActivity)?.window ?: return
    LaunchedEffect(dark) {
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = dark
    }
}

// ---------- Touch ----------

/** Shrinks slightly under the finger and springs back. Reads the press state only while drawing. */
@Composable
fun Modifier.pressScale(source: InteractionSource, pressed: Float = 0.97f): Modifier {
    val isPressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(
        if (isPressed) pressed else 1f,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium), label = "press"
    )
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = SurfaceWhite,
    border: Color = DividerGrey,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val stroke = BorderStroke(1.dp, border)
    if (onClick == null) {
        Surface(modifier.fillMaxWidth(), shape = shape, color = color, border = stroke) { Column(content = content) }
    } else {
        val source = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick, interactionSource = source, shape = shape, color = color, border = stroke,
            modifier = modifier.fillMaxWidth().pressScale(source)
        ) { Column(content = content) }
    }
}

enum class ButtonKind { Main, Soft, Danger }

/** The one button of the app. While [loading] it keeps its size and shows progress instead of the text. */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Main,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = 52.dp
) {
    val source = remember { MutableInteractionSource() }
    val (container, ink) = when (kind) {
        ButtonKind.Main -> PrimaryGreen to SurfaceWhite
        ButtonKind.Soft -> MintGreen to PrimaryGreen
        ButtonKind.Danger -> AlertTint to AlertRed
    }
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        interactionSource = source,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container, contentColor = ink,
            disabledContainerColor = if (loading) container else QuietTint,
            disabledContentColor = if (loading) ink else TextSecondary
        ),
        modifier = modifier.heightIn(min = height).pressScale(source, 0.96f)
    ) {
        AnimatedContent(loading, transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) }, label = "button") { busy ->
            if (busy) {
                CircularProgressIndicator(color = ink, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2)
                }
            }
        }
    }
}

// ---------- Choices ----------

/** A pill that fills with green when picked. [icon] is optional. */
@Composable
fun PickChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val container by animateColorAsState(if (selected) PrimaryGreen else SurfaceWhite, label = "chip")
    val ink by animateColorAsState(if (selected) SurfaceWhite else TextPrimary, label = "chipInk")
    Surface(
        selected = selected,
        onClick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onClick() },
        shape = CircleShape, color = container, contentColor = ink,
        border = BorderStroke(1.dp, if (selected) PrimaryGreen else DividerGrey),
        interactionSource = source,
        modifier = modifier.pressScale(source, 0.94f)
    ) {
        Row(
            Modifier.heightIn(min = 44.dp).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp), maxLines = 1)
        }
    }
}

/** Two or three options with a thumb that slides to the picked one. */
@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    val position = animateFloatAsState(
        options.indexOfFirst { it.first == selected }.coerceAtLeast(0).toFloat(),
        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), label = "thumb"
    )
    val hasPick = options.any { it.first == selected }
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(QuietTint)
            .padding(4.dp)
            .selectableGroup()
            .drawBehind {
                if (!hasPick) return@drawBehind
                val width = size.width / options.size
                drawRoundRect(PrimaryGreen, Offset(position.value * width, 0f), Size(width, size.height), CornerRadius(12.dp.toPx()))
            }
    ) {
        options.forEach { (value, text) ->
            val isSelected = value == selected
            val ink by animateColorAsState(if (isSelected) SurfaceWhite else TextSecondary, label = "segment")
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .selectable(isSelected, role = Role.RadioButton) {
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(value)
                    },
                contentAlignment = Alignment.Center
            ) { Text(text, style = MaterialTheme.typography.titleSmall, color = ink, maxLines = 1) }
        }
    }
}

// ---------- Labels ----------

enum class Tone(val tint: Color, val ink: Color) {
    Leaf(MintGreen, PrimaryGreen),
    Turmeric(TurmericTint, TurmericInk),
    Pond(PondTint, PondBlue),
    Kumkum(AlertTint, AlertRed),
    Quiet(QuietTint, TextSecondary)
}

@Composable
fun StatusChip(text: String, tone: Tone, modifier: Modifier = Modifier) {
    val tint by animateColorAsState(tone.tint, label = "status")
    val ink by animateColorAsState(tone.ink, label = "statusInk")
    Text(
        text, color = ink, maxLines = 1,
        style = MaterialTheme.typography.labelSmall,
        modifier = modifier.background(tint, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

/** Icon in a soft tinted tile. */
@Composable
fun IconTile(icon: ImageVector, tone: Tone, modifier: Modifier = Modifier, size: Dp = 48.dp, shape: Shape = RoundedCornerShape(16.dp)) {
    Box(modifier.size(size).background(tone.tint, shape), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tone.ink, modifier = Modifier.size(size * 0.54f))
    }
}

fun categoryTone(category: String): Tone = when (category) {
    "Harvesting" -> Tone.Turmeric
    "Spraying" -> Tone.Pond
    "Weeding" -> Tone.Kumkum
    else -> Tone.Leaf
}

@Composable
fun IconLine(icon: ImageVector, text: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(5.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

fun initialsOf(name: String): String =
    name.trim().split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")

/** Initials on a tint that is always the same for the same name. */
@Composable
fun Avatar(name: String, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val tone = listOf(Tone.Leaf, Tone.Turmeric, Tone.Pond)[Math.floorMod(name.hashCode(), 3)]
    Box(modifier.size(size).background(tone.tint, CircleShape), contentAlignment = Alignment.Center) {
        Text(initialsOf(name), color = tone.ink, style = MaterialTheme.typography.titleMedium.copy(fontSize = (size.value * 0.36f).sp))
    }
}

@Composable
fun BrandMark(size: Dp, modifier: Modifier = Modifier) {
    // The artwork has white corners outside its rounded square, so it is drawn larger and cropped.
    Image(
        painterResource(R.mipmap.ic_launcher_foreground), contentDescription = null,
        modifier = modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).scale(1.18f)
    )
}

// ---------- Page parts ----------

@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier, subtitle: String? = null, action: @Composable () -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        action()
    }
}

/** Swaps loading, empty and loaded content with a short fade. Updates inside one kind of state don't animate. */
@Composable
fun <S : Any> StateFade(state: S, modifier: Modifier = Modifier, content: @Composable (S) -> Unit) {
    AnimatedContent(
        state, modifier,
        contentKey = { it::class },
        transitionSpec = { fadeIn(tween(220, 60)) togetherWith fadeOut(tween(90)) }, label = "state"
    ) { content(it) }
}

@Composable
fun ErrorState(message: String, onRetry: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        IconTile(Icons.Rounded.CloudOff, Tone.Kumkum, size = 72.dp, shape = CircleShape)
        Spacer(Modifier.height(16.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center)
        if (onRetry != null) {
            Spacer(Modifier.height(20.dp))
            AppButton(tr("ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ", "Try again"), onRetry, kind = ButtonKind.Soft)
        }
    }
}

/**
 * Bottom sheet that scrolls its content. [content] receives a `close` that slides the sheet away
 * before calling [onDismiss]; removing the sheet directly would make it vanish.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppSheet(onDismiss: () -> Unit, scrolls: Boolean = true, content: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { state.hide() }.invokeOnCompletion { if (!state.isVisible) onDismiss() } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = SurfaceWhite,
        scrimColor = PrimaryDark.copy(alpha = 0.55f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        properties = ModalBottomSheetProperties(isAppearanceLightStatusBars = false, isAppearanceLightNavigationBars = true)
    ) {
        // Stops short of the status bar, whose light icons would vanish on the white sheet.
        val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.84f).dp
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) { content(close) }
    }
}

/** A label above a value, for facts shown side by side. */
@Composable
fun Fact(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
    }
}

// ---------- Forms ----------

@Composable
fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    hint: String? = null,
    placeholder: String? = null,
    keyboard: KeyboardType = KeyboardType.Text,
    maxLines: Int = 1,
    icon: ImageVector? = null
) {
    val message = error ?: hint
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = TextSecondary.copy(alpha = 0.6f)) } },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null) } },
        isError = error != null,
        supportingText = message?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        singleLine = maxLines == 1,
        maxLines = maxLines,
        shape = RoundedCornerShape(16.dp),
        colors = appFieldColors(),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun appFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = SurfaceWhite, unfocusedContainerColor = SurfaceWhite, errorContainerColor = SurfaceWhite,
    unfocusedBorderColor = DividerGrey, focusedLeadingIconColor = PrimaryGreen, unfocusedLeadingIconColor = TextSecondary
)

/** A titled group of fields. */
@Composable
fun FormSection(title: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
        content()
    }
}

@Composable
fun ErrorLine(message: String?) {
    // Keeps the last text while it folds away, so the line doesn't blank out first.
    var shown by remember { mutableStateOf("") }
    if (message != null) shown = message
    AnimatedVisibility(message != null, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
        Text(shown, color = AlertRed, style = MaterialTheme.typography.bodySmall)
    }
}

/** Holds a form's main button at the bottom, always in reach. */
@Composable
fun BottomAction(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.background(SurfaceWhite)) {
        HorizontalDivider(color = DividerGrey)
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), content = content)
    }
}

// ---------- Moments ----------

/** A tick that draws itself inside a growing disc, then calls [onDone]. */
@Composable
fun SuccessMoment(text: String, modifier: Modifier = Modifier, onDone: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    val disc = remember { Animatable(0f) }
    val tick = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { disc.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 300f)) }
        delay(160)
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        tick.animateTo(1f, tween(380, easing = Glide))
        delay(900)
        onDone()
    }
    Column(modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(112.dp)) {
            drawCircle(MintGreen, size.minDimension / 2 * disc.value)
            drawCircle(PrimaryGreen, size.minDimension / 2 * 0.76f * disc.value)
            val full = Path().apply {
                moveTo(size.width * 0.34f, size.height * 0.52f)
                lineTo(size.width * 0.45f, size.height * 0.63f)
                lineTo(size.width * 0.67f, size.height * 0.39f)
            }
            val drawn = Path()
            PathMeasure().apply { setPath(full, false) }.let { it.getSegment(0f, it.length * tick.value, drawn) }
            drawPath(drawn, SurfaceWhite, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Spacer(Modifier.height(20.dp))
        Text(text, style = MaterialTheme.typography.titleLarge, color = TextPrimary, textAlign = TextAlign.Center)
    }
}
