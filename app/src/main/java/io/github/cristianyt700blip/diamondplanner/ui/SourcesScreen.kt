package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.PlannerUiState
import io.github.cristianyt700blip.diamondplanner.PlannerViewModel
import io.github.cristianyt700blip.diamondplanner.R
import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomDailySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomWeeklySource
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.KnighthoodLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleDayInput
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleError
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginRewardSource
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.toCycleInput
import io.github.cristianyt700blip.diamondplanner.domain.toRewards
import io.github.cristianyt700blip.diamondplanner.domain.validateLoginCycle
import io.github.cristianyt700blip.diamondplanner.domain.SpecialLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.github.cristianyt700blip.diamondplanner.domain.groupedForDisplay
import io.github.cristianyt700blip.diamondplanner.domain.icon
import io.github.cristianyt700blip.diamondplanner.domain.isPreconfigured
import io.github.cristianyt700blip.diamondplanner.ui.components.BrandCard
import io.github.cristianyt700blip.diamondplanner.ui.components.EmptyState
import io.github.cristianyt700blip.diamondplanner.ui.components.IconBadge
import io.github.cristianyt700blip.diamondplanner.ui.components.PrimaryButton
import io.github.cristianyt700blip.diamondplanner.ui.components.QuietButton
import io.github.cristianyt700blip.diamondplanner.ui.components.SectionHeader
import io.github.cristianyt700blip.diamondplanner.ui.components.StatusChip
import io.github.cristianyt700blip.diamondplanner.ui.components.Tone
import io.github.cristianyt700blip.diamondplanner.ui.components.vector
import io.github.cristianyt700blip.diamondplanner.ui.theme.LocalBrandColors
import io.github.cristianyt700blip.diamondplanner.ui.theme.Motion
import io.github.cristianyt700blip.diamondplanner.ui.theme.Spacing
import java.time.LocalDate
import java.util.UUID

private enum class AddKind { DAILY, WEEKLY, ONE_TIME }

@Composable
fun SourcesScreen(state: PlannerUiState, viewModel: PlannerViewModel) {
    var editing by remember { mutableStateOf<DiamondSource?>(null) }
    var deleting by remember { mutableStateOf<DiamondSource?>(null) }
    var showAdd by remember { mutableStateOf(false) }
    // Every stored source, grouped by category. No source is filtered out, so the special login and
    // the disabled presets stay visible and editable here.
    val groups = state.sources.groupedForDisplay()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Spacing.screen, vertical = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(stringResource(R.string.sources), style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(R.string.sources_screen_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "add") {
            PrimaryButton(
                text = stringResource(R.string.add_custom_source),
                onClick = { showAdd = true },
                icon = Icons.Default.Add,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (groups.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Default.Tune,
                    title = stringResource(R.string.sources_empty_title),
                    message = stringResource(R.string.sources_empty_text),
                )
            }
        }
        groups.forEach { (group, sources) ->
            item(key = "group_${group.name}") {
                SectionHeader(
                    title = groupLabel(group),
                    subtitle = androidx.compose.ui.res.pluralStringResource(R.plurals.sources_count, sources.size, sources.size),
                    icon = groupIcon(group),
                    modifier = Modifier.padding(top = Spacing.sm),
                )
            }
            items(sources, key = { it.id }) { source ->
                SourceCard(
                    source = source,
                    onToggle = { viewModel.setSourceEnabled(source, it) },
                    onEdit = { editing = source },
                    onDelete = { deleting = source },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    editing?.let { source ->
        SourceEditorDialog(
            source = source,
            onDismiss = { editing = null },
            onSave = { updated ->
                viewModel.updateSource(updated)
                viewModel.saveConfiguration()
                editing = null
            },
        )
    }

    if (showAdd) {
        AddSourceDialog(
            onDismiss = { showAdd = false },
            onSelect = { kind ->
                val source = when (kind) {
                    AddKind.DAILY -> CustomDailySource(UUID.randomUUID().toString(), "", 0L)
                    AddKind.WEEKLY -> CustomWeeklySource(UUID.randomUUID().toString(), "", 0L)
                    AddKind.ONE_TIME -> CustomOneTimeSource(UUID.randomUUID().toString(), "", state.startDate, 0L)
                }
                showAdd = false
                editing = source
            },
        )
    }

    deleting?.let { source ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(stringResource(R.string.delete)) },
            text = { Text(stringResource(R.string.delete_source_confirmation, sourceLabel(source))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeSource(source.id)
                        viewModel.saveConfiguration()
                        deleting = null
                    },
                ) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/**
 * One source: icon, name, amount description, frequency, origin (preset or custom), a switch whose
 * state is also written as a chip, and discreet Edit / Delete actions with 48 dp touch targets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SourceCard(
    source: DiamondSource,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val name = sourceLabel(source)
    val stateText = stringResource(if (source.enabled) R.string.enabled else R.string.disabled)
    val contentAlpha by animateFloatAsState(if (source.enabled) 1f else 0.62f, tween(Motion.MEDIUM), label = "sourceAlpha")
    BrandCard(modifier = modifier.animateContentSize(tween(Motion.MEDIUM))) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            IconBadge(source.icon().vector(), tone = if (source.enabled) Tone.ACCENT else Tone.MUTED, modifier = Modifier.alpha(contentAlpha))
            Column(
                modifier = Modifier.weight(1f).alpha(contentAlpha),
                verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
            ) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(sourceDescription(source), style = MaterialTheme.typography.bodyMedium, color = LocalBrandColors.current.gold)
                Text(
                    stringResource(R.string.flow_frequency_label, sourceFrequency(source)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = source.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.semantics {
                    contentDescription = name
                    stateDescription = stateText
                },
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.Center,
        ) {
            StatusChip(stateText, tone = if (source.enabled) Tone.SUCCESS else Tone.MUTED, modifier = Modifier.align(Alignment.CenterVertically))
            StatusChip(
                stringResource(if (source.isPreconfigured()) R.string.source_preconfigured else R.string.source_custom),
                tone = Tone.NEUTRAL,
                icon = if (source.isPreconfigured()) Icons.Default.Shield else Icons.Default.Tune,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            Spacer(Modifier.weight(1f))
            QuietButton(stringResource(R.string.edit), onEdit, icon = Icons.Default.Edit)
            if (isDeletable(source)) {
                QuietButton(stringResource(R.string.delete), onDelete, icon = Icons.Default.Delete, tone = Tone.ERROR)
            }
        }
    }
}

private fun isDeletable(source: DiamondSource): Boolean = when (source) {
    is DailyMissionSource, is WeeklyMissionSource, is KnighthoodLoginSource,
    is LoginRewardSource, is SpecialLoginSource, is WeeklyPvpSource,
    -> false
    else -> true
}

@Composable
private fun AddSourceDialog(onDismiss: () -> Unit, onSelect: (AddKind) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_source)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onSelect(AddKind.DAILY) }) { Text(stringResource(R.string.custom_daily)) }
                TextButton(onClick = { onSelect(AddKind.WEEKLY) }) { Text(stringResource(R.string.custom_weekly)) }
                TextButton(onClick = { onSelect(AddKind.ONE_TIME) }) { Text(stringResource(R.string.custom_one_time)) }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

// The two calendar fields below expose the Material date picker, which is still experimental.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourceEditorDialog(
    source: DiamondSource,
    onDismiss: () -> Unit,
    onSave: (DiamondSource) -> Unit,
) {
    var name by remember(source.id) { mutableStateOf(source.name) }
    var amount by remember(source.id) { mutableStateOf(source.amount.toString()) }
    var enabled by remember(source.id) { mutableStateOf(source.enabled) }
    var date by remember(source.id) {
        mutableStateOf(
            (source as? OneTimeEventSource)?.date
                ?: (source as? CustomOneTimeSource)?.date
                ?: (source as? LoginRewardSource)?.startDate
                ?: (source as? SpecialLoginSource)?.startDate
                ?: LocalDate.now(),
        )
    }
    var endDate by remember(source.id) {
        mutableStateOf(
            (source as? OneTimeEventSource)?.endDate
                ?: (source as? LoginRewardSource)?.endDate
                ?: (source as? SpecialLoginSource)?.endDate,
        )
    }
    var error by remember(source.id) { mutableStateOf(false) }
    var editingLoginReward by remember(source.id) { mutableStateOf(false) }
    var isLoginReward = source is LoginRewardSource
    val isCustom = source is CustomDailySource || source is CustomWeeklySource || source is CustomOneTimeSource
    val showsDate = source is OneTimeEventSource || source is CustomOneTimeSource ||
        source is LoginRewardSource || source is SpecialLoginSource
    // `endDate` is a delegated state, and a delegated property can never be smart cast. Reading it
    // once into an immutable local lets the null check and the comparison below work on a plain
    // value, so the end date is validated against the start date without any unsafe assertion.
    val selectedEndDate: LocalDate? = endDate

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_source)) },
        text = {
            Column(
                // Scrolls and stays clear of the keyboard, so no field or button is ever hidden.
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isCustom) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.name)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (!isLoginReward) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.amount_diamonds)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (showsDate) {
                    DateField(
                        label = stringResource(R.string.event_date),
                        date = date,
                        onDateSelected = { selected -> date = selected },
                    )
                    // A read only calendar field: the end date is never typed by hand, so text such
                    // as "fewdfr" is impossible and the end can never precede the start.
                    DateField(
                        label = stringResource(R.string.end_date),
                        date = selectedEndDate,
                        onDateSelected = { selected -> endDate = selected },
                        isError = error && selectedEndDate != null && selectedBeforeStart(selectedEndDate, date),
                        supportingText = if (selectedEndDate == null) {
                            stringResource(R.string.end_date_optional)
                        } else {
                            null
                        },
                        selectableDates = rememberSelectableDates(minimum = date),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (isLoginReward) {
                    // The cycle has its own editor, opened in its own dialog.
                    OutlinedButton(
                        onClick = { editingLoginReward = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.login_reward_edit)) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.enabled))
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                if (error) {
                    Text(stringResource(R.string.invalid_source), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedAmount = amount.toLongOrNull()
                    // The end date comes from the calendar, so it is either a real date or unset and
                    // the only remaining check is that it does not precede the start.
                    val invalidEndDate = selectedEndDate != null && selectedBeforeStart(selectedEndDate, date)
                    val invalidName = isCustom && name.isBlank()
                    if (parsedAmount == null && !isLoginReward || invalidName || invalidEndDate) {
                        error = true
                    } else {
                        onSave(updateSource(source, name, parsedAmount ?: source.amount, enabled, date, selectedEndDate))
                    }
                },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )

    // The cycle editor is a separate dialog, so scrolling the source form is never blocked by it.
    if (editingLoginReward && source is LoginRewardSource) {
        LoginRewardDialog(
            initial = source,
            onDismiss = { editingLoginReward = false },
            onSave = { updated ->
                editingLoginReward = false
                onSave(updated)
            },
        )
    }
}

/** True when [candidate] would end a period before [start] begins. */
private fun selectedBeforeStart(candidate: LocalDate, start: LocalDate): Boolean = candidate.isBefore(start)

/**
 * The "Recompensa de acceso" cycle editor.
 *
 * It is a plain scrolling column: the four default days plus the cycle length and the repeat switch
 * are taller than a small screen, and without scrolling "Día 13" and the Save button end up behind
 * the keyboard or the navigation bar. Cancelling simply discards the draft, so the stored cycle is
 * never modified by a cancelled edit.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoginRewardDialog(
    initial: LoginRewardSource,
    onDismiss: () -> Unit,
    onSave: (LoginRewardSource) -> Unit,
) {
    var form by remember(initial.id) { mutableStateOf(initial.toCycleInput()) }
    var showErrors by remember(initial.id) { mutableStateOf(false) }
    var saved by remember(initial.id) { mutableStateOf(false) }
    val errors = validateLoginCycle(form)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.standard_login_reward)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.login_reward_description), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = form.durationText,
                    onValueChange = { text -> form = form.copy(durationText = text.filter(Char::isDigit)) },
                    label = { Text(stringResource(R.string.cycle_duration)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = showErrors && errors.duration != null,
                    supportingText = {
                        Text(
                            if (showErrors && errors.duration != null) {
                                stringResource(loginCycleErrorRes(errors.duration!!))
                            } else {
                                stringResource(R.string.cycle_duration_help)
                            },
                            color = if (showErrors && errors.duration != null) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.repeats), modifier = Modifier.weight(1f))
                    Switch(checked = form.repeats, onCheckedChange = { form = form.copy(repeats = it) })
                }
                form.days.forEach { day ->
                    LoginCycleDayField(
                        day = day,
                        error = if (showErrors) errors.dayErrors[day.day] else null,
                        onAmountChange = { digits ->
                            form = form.copy(
                                days = form.days.map { if (it.day == day.day) it.copy(amountText = digits) else it },
                            )
                        },
                    )
                }
                Text(
                    stringResource(R.string.login_cycle_total, formatNumber(form.totalPerCycle())),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !saved,
                onClick = {
                    showErrors = true
                    // A cycle that is still invalid keeps the dialog open and stores nothing.
                    val rewards = form.toRewards() ?: return@Button
                    saved = true
                    onSave(
                        initial.copy(
                            cycleDurationDays = form.duration ?: initial.cycleDurationDays,
                            repeats = form.repeats,
                            rewards = rewards,
                            amount = rewards.sumOf { it.amount },
                        ),
                    )
                },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** One cycle day: a numeric field for its reward, with the error shown right underneath. */
@Composable
private fun LoginCycleDayField(
    day: LoginCycleDayInput,
    error: LoginCycleError?,
    onAmountChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = day.amountText,
        onValueChange = { text -> onAmountChange(text.filter(Char::isDigit)) },
        label = { Text(stringResource(R.string.reward_day_number, day.day)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        isError = error != null,
        supportingText = {
            error?.let {
                Text(stringResource(loginCycleErrorRes(it)), color = MaterialTheme.colorScheme.error)
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun loginCycleErrorRes(error: LoginCycleError): Int = when (error) {
    LoginCycleError.DURATION_REQUIRED -> R.string.cycle_duration_required
    LoginCycleError.DURATION_NOT_A_NUMBER -> R.string.cycle_duration_number
    LoginCycleError.DURATION_TOO_SMALL -> R.string.cycle_duration_minimum
    LoginCycleError.DUPLICATE_DAY -> R.string.cycle_day_duplicate
    LoginCycleError.DAY_OUTSIDE_CYCLE -> R.string.cycle_day_outside
    LoginCycleError.AMOUNT_REQUIRED -> R.string.cycle_amount_required
    LoginCycleError.AMOUNT_NOT_A_NUMBER -> R.string.cycle_amount_number
    LoginCycleError.AMOUNT_NEGATIVE -> R.string.cycle_amount_negative
}

private fun updateSource(
    source: DiamondSource,
    name: String,
    amount: Long,
    enabled: Boolean,
    date: LocalDate,
    endDate: LocalDate?,
): DiamondSource = when (source) {
    is DailyMissionSource -> source.copy(name = name, amount = amount, enabled = enabled)
    is WeeklyMissionSource -> source.copy(name = name, amount = amount, enabled = enabled)
    is KnighthoodLoginSource -> source.copy(name = name, amount = amount, enabled = enabled)
    is WeeklyPvpSource -> source.copy(name = name, amount = amount, enabled = enabled)
    is LoginCycleSource -> source.copy(name = name, amount = amount, enabled = enabled)
    is LoginRewardSource -> source.copy(startDate = date, endDate = endDate, enabled = enabled)
    is SpecialLoginSource -> source.copy(name = name, amount = amount, startDate = date, endDate = endDate, enabled = enabled)
    is OneTimeEventSource -> source.copy(name = name, amount = amount, enabled = enabled, date = date, endDate = endDate)
    is CustomDailySource -> source.copy(name = name, amount = amount, enabled = enabled)
    is CustomWeeklySource -> source.copy(name = name, amount = amount, enabled = enabled)
    is CustomOneTimeSource -> source.copy(name = name, amount = amount, enabled = enabled, date = date)
    is AdvancedEventSource -> source.copy(name = name, amount = amount, enabled = enabled)
}

@Composable
private fun sourceLabel(source: DiamondSource): String = localizedSourceName(source)

@Composable
private fun sourceDescription(source: DiamondSource): String = when (source) {
    is DailyMissionSource -> stringResource(R.string.daily_amount, formatNumber(source.amount))
    is WeeklyMissionSource -> stringResource(R.string.weekly_amount, formatNumber(source.amount))
    is KnighthoodLoginSource -> stringResource(R.string.knighthood_amount, formatNumber(source.amount))
    is WeeklyPvpSource -> stringResource(R.string.pvp_amount, formatNumber(source.amount))
    is LoginRewardSource -> stringResource(R.string.login_reward_description)
    is SpecialLoginSource -> stringResource(R.string.special_login_description)
    is OneTimeEventSource -> stringResource(R.string.event_amount_date, formatNumber(source.amount), formatDate(source.date))
    is CustomOneTimeSource -> stringResource(R.string.event_amount_date, formatNumber(source.amount), formatDate(source.date))
    is CustomDailySource -> stringResource(R.string.daily_amount, formatNumber(source.amount))
    is CustomWeeklySource -> stringResource(R.string.weekly_amount, formatNumber(source.amount))
    else -> stringResource(R.string.custom_source_description)
}
