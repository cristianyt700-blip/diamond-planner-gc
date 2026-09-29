package io.github.cristianyt700blip.diamondplanner.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.R
import io.github.cristianyt700blip.diamondplanner.ui.theme.Motion
import io.github.cristianyt700blip.diamondplanner.ui.theme.Sizes
import io.github.cristianyt700blip.diamondplanner.ui.theme.Spacing

/**
 * A collapsible block: a header the player can tap, and the content revealed underneath.
 *
 * The header always shows the total, so a collapsed section never hides the fact that it holds
 * something. The state is announced as a sentence and the chevron mirrors the same information, so
 * it never depends on the animation being seen.
 */
@Composable
fun ExpandableSection(
    title: String,
    icon: ImageVector,
    summary: String,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.NEUTRAL,
    initiallyExpanded: Boolean = false,
    content: @Composable () -> Unit,
) {
    var expanded by rememberSaveable(title) { mutableStateOf(initiallyExpanded) }
    val contentColor = tone.contentColor()
    val stateText = stringResource(if (expanded) R.string.state_expanded else R.string.state_collapsed)

    BrandCard(modifier = modifier, tone = tone) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.touchTarget)
                .clickable { expanded = !expanded }
                .semantics { contentDescription = "$title. $summary. $stateText" }
                .padding(vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.size(Spacing.sm))
            Column(Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = contentColor)
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = contentColor,
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(Motion.MEDIUM)) + fadeIn(tween(Motion.MEDIUM)),
            exit = shrinkVertically(tween(Motion.SHORT)) + fadeOut(tween(Motion.SHORT)),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) { content() }
        }
    }
}
