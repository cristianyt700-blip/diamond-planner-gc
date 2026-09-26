package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventForm
import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomDailySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.DiamondFieldError
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.EventTemplateId
import io.github.cristianyt700blip.diamondplanner.domain.FlowStep
import io.github.cristianyt700blip.diamondplanner.domain.KnighthoodLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginRewardSource
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.OccurrenceForm
import io.github.cristianyt700blip.diamondplanner.domain.PlannerDefaults
import io.github.cristianyt700blip.diamondplanner.domain.ResultExplanation
import io.github.cristianyt700blip.diamondplanner.domain.SpecialLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import io.github.cristianyt700blip.diamondplanner.domain.breakdownRows
import io.github.cristianyt700blip.diamondplanner.domain.eventTemplates
import io.github.cristianyt700blip.diamondplanner.domain.explain
import io.github.cristianyt700blip.diamondplanner.domain.incompleteReviewSources
import io.github.cristianyt700blip.diamondplanner.domain.permanentSources
import io.github.cristianyt700blip.diamondplanner.domain.reviewAmount
import io.github.cristianyt700blip.diamondplanner.domain.reviewEvents
import io.github.cristianyt700blip.diamondplanner.domain.reviewSources
import io.github.cristianyt700blip.diamondplanner.domain.temporaryEvents
import io.github.cristianyt700blip.diamondplanner.domain.toForm
import java.time.LocalDate

/**
 * The guided flow: five clearly separated steps inside the existing Compose architecture.
 *
 * The position is the only thing held by this composable; every value the player types lives in the
 * view model, so moving forward and backward never loses data.
 */
@Composable
fun GuidedFlowScreen(state: PlannerUiState, viewModel: PlannerViewModel) {
    val step = state.flowStep
    // The event editor lives here, in a composable scope, because a lazy list scope cannot remember.
    var eventDraft by remember { mutableStateOf<AdvancedEventForm?>(null) }
    Column(Modifier.fillMaxWidth()) {
        StepIndicator(step)
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { StepHeader(step) }
            when (step) {
                FlowStep.DIAMONDS -> stepOne(state, viewModel)
                FlowStep.PERMANENT_SOURCES -> stepTwo(state, viewModel)
                FlowStep.TEMPORARY_EVENTS -> stepThree(state, viewModel) { eventDraft = it }
                FlowStep.REVIEW -> stepFour(state, viewModel)
                FlowStep.RESULT -> stepFive(state)
            }
        }
        StepFooter(step, viewModel)
    }
    // Reached only through a button, and stored only when the player confirms the form.
    eventDraft?.let { form ->
        AdvancedEventDialog(
            initial = form,
            onDismiss = { eventDraft = null },
            onSave = { source ->
                viewModel.addSource(source)
                viewModel.saveConfiguration()
                eventDraft = null
            },
        )
    }
}

/** A visible marker of the current step: a progress bar plus "Paso X de 5". */
@Composable
private fun StepIndicator(step: FlowStep) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LinearProgressIndicator(
            progress = { step.number / FlowStep.LAST.number.toFloat() },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            stringResource(R.string.flow_step_counter, step.number, FlowStep.LAST.number),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun StepHeader(step: FlowStep) {
    Text(stringResource(stepTitleRes(step)), style = MaterialTheme.typography.headlineSmall)
    Text(
        stringResource(stepSubtitleRes(step)),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun stepTitleRes(step: FlowStep): Int = when (step) {
    FlowStep.DIAMONDS -> R.string.flow_step_1_title
    FlowStep.PERMANENT_SOURCES -> R.string.flow_step_2_title
    FlowStep.TEMPORARY_EVENTS -> R.string.flow_step_3_title
    FlowStep.REVIEW -> R.string.flow_step_4_title
    FlowStep.RESULT -> R.string.flow_step_5_title
}

private fun stepSubtitleRes(step: FlowStep): Int = when (step) {
    FlowStep.DIAMONDS -> R.string.flow_step_1_help
    FlowStep.PERMANENT_SOURCES -> R.string.flow_step_2_help
    FlowStep.TEMPORARY_EVENTS -> R.string.flow_step_3_help
    FlowStep.REVIEW -> R.string.flow_step_4_help
    FlowStep.RESULT -> R.string.flow_step_5_help
}

/**
 * The bottom bar. It sits above the navigation bar and the keyboard, so "Atrás" and "Continuar"
 * always stay reachable and never touch the bottom edge.
 */
@Composable
private fun StepFooter(step: FlowStep, viewModel: PlannerViewModel) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (step != FlowStep.FIRST) {
            OutlinedButton(onClick = viewModel::requestPreviousStep, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.back))
            }
        }
        Button(
            onClick = viewModel::requestNextStep,
            enabled = step != FlowStep.LAST,
            modifier = Modifier.weight(1f),
        ) { Text(stringResource(R.string.next)) }
    }
}

// ---------------------------------------------------------------------------
// Step 1: "Tus diamantes"
// ---------------------------------------------------------------------------

// The item lambdas below are composable, so this scope opts in for the date picker it opens.
@OptIn(ExperimentalMaterial3Api::class)
private fun LazyListScope.stepOne(
    state: PlannerUiState,
    viewModel: PlannerViewModel,
) {
    val errors = state.diamondStepErrors()
    val show = state.showFlowErrors
    val today = LocalDate.now()

    item {
        OutlinedTextField(
            value = state.currentDiamondsText,
            onValueChange = viewModel::updateCurrentDiamonds,
            label = { Text(stringResource(R.string.flow_current_label)) },
            supportingText = {
                Text(
                    if (show && errors.current != null) {
                        stringResource(diamondErrorRes(errors.current!!))
                    } else {
                        stringResource(R.string.flow_current_help)
                    },
                    color = if (show && errors.current != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            },
            isError = show && errors.current != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    item {
        OutlinedTextField(
            value = state.targetDiamondsText,
            onValueChange = viewModel::updateTargetDiamonds,
            label = { Text(stringResource(R.string.flow_goal_label)) },
            supportingText = {
                Text(
                    if (show && errors.goal != null) {
                        stringResource(diamondErrorRes(errors.goal!!))
                    } else {
                        stringResource(R.string.flow_goal_help)
                    },
                    color = if (show && errors.goal != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            },
            isError = show && errors.goal != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    item {
        DateField(
            label = stringResource(R.string.flow_target_date_label),
            date = state.targetDate,
            onDateSelected = viewModel::updateTargetDate,
            supportingText = if (show && errors.targetDate != null) {
                stringResource(diamondErrorRes(errors.targetDate!!))
            } else {
                null
            },
            isError = show && errors.targetDate != null,
            modifier = Modifier.fillMaxWidth(),
            // The target can never be earlier than today, so the calendar itself blocks the choice.
            selectableDates = rememberSelectableDates(minimum = today),
        )
    }
    item {
        Text(
            stringResource(R.string.flow_start_date_note, formatDate(state.startDate)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun diamondErrorRes(error: DiamondFieldError): Int = when (error) {
    DiamondFieldError.CURRENT_NOT_A_NUMBER -> R.string.flow_error_current_number
    DiamondFieldError.CURRENT_NEGATIVE -> R.string.flow_error_current_negative
    DiamondFieldError.GOAL_REQUIRED -> R.string.flow_error_goal_required
    DiamondFieldError.GOAL_NOT_A_NUMBER -> R.string.flow_error_goal_number
    DiamondFieldError.GOAL_NOT_POSITIVE -> R.string.flow_error_goal_positive
    DiamondFieldError.TARGET_DATE_REQUIRED -> R.string.flow_error_date_required
    DiamondFieldError.TARGET_DATE_IN_PAST -> R.string.flow_error_date_past
    DiamondFieldError.TARGET_DATE_BEFORE_START -> R.string.flow_error_date_before_start
}

// ---------------------------------------------------------------------------
// Step 2: "Fuentes permanentes"
// ---------------------------------------------------------------------------

private fun LazyListScope.stepTwo(
    state: PlannerUiState,
    viewModel: PlannerViewModel,
) {
    val sources = state.sources.permanentSources()
    item { Text(stringResource(R.string.flow_step_2_note), style = MaterialTheme.typography.bodySmall) }
    items(sources.size) { index ->
        val source = sources[index]
        SourceConfigCard(
            source = source,
            description = permanentSourceDescription(source),
            frequency = permanentSourceFrequency(source),
            onToggle = { viewModel.setSourceEnabledById(source.id, it) },
            onAmountChange = { viewModel.updateSourceAmount(source.id, it) },
        )
    }
}

/** Short, plain description of when the reward arrives. */
@Composable
private fun permanentSourceDescription(source: DiamondSource): String = stringResource(
    when (source) {
        is DailyMissionSource -> R.string.flow_source_daily_help
        is WeeklyMissionSource -> R.string.flow_source_weekly_help
        is KnighthoodLoginSource -> R.string.flow_source_knighthood_help
        is WeeklyPvpSource -> R.string.flow_source_pvp_help
        is LoginRewardSource -> R.string.flow_source_login_reward_help
        is SpecialLoginSource -> R.string.flow_source_special_login_help
        else -> R.string.flow_source_custom_help
    },
)

/** The frequency is stated in words so it never has to be guessed from the amount. */
@Composable
private fun permanentSourceFrequency(source: DiamondSource): String = when (source) {
    is DailyMissionSource, is CustomDailySource, is KnighthoodLoginSource ->
        stringResource(R.string.flow_frequency_daily)
    is LoginRewardSource -> stringResource(R.string.flow_frequency_cycle, source.cycleDurationDays)
    else -> stringResource(R.string.flow_frequency_weekly)
}

/**
 * A source whose amount is decided by its own editor rather than by a single number.
 *
 * The login reward total is the sum of its cycle days, so typing a number here would be a lie; the
 * card shows the real total and points at the sources tab instead.
 */
private fun hasSingleEditableAmount(source: DiamondSource): Boolean = when (source) {
    is LoginRewardSource -> false
    else -> true
}

/**
 * One compact source card: name, when it pays, an on/off switch, the editable amount and the
 * frequency. Switching a card off only excludes it from the calculation, it never deletes it.
 */
@Composable
private fun SourceConfigCard(
    source: DiamondSource,
    description: String,
    frequency: String,
    onToggle: (Boolean) -> Unit,
    onAmountChange: (Long) -> Unit,
) {
    var amountText by remember(source.id) { mutableStateOf(source.amount.toString()) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(localizedSourceName(source), style = MaterialTheme.typography.titleMedium)
                    Text(description, style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = source.enabled, onCheckedChange = onToggle)
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasSingleEditableAmount(source)) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { text ->
                            val digits = text.filter(Char::isDigit)
                            amountText = digits
                            // An empty field is momentarily invalid, so nothing is stored until it parses.
                            digits.toLongOrNull()?.let(onAmountChange)
                        },
                        label = { Text(stringResource(R.string.flow_amount_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    // The cycle total is derived from the reward days, so it is shown, never typed.
                    Text(
                        text = stringResource(R.string.flow_amount_cycle, formatNumber(source.reviewAmount())),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = stringResource(
                        if (source.enabled) R.string.enabled else R.string.disabled,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (source.enabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Text(
                text = stringResource(R.string.flow_frequency_label, frequency),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Step 3: "Eventos temporales"
// ---------------------------------------------------------------------------

private fun LazyListScope.stepThree(
    state: PlannerUiState,
    viewModel: PlannerViewModel,
    onOpenEditor: (AdvancedEventForm) -> Unit,
) {
    val templates = eventTemplates()

    item { Text(stringResource(R.string.flow_step_3_note), style = MaterialTheme.typography.bodySmall) }

    // Suggested events. Each one only opens the editor; nothing is stored on its own.
    items(templates.size) { index ->
        val template = templates[index]
        // The localized name is resolved right here, in the composable item scope, because the
        // callback below is a plain lambda and can never call a composable function itself.
        val name = eventTemplateName(template.id)
        SuggestedEventCard(
            name = name,
            hint = eventTemplateHint(template.id),
            amount = PlannerDefaults.suggestedEventAmount(template.id),
            onUse = { onOpenEditor(template.toForm(name)) },
        )
    }

    // A brand new custom event, which leaves the existing ones untouched.
    item {
        Button(
            onClick = { onOpenEditor(AdvancedEventForm()) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.add_event)) }
    }

    // The events already stored, so nothing created before disappears from the flow.
    val events = state.sources.temporaryEvents()
    if (events.isNotEmpty()) {
        item { Text(stringResource(R.string.flow_my_events), style = MaterialTheme.typography.titleMedium) }
        items(events.size) { index ->
            val event = events[index]
            StoredEventRow(
                name = localizedSourceName(event),
                subtitle = stringResource(R.string.flow_event_date, formatDate(eventDateOf(event))),
                enabled = event.enabled,
                onToggle = { viewModel.setSourceEnabledById(event.id, it) },
            )
        }
    }
}

@Composable
private fun eventTemplateName(id: EventTemplateId): String = stringResource(
    when (id) {
        EventTemplateId.LION_DEFENSE -> R.string.template_lion_defense
        EventTemplateId.CHAOS_PVP -> R.string.template_chaos_pvp
        EventTemplateId.HERO_ARENA -> R.string.template_hero_arena
        EventTemplateId.FINAL_BOSS -> R.string.template_final_boss
        EventTemplateId.UNDERGROUND_LABYRINTH -> R.string.template_underground_labyrinth
    },
)

@Composable
private fun eventTemplateHint(id: EventTemplateId): String = stringResource(
    when (id) {
        EventTemplateId.HERO_ARENA -> R.string.template_hero_arena_hint
        EventTemplateId.FINAL_BOSS -> R.string.template_final_boss_hint
        EventTemplateId.CHAOS_PVP -> R.string.template_chaos_pvp_hint
        EventTemplateId.LION_DEFENSE, EventTemplateId.UNDERGROUND_LABYRINTH -> R.string.template_no_defaults_hint
    },
)

/** The date a stored event starts on, whatever kind of event it is. */
private fun eventDateOf(source: DiamondSource): LocalDate = when (source) {
    is OneTimeEventSource -> source.date
    is CustomOneTimeSource -> source.date
    is AdvancedEventSource -> source.startDateTime.toLocalDate()
    else -> LocalDate.now()
}

/** A suggestion: nothing is stored until the player opens it, reviews it and confirms. */
@Composable
private fun SuggestedEventCard(name: String, hint: String, amount: Long, onUse: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text(hint, style = MaterialTheme.typography.bodySmall)
            Text(
                stringResource(R.string.flow_suggested_amount, formatNumber(amount)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
            OutlinedButton(onClick = onUse, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.flow_configure_event))
            }
        }
    }
}

/** One already stored event: name, date, and a switch that only excludes it from the calculation. */
@Composable
private fun StoredEventRow(
    name: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
    }
}

// ---------------------------------------------------------------------------
// Step 4: "Revisar y calcular"
// ---------------------------------------------------------------------------

private fun LazyListScope.stepFour(
    state: PlannerUiState,
    viewModel: PlannerViewModel,
) {
    val hasErrors = state.diamondStepErrors().hasAny
    // Derived from the live state, so a source edited in the Fuentes tab is already listed here, and
    // the two lists are disjoint: a permanent source is never repeated as an event.
    val activeSources = state.sources.reviewSources()
    val activeEvents = state.sources.reviewEvents()
    val incomplete = state.sources.incompleteReviewSources()

    item {
        SummaryCard(
            title = stringResource(R.string.flow_review_diamonds),
            lines = listOf(
                stringResource(R.string.flow_review_current, formatNumber(state.currentDiamondsText.toLongOrNull() ?: 0L)),
                stringResource(
                    R.string.flow_review_goal,
                    state.targetDiamondsText.toLongOrNull()?.let { formatNumber(it) }
                        ?: stringResource(R.string.flow_not_set),
                ),
                stringResource(R.string.flow_review_target_date, formatDate(state.targetDate)),
            ),
        )
    }
    item {
        SummaryCard(
            title = stringResource(R.string.flow_review_sources),
            lines = activeSources.map { source ->
                stringResource(
                    R.string.flow_review_line,
                    localizedSourceName(source),
                    formatNumber(source.reviewAmount()),
                )
            }.ifEmpty { listOf(stringResource(R.string.flow_none_enabled)) },
        )
    }
    item {
        SummaryCard(
            title = stringResource(R.string.flow_review_events),
            lines = activeEvents.map { source ->
                stringResource(
                    R.string.flow_review_line,
                    localizedSourceName(source),
                    formatNumber(source.reviewAmount()),
                )
            }.ifEmpty { listOf(stringResource(R.string.flow_none_enabled)) },
        )
    }
    // A source that is switched on but not usable yet is still named, so it never looks dropped.
    if (incomplete.isNotEmpty()) {
        item {
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.flow_review_issue_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    incomplete.forEach { source ->
                        Text(
                            stringResource(
                                if (source is LoginRewardSource) {
                                    R.string.flow_login_reward_incomplete
                                } else {
                                    R.string.flow_special_login_incomplete
                                },
                                localizedSourceName(source),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
    item {
        Button(
            onClick = viewModel::calculateFromReview,
            // Nothing is calculated while step 1 still has errors.
            enabled = !hasErrors,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.calculate_result)) }
    }
    if (hasErrors) {
        item {
            Text(
                stringResource(R.string.flow_fix_errors_first),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun SummaryCard(title: String, lines: List<String>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            lines.forEach { line ->
                Text(line, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Step 5: the result, explained
// ---------------------------------------------------------------------------

private fun LazyListScope.stepFive(
    state: PlannerUiState,
) {
    val projection = state.lastProjection
    if (projection == null) {
        item { Text(stringResource(R.string.flow_no_result_yet), style = MaterialTheme.typography.bodyLarge) }
        return
    }

    val result = projection.explain()

    // A. What the player has right now.
    item {
        ResultCard(
            title = stringResource(R.string.flow_result_balance),
            value = stringResource(R.string.flow_value_diamonds, formatNumber(result.currentBalance)),
        )
    }
    // B. What the configured sources and events add up to.
    item {
        ResultCard(
            title = stringResource(R.string.flow_result_gains),
            value = stringResource(
                R.string.flow_value_gains_until,
                formatNumber(result.additionalDiamonds),
                formatDate(result.targetDate),
            ),
        )
    }
    // C. The total, which is always the sum of A and B.
    item {
        ResultCard(
            title = stringResource(R.string.flow_result_total),
            value = stringResource(R.string.flow_value_diamonds, formatNumber(result.totalEstimated)),
        )
    }
    // The formula, so the total is never an unexplained number.
    item {
        ResultCard(
            title = stringResource(R.string.flow_formula_title),
            value = stringResource(
                R.string.flow_formula,
                formatNumber(result.currentBalance),
                formatNumber(result.additionalDiamonds),
                formatNumber(result.totalEstimated),
            ),
        )
    }
    // D. The goal itself, with what is left to reach it.
    result.goalDiamonds?.let { goal ->
        item {
            ResultCard(
                title = stringResource(R.string.flow_result_goal),
                value = stringResource(R.string.flow_value_goal, formatNumber(goal)),
                extra = stringResource(
                    if (result.goalReached == true) {
                        R.string.flow_goal_reached_detail
                    } else {
                        R.string.flow_goal_missing_detail
                    },
                    formatNumber(
                        if (result.goalReached == true) result.surplusDiamonds else result.missingDiamonds,
                    ),
                ),
            )
        }
        // E. Whether the goal is reached, and what it would take if it is not.
        item { GoalStatusCard(result) }
    }

    item { Text(stringResource(R.string.breakdown), style = MaterialTheme.typography.titleLarge) }
    item {
        Text(
            stringResource(R.string.flow_breakdown_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val rows = projection.breakdownRows()
    items(rows.size) { index ->
        val row = rows[index]
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                // The name and the numbers sit on their own lines, never glued together.
                Text(localizedSourceName(row.sourceId, row.name), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(
                        R.string.flow_occurrences,
                        stringResource(
                            if (row.form == OccurrenceForm.ONE) R.string.flow_once else R.string.flow_many,
                            formatNumber(row.occurrences),
                        ),
                        stringResource(R.string.diamonds_amount, formatNumber(row.total)),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

/** One result card: a label, a value, and optionally one extra line of detail. */
@Composable
private fun ResultCard(title: String, value: String, extra: String? = null) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(value, style = MaterialTheme.typography.headlineSmall)
            extra?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

/**
 * Step 5, card E: either the celebration with the surplus, or the shortfall with the extra days
 * that would still be needed at the same pace.
 */
@Composable
private fun GoalStatusCard(result: ResultExplanation) {
    val reached = result.goalReached == true
    val message = when {
        reached -> stringResource(R.string.flow_status_reached, formatNumber(result.surplusDiamonds))
        result.extraDaysNeeded == null -> stringResource(
            R.string.flow_status_short_no_days,
            stringResource(R.string.flow_value_diamonds, formatNumber(result.missingDiamonds)),
        )
        else -> stringResource(
            R.string.flow_status_short_days,
            stringResource(R.string.flow_value_diamonds, formatNumber(result.missingDiamonds)),
            stringResource(R.string.flow_days_count, result.extraDaysNeeded),
        )
    }
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (reached) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            },
        ),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.flow_result_status), style = MaterialTheme.typography.titleMedium)
            Text(message, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
