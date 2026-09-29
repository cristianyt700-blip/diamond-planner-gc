package io.github.cristianyt700blip.diamondplanner.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.ui.theme.Motion

/**
 * A determinate progress bar that fills itself.
 *
 * [color] and [trackColor] default to the current theme, and the caller can pass a
 * `contentDescription` modifier so the bar is announced as a percentage instead of as decoration.
 */
@Composable
fun AnimatedProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(Motion.MEDIUM, easing = FastOutSlowInEasing),
        label = "progress",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(PROGRESS_BAR_HEIGHT)
            .clip(RoundedCornerShape(PROGRESS_BAR_RADIUS))
            .background(trackColor),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(PROGRESS_BAR_HEIGHT)
                .clip(RoundedCornerShape(PROGRESS_BAR_RADIUS))
                .background(color),
        )
    }
}

private val PROGRESS_BAR_HEIGHT = 8.dp
private val PROGRESS_BAR_RADIUS = 4.dp

/**
 * A number that counts up to its value.
 *
 * The digits are produced by [format], so the very same localized formatter used everywhere else is
 * applied on every frame. Only the reveal is animated: the value itself always comes from the engine.
 */
@Composable
fun AnimatedCounter(
    value: Long,
    format: (Long) -> String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displaySmall,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val animated = remember { Animatable(0f) }
    LaunchedEffect(value) {
        // Starting from the value already on screen keeps the count continuous when the total changes.
        animated.snapTo(animated.value)
        animated.animateTo(value.toFloat(), tween(Motion.LONG, easing = FastOutSlowInEasing))
    }
    Text(
        text = format(animated.value.toLong()),
        style = style,
        color = color,
        maxLines = 1,
        modifier = modifier,
    )
}

/**
 * Fades and lifts its content in, delayed by [index].
 *
 * Only the result step uses it, to make the blocks read top to bottom instead of all at once. The
 * delay is short, so nothing meaningful is ever withheld from the player.
 */
@Composable
fun StaggeredAppear(index: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val progress = remember(index) { Animatable(0f) }
    LaunchedEffect(index) {
        kotlinx.coroutines.delay(STAGGER_STEP_MS * index.coerceAtLeast(0))
        progress.animateTo(1f, tween(Motion.MEDIUM, easing = FastOutSlowInEasing))
    }
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * STAGGER_RISE_PX
        },
    ) {
        content()
    }
}

private const val STAGGER_STEP_MS = 40L
private const val STAGGER_RISE_PX = 24f
