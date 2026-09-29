package io.github.cristianyt700blip.diamondplanner.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.cristianyt700blip.diamondplanner.domain.SourceIcon

/**
 * The visual weight of a card, chip, banner or button.
 *
 * A tone never carries meaning on its own: every component that takes one also shows an icon or a
 * sentence, so the state is never communicated through colour alone.
 */
enum class Tone { GOLD, ACCENT, SUCCESS, WARNING, ERROR, INFO, MUTED, NEUTRAL }

/**
 * The icon a source is drawn with.
 *
 * The mapping is exhaustive over [SourceIcon], so adding a new icon forces a decision here instead
 * of silently falling back to a generic glyph.
 */
fun SourceIcon.vector(): ImageVector = when (this) {
    SourceIcon.DAILY -> Icons.Filled.Today
    SourceIcon.WEEKLY -> Icons.Filled.CalendarMonth
    SourceIcon.SHIELD -> Icons.Filled.Shield
    SourceIcon.LOGIN -> Icons.Filled.Login
    SourceIcon.SPECIAL -> Icons.Filled.Casino
    SourceIcon.TROPHY -> Icons.Filled.EmojiEvents
    SourceIcon.EVENT -> Icons.Filled.Event
    SourceIcon.CUSTOM -> Icons.Filled.Tune
    SourceIcon.DIAMOND -> Icons.Filled.Diamond
}
