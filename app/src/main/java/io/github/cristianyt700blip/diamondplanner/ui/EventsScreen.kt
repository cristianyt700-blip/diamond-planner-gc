package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventForm
import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventSource
import io.github.cristianyt700blip.diamondplanner.domain.EventCategory
import io.github.cristianyt700blip.diamondplanner.domain.EventFormError
import io.github.cristianyt700blip.diamondplanner.domain.EventTemplate
import io.github.cristianyt700blip.diamondplanner.domain.EventTemplateId
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.RecurrenceType
import io.github.cristianyt700blip.diamondplanner.domain.SimpleEventForm
import io.github.cristianyt700blip.diamondplanner.domain.availableRecurrences
import io.github.cristianyt700blip.diamondplanner.domain.eventTemplates
import io.github.cristianyt700blip.diamondplanner.domain.rewardInputFilter
import io.github.cristianyt700blip.diamondplanner.domain.toForm
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Tune
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.eventEndDate
import io.github.cristianyt700blip.diamondplanner.domain.eventStartDate
import io.github.cristianyt700blip.diamondplanner.domain.eventStatusOn
import io.github.cristianyt700blip.diamondplanner.domain.icon
import io.github.cristianyt700blip.diamondplanner.ui.components.BrandCard
import io.github.cristianyt700blip.diamondplanner.ui.components.EmptyState
import io.github.cristianyt700blip.diamondplanner.ui.components.IconBadge
import io.github.cristianyt700blip.diamondplanner.ui.components.MessageBanner
import io.github.cristianyt700blip.diamondplanner.ui.components.PrimaryButton
import io.github.cristianyt700blip.diamondplanner.ui.components.QuietButton
import io.github.cristianyt700blip.diamondplanner.ui.components.SectionHeader
import io.github.cristianyt700blip.diamondplanner.ui.components.StatusChip
import io.github.cristianyt700blip.diamondplanner.ui.components.Tone
import io.github.cristianyt700blip.diamondplanner.ui.components.vector
import io.github.cristianyt700blip.diamondplanner.ui.theme.LocalBrandColors
import io.github.cristianyt700blip.diamondplanner.ui.theme.Spacing
import java.time.DayOfWeek as JavaDayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

@Composable
fun EventsScreen(state: PlannerUiState, viewModel: PlannerViewModel) {
    var showSimple by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    // A template only pre-fills the advanced form; it never stores an event on its own.
    var advancedDraft by remember { mutableStateOf<AdvancedEventForm?>(null) }
    var editingSimple by remember { mutableStateOf<OneTimeEventSource?>(null) }
    var editingAdvanced by remember { mutableStateOf<AdvancedEventSource?>(null) }
    var deleting by remember { mutableStateOf<OneTimeEventSource?>(null) }
    var deletingAdvanced by remember { mutableStateOf<AdvancedEventSource?>(null) }
    val simpleEvents = state.sources.filterIsInstance<OneTimeEventSource>()
    val advancedEvents = state.sources.filterIsInstance<AdvancedEventSource>()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = Spacing.screen, vertical = Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        item(key = "title") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text(stringResource(R.string.events_extra), style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(R.string.events_extra_help),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "add") {
            // One visible entry point for a brand new event, next to the existing creation options.
            PrimaryButton(
                text = stringResource(R.string.add_event),
                onClick = { advancedDraft = AdvancedEventForm() },
                icon = Icons.Default.Add,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item(key = "options") {
            BrandCard(tone = Tone.MUTED) {
                SectionHeader(title = stringResource(R.string.events_create_options), icon = Icons.Default.Tune)
                OutlinedEventButton(
                    label = stringResource(R.string.event_simple),
                    onClick = { showSimple = true },
                )
                OutlinedEventButton(
                    label = stringResource(R.string.create_advanced_event),
                    onClick = { advancedDraft = AdvancedEventForm() },
                )
                OutlinedEventButton(
                    label = stringResource(R.string.event_templates),
                    onClick = { showTemplates = true },
                )
            }
        }
        item(key = "serverTime") {
            MessageBanner(message = stringResource(R.string.server_time_help), tone = Tone.INFO)
        }
        if (simpleEvents.isEmpty() && advancedEvents.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Default.EventBusy,
                    title = stringResource(R.string.flow_events_empty_title),
                    message = stringResource(R.string.no_events),
                    modifier = Modifier.animateItem(),
                )
            }
        }
        items(simpleEvents, key = { it.id }) { event ->
            EventListCard(
                event = event,
                title = event.name.ifBlank { stringResource(R.string.event_simple) },
                kind = stringResource(R.string.event_simple),
                onEdit = { editingSimple = event },
                onDelete = { deleting = event },
                modifier = Modifier.animateItem(),
            )
        }
        items(advancedEvents, key = { it.id }) { event ->
            EventListCard(
                event = event,
                title = event.name,
                kind = stringResource(R.string.advanced_event),
                onEdit = { editingAdvanced = event },
                onDelete = { deletingAdvanced = event },
                modifier = Modifier.animateItem(),
            )
        }
    }

    if (showSimple) {
        SimpleEventDialog(
            onDismiss = { showSimple = false },
            onSave = { source ->
                viewModel.addSource(source)
                viewModel.saveConfiguration()
                showSimple = false
            },
        )
    }
    if (showTemplates) {
        EventTemplateDialog(
            onDismiss = { showTemplates = false },
            onSelect = { template, name ->
                showTemplates = false
                advancedDraft = template.toForm(name)
            },
        )
    }
    advancedDraft?.let { draft ->
        AdvancedEventDialog(
            initial = draft,
            onDismiss = { advancedDraft = null },
            onSave = { source ->
                viewModel.addSource(source)
                viewModel.saveConfiguration()
                advancedDraft = null
            },
        )
    }
    editingSimple?.let { event ->
        SimpleEventDialog(
            initial = event.toForm(),
            editingId = event.id,
            onDismiss = { editingSimple = null },
            onSave = { updated ->
                viewModel.updateSource(updated)
                viewModel.saveConfiguration()
                editingSimple = null
            },
        )
    }
    editingAdvanced?.let { event ->
        AdvancedEventDialog(
            initial = event.toForm(),
            editingId = event.id,
            onDismiss = { editingAdvanced = null },
            onSave = { updated ->
                viewModel.updateSource(updated)
                viewModel.saveConfiguration()
                editingAdvanced = null
            },
        )
    }
    deleting?.let { event ->
        DeleteEventDialog(
            name = event.name,
            onConfirm = {
                viewModel.removeSource(event.id)
                viewModel.saveConfiguration()
                deleting = null
            },
            onDismiss = { deleting = null },
        )
    }
    deletingAdvanced?.let { event ->
        DeleteEventDialog(
            name = event.name,
            onConfirm = {
                viewModel.removeSource(event.id)
                viewModel.saveConfiguration()
                deletingAdvanced = null
            },
            onDismiss = { deletingAdvanced = null },
        )
    }
}

/** Full width action with a comfortable touch target, one control per row on narrow screens. */
@Composable
private fun OutlinedEventButton(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) { Text(label) }
}

/** Label plus switch on a single row, kept wide enough to be easy to tap. */
@Composable
private fun SwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Inline error message shown right under the field that caused it. */
@Composable
private fun FormErrorText(error: EventFormError?) {
    if (error != null) {
        Text(stringResource(errorMessageRes(error)), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun errorText(error: EventFormError?): String? =
    if (error != null) stringResource(errorMessageRes(error)) else null

private fun errorMessageRes(error: EventFormError): Int = when (error) {
    EventFormError.NAME_REQUIRED -> R.string.name_required
    EventFormError.REWARD_REQUIRED -> R.string.reward_required
    EventFormError.REWARD_NOT_A_NUMBER -> R.string.reward_not_a_number
    EventFormError.REWARD_ZERO -> R.string.reward_zero
    EventFormError.REWARD_NEGATIVE -> R.string.reward_negative
    EventFormError.DELIVERY_DATE_REQUIRED -> R.string.delivery_date_required
    EventFormError.START_DATE_REQUIRED -> R.string.start_date_required
    EventFormError.END_DATE_REQUIRED -> R.string.end_date_required
    EventFormError.END_BEFORE_START -> R.string.end_before_start
    EventFormError.RESET_DAY_REQUIRED -> R.string.reset_day_required
    EventFormError.TIME_REQUIRED -> R.string.time_required
    EventFormError.WEEKDAYS_REQUIRED -> R.string.weekdays_required
    EventFormError.EXACT_DATES_REQUIRED -> R.string.exact_dates_required
}

/**
 * One stored event: name, type, reward in gold, readable period and a status chip that pairs an
 * icon with a word. Edit and Delete stay visible but low emphasis.
 */
@Composable
private fun EventListCard(
    event: DiamondSource,
    title: String,
    kind: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = event.eventStatusOn(LocalDate.now())
    val start = event.eventStartDate()
    val end = event.eventEndDate()
    BrandCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            IconBadge(event.icon().vector(), tone = if (event.enabled) Tone.GOLD else Tone.MUTED)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(kind, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            Text(
                stringResource(R.string.flow_value_diamonds, formatNumber(event.amount)),
                style = MaterialTheme.typography.titleMedium,
                color = LocalBrandColors.current.gold,
            )
        }
        if (start != null) {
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
        if (event is AdvancedEventSource) {
            Text(
                stringResource(R.string.flow_frequency_label, sourceFrequency(event)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            StatusChip(eventStatusLabel(status), tone = eventStatusTone(status), icon = eventStatusIcon(status))
            Spacer(Modifier.weight(1f))
            QuietButton(stringResource(R.string.edit), onEdit, icon = Icons.Default.Edit)
            QuietButton(stringResource(R.string.delete), onDelete, icon = Icons.Default.Delete, tone = Tone.ERROR)
        }
    }
}

@Composable
internal fun DeleteEventDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text(stringResource(R.string.delete)) },
        text = { Text(stringResource(R.string.delete_source_confirmation, name)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * Template picker. Choosing a template only pre-fills the advanced form: the reward and the dates
 * are always confirmed by the player, and a single press can never create two events.
 */
@Composable
private fun EventTemplateDialog(
    onDismiss: () -> Unit,
    onSelect: (EventTemplate, String) -> Unit,
) {
    var selected by remember { mutableStateOf<EventTemplateId?>(null) }
    val templates = eventTemplates()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.event_templates)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.event_templates_help), style = MaterialTheme.typography.bodyMedium)
                templates.forEach { template ->
                    // Resolved here, in a composable scope, because the click callback is not
                    // composable and therefore cannot read resources by itself.
                    val name = templateName(template.id)
                    TemplateButton(
                        label = name,
                        hint = templateHint(template.id),
                        onClick = {
                            if (selected == null) {
                                selected = template.id
                                onSelect(template, name)
                            }
                        },
                    )
                }
                Text(
                    stringResource(R.string.template_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun TemplateButton(label: String, hint: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(hint, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun templateName(id: EventTemplateId): String = stringResource(
    when (id) {
        EventTemplateId.LION_DEFENSE -> R.string.template_lion_defense
        EventTemplateId.CHAOS_PVP -> R.string.template_chaos_pvp
        EventTemplateId.HERO_ARENA -> R.string.template_hero_arena
        EventTemplateId.FINAL_BOSS -> R.string.template_final_boss
        EventTemplateId.UNDERGROUND_LABYRINTH -> R.string.template_underground_labyrinth
    },
)

@Composable
private fun templateHint(id: EventTemplateId): String = stringResource(
    when (id) {
        EventTemplateId.HERO_ARENA -> R.string.template_hero_arena_hint
        EventTemplateId.FINAL_BOSS -> R.string.template_final_boss_hint
        EventTemplateId.CHAOS_PVP -> R.string.template_chaos_pvp_hint
        EventTemplateId.LION_DEFENSE, EventTemplateId.UNDERGROUND_LABYRINTH -> R.string.template_no_defaults_hint
    },
)

/**
 * "Recompensa única": a single reward delivered on a single day.
 *
 * [editingId] is the stored identifier, so saving an edited event updates it in place instead of
 * creating a copy. The dialog stays open while the form has errors.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SimpleEventDialog(
    onDismiss: () -> Unit,
    onSave: (OneTimeEventSource) -> Unit,
    initial: SimpleEventForm = SimpleEventForm(),
    editingId: String? = null,
) {
    var form by remember(editingId) { mutableStateOf(initial) }
    var showErrors by remember(editingId) { mutableStateOf(false) }
    // Guards against repeated taps creating the same event more than once.
    var saved by remember(editingId) { mutableStateOf(false) }
    val errors = form.validate()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.event_simple)) },
        text = {
            Column(
                // Scrolls and stays clear of the keyboard, so no field is ever hidden.
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = { form = form.copy(name = it) },
                    label = { Text(stringResource(R.string.event_name)) },
                    singleLine = true,
                    isError = showErrors && errors.name != null,
                    supportingText = {
                        if (showErrors) {
                            FormErrorText(errors.name)
                        } else {
                            Text(stringResource(R.string.event_name_hint), style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.rewardText,
                    onValueChange = { form = form.copy(rewardText = rewardInputFilter(it)) },
                    label = { Text(stringResource(R.string.reward_diamonds)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = showErrors && errors.reward != null,
                    supportingText = {
                        if (showErrors) {
                            FormErrorText(errors.reward)
                        } else {
                            Text(stringResource(R.string.reward_hint), style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                DateField(
                    label = stringResource(R.string.delivery_date),
                    date = form.deliveryDate,
                    onDateSelected = { form = form.copy(deliveryDate = it) },
                    isError = showErrors && errors.deliveryDate != null,
                    supportingText = if (showErrors) errorText(errors.deliveryDate) else null,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.note,
                    onValueChange = { form = form.copy(note = it) },
                    label = { Text(stringResource(R.string.event_notes)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                SwitchRow(
                    label = stringResource(R.string.enabled),
                    checked = form.enabled,
                    onCheckedChange = { form = form.copy(enabled = it) },
                )
            }
        },
        confirmButton = {
            // `enabled = !saved` plus the flag keeps a double tap from storing the event twice.
            Button(
                enabled = !saved,
                onClick = {
                    showErrors = true
                    form.toSource(editingId ?: UUID.randomUUID().toString())?.let { source ->
                        saved = true
                        onSave(source)
                    }
                },
            ) { Text(stringResource(R.string.save_event)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/**
 * "Evento con duración o reinicio": an event that lasts, repeats or resets on a weekday.
 *
 * Reset day and reset time are only asked when the chosen delivery type needs them, and both
 * dates are picked from a calendar. Saving with errors keeps the dialog open, and an edited
 * event keeps its stored identifier so no copy is created.
 *
 * Public so the guided flow can open the same editor from its event step.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedEventDialog(
    initial: AdvancedEventForm = AdvancedEventForm(),
    editingId: String? = null,
    onDismiss: () -> Unit,
    onSave: (AdvancedEventSource) -> Unit,
) {
    var form by remember(editingId) { mutableStateOf(initial) }
    var showErrors by remember(editingId) { mutableStateOf(false) }
    var saved by remember(editingId) { mutableStateOf(false) }
    val errors = form.validate()
    val requiresResetDay = form.requiresResetDay()
    val requiresResetTime = form.requiresResetTime()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.create_advanced_event)) },
        text = {
            Column(
                // The form is taller than a small screen, so it scrolls and keeps clear of the
                // keyboard and the navigation bar instead of hiding "Day 13" or the buttons.
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.advanced_event_help), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = form.name,
                    onValueChange = { form = form.copy(name = it) },
                    label = { Text(stringResource(R.string.event_name)) },
                    singleLine = true,
                    isError = showErrors && errors.name != null,
                    supportingText = { if (showErrors) FormErrorText(errors.name) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = form.rewardText,
                    onValueChange = { form = form.copy(rewardText = rewardInputFilter(it), rewardTouched = true) },
                    label = { Text(stringResource(R.string.reward_diamonds)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = showErrors && errors.reward != null,
                    supportingText = {
                        if (showErrors) {
                            FormErrorText(errors.reward)
                        } else {
                            Text(stringResource(R.string.reward_hint), style = MaterialTheme.typography.bodySmall)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                DateField(
                    label = stringResource(R.string.event_start_date),
                    date = form.startDate,
                    onDateSelected = { form = form.copy(startDate = it) },
                    isError = showErrors && errors.startDate != null,
                    supportingText = if (showErrors) errorText(errors.startDate) else null,
                    modifier = Modifier.fillMaxWidth(),
                )
                DateField(
                    label = stringResource(R.string.event_end_date),
                    date = form.endDate,
                    onDateSelected = { form = form.copy(endDate = it) },
                    isError = showErrors && errors.endDate != null,
                    supportingText = if (showErrors) errorText(errors.endDate) else null,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.event_type), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.event_recurrence_hint), style = MaterialTheme.typography.bodySmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(availableRecurrences(form.recurrence)) { value ->
                        FilterChip(
                            selected = form.recurrence == value,
                            onClick = { form = form.copy(recurrence = value) },
                            label = { Text(recurrenceLabel(value)) },
                        )
                    }
                }
                if (form.recurrence == RecurrenceType.EVERY_N_DAYS) {
                    OutlinedTextField(
                        value = form.everyNDaysText,
                        onValueChange = { form = form.copy(everyNDaysText = it.filter(Char::isDigit)) },
                        label = { Text(stringResource(R.string.every_n_days)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (requiresResetDay) {
                    Text(stringResource(R.string.reset_day), style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(JavaDayOfWeek.entries) { day ->
                            FilterChip(
                                selected = form.resetDay == day,
                                onClick = { form = form.copy(resetDay = day) },
                                label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                            )
                        }
                    }
                    if (showErrors && errors.resetDay != null) FormErrorText(errors.resetDay)
                }
                if (requiresResetTime) {
                    TimeField(
                        label = stringResource(R.string.event_reset_time),
                        time = form.resetTime,
                        onTimeSelected = { form = form.copy(resetTime = it) },
                        isError = showErrors && errors.resetTime != null,
                        supportingText = if (showErrors) errorText(errors.resetTime) else null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (form.recurrence == RecurrenceType.SELECTED_WEEKDAYS) {
                    Text(stringResource(R.string.weekdays), style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(JavaDayOfWeek.entries) { day ->
                            FilterChip(
                                selected = day in form.weekdays,
                                onClick = {
                                    form = form.copy(
                                        weekdays = if (day in form.weekdays) form.weekdays - day else form.weekdays + day,
                                    )
                                },
                                label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                            )
                        }
                    }
                    if (showErrors && errors.weekdays != null) FormErrorText(errors.weekdays)
                }
                if (form.recurrence == RecurrenceType.EXACT_DATES) {
                    Text(stringResource(R.string.exact_dates), style = MaterialTheme.typography.titleSmall)
                    form.exactDates.forEach { date ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(formatDate(date), Modifier.weight(1f))
                            IconButton(onClick = { form = form.copy(exactDates = form.exactDates - date) }) {
                                Icon(Icons.Default.Delete, stringResource(R.string.delete))
                            }
                        }
                    }
                    DateField(
                        label = stringResource(R.string.add_exact_date),
                        date = null,
                        onDateSelected = { picked -> form = form.copy(exactDates = (form.exactDates + picked).sorted()) },
                        isError = showErrors && errors.exactDates != null,
                        supportingText = if (showErrors) errorText(errors.exactDates) else null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                OutlinedTextField(
                    value = form.note,
                    onValueChange = { form = form.copy(note = it) },
                    label = { Text(stringResource(R.string.event_notes)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                SwitchRow(
                    label = stringResource(R.string.enabled),
                    checked = form.enabled,
                    onCheckedChange = { form = form.copy(enabled = it) },
                )
                SwitchRow(
                    label = stringResource(R.string.include_in_calculation),
                    checked = form.includeInCalculation,
                    onCheckedChange = { form = form.copy(includeInCalculation = it) },
                )
                Text(stringResource(R.string.category), style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EventCategory.entries) { value ->
                        FilterChip(
                            selected = form.category == value,
                            onClick = { form = form.copy(category = value) },
                            label = { Text(categoryLabel(value)) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            // `enabled = !saved` plus the flag keeps a double tap from storing the event twice.
            Button(
                enabled = !saved,
                onClick = {
                    showErrors = true
                    form.toSource(editingId ?: UUID.randomUUID().toString())?.let { source ->
                        saved = true
                        onSave(source)
                    }
                },
            ) { Text(stringResource(R.string.save_event)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun categoryLabel(value: EventCategory): String = stringResource(
    when (value) {
        EventCategory.CHAOS_PVP -> R.string.chaos_pvp
        EventCategory.HERO_ARENA -> R.string.hero_arena
        EventCategory.FINAL_BOSS -> R.string.final_boss
        EventCategory.LOGIN_EVENT -> R.string.login_event
        EventCategory.STORY -> R.string.story
        EventCategory.OTHER -> R.string.other
        EventCategory.CUSTOM -> R.string.custom_source
    },
)

@Composable
internal fun recurrenceLabel(value: RecurrenceType): String = stringResource(
    when (value) {
        RecurrenceType.ONCE -> R.string.once
        RecurrenceType.DAILY -> R.string.daily
        RecurrenceType.EVERY_N_DAYS -> R.string.every_n_days
        RecurrenceType.WEEKLY -> R.string.weekly
        RecurrenceType.SELECTED_WEEKDAYS -> R.string.selected_weekdays
        RecurrenceType.EXACT_DATES -> R.string.exact_dates
    },
)
