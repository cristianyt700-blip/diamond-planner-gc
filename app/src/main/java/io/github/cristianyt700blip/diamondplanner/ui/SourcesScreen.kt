package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginRewardSource
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.RewardRule
import io.github.cristianyt700blip.diamondplanner.domain.RecurrenceType
import io.github.cristianyt700blip.diamondplanner.domain.SpecialLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID

private enum class AddKind { DAILY, WEEKLY, ONE_TIME }

@Composable
fun SourcesScreen(state: PlannerUiState, viewModel: PlannerViewModel) {
    var editing by remember { mutableStateOf<DiamondSource?>(null) }
    var deleting by remember { mutableStateOf<DiamondSource?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(stringResource(R.string.sources), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.sources_help))
        }
        items(state.sources, key = { it.id }) { source ->
            SourceCard(
                source = source,
                onToggle = { viewModel.setSourceEnabled(source, it) },
                onEdit = { editing = source },
                onDelete = { deleting = source },
            )
        }
        item {
            Button(
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.Add, stringResource(R.string.add))
                Text(stringResource(R.string.add_custom_source))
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
            title = { Text(stringResource(R.string.delete)) },
            text = { Text(stringResource(R.string.delete_source_confirmation, sourceLabel(source))) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeSource(source.id)
                        viewModel.saveConfiguration()
                        deleting = null
                    },
                ) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun SourceCard(
    source: DiamondSource,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(sourceLabel(source), style = MaterialTheme.typography.titleMedium)
                Text(sourceDescription(source), style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = source.enabled, onCheckedChange = onToggle)
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, stringResource(R.string.edit))
            }
            if (isDeletable(source)) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, stringResource(R.string.delete))
                }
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
            (source as? OneTimeEventSource)?.endDate?.toString()
                ?: (source as? LoginRewardSource)?.endDate?.toString()
                ?: (source as? SpecialLoginSource)?.endDate?.toString()
                ?: "",
        )
    }
    var error by remember(source.id) { mutableStateOf(false) }
    var loginReward by remember(source.id) { mutableStateOf(source as? LoginRewardSource) }
    val isLoginReward = source is LoginRewardSource
    val isCustom = source is CustomDailySource || source is CustomWeeklySource || source is CustomOneTimeSource
    val showsDate = source is OneTimeEventSource || source is CustomOneTimeSource ||
        source is LoginRewardSource || source is SpecialLoginSource

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_source)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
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
                    DateField(stringResource(R.string.event_date), date) { date = it }
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text(stringResource(R.string.end_date)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (isLoginReward) {
                    LoginRewardFields(
                        source = loginReward ?: source as LoginRewardSource,
                        onChange = { loginReward = it },
                    )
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
                    val parsedEndDate = if (endDate.isBlank()) null else runCatching { LocalDate.parse(endDate) }.getOrNull()
                    val invalidEndDate = endDate.isNotBlank() && parsedEndDate == null
                    val invalidName = isCustom && name.isBlank()
                    if (parsedAmount == null && !isLoginReward || invalidName || invalidEndDate) {
                        error = true
                    } else {
                        val editedSource = if (isLoginReward) loginReward ?: source else source
                        onSave(updateSource(editedSource, name, parsedAmount ?: source.amount, enabled, date, parsedEndDate))
                    }
                },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun LoginRewardFields(
    source: LoginRewardSource,
    onChange: (LoginRewardSource) -> Unit,
) {
    var cycleDuration by remember(source.id) { mutableStateOf(source.cycleDurationDays.toString()) }
    var repeats by remember(source.id) { mutableStateOf(source.repeats) }
    var reward2 by remember(source.id) { mutableStateOf(source.rewards.getOrNull(0)?.amount?.toString().orEmpty()) }
    var reward5 by remember(source.id) { mutableStateOf(source.rewards.getOrNull(1)?.amount?.toString().orEmpty()) }
    var reward8 by remember(source.id) { mutableStateOf(source.rewards.getOrNull(2)?.amount?.toString().orEmpty()) }
    var reward11 by remember(source.id) { mutableStateOf(source.rewards.getOrNull(3)?.amount?.toString().orEmpty()) }

    fun update(
        cycle: String = cycleDuration,
        shouldRepeat: Boolean = repeats,
        rewards: List<RewardRule> = source.rewards,
    ) {
        onChange(
            source.copy(
                cycleDurationDays = cycle.toIntOrNull()?.coerceAtLeast(1) ?: source.cycleDurationDays,
                repeats = shouldRepeat,
                rewards = rewards,
            ),
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.login_reward_description), style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = cycleDuration,
            onValueChange = {
                cycleDuration = it.filter(Char::isDigit)
                update(cycle = cycleDuration)
            },
            label = { Text(stringResource(R.string.cycle_duration)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.repeats), modifier = Modifier.weight(1f))
            Switch(checked = repeats, onCheckedChange = { repeats = it; update(shouldRepeat = it) })
        }
        RewardAmountField(stringResource(R.string.reward_day_2), reward2) {
            reward2 = it
            update(rewards = buildRewards(reward2, reward5, reward8, reward11))
        }
        RewardAmountField(stringResource(R.string.reward_day_5), reward5) {
            reward5 = it
            update(rewards = buildRewards(reward2, reward5, reward8, reward11))
        }
        RewardAmountField(stringResource(R.string.reward_day_8), reward8) {
            reward8 = it
            update(rewards = buildRewards(reward2, reward5, reward8, reward11))
        }
        RewardAmountField(stringResource(R.string.reward_day_11), reward11) {
            reward11 = it
            update(rewards = buildRewards(reward2, reward5, reward8, reward11))
        }
    }
}

private fun buildRewards(day2: String, day5: String, day8: String, day11: String): List<RewardRule> =
    listOf(
        RewardRule("login_day_2", day2.toLongOrNull() ?: 0L, 2),
        RewardRule("login_day_5", day5.toLongOrNull() ?: 0L, 5),
        RewardRule("login_day_8", day8.toLongOrNull() ?: 0L, 8),
        RewardRule("login_day_11", day11.toLongOrNull() ?: 0L, 11),
    )

@Composable
private fun RewardAmountField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit)) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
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
private fun sourceLabel(source: DiamondSource): String = when (source.id) {
    "daily_missions", "daily-missions" -> stringResource(R.string.daily_missions)
    "weekly_missions", "weekly-missions" -> stringResource(R.string.weekly_missions)
    "knighthood_login" -> stringResource(R.string.knighthood_login)
    "standard_login_reward" -> stringResource(R.string.standard_login_reward)
    "special_login" -> stringResource(R.string.special_login)
    "weekly_pvp", "weekly-pvp" -> stringResource(R.string.weekly_pvp)
    else -> source.name.ifBlank { stringResource(R.string.custom_source) }
}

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
