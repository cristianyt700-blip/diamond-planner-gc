package io.github.cristianyt700blip.diamondplanner.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.PlannerUiState
import io.github.cristianyt700blip.diamondplanner.PlannerViewModel
import io.github.cristianyt700blip.diamondplanner.R
import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventForm
import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.DiamondFieldError
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.EventTemplateId
import io.github.cristianyt700blip.diamondplanner.domain.FlowStep
import io.github.cristianyt700blip.diamondplanner.domain.KnighthoodLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginRewardSource
import io.github.cristianyt700blip.diamondplanner.domain.OccurrenceForm
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.PlannerDefaults
import io.github.cristianyt700blip.diamondplanner.domain.Projection
import io.github.cristianyt700blip.diamondplanner.domain.ResultExplanation
import io.github.cristianyt700blip.diamondplanner.domain.SpecialLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import io.github.cristianyt700blip.diamondplanner.domain.breakdownGroups
import io.github.cristianyt700blip.diamondplanner.domain.excludedLines
import io.github.cristianyt700blip.diamondplanner.domain.eventEndDate
import io.github.cristianyt700blip.diamondplanner.domain.eventStartDate
import io.github.cristianyt700blip.diamondplanner.domain.eventStatusOn
import io.github.cristianyt700blip.diamondplanner.domain.eventTemplates
import io.github.cristianyt700blip.diamondplanner.domain.explain
import io.github.cristianyt700blip.diamondplanner.domain.goalProgressFraction
import io.github.cristianyt700blip.diamondplanner.domain.groupedForDisplay
import io.github.cristianyt700blip.diamondplanner.domain.icon
import io.github.cristianyt700blip.diamondplanner.domain.incompleteReviewSources
import io.github.cristianyt700blip.diamondplanner.domain.isPreconfigured
import io.github.cristianyt700blip.diamondplanner.domain.permanentSources
import io.github.cristianyt700blip.diamondplanner.domain.reviewAmount
import io.github.cristianyt700blip.diamondplanner.domain.reviewEvents
import io.github.cristianyt700blip.diamondplanner.domain.reviewLoginRewards
import io.github.cristianyt700blip.diamondplanner.domain.reviewSources
import io.github.cristianyt700blip.diamondplanner.domain.temporaryEvents
import io.github.cristianyt700blip.diamondplanner.domain.toForm
import io.github.cristianyt700blip.diamondplanner.ui.components.AnimatedCounter
import io.github.cristianyt700blip.diamondplanner.ui.components.AnimatedProgressBar
import io.github.cristianyt700blip.diamondplanner.ui.components.BrandCard
import io.github.cristianyt700blip.diamondplanner.ui.components.EmptyState
import io.github.cristianyt700blip.diamondplanner.ui.components.ExpandableSection
import io.github.cristianyt700blip.diamondplanner.ui.components.HeroCard
import io.github.cristianyt700blip.diamondplanner.ui.components.IconBadge
import io.github.cristianyt700blip.diamondplanner.ui.components.MessageBanner
import io.github.cristianyt700blip.diamondplanner.ui.components.PrimaryButton
import io.github.cristianyt700blip.diamondplanner.ui.components.QuietButton
import io.github.cristianyt700blip.diamondplanner.ui.components.SecondaryButton
import io.github.cristianyt700blip.diamondplanner.ui.components.SectionHeader
import io.github.cristianyt700blip.diamondplanner.ui.components.StaggeredAppear
import io.github.cristianyt700blip.diamondplanner.ui.components.StatTile
import io.github.cristianyt700blip.diamondplanner.ui.components.StatusChip
import io.github.cristianyt700blip.diamondplanner.ui.components.Tone
import io.github.cristianyt700blip.diamondplanner.ui.components.ValueRow
import io.github.cristianyt700blip.diamondplanner.ui.components.vector
import io.github.cristianyt700blip.diamondplanner.ui.theme.DiamondPlannerTheme
import io.github.cristianyt700blip.diamondplanner.ui.theme.LocalBrandColors
import io.github.cristianyt700blip.diamondplanner.ui.theme.Motion
import io.github.cristianyt700blip.diamondplanner.ui.theme.Sizes
import io.github.cristianyt700blip.diamondplanner.ui.theme.Spacing
import java.time.LocalDate

/**
 * The guided flow: five clearly separated steps inside the existing Compose architecture.
 *
 * The position is the only thing held by the view model for navigation; every value the player
 * types lives in the view model too, so moving forward and backward never loses data. This file
 * only draws that state: no amount is calculated here, every figure comes from the engine result
 * or from the stored sources.
 */
@Composable
fun GuidedFlowScreen(state: PlannerUiState, viewModel: PlannerViewModel) {
    val step = state.flowStep
    // Dialog state lives here, in a composable scope, because a lazy list scope cannot remember.
    var eventDraft by remember { mutableStateOf<AdvancedEventForm?>(null) }
    var editingEvent by remember { mutableStateOf<DiamondSource?>(null) }
    var deletingEvent by remember { mutableStateOf<DiamondSource?>(null) }

    Column(Modifier.fillMaxWidth()) {
        StepIndicator(step)
        // Slide + fade between steps. Going forward the new step enters from the end, going back it
        // enters from the start, so the motion always matches the direction of travel.
        AnimatedContent(
            targetState = step,
            modifier = Modifier.fillMaxWidth().weight(1f),
            transitionSpec = {
                val forward = targetState.number > initialState.number
                val direction = if (forward) 1 else -1
                (
                    slideInHorizontally(tween(Motion.LONG)) { width -> direction * width / 4 } +
                        fadeIn(tween(Motion.LONG))
                    ) togetherWith (
                    slideOutHorizontally(tween(Motion.MEDIUM)) { width -> -direction * width / 4 } +
                        fadeOut(tween(Motion.SHORT))
                    )
            },
            label = "flowStep",
        ) { shown ->
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                item(key = "header") { StepHeader(shown) }
                when (shown) {
                    FlowStep.DIAMONDS -> stepOne(state, viewModel)
                    FlowStep.PERMANENT_SOURCES -> stepTwo(state, viewModel)
                    FlowStep.TEMPORARY_EVENTS -> stepThree(
                        state = state,
                        viewModel = viewModel,
                        onOpenEditor = { eventDraft = it },
                        onEdit = { editingEvent = it },
                        onDelete = { deletingEvent = it },
                    )
                    FlowStep.REVIEW -> stepFour(state, viewModel)
                    FlowStep.RESULT -> stepFive(state, viewModel)
                }
            }
        }
        StepFooter(state, viewModel)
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
    // Editing reuses the exact dialogs and view model calls of the Events and Sources tabs, and
    // always keeps the stored identifier, so an edit never creates a copy.
    editingEvent?.let { event ->
        val close = { editingEvent = null }
        val save: (DiamondSource) -> Unit = { updated ->
            viewModel.updateSource(updated)
            viewModel.saveConfiguration()
            editingEvent = null
        }
        when (event) {
            is AdvancedEventSource -> AdvancedEventDialog(event.toForm(), event.id, close, save)
            is OneTimeEventSource -> SimpleEventDialog(onDismiss = close, onSave = save, initial = event.toForm(), editingId = event.id)
            else -> SourceEditorDialog(source = event, onDismiss = close, onSave = save)
        }
    }
    deletingEvent?.let { event ->
        DeleteEventDialog(
            name = localizedSourceName(event),
            onConfirm = {
                viewModel.removeSource(event.id)
                viewModel.saveConfiguration()
                deletingEvent = null
            },
            onDismiss = { deletingEvent = null },
        )
    }
}

// ---------------------------------------------------------------------------
// Step indicator, header and footer
// ---------------------------------------------------------------------------

/** Animated progress bar, "Paso X de 5" and the name of the current step. */
@Composable
private fun StepIndicator(step: FlowStep) {
    val counter = stringResource(R.string.flow_step_counter, step.number, FlowStep.LAST.number)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen, vertical = Spacing.sm)
            .semantics(mergeDescendants = true) { contentDescription = counter },
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                counter,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(stepTitleRes(step)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AnimatedProgressBar(progress = step.number / FlowStep.LAST.number.toFloat())
    }
}

@Composable
private fun StepHeader(step: FlowStep) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(stringResource(stepTitleRes(step)), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(stepSubtitleRes(step)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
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
 * The bottom bar. It sits above the navigation bar and the keyboard, so "Atrás" and the main action
 * always stay reachable. On step 4 the main action calculates (the same call the review button
 * used), and on step 5 it starts a new calculation that keeps every stored value.
 */
@Composable
private fun StepFooter(state: PlannerUiState, viewModel: PlannerViewModel) {
    val step = state.flowStep
    androidx.compose.material3.Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = Spacing.screen, vertical = Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (step != FlowStep.FIRST) {
                SecondaryButton(
                    text = stringResource(R.string.back),
                    onClick = viewModel::requestPreviousStep,
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    modifier = Modifier.weight(1f),
                )
            }
            when (step) {
                FlowStep.REVIEW -> PrimaryButton(
                    text = stringResource(R.string.calculate_result),
                    onClick = viewModel::calculateFromReview,
                    // Nothing is calculated while step 1 still has errors.
                    enabled = !state.diamondStepErrors().hasAny,
                    icon = Icons.Filled.Calculate,
                    modifier = Modifier.weight(1.4f),
                )
                FlowStep.RESULT -> PrimaryButton(
                    text = stringResource(R.string.result_new_calculation),
                    onClick = { viewModel.goToStep(FlowStep.FIRST) },
                    icon = Icons.Filled.Refresh,
                    modifier = Modifier.weight(1.4f),
                )
                else -> PrimaryButton(
                    text = stringResource(R.string.flow_continue),
                    onClick = viewModel::requestNextStep,
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    modifier = Modifier.weight(1.4f),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Step 1: "Tus diamantes"
// ---------------------------------------------------------------------------

/**
 * Errors are revealed after "Continuar" (the existing rule) and also as soon as a field holds a
 * value that is wrong, so a "0" goal is flagged while typing instead of after the button.
 */
private fun shouldShow(showAll: Boolean, text: String, error: DiamondFieldError?): Boolean =
    error != null && (showAll || text.isNotBlank())

// The item lambdas below are composable, so this scope opts in for the date picker it opens.
@OptIn(ExperimentalMaterial3Api::class)
private fun LazyListScope.stepOne(
    state: PlannerUiState,
    viewModel: PlannerViewModel,
) {
    val errors = state.diamondStepErrors()
    val show = state.showFlowErrors

    item(key = "explain") {
        MessageBanner(message = stringResource(R.string.flow_step_1_explain), tone = Tone.INFO, icon = Icons.Filled.Calculate)
    }
    item(key = "current") {
        val focus = LocalFocusManager.current
        val showError = shouldShow(show, state.currentDiamondsText, errors.current)
        BrandCard(tone = Tone.NEUTRAL) {
            SectionHeader(title = stringResource(R.string.flow_current_label), icon = Icons.Filled.Diamond)
            OutlinedTextField(
                value = state.currentDiamondsText,
                onValueChange = viewModel::updateCurrentDiamonds,
                textStyle = MaterialTheme.typography.headlineSmall,
                placeholder = { Text("0", style = MaterialTheme.typography.headlineSmall) },
                supportingText = {
                    Text(
                        if (showError) stringResource(diamondErrorRes(errors.current!!)) else stringResource(R.string.flow_current_help),
                        color = if (showError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                isError = showError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) }),
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    item(key = "goal") {
        val focus = LocalFocusManager.current
        val showError = shouldShow(show, state.targetDiamondsText, errors.goal)
        BrandCard {
            SectionHeader(title = stringResource(R.string.flow_goal_label), icon = Icons.Filled.Flag)
            OutlinedTextField(
                value = state.targetDiamondsText,
                onValueChange = viewModel::updateTargetDiamonds,
                textStyle = MaterialTheme.typography.titleLarge,
                supportingText = {
                    Text(
                        if (showError) stringResource(diamondErrorRes(errors.goal!!)) else stringResource(R.string.flow_goal_help),
                        color = if (showError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                isError = showError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    item(key = "date") {
        val today = LocalDate.now()
        val showError = errors.targetDate != null && (show || state.targetDate.isBefore(today))
        BrandCard {
            SectionHeader(
                title = stringResource(R.string.flow_target_date_label),
                subtitle = stringResource(R.string.flow_start_date_note, formatDate(state.startDate)),
                icon = Icons.Filled.CalendarMonth,
            )
            DateField(
                label = stringResource(R.string.flow_target_date_label),
                date = state.targetDate,
                onDateSelected = viewModel::updateTargetDate,
                supportingText = if (showError) stringResource(diamondErrorRes(errors.targetDate!!)) else null,
                isError = showError,
                modifier = Modifier.fillMaxWidth(),
                // The target can never be earlier than today, so the calendar itself blocks the choice.
                selectableDates = rememberSelectableDates(minimum = today),
            )
        }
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
    // The same list the flow always showed (every permanent source, on or off), only grouped.
    val groups = state.sources.permanentSources().groupedForDisplay()
    item(key = "note") {
        MessageBanner(message = stringResource(R.string.flow_step_2_note), tone = Tone.INFO)
    }
    groups.forEach { (group, sources) ->
        item(key = "group_${group.name}") {
            SectionHeader(
                title = groupLabel(group),
                subtitle = pluralStringResourceCompat(R.plurals.sources_count, sources.size),
                icon = groupIcon(group),
                modifier = Modifier.padding(top = Spacing.sm),
            )
        }
        items(sources, key = { "source_${it.id}" }) { source ->
            SourceConfigCard(
                source = source,
                description = permanentSourceDescription(source),
                frequency = sourceFrequency(source),
                onToggle = { viewModel.setSourceEnabledById(source.id, it) },
                onAmountChange = { viewModel.updateSourceAmount(source.id, it) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun pluralStringResourceCompat(id: Int, count: Int): String =
    androidx.compose.ui.res.pluralStringResource(id, count, count)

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
 * One source card: icon, name, origin chip, amount and frequency, an on/off switch and the editable
 * options behind an animated expansion. Switching a card off only excludes it from the calculation,
 * it never deletes it; the card dims so the state is visible without relying on colour alone,
 * because the chip also says "Activado" / "Desactivado".
 */
@Composable
private fun SourceConfigCard(
    source: DiamondSource,
    description: String,
    frequency: String,
    onToggle: (Boolean) -> Unit,
    onAmountChange: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var amountText by remember(source.id) { mutableStateOf(source.amount.toString()) }
    var expanded by rememberSaveable(source.id) { mutableStateOf(false) }
    val contentAlpha by animateFloatAsState(if (source.enabled) 1f else 0.62f, tween(Motion.MEDIUM), label = "sourceAlpha")
    val borderColor by animateColorAsState(
        if (source.enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
        tween(Motion.MEDIUM),
        label = "sourceBorder",
    )
    val name = localizedSourceName(source)
    val stateText = stringResource(if (source.enabled) R.string.enabled else R.string.disabled)
    val amountLabel = if (hasSingleEditableAmount(source)) {
        stringResource(R.string.flow_value_diamonds, formatNumber(source.amount))
    } else {
        stringResource(R.string.flow_amount_cycle, formatNumber(source.reviewAmount()))
    }

    Card(
        modifier = modifier.fillMaxWidth().animateContentSize(tween(Motion.MEDIUM)),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                IconBadge(
                    source.icon().vector(),
                    tone = if (source.enabled) Tone.ACCENT else Tone.MUTED,
                    modifier = Modifier.alpha(contentAlpha),
                )
                Column(Modifier.weight(1f).alpha(contentAlpha), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.source_amount_frequency, amountLabel, frequency),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalBrandColors.current.gold,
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
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                StatusChip(stateText, tone = if (source.enabled) Tone.SUCCESS else Tone.MUTED)
                StatusChip(
                    stringResource(if (source.isPreconfigured()) R.string.source_preconfigured else R.string.source_custom),
                    tone = Tone.NEUTRAL,
                    icon = if (source.isPreconfigured()) Icons.Filled.Shield else Icons.Filled.Tune,
                )
            }
            QuietButton(
                text = stringResource(if (expanded) R.string.flow_less_options else R.string.flow_more_options),
                onClick = { expanded = !expanded },
                icon = Icons.Filled.Edit,
            )
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(Motion.MEDIUM)) + fadeIn(tween(Motion.MEDIUM)),
                exit = shrinkVertically(tween(Motion.SHORT)) + fadeOut(tween(Motion.SHORT)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            singleLine = true,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        // The cycle total is derived from the reward days, so it is shown, never typed.
                        Text(stringResource(R.string.flow_amount_readonly), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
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
    onEdit: (DiamondSource) -> Unit,
    onDelete: (DiamondSource) -> Unit,
) {
    val events = state.sources.temporaryEvents()

    // A brand new custom event, which leaves the existing ones untouched.
    item(key = "add") {
        PrimaryButton(
            text = stringResource(R.string.add_event),
            onClick = { onOpenEditor(AdvancedEventForm()) },
            icon = Icons.Filled.Add,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    // The events already stored, so nothing created before disappears from the flow.
    item(key = "mine") {
        SectionHeader(
            title = stringResource(R.string.flow_my_events),
            subtitle = pluralStringResourceCompat(R.plurals.events_count, events.size),
            icon = Icons.Filled.Event,
            modifier = Modifier.padding(top = Spacing.sm),
        )
    }
    if (events.isEmpty()) {
        item(key = "empty") {
            EmptyState(
                icon = Icons.Filled.EventBusy,
                title = stringResource(R.string.flow_events_empty_title),
                message = stringResource(R.string.flow_events_empty_text),
                modifier = Modifier.animateItem(),
            )
        }
    }
    items(events, key = { "event_${it.id}" }) { event ->
        EventFlowCard(
            event = event,
            onToggle = { viewModel.setSourceEnabledById(event.id, it) },
            onEdit = { onEdit(event) },
            onDelete = { onDelete(event) },
            // Entering, leaving and reordering cards animate with the lazy list item animation.
            modifier = Modifier.animateItem(),
        )
    }

    // Suggested events. Each one only opens the editor; nothing is stored on its own.
    item(key = "suggested") {
        SectionHeader(
            title = stringResource(R.string.flow_suggested_title),
            subtitle = stringResource(R.string.flow_step_3_note),
            icon = Icons.Filled.Timeline,
            modifier = Modifier.padding(top = Spacing.sm),
        )
    }
    val templates = eventTemplates()
    items(templates, key = { "template_${it.id.name}" }) { template ->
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

/** A suggestion: nothing is stored until the player opens it, reviews it and confirms. */
@Composable
private fun SuggestedEventCard(name: String, hint: String, amount: Long, onUse: () -> Unit) {
    BrandCard(tone = Tone.MUTED) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            IconBadge(Icons.Filled.Event, tone = Tone.GOLD)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(name, style = MaterialTheme.typography.titleSmall)
                Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    stringResource(R.string.flow_suggested_amount, formatNumber(amount)),
                    style = MaterialTheme.typography.labelMedium,
                    color = LocalBrandColors.current.gold,
                )
            }
        }
        SecondaryButton(
            text = stringResource(R.string.flow_configure_event),
            onClick = onUse,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * One stored event: name, reward, readable period, status chip (with icon and word), a switch that
 * only excludes it from the calculation, and discreet Edit / Delete actions.
 */
@Composable
private fun EventFlowCard(
    event: DiamondSource,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = LocalDate.now()
    val status = event.eventStatusOn(today)
    val name = localizedSourceName(event)
    val start = event.eventStartDate()
    val end = event.eventEndDate()
    val stateText = stringResource(if (event.enabled) R.string.enabled else R.string.disabled)
    val contentAlpha by animateFloatAsState(if (event.enabled) 1f else 0.62f, tween(Motion.MEDIUM), label = "eventAlpha")

    BrandCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            IconBadge(event.icon().vector(), tone = if (event.enabled) Tone.GOLD else Tone.MUTED, modifier = Modifier.alpha(contentAlpha))
            Column(Modifier.weight(1f).alpha(contentAlpha), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.flow_value_diamonds, formatNumber(event.reviewAmount())),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalBrandColors.current.gold,
                )
            }
            Switch(
                checked = event.enabled,
                onCheckedChange = onToggle,
                modifier = Modifier.semantics {
                    contentDescription = name
                    stateDescription = stateText
                },
            )
        }
        if (start != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Icon(Icons.Filled.Today, null, modifier = Modifier.padding(start = Spacing.xxs), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (end != null && end != start) {
                        stringResource(R.string.flow_event_period, formatDate(start), formatDate(end))
                    } else {
                        stringResource(R.string.flow_event_date, formatDate(start))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            StatusChip(eventStatusLabel(status), tone = eventStatusTone(status), icon = eventStatusIcon(status))
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            QuietButton(stringResource(R.string.edit), onEdit, icon = Icons.Filled.Edit)
            QuietButton(stringResource(R.string.delete), onDelete, icon = Icons.Filled.Delete, tone = Tone.ERROR)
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
    val loginRewards = state.sources.reviewLoginRewards()
    val incomplete = state.sources.incompleteReviewSources()

    item(key = "overview") {
        BrandCard {
            SectionHeader(
                title = stringResource(R.string.flow_review_diamonds),
                icon = Icons.Filled.Diamond,
                trailing = { EditStepButton { viewModel.goToStep(FlowStep.DIAMONDS) } },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                StatTile(
                    label = stringResource(R.string.current_diamonds),
                    value = formatNumber(state.currentDiamondsText.toLongOrNull() ?: 0L),
                    icon = Icons.Filled.Diamond,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = stringResource(R.string.goal),
                    value = state.targetDiamondsText.toLongOrNull()?.let { formatNumber(it) } ?: stringResource(R.string.flow_not_set),
                    icon = Icons.Filled.Flag,
                    valueColor = LocalBrandColors.current.gold,
                    modifier = Modifier.weight(1f),
                )
            }
            ValueRow(stringResource(R.string.flow_target_date_label), formatDate(state.targetDate), emphasize = true)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                StatTile(
                    label = stringResource(R.string.flow_review_sources),
                    value = formatNumber(activeSources.size.toLong()),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = stringResource(R.string.flow_review_events),
                    value = formatNumber(activeEvents.size.toLong()),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
    if (hasErrors) {
        item(key = "errors") {
            MessageBanner(
                message = stringResource(R.string.flow_fix_errors_first),
                tone = Tone.ERROR,
                action = { QuietButton(stringResource(R.string.flow_edit_step), { viewModel.goToStep(FlowStep.DIAMONDS) }, tone = Tone.ERROR) },
            )
        }
    }
    // A source that is switched on but not usable yet is still named, so it never looks dropped.
    if (incomplete.isNotEmpty()) {
        item(key = "incomplete") {
            BrandCard(tone = Tone.WARNING) {
                SectionHeader(title = stringResource(R.string.flow_review_issue_title), icon = Icons.Filled.Warning)
                incomplete.forEach { source ->
                    Text(
                        stringResource(
                            if (source is LoginRewardSource) R.string.flow_login_reward_incomplete else R.string.flow_special_login_incomplete,
                            localizedSourceName(source),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
    item(key = "login") {
        ReviewListCard(
            title = stringResource(R.string.flow_review_login),
            sources = loginRewards,
            icon = groupIcon(io.github.cristianyt700blip.diamondplanner.domain.SourceGroup.LOGIN),
            onEdit = { viewModel.goToStep(FlowStep.PERMANENT_SOURCES) },
        )
    }
    item(key = "sources") {
        ReviewListCard(
            title = stringResource(R.string.flow_review_sources),
            sources = activeSources.filterNot { it in loginRewards },
            icon = Icons.Filled.Tune,
            onEdit = { viewModel.goToStep(FlowStep.PERMANENT_SOURCES) },
        )
    }
    item(key = "events") {
        ReviewListCard(
            title = stringResource(R.string.flow_review_events),
            sources = activeEvents,
            icon = Icons.Filled.Event,
            onEdit = { viewModel.goToStep(FlowStep.TEMPORARY_EVENTS) },
        )
    }
}

@Composable
private fun EditStepButton(onClick: () -> Unit) {
    QuietButton(stringResource(R.string.flow_edit_step), onClick, icon = Icons.Filled.Edit)
}

@Composable
private fun ReviewListCard(title: String, sources: List<DiamondSource>, icon: androidx.compose.ui.graphics.vector.ImageVector, onEdit: () -> Unit) {
    BrandCard {
        SectionHeader(title = title, icon = icon, trailing = { EditStepButton(onEdit) })
        if (sources.isEmpty()) {
            Text(stringResource(R.string.flow_none_enabled), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        sources.forEach { source ->
            ValueRow(
                label = localizedSourceName(source),
                value = stringResource(R.string.flow_value_diamonds, formatNumber(source.reviewAmount())),
                valueColor = LocalBrandColors.current.gold,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Step 5: the result, explained
// ---------------------------------------------------------------------------

private fun LazyListScope.stepFive(
    state: PlannerUiState,
    viewModel: PlannerViewModel,
) {
    val projection = state.lastProjection
    if (projection == null) {
        item(key = "noResult") {
            EmptyState(
                icon = Icons.Filled.Calculate,
                title = stringResource(R.string.flow_step_5_title),
                message = stringResource(R.string.flow_no_result_yet),
                action = {
                    PrimaryButton(stringResource(R.string.flow_step_4_title), { viewModel.goToStep(FlowStep.REVIEW) })
                },
            )
        }
        return
    }

    val result = projection.explain()

    if (state.isProjectionStale) {
        item(key = "stale") {
            MessageBanner(
                message = stringResource(R.string.stale_result),
                tone = Tone.WARNING,
                action = { QuietButton(stringResource(R.string.flow_step_4_title), { viewModel.goToStep(FlowStep.REVIEW) }) },
            )
        }
    }
    item(key = "hero") { StaggeredAppear(0) { ResultHeroCard(projection, result) } }
    item(key = "stats") { StaggeredAppear(1) { ResultStats(projection, result) } }
    if (result.goalDiamonds != null) {
        item(key = "status") { StaggeredAppear(2) { GoalStatusCard(result) } }
    }

    // Breakdown by sources, events and login rewards. The three blocks always add up to the gains.
    item(key = "breakdownTitle") {
        StaggeredAppear(3) {
            SectionHeader(
                title = stringResource(R.string.breakdown),
                subtitle = stringResource(R.string.flow_breakdown_note),
                icon = Icons.Filled.Timeline,
                modifier = Modifier.padding(top = Spacing.sm),
            )
        }
    }
    projection.breakdownGroups().forEachIndexed { index, group ->
        item(key = "section_${group.section.name}") {
            StaggeredAppear(4 + index) {
                ExpandableSection(
                    title = sectionLabel(group.section),
                    icon = sectionIcon(group.section),
                    summary = stringResource(R.string.diamonds_amount, formatNumber(group.total)),
                    initiallyExpanded = index == 0 && group.rows.isNotEmpty(),
                ) {
                    if (group.rows.isEmpty()) {
                        Text(stringResource(R.string.result_section_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    group.rows.forEach { row ->
                        Column(Modifier.fillMaxWidth().padding(vertical = Spacing.xxs)) {
                            // The name and the numbers sit on their own lines, never glued together.
                            ValueRow(
                                label = localizedSourceName(row.sourceId, row.name),
                                value = stringResource(R.string.diamonds_amount, formatNumber(row.total)),
                                valueColor = LocalBrandColors.current.gold,
                            )
                            Text(
                                stringResource(
                                    R.string.flow_occurrences,
                                    stringResource(
                                        if (row.form == OccurrenceForm.ONE) R.string.flow_once else R.string.flow_many,
                                        formatNumber(row.occurrences),
                                    ),
                                    stringResource(R.string.flow_value_diamonds, formatNumber(row.amountPerOccurrence)),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    // Sources left out of the result, so nothing looks silently forgotten.
    val excluded = projection.excludedLines()
    if (excluded.isNotEmpty()) {
        item(key = "warnings") {
            StaggeredAppear(7) {
                ExpandableSection(
                    title = stringResource(R.string.result_warnings_title),
                    icon = Icons.Filled.Warning,
                    tone = Tone.WARNING,
                    summary = formatNumber(excluded.size.toLong()),
                ) {
                    excluded.forEach { line ->
                        Text(
                            stringResource(
                                if (line.disabled) R.string.result_disabled_line else R.string.result_no_rewards_line,
                                localizedSourceName(line.sourceId, line.name),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }

    item(key = "actions") {
        val context = LocalContext.current
        val summary = rememberResultSummary(projection, result)
        StaggeredAppear(8) {
            BrandCard(tone = Tone.MUTED) {
                SectionHeader(title = stringResource(R.string.result_actions_title), icon = Icons.Filled.Share)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    SecondaryButton(
                        text = stringResource(R.string.result_copy),
                        onClick = { copySummaryToClipboard(context, summary) },
                        icon = Icons.Filled.ContentCopy,
                        modifier = Modifier.weight(1f),
                    )
                    SecondaryButton(
                        text = stringResource(R.string.result_share),
                        onClick = { shareSummary(context, summary) },
                        icon = Icons.Filled.Share,
                        modifier = Modifier.weight(1f),
                    )
                }
                SecondaryButton(
                    text = stringResource(R.string.result_modify),
                    onClick = { viewModel.goToStep(FlowStep.REVIEW) },
                    icon = Icons.Filled.Edit,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(R.string.result_new_calculation_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * The main card: the projected total counting up in gold, the formula it comes from, and the goal
 * progress. All numbers are the engine values; the counter only animates how they are revealed.
 */
@Composable
private fun ResultHeroCard(projection: Projection, result: ResultExplanation) {
    val brand = LocalBrandColors.current
    HeroCard {
        Text(stringResource(R.string.result_projected_total), style = MaterialTheme.typography.labelLarge, color = brand.onHeroVariant)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            Icon(Icons.Filled.Diamond, contentDescription = null, tint = brand.heroAccent, modifier = Modifier.padding(top = Spacing.xs))
            AnimatedCounter(
                value = result.totalEstimated,
                format = ::formatNumber,
                style = MaterialTheme.typography.displaySmall,
                color = brand.heroAccent,
            )
        }
        Text(
            stringResource(
                R.string.flow_formula,
                formatNumber(result.currentBalance),
                formatNumber(result.additionalDiamonds),
                formatNumber(result.totalEstimated),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = brand.onHeroVariant,
        )
        Text(
            stringResource(R.string.result_until_date, formatDate(result.targetDate)),
            style = MaterialTheme.typography.bodySmall,
            color = brand.onHeroVariant,
        )
        val goal = result.goalDiamonds
        val fraction = projection.goalProgressFraction()
        if (goal != null && fraction != null) {
            val reached = result.goalReached == true
            val percent = projection.progressPercent?.let(::formatDecimal).orEmpty()
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.goal_progress, formatNumber(result.totalEstimated), formatNumber(goal)),
                    style = MaterialTheme.typography.labelLarge,
                    color = brand.onHero,
                    modifier = Modifier.weight(1f),
                )
                Text(stringResource(R.string.result_percent, percent), style = MaterialTheme.typography.labelLarge, color = brand.onHero)
            }
            AnimatedProgressBar(
                progress = fraction,
                color = if (reached) brand.success else brand.heroAccent,
                trackColor = brand.onHero.copy(alpha = 0.15f),
                modifier = Modifier.semantics { contentDescription = percent },
            )
            StatusChip(
                text = if (reached) {
                    stringResource(R.string.result_reached_chip)
                } else {
                    stringResource(R.string.result_missing_chip, formatNumber(result.missingDiamonds))
                },
                tone = if (reached) Tone.SUCCESS else Tone.ERROR,
            )
        }
    }
}

@Composable
private fun ResultStats(projection: Projection, result: ResultExplanation) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            StatTile(
                label = stringResource(R.string.flow_result_balance),
                value = formatNumber(result.currentBalance),
                icon = Icons.Filled.Diamond,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(R.string.flow_result_gains),
                value = "+" + formatNumber(result.additionalDiamonds),
                icon = Icons.Filled.Add,
                valueColor = LocalBrandColors.current.gold,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            StatTile(
                label = stringResource(R.string.result_days_included),
                value = formatNumber(result.periodDays),
                icon = Icons.Filled.CalendarMonth,
                modifier = Modifier.weight(1f),
            )
            // The average is the engine value (gains / effective days), never recomputed here.
            StatTile(
                label = stringResource(R.string.result_daily_average),
                value = projection.averagePerDay?.let(::formatDecimal) ?: "—",
                icon = Icons.Filled.Timeline,
                modifier = Modifier.weight(1f),
            )
        }
        result.goalDiamonds?.let { goal ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                StatTile(
                    label = stringResource(R.string.flow_result_goal),
                    value = formatNumber(goal),
                    icon = Icons.Filled.Flag,
                    valueColor = LocalBrandColors.current.gold,
                    modifier = Modifier.weight(1f),
                )
                val reached = result.goalReached == true
                StatTile(
                    label = stringResource(if (reached) R.string.result_surplus else R.string.result_remaining),
                    value = formatNumber(if (reached) result.surplusDiamonds else result.missingDiamonds),
                    icon = if (reached) Icons.Filled.Add else Icons.Filled.Warning,
                    valueColor = if (reached) LocalBrandColors.current.success else MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * Either the celebration with the surplus, or the shortfall with the extra days that would still be
 * needed at the same pace. Green and red are always paired with an icon and a sentence.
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
    MessageBanner(
        title = stringResource(R.string.flow_result_status),
        message = message,
        tone = if (reached) Tone.SUCCESS else Tone.ERROR,
    )
}

/** Plain text summary used by Copy and Share. Every figure is taken from the projection as is. */
@Composable
private fun rememberResultSummary(projection: Projection, result: ResultExplanation): String {
    val lines = mutableListOf<String>()
    lines += stringResource(R.string.result_summary_title, stringResource(R.string.app_name))
    lines += stringResource(R.string.result_summary_until, formatDate(result.targetDate))
    lines += stringResource(R.string.result_summary_current, formatNumber(result.currentBalance))
    lines += stringResource(R.string.result_summary_gains, formatNumber(result.additionalDiamonds))
    lines += stringResource(R.string.result_summary_total, formatNumber(result.totalEstimated))
    lines += stringResource(R.string.result_summary_days, formatNumber(result.periodDays))
    projection.averagePerDay?.let { lines += stringResource(R.string.result_summary_average, formatDecimal(it)) }
    result.goalDiamonds?.let { goal ->
        lines += stringResource(R.string.result_summary_goal, formatNumber(goal))
        lines += if (result.goalReached == true) {
            stringResource(R.string.flow_goal_reached_detail, formatNumber(result.surplusDiamonds))
        } else {
            stringResource(R.string.flow_goal_missing_detail, formatNumber(result.missingDiamonds))
        }
    }
    projection.breakdownGroups().filter { it.rows.isNotEmpty() }.forEach { group ->
        lines += ""
        lines += stringResource(R.string.result_summary_section, sectionLabel(group.section), formatNumber(group.total))
        group.rows.forEach { row ->
            lines += stringResource(R.string.result_summary_row, localizedSourceName(row.sourceId, row.name), formatNumber(row.total))
        }
    }
    lines += ""
    lines += stringResource(R.string.result_summary_disclaimer)
    return lines.joinToString("\n")
}

/**
 * Copies the summary to the clipboard and confirms it, so the player knows the tap did something.
 *
 * The clip is labelled with the app name, so the text is recognisable wherever it is pasted.
 */
private fun copySummaryToClipboard(context: Context, summary: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.app_name), summary))
    Toast.makeText(context, R.string.result_copied, Toast.LENGTH_SHORT).show()
}

/**
 * Hands the summary to the system share sheet as plain text.
 *
 * The chooser is guarded the same way the community link is: on a device with nothing able to receive
 * text the player only sees a short message instead of the app closing.
 */
private fun shareSummary(context: Context, summary: String) {
    val intent = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, summary)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(Intent.createChooser(intent, context.getString(R.string.app_name)))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.result_share_unavailable, Toast.LENGTH_SHORT).show()
    } catch (_: SecurityException) {
        // A restricted profile can refuse the intent; the app must stay open either way.
        Toast.makeText(context, R.string.result_share_unavailable, Toast.LENGTH_SHORT).show()
    }
}

// ---------------------------------------------------------------------------
// Previews
// ---------------------------------------------------------------------------

private fun previewProjection(): Projection? {
    val today = LocalDate.now()
    val input = io.github.cristianyt700blip.diamondplanner.domain.CalculationInput(
        currentDiamonds = 1200L,
        startDate = today,
        targetDate = today.plusDays(30),
        sources = listOf(
            DailyMissionSource("daily_missions", amount = 4L),
            WeeklyMissionSource("weekly_missions", amount = 4L),
            KnighthoodLoginSource("knighthood_login", amount = 1L),
            OneTimeEventSource("preview_event", "Defensa de Liones", date = today.plusDays(5), amount = 40L),
        ),
        targetDiamonds = 1500L,
        todayDate = today,
    )
    return (io.github.cristianyt700blip.diamondplanner.domain.DiamondCalculationEngine.calculate(input)
        as? io.github.cristianyt700blip.diamondplanner.domain.CalculationResult.Success)?.projection
}

@Preview(name = "Result hero", showBackground = true, backgroundColor = 0xFF0A1024, widthDp = 360)
@Composable
private fun ResultHeroPreview() {
    val projection = previewProjection() ?: return
    DiamondPlannerTheme(darkTheme = true) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            ResultHeroCard(projection, projection.explain())
            ResultStats(projection, projection.explain())
            GoalStatusCard(projection.explain())
        }
    }
}

@Preview(name = "Source card", showBackground = true, backgroundColor = 0xFF0A1024, widthDp = 360)
@Composable
private fun SourceCardPreview() {
    DiamondPlannerTheme(darkTheme = true) {
        Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            SourceConfigCard(DailyMissionSource("daily_missions", amount = 4L), "Misiones diarias", "cada día", {}, {})
            SourceConfigCard(SpecialLoginSource("special_login", startDate = LocalDate.now(), enabled = false), "Login especial", "Una sola vez", {}, {})
        }
    }
}

@Preview(name = "Event card", showBackground = true, backgroundColor = 0xFFF4F7FC, widthDp = 360)
@Composable
private fun EventCardPreview() {
    DiamondPlannerTheme(darkTheme = false) {
        Column(Modifier.padding(Spacing.lg).heightIn(min = Sizes.touchTarget)) {
            EventFlowCard(
                OneTimeEventSource("e", "Defensa de Liones", date = LocalDate.now().plusDays(2), amount = 40L),
                onToggle = {}, onEdit = {}, onDelete = {},
            )
        }
    }
}
