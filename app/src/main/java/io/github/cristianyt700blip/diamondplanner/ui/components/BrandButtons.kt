package io.github.cristianyt700blip.diamondplanner.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.ui.theme.LocalBrandColors
import io.github.cristianyt700blip.diamondplanner.ui.theme.Sizes
import io.github.cristianyt700blip.diamondplanner.ui.theme.Spacing

/**
 * The main action of a screen or of a step.
 *
 * Only one is ever the primary action of a given surface, so the hierarchy stays unambiguous. The
 * minimum height keeps the 48 dp touch target even when the label is long and the text wraps.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = Sizes.touchTarget),
        shape = MaterialTheme.shapes.small,
        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(Spacing.sm))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * A supporting action: the alternative to the primary one, never a second main action.
 *
 * [tone] only tints the label and the border, so a destructive option is still visibly secondary
 * and never competes with the real primary button.
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tone: Tone = Tone.NEUTRAL,
) {
    val accent: Color = when (tone) {
        Tone.ERROR -> MaterialTheme.colorScheme.error
        Tone.GOLD -> LocalBrandColors.current.gold
        else -> MaterialTheme.colorScheme.primary
    }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = Sizes.touchTarget),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.sm),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(Spacing.sm))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        )
    }
}

/**
 * A discreet action that sits at the end of a card, next to the content it affects.
 *
 * Edit and Delete use this: they stay reachable and legible without competing with the main action
 * of the screen, and the destructive one is marked in the error colour as well.
 */
@Composable
fun QuietButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    tone: Tone = Tone.NEUTRAL,
) {
    val accent: Color = when (tone) {
        Tone.ERROR -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = Sizes.touchTarget),
        shape = MaterialTheme.shapes.small,
        contentPadding = PaddingValues(horizontal = Spacing.md, vertical = Spacing.xs),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(Spacing.xs))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        )
    }
}
