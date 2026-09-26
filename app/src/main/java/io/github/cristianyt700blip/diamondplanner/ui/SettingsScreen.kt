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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import io.github.cristianyt700blip.diamondplanner.PlannerUiState
import io.github.cristianyt700blip.diamondplanner.PlannerViewModel
import io.github.cristianyt700blip.diamondplanner.R
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium)

        SettingsCard(stringResource(R.string.weekly_calculation)) {
            RadioRow(
                label = stringResource(R.string.full_weeks),
                selected = state.weeklyCalculationMode is WeeklyCalculationMode.CompleteWeeks,
            ) { viewModel.updateWeeklyMode(WeeklyCalculationMode.CompleteWeeks) }
            RadioRow(
                label = stringResource(R.string.specific_reset_day),
                selected = state.weeklyCalculationMode is WeeklyCalculationMode.ResetDay,
            ) { viewModel.updateWeeklyMode(WeeklyCalculationMode.ResetDay(state.weeklyResetDay)) }
            Text(stringResource(R.string.reset_day), style = MaterialTheme.typography.titleSmall)
            DaySelector(state.weeklyResetDay, viewModel::updateWeeklyResetDay)
        }

        SettingsCard(stringResource(R.string.language)) {
            LanguageRow(
                label = stringResource(R.string.use_system_language),
                selected = state.language == "system",
            ) { changeLanguage(viewModel, "system") }
            LanguageRow(
                label = stringResource(R.string.spanish),
                selected = state.language == "es",
            ) { changeLanguage(viewModel, "es") }
            LanguageRow(
                label = stringResource(R.string.english),
                selected = state.language == "en",
            ) { changeLanguage(viewModel, "en") }
        }

        SettingsCard(stringResource(R.string.appearance)) {
            LanguageRow(
                label = stringResource(R.string.system),
                selected = state.themeMode == "SYSTEM",
            ) { viewModel.updateTheme("SYSTEM") }
            LanguageRow(
                label = stringResource(R.string.light),
                selected = state.themeMode == "LIGHT",
            ) { viewModel.updateTheme("LIGHT") }
            LanguageRow(
                label = stringResource(R.string.dark),
                selected = state.themeMode == "DARK",
            ) { viewModel.updateTheme("DARK") }
        }

        SettingsCard(stringResource(R.string.tutorial)) {
            // A single entry point. Both buttons used to call the same restart, so the redundant
            // "Restablecer consejos" copy was removed together with its string; the kept button
            // still opens the tutorial from the first step, because restartTutorial resets the step.
            Button(
                onClick = { viewModel.restartTutorial() },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.view_tutorial_again)) }
        }

        SettingsCard(stringResource(R.string.data)) {
            Button(
                onClick = { confirmRestore = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.restore_presets)) }
            Button(
                onClick = { confirmDeleteFinished = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.delete_finished_events)) }
            Button(
                onClick = { confirmReset = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.reset_application)) }
        }

        SettingsCard(stringResource(R.string.about)) {
            Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium)
            // The brand logo, at its natural square ratio, centred and never behind text.
            Image(
                painter = painterResource(R.drawable.liones_gem_tool_logo),
                contentDescription = stringResource(R.string.logo_content_description),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(96.dp)
                    .align(Alignment.CenterHorizontally),
            )
            // A real gap plus a rule, so the button is never glued to the legal notice.
            HorizontalDivider(
                modifier = Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Button(
                onClick = { openFacebook(context) },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text(stringResource(R.string.open_facebook)) }
            Text(
                text = stringResource(R.string.community_name),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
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
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
private fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Text(label, Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun LanguageRow(label: String, selected: Boolean, onClick: () -> Unit) {
    RadioRow(label, selected, onClick)
}

@Composable
private fun DaySelector(selected: DayOfWeek, onSelect: (DayOfWeek) -> Unit) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(DayOfWeek.entries.size) { index ->
            val day = DayOfWeek.entries[index]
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
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(R.string.confirm_destructive)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.confirm)) } },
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
