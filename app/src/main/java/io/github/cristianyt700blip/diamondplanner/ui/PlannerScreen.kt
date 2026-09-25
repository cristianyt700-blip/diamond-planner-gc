package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.PlannerUiState
import io.github.cristianyt700blip.diamondplanner.PlannerViewModel
import io.github.cristianyt700blip.diamondplanner.R
import io.github.cristianyt700blip.diamondplanner.domain.Projection
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Composable
fun SummaryScreen(state: PlannerUiState, viewModel: PlannerViewModel, onNavigate: (Int) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(stringResource(R.string.summary), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.offline_notice), style = MaterialTheme.typography.bodyMedium)
        }
        item { BalanceCard(state, viewModel) }
        item { GoalCard(state, viewModel) }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.calculate(false) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.calculate))
                }
                Button(onClick = { viewModel.calculate(true) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.save_calculate))
                }
            }
        }
        state.lastProjection?.let { projection -> item { ResultCard(projection, state.isProjectionStale) } }
        item { UpcomingCard(state) }
        item { BreakdownCard(state) }
        item {
            Text(stringResource(R.string.quick_actions), style = MaterialTheme.typography.titleLarge)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onNavigate(1) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.edit_sources))
                }
                OutlinedButton(onClick = { onNavigate(2) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.add_extra_event))
                }
                OutlinedButton(onClick = { viewModel.updateTargetDate(LocalDate.now().plusDays(30)) }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.change_goal))
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(state: PlannerUiState, viewModel: PlannerViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.current_diamonds), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = state.currentDiamondsText,
                onValueChange = viewModel::updateCurrentDiamonds,
                label = { Text(stringResource(R.string.current_diamonds)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                stringResource(
                    R.string.last_updated,
                    state.currentUpdatedAt?.let(::formatDateTime) ?: stringResource(R.string.not_updated),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun GoalCard(state: PlannerUiState, viewModel: PlannerViewModel) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.goal), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = state.targetDiamondsText,
                onValueChange = viewModel::updateTargetDiamonds,
                label = { Text(stringResource(R.string.target_diamonds)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            DateField(stringResource(R.string.start_date), state.startDate, viewModel::updateStartDate)
            DateField(stringResource(R.string.target_date), state.targetDate, viewModel::updateTargetDate)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.include_start_date))
                Switch(state.includeStartDate, viewModel::updateIncludeStartDate)
            }
        }
    }
}

@Composable
private fun ResultCard(projection: Projection, stale: Boolean) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.result), style = MaterialTheme.typography.titleLarge)
            if (stale) Text(stringResource(R.string.stale_result), color = MaterialTheme.colorScheme.error)
            Text(stringResource(R.string.estimated_total, formatNumber(projection.projectedDiamonds)))
            Text(stringResource(R.string.earned_in_period, formatNumber(projection.additionalDiamonds)))
            Text(stringResource(R.string.daily_average, projection.averagePerDay?.toPlainString() ?: "0"))
            projection.targetDiamonds?.let { target ->
                Text(stringResource(R.string.goal_progress, formatNumber(projection.projectedDiamonds), formatNumber(target)))
                projection.progressPercent?.let {
                    LinearProgressIndicator(progress = { it.toFloat() / 100f }, modifier = Modifier.fillMaxWidth())
                }
                Text(
                    if (projection.targetReached == true) {
                        stringResource(R.string.reached_excess, formatNumber(projection.excessDiamonds))
                    } else {
                        stringResource(R.string.remaining_amount, formatNumber(projection.remainingDiamonds))
                    },
                )
                projection.estimatedDaysToTarget?.let { estimated ->
                    Text(stringResource(R.string.estimated_days_to_target, estimated))
                }
            }
            Text(stringResource(R.string.period_days, projection.effectiveDays), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.days_remaining, projection.daysRemaining), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun UpcomingCard(state: PlannerUiState) {
    val rewards = state.lastProjection?.upcomingRewards.orEmpty()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.upcoming_rewards), style = MaterialTheme.typography.titleLarge)
            if (rewards.isEmpty()) {
                Text(stringResource(R.string.no_upcoming_rewards))
            } else {
                rewards.take(8).forEach { reward ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(localizedSourceName(reward.sourceId, reward.name))
                        Text(
                            stringResource(
                                R.string.reward_amount_date,
                                stringResource(R.string.diamonds_amount, formatNumber(reward.amount)),
                                formatDateTime(reward.dateTime),
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownCard(state: PlannerUiState) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.breakdown), style = MaterialTheme.typography.titleLarge)
            state.lastProjection?.breakdown.orEmpty().forEach { line ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(localizedSourceName(line.sourceId, line.name))
                    Text(
                        stringResource(
                            R.string.occurrences_total,
                            line.occurrences,
                            stringResource(R.string.diamonds_amount, formatNumber(line.total)),
                        ),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, date: LocalDate, onDateSelected: (LocalDate) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) {
        Column { Text(label); Text(formatDate(date)) }
    }
    if (showPicker) {
        val picker = rememberDatePickerState(initialSelectedDateMillis = date.toEpochUtcMillis())
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { onDateSelected(it.toLocalDate()) }
                    showPicker = false
                }) { Text(stringResource(R.string.accept)) }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(picker) }
    }
}

fun formatDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()))

fun formatDateTime(value: java.time.Instant): String =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(Locale.getDefault()).withZone(ZoneId.systemDefault()).format(value)

fun formatDateTime(value: java.time.LocalDateTime): String =
    value.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(Locale.getDefault()))

fun formatNumber(value: Long): String =
    java.text.NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)

fun LocalDate.toEpochUtcMillis(): Long = atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
fun Long.toLocalDate(): LocalDate = java.time.Instant.ofEpochMilli(this).atZone(java.time.ZoneOffset.UTC).toLocalDate()
