package com.okallamitra.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.State
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.okallamitra.app.ui.theme.QuietTint
import com.okallamitra.app.ui.theme.SurfaceWhite
import com.okallamitra.app.ui.theme.TextPrimary

/** Placeholder cards. One animation drives every block, and only while drawing. */
@Composable
fun LoadingCards(count: Int, modifier: Modifier = Modifier) {
    val sweep = rememberInfiniteTransition(label = "shimmer").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "sweep"
    )
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(count) {
            AppCard {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Block(sweep, Modifier.size(48.dp), RoundedCornerShape(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Block(sweep, Modifier.fillMaxWidth(0.7f).height(18.dp))
                        Block(sweep, Modifier.fillMaxWidth(0.9f).height(13.dp))
                        Block(sweep, Modifier.fillMaxWidth(0.45f).height(13.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun Block(sweep: State<Float>, modifier: Modifier, shape: Shape = CircleShape) {
    Box(
        modifier.clip(shape).drawBehind {
            // The light band crosses about one screen width, so blocks in a row light up together.
            val band = 220.dp.toPx()
            val x = -band + sweep.value * (400.dp.toPx() + band)
            drawRect(QuietTint)
            drawRect(Brush.linearGradient(listOf(QuietTint, SurfaceWhite, QuietTint), Offset(x, 0f), Offset(x + band, band * 0.3f)))
        }
    )
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        IconTile(icon, Tone.Leaf, size = 88.dp, shape = CircleShape)
        Spacer(Modifier.height(20.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, textAlign = TextAlign.Center)
        if (hint != null) {
            Spacer(Modifier.height(6.dp))
            Text(hint, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        if (action != null) {
            Spacer(Modifier.height(20.dp))
            action()
        }
    }
}
