package io.github.cristianyt700blip.diamondplanner.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.core.os.LocaleListCompat
import io.github.cristianyt700blip.diamondplanner.BuildConfig
import io.github.cristianyt700blip.diamondplanner.PlannerUiState
import io.github.cristianyt700blip.diamondplanner.PlannerViewModel
import io.github.cristianyt700blip.diamondplanner.R
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode
import io.github.cristianyt700blip.diamondplanner.ui.components.BrandCard
import io.github.cristianyt700blip.diamondplanner.ui.components.PrimaryButton
import io.github.cristianyt700blip.diamondplanner.ui.components.SecondaryButton
import io.github.cristianyt700blip.diamondplanner.ui.components.SectionHeader
import io.github.cristianyt700blip.diamondplanner.ui.components.StatusChip
import io.github.cristianyt700blip.diamondplanner.ui.components.Tone
import io.github.cristianyt700blip.diamondplanner.ui.theme.Sizes
import io.github.cristianyt700blip.diamondplanner.ui.theme.Spacing
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

private const val FACEBOOK_URL =
    "https://www.facebook.com/p/El-Rinc%C3%B3n-de-Liones-7DS-Grand-CrossOrigin-61554262902920/"

/**
 * Opens the community page outside the app, letting the Facebook app handle it when
 * installed and falling back to the default browser. No WebView and no network permission.
 *
 * Both the activity start and the package lookup are guarded: on a device with no browser and no
 * Facebook app the player only sees a short message instead of the app closing.
 */
private fun openFacebook(context: Context) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(FACEBOOK_URL))
        .addCategory(Intent.CATEGORY_BROWSABLE)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.open_facebook_unavailable, Toast.LENGTH_SHORT).show()
    } catch (_: SecurityException) {
        // A restricted profile can refuse the intent; the app must stay open either way.
        Toast.makeText(context, R.string.open_facebook_unavailable, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun SettingsScreen(state: PlannerUiState, viewModel: PlannerViewModel, context: Context) {
    var confirmRestore by remember { mutableStateOf(false) }
    var confirmDeleteFinished by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.screen, vertical = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineSmall)

        SettingsCard(stringResource(R.string.appearance), Icons.Filled.Palette) {
            OptionGroup {
                RadioRow(stringResource(R.string.system), state.themeMode == "SYSTEM") { viewModel.updateTheme("SYSTEM") }
                RadioRow(stringResource(R.string.light), state.themeMode == "LIGHT") { viewModel.updateTheme("LIGHT") }
                RadioRow(stringResource(R.string.dark), state.themeMode == "DARK") { viewModel.updateTheme("DARK") }
            }
        }

        SettingsCard(stringResource(R.string.language), Icons.Filled.Language) {
            OptionGroup {
                LanguageRow(stringResource(R.string.use_system_language), state.language == "system") { changeLanguage(viewModel, "system") }
                LanguageRow(stringResource(R.string.spanish), state.language == "es") { changeLanguage(viewModel, "es") }
                LanguageRow(stringResource(R.string.english), state.language == "en") { changeLanguage(viewModel, "en") }
            }
        }

        SettingsCard(stringResource(R.string.weekly_calculation), Icons.Filled.CalendarMonth) {
            OptionGroup {
                RadioRow(
                    label = stringResource(R.string.full_weeks),
                    selected = state.weeklyCalculationMode is WeeklyCalculationMode.CompleteWeeks,
                ) { viewModel.updateWeeklyMode(WeeklyCalculationMode.CompleteWeeks) }
                RadioRow(
                    label = stringResource(R.string.specific_reset_day),
                    selected = state.weeklyCalculationMode is WeeklyCalculationMode.ResetDay,
                ) { viewModel.updateWeeklyMode(WeeklyCalculationMode.ResetDay(state.weeklyResetDay)) }
            }
            Text(stringResource(R.string.reset_day), style = MaterialTheme.typography.titleSmall)
            DaySelector(state.weeklyResetDay, viewModel::updateWeeklyResetDay)
        }

        SettingsCard(stringResource(R.string.tutorial), Icons.Filled.School) {
            // A single entry point. Both buttons used to call the same restart, so the redundant
            // "Restablecer consejos" copy was removed together with its string; the kept button
            // still opens the tutorial from the first step, because restartTutorial resets the step.
            PrimaryButton(
                text = stringResource(R.string.view_tutorial_again),
                onClick = { viewModel.restartTutorial() },
                icon = Icons.Filled.School,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SettingsCard(stringResource(R.string.data), Icons.Filled.Storage) {
            Text(
                stringResource(R.string.settings_data_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SecondaryButton(
                text = stringResource(R.string.restore_presets),
                onClick = { confirmRestore = true },
                icon = Icons.Filled.SettingsBackupRestore,
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryButton(
                text = stringResource(R.string.delete_finished_events),
                onClick = { confirmDeleteFinished = true },
                icon = Icons.Filled.DeleteSweep,
                modifier = Modifier.fillMaxWidth(),
            )
            // The only fully destructive action, marked in red and always confirmed first.
            SecondaryButton(
                text = stringResource(R.string.reset_application),
                onClick = { confirmReset = true },
                icon = Icons.Filled.RestartAlt,
                tone = Tone.ERROR,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SettingsCard(stringResource(R.string.about), Icons.Filled.Info) {
            val logo = rememberLogoEntrance()
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                // The brand logo, at its natural square ratio, centred and never behind text.
                Image(
                    painter = painterResource(R.drawable.liones_gem_tool_logo),
                    contentDescription = stringResource(R.string.logo_content_description),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(Sizes.logoMedium)
                        .graphicsLayer { alpha = logo.value },
                )
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StatusChip(stringResource(R.string.unofficial_badge), tone = Tone.WARNING, icon = Icons.Filled.Warning)
            }
            Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Start)
            Text(
                stringResource(R.string.offline_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            // A real gap plus a rule, so the button is never glued to the legal notice.
            HorizontalDivider(
                modifier = Modifier.padding(top = Spacing.sm),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Text(
                text = stringResource(R.string.community_name),
                style = MaterialTheme.typography.titleSmall,
            )
            SecondaryButton(
                text = stringResource(R.string.open_facebook),
                onClick = { openFacebook(context) },
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (confirmRestore) {
        ConfirmDialog(
            title = R.string.restore_presets,
            onConfirm = { viewModel.restorePresetSources(); confirmRestore = false },
            onDismiss = { confirmRestore = false },
        )
    }
    if (confirmDeleteFinished) {
        ConfirmDialog(
            title = R.string.delete_finished_events,
            onConfirm = { viewModel.deleteFinishedEvents(); confirmDeleteFinished = false },
            onDismiss = { confirmDeleteFinished = false },
        )
    }
    if (confirmReset) {
        ConfirmDialog(
            title = R.string.reset_application,
            onConfirm = { viewModel.resetApplication(); confirmReset = false },
            onDismiss = { confirmReset = false },
        )
    }
}

@Composable
private fun SettingsCard(title: String, icon: ImageVector, content: @Composable () -> Unit) {
    BrandCard {
        SectionHeader(title = title, icon = icon)
        content()
    }
}

/** Groups radio rows so accessibility services announce them as one single choice. */
@Composable
private fun OptionGroup(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().selectableGroup()) { content() }
}

/** The whole row is the touch target, with a 48 dp minimum height. */
@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touchTarget)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, Modifier.padding(start = Spacing.md), style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun LanguageRow(label: String, selected: Boolean, onClick: () -> Unit) {
    RadioRow(label, selected, onClick)
}

/** Wraps onto several lines on narrow screens instead of hiding days behind a scroll. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DaySelector(selected: DayOfWeek, onSelect: (DayOfWeek) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        DayOfWeek.entries.forEach { day ->
            FilterChip(
                selected = selected == day,
                onClick = { onSelect(day) },
                label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
            )
        }
    }
}

@Composable
private fun ConfirmDialog(title: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(R.string.confirm_destructive)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.confirm), color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

private fun changeLanguage(viewModel: PlannerViewModel, language: String) {
    viewModel.updateLanguage(language)
    AppCompatDelegate.setApplicationLocales(
        if (language == "system") LocaleListCompat.getEmptyLocaleList()
        else LocaleListCompat.forLanguageTags(language),
    )
}
