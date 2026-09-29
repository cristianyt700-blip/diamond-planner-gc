package io.github.cristianyt700blip.diamondplanner.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Palette.Teal300, onPrimary = Palette.Teal900,
    primaryContainer = Palette.Teal800, onPrimaryContainer = Palette.Teal100,
    secondary = Palette.Blue300, onSecondary = Palette.Blue900,
    secondaryContainer = Palette.Blue800, onSecondaryContainer = Palette.Blue100,
    tertiary = Palette.Gold300, onTertiary = Palette.Gold900,
    tertiaryContainer = Palette.Gold800, onTertiaryContainer = Palette.Gold100,
    error = Palette.Red300, onError = Palette.Red900,
    errorContainer = Palette.Red800, onErrorContainer = Palette.Red100,
    background = Palette.Navy900, onBackground = Palette.Mist50,
    surface = Palette.Navy900, onSurface = Palette.Mist50,
    surfaceVariant = Palette.Navy700, onSurfaceVariant = Palette.Mist200,
    surfaceTint = Palette.Teal300,
    inverseSurface = Palette.Mist50, inverseOnSurface = Palette.Navy850, inversePrimary = Palette.Teal600,
    outline = Palette.Slate500, outlineVariant = Palette.Slate600,
    scrim = Color.Black,
    surfaceBright = Palette.Navy650, surfaceDim = Palette.Navy950,
    surfaceContainerLowest = Palette.Navy950, surfaceContainerLow = Palette.Navy850,
    surfaceContainer = Palette.Navy800, surfaceContainerHigh = Palette.Navy750,
    surfaceContainerHighest = Palette.Navy700,
)

private val LightColors = lightColorScheme(
    primary = Palette.Teal600, onPrimary = Color.White,
    primaryContainer = Palette.Teal200, onPrimaryContainer = Palette.Teal950,
    secondary = Palette.Blue600, onSecondary = Color.White,
    secondaryContainer = Palette.Blue100, onSecondaryContainer = Palette.Blue950,
    tertiary = Palette.Gold600, onTertiary = Color.White,
    tertiaryContainer = Palette.Gold200, onTertiaryContainer = Palette.Gold950,
    error = Palette.Red600, onError = Color.White,
    errorContainer = Palette.Red100, onErrorContainer = Palette.Red950,
    background = Palette.Paper, onBackground = Palette.Ink,
    surface = Palette.Paper, onSurface = Palette.Ink,
    surfaceVariant = Palette.PaperVariant, onSurfaceVariant = Palette.InkVariant,
    surfaceTint = Palette.Teal600,
    inverseSurface = Palette.Navy850, inverseOnSurface = Palette.Mist50, inversePrimary = Palette.Teal300,
    outline = Palette.PaperOutline, outlineVariant = Palette.PaperOutlineVariant,
    scrim = Color.Black,
    surfaceBright = Color.White, surfaceDim = Color(0xFFD9E0EA),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF2F5FB),
    surfaceContainer = Color(0xFFECF1F8), surfaceContainerHigh = Color(0xFFE5EBF4),
    surfaceContainerHighest = Color(0xFFDEE5F0),
)

/**
 * Semantic brand colours that Material 3 has no slot for: the diamond gold, the success green and
 * the hero card pair. Provided by [DiamondPlannerTheme] through [LocalBrandColors].
 */
@Immutable
data class BrandColors(
    val gold: Color,
    val onGold: Color,
    val goldContainer: Color,
    val onGoldContainer: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    /** The hero card surface and the two text roles printed on top of it. */
    val heroContainer: Color,
    val onHero: Color,
    val onHeroVariant: Color,
    val heroAccent: Color,
)

private val DarkBrandColors = BrandColors(
    gold = Palette.Gold300, onGold = Palette.Gold950,
    goldContainer = Palette.Gold800, onGoldContainer = Palette.Gold100,
    success = Palette.Teal300, onSuccess = Palette.Teal950,
    successContainer = Palette.Teal800, onSuccessContainer = Palette.Teal100,
    warning = Palette.Gold300, onWarning = Palette.Gold950,
    warningContainer = Palette.Gold800, onWarningContainer = Palette.Gold100,
    info = Palette.Blue300, onInfo = Palette.Blue950,
    infoContainer = Palette.Blue800, onInfoContainer = Palette.Blue100,
    heroContainer = Palette.Navy850, onHero = Palette.Gold200, onHeroVariant = Palette.Mist200,
    heroAccent = Palette.Gold300,
)

private val LightBrandColors = BrandColors(
    gold = Palette.Gold800, onGold = Color.White,
    goldContainer = Palette.Gold100, onGoldContainer = Palette.Gold950,
    success = Palette.Teal600, onSuccess = Color.White,
    successContainer = Palette.Teal100, onSuccessContainer = Palette.Teal950,
    warning = Palette.Gold600, onWarning = Color.White,
    warningContainer = Palette.Gold100, onWarningContainer = Palette.Gold950,
    info = Palette.Blue600, onInfo = Color.White,
    infoContainer = Palette.Blue100, onInfoContainer = Palette.Blue950,
    // The hero keeps the dark brand surface in both themes, so the gold total always reads the same.
    heroContainer = Palette.Navy850, onHero = Palette.Gold200, onHeroVariant = Palette.Mist200,
    heroAccent = Palette.Gold300,
)

/** Semantic brand colours (gold, success, warning, hero). Provided by [DiamondPlannerTheme]. */
val LocalBrandColors = staticCompositionLocalOf { DarkBrandColors }

/**
 * The app theme. Dynamic colour is intentionally not used, because it would replace the brand
 * identity taken from the logo; light and dark keep the same roles.
 */
@Composable
fun DiamondPlannerTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalBrandColors provides if (darkTheme) DarkBrandColors else LightBrandColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = BrandTypography,
            shapes = BrandShapes,
            content = content,
        )
    }
}
