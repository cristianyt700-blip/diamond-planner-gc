package io.github.cristianyt700blip.diamondplanner.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.ui.theme.LocalBrandColors
import io.github.cristianyt700blip.diamondplanner.ui.theme.Spacing

/**
 * The card every screen is built from.
 *
 * The tone only changes the surface tint and the border, never the content: the player reads the
 * same information in the same place whatever the emphasis is.
 */
@Composable
fun BrandCard(
    modifier: Modifier = Modifier,
    tone: Tone = Tone.NEUTRAL,
    content: @Composable ColumnScope.() -> Unit,
) {
    val brand = LocalBrandColors.current
    val scheme = MaterialTheme.colorScheme
    val container = when (tone) {
        Tone.WARNING -> brand.warningContainer
        Tone.ERROR -> scheme.errorContainer
        Tone.MUTED -> scheme.surfaceContainerLow
        else -> scheme.surfaceContainer
    }
    val border = when (tone) {
        Tone.WARNING -> brand.warning.copy(alpha = 0.55f)
        Tone.ERROR -> scheme.error.copy(alpha = 0.45f)
        Tone.MUTED -> scheme.outlineVariant
        else -> scheme.outlineVariant.copy(alpha = 0.6f)
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, border),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            content = content,
        )
    }
}

/**
 * The result hero: the projected total in gold on the brand surface.
 *
 * The colours are the hero roles of the brand palette, so the card looks the same in both themes.
 */
@Composable
fun HeroCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val brand = LocalBrandColors.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = brand.heroContainer),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            content = content,
        )
    }
}

/**
 * A section title with an optional subtitle, an icon and an optional trailing action.
 *
 * The title is marked as a heading so accessibility services can jump between sections.
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                // The title right next to it already names the section.
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.size(Spacing.sm))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.size(Spacing.sm))
            trailing()
        }
    }
}

/** A rounded badge that holds the icon of a card, tinted with the card tone. */
@Composable
fun IconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.NEUTRAL,
    size: Dp = 44.dp,
) {
    val (container, content) = tone.iconColors()
    Surface(
        modifier = Modifier.size(size),
        shape = CircleShape,
        color = container,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

/**
 * A small pill with a word and, when the state matters, an icon.
 *
 * The label always spells the state out, so the chip is readable without colour vision.
 */
@Composable
fun StatusChip(
    text: String,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.NEUTRAL,
    icon: ImageVector? = null,
) {
    val (container, content) = tone.iconColors()
    Surface(
        modifier = modifier.heightIn(min = 28.dp),
        shape = MaterialTheme.shapes.small,
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.sm, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * A message the player must read: neutral information, a warning or a problem.
 *
 * [action] holds a discreet recovery control, used for example to jump back to the step that has to
 * be fixed instead of only stating that something is wrong.
 */
@Composable
fun MessageBanner(
    message: String,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.INFO,
    title: String? = null,
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null,
) {
    val (container, content) = tone.iconColors()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = container,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = icon ?: tone.defaultIcon(),
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.size(Spacing.sm))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    if (title != null) {
                        Text(text = title, style = MaterialTheme.typography.titleSmall, color = content)
                    }
                    Text(text = message, style = MaterialTheme.typography.bodyMedium, color = content)
                }
            }
            if (action != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { action() }
            }
        }
    }
}

/** Shown when a list has nothing to display: an icon, a title and an explanation. */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null,
) {
    BrandCard(modifier = modifier, tone = Tone.MUTED) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(36.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (action != null) {
                Spacer(Modifier.size(Spacing.xs))
                action()
            }
        }
    }
}

/** One "label / value" line. The value is never glued to the label, so both stay readable. */
@Composable
fun ValueRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
    emphasize: Boolean = false,
) {
    val valueStyle = if (emphasize) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = Spacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.size(Spacing.sm))
        Text(
            text = value,
            style = valueStyle,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface,
        )
    }
}

/** A compact figure with its caption, used in pairs and threes across the flow. */
@Composable
fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    valueColor: Color? = null,
) {
    Surface(
        modifier = modifier.heightIn(min = 72.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = valueColor ?: MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The container and content colours of a tone, resolved once so every component agrees. */
@Composable
internal fun Tone.iconColors(): Pair<Color, Color> {
    val brand = LocalBrandColors.current
    val scheme = MaterialTheme.colorScheme
    return when (this) {
        Tone.GOLD -> brand.goldContainer to brand.onGoldContainer
        Tone.ACCENT -> scheme.primaryContainer to scheme.onPrimaryContainer
        Tone.SUCCESS -> brand.successContainer to brand.onSuccessContainer
        Tone.WARNING -> brand.warningContainer to brand.onWarningContainer
        Tone.ERROR -> scheme.errorContainer to scheme.onErrorContainer
        Tone.INFO -> brand.infoContainer to brand.onInfoContainer
        Tone.MUTED -> scheme.surfaceContainerHigh to scheme.onSurfaceVariant
        Tone.NEUTRAL -> scheme.surfaceContainerHigh to scheme.onSurface
    }
}

/** The foreground colour of a tone, for text and icons drawn on a neutral surface. */
@Composable
internal fun Tone.contentColor(): Color = when (this) {
    Tone.GOLD -> LocalBrandColors.current.gold
    Tone.ACCENT -> MaterialTheme.colorScheme.primary
    Tone.SUCCESS -> LocalBrandColors.current.success
    Tone.WARNING -> LocalBrandColors.current.warning
    Tone.ERROR -> MaterialTheme.colorScheme.error
    Tone.INFO -> LocalBrandColors.current.info
    Tone.MUTED -> MaterialTheme.colorScheme.onSurfaceVariant
    Tone.NEUTRAL -> MaterialTheme.colorScheme.onSurface
}

/** The icon that goes with a tone when the caller does not supply one. */
internal fun Tone.defaultIcon(): ImageVector = when (this) {
    Tone.WARNING, Tone.ERROR -> Icons.Filled.Warning
    Tone.INFO -> Icons.Filled.Info
    else -> Icons.Filled.ErrorOutline
}
