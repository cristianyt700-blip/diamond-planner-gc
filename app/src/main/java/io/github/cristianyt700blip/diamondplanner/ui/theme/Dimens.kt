package io.github.cristianyt700blip.diamondplanner.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The spacing scale. Every gap in the app comes from here, so rhythm stays identical on every
 * screen instead of drifting into ad hoc 4/8/12 dp values.
 */
object Spacing {
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 12.dp
    val lg: Dp = 16.dp
    val xl: Dp = 24.dp

    /** Horizontal margin of a full screen list, so cards line up with the top bar on every device. */
    val screen: Dp = 16.dp
}

/**
 * Animation durations in milliseconds.
 *
 * Three steps only: [SHORT] for leaving, [MEDIUM] for state changes and [LONG] for entering.
 * Motion is decoration here, so it stays short enough never to delay the content.
 */
object Motion {
    const val SHORT: Int = 150
    const val MEDIUM: Int = 250
    const val LONG: Int = 350
}

/** Fixed sizes: logo variants and the 48 dp minimum touch target from the accessibility guidelines. */
object Sizes {
    val logoTopBar: Dp = 28.dp
    val logoMedium: Dp = 72.dp
    val logoLarge: Dp = 128.dp

    /** Material accessibility minimum; every control keeps at least this height. */
    val touchTarget: Dp = 48.dp
}
