package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.cristianyt700blip.diamondplanner.R
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource

/**
 * Resolves the name shown for a source, a breakdown line or an upcoming reward.
 *
 * Preconfigured sources are resolved by their stable identifier so a localized name is
 * always shown instead of a blank name or an internal id. Custom sources fall back to the
 * name the user typed and only use a generic label when no name exists at all.
 */
@Composable
fun localizedSourceName(source: DiamondSource, fallback: Int = R.string.custom_source): String =
    localizedSourceName(source.id, source.name, fallback)

@Composable
fun localizedSourceName(sourceId: String, storedName: String, fallback: Int = R.string.custom_source): String =
    presetNameResource(sourceId)?.let { stringResource(it) }
        ?: storedName.ifBlank { stringResource(fallback) }

private fun presetNameResource(id: String): Int? = when (id) {
    "daily_missions", "daily-missions" -> R.string.daily_missions
    "weekly_missions", "weekly-missions" -> R.string.weekly_missions
    "knighthood_login", "knighthood-login", "legacy_login_cycle" -> R.string.knighthood_login
    "standard_login_reward" -> R.string.standard_login_reward
    "special_login" -> R.string.special_login
    "weekly_pvp", "weekly-pvp" -> R.string.weekly_pvp
    else -> null
}
