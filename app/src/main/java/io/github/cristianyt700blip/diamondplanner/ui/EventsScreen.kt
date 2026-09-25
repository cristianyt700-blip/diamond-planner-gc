package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.PlannerUiState
import io.github.cristianyt700blip.diamondplanner.PlannerViewModel
import io.github.cristianyt700blip.diamondplanner.R
import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventSource
import io.github.cristianyt700blip.diamondplanner.domain.EventCategory
import io.github.cristianyt700blip.diamondplanner.domain.EventStatus
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.RecurrenceType
import io.github.cristianyt700blip.diamondplanner.domain.RewardRule
import io.github.cristianyt700blip.diamondplanner.domain.SourceIcon
import java.time.DayOfWeek as JavaDayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

@Composable
fun EventsScreen(state: PlannerUiState, viewModel: PlannerViewModel) {
    var showSimple by remember { mutableStateOf(false) }
    var showAdvanced by remember { mutableStateOf(false) }
    var showTemplates by remember { mutableStateOf(false) }
    var editingSimple by remember { mutableStateOf<OneTimeEventSource?>(null) }
    var editingAdvanced by remember { mutableStateOf<AdvancedEventSource?>(null) }
    var deleting by remember { mutableStateOf<OneTimeEventSource?>(null) }
    var deletingAdvanced by remember { mutableStateOf<AdvancedEventSource?>(null) }
    val simpleEvents = state.sources.filterIsInstance<OneTimeEventSource>()
    val advancedEvents = state.sources.filterIsInstance<AdvancedEventSource>()

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(stringResource(R.string.events_extra), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.events_extra_help))
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { showSimple = true },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Add, stringResource(R.string.event_simple))
                    Text(stringResource(R.string.event_simple))
                }
                Button(
                    onClick = { showAdvanced = true },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.create_advanced_event)) }
            }
        }
        item {
            OutlinedEventButton(
                label = stringResource(R.string.event_templates),
                onClick = { showTemplates = true },
            )
        }
        item { Text(stringResource(R.string.server_time_help), style = MaterialTheme.typography.bodySmall) }
        if (simpleEvents.isEmpty() && advancedEvents.isEmpty()) {
            item { Text(stringResource(R.string.no_events)) }
        }
        items(simpleEvents, key = { it.id }) { event ->
            SimpleEventCard(
                event = event,
                onEdit = { editingSimple = event },
                onDelete = { deleting = event },
            )
        }
        items(advancedEvents, key = { it.id }) { event ->
            AdvancedEventCard(
                event = event,
                onEdit = { editingAdvanced = event },
                onDelete = { deletingAdvanced = event },
            )
        }
    }

    if (showSimple) {
        SimpleEventDialog(
            startDate = state.startDate,
            onDismiss = { showSimple = false },
            onSave = { source ->
                viewModel.addSource(source)
                viewModel.saveConfiguration()
                showSimple = false
            },
        )
    }
    if (showAdvanced) {
        AdvancedEventDialog(
            startDate = state.startDate,
            onDismiss = { showAdvanced = false },
            onSave = { source ->
                viewModel.addSource(source)
                viewModel.saveConfiguration()
                showAdvanced = false
            },
        )
    }
    if (showTemplates) {
        EventTemplateDialog(
            onDismiss = { showTemplates = false },
            onSelect = { category, name ->
                viewModel.addSource(
                    OneTimeEventSource(
                        id = UUID.randomUUID().toString(),
                        name = name,
                        date = state.startDate,
                        amount = 0L,
                        category = category,
                    ),
                )
                viewModel.saveConfiguration()
                showTemplates = false
            },
        )
    }
    editingSimple?.let { event ->
        SimpleEventDialog(
            existing = event,
            startDate = state.startDate,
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
            existing = event,
            startDate = state.startDate,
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

@Composable
private fun OutlinedEventButton(label: String, onClick: () -> Unit) {
    androidx.compose.material3.OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(label) }
}

@Composable
private fun SimpleEventCard(
    event: OneTimeEventSource,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    event.name.ifBlank { stringResource(R.string.event_simple) },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(stringResource(R.string.event_amount_date, formatNumber(event.amount), formatDate(event.date)))
                Text(eventStatus(event), style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, stringResource(R.string.edit)) }
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, stringResource(R.string.delete)) }
        }
    }
}

@Composable
private fun AdvancedEventCard(
    event: AdvancedEventSource,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(event.name, style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.advanced_event), color = MaterialTheme.colorScheme.primary)
            Text(
                stringResource(
                    R.string.event_amount_date,
                    formatNumber(event.amount),
                    formatDate(event.startDateTime.toLocalDate()),
                ),
            )
            Text(stringResource(R.string.server_time_help), style = MaterialTheme.typography.bodySmall)
            Row {
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, stringResource(R.string.edit)) }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, stringResource(R.string.delete)) }
            }
        }
    }
}

@Composable
private fun eventStatus(event: OneTimeEventSource): String {
    val today = LocalDate.now()
    val status = when {
        !event.enabled -> EventStatus.DISABLED
        event.date.isBefore(today) && (event.endDate == null || event.endDate?.isBefore(today) == true) -> EventStatus.FINISHED
        !event.date.isAfter(today) && (event.endDate == null || !event.endDate!!.isBefore(today)) -> EventStatus.ACTIVE
        else -> EventStatus.UPCOMING
    }
    return stringResource(
        when (status) {
            EventStatus.UPCOMING -> R.string.upcoming
            EventStatus.ACTIVE -> R.string.active
            EventStatus.FINISHED -> R.string.finished
            EventStatus.DISABLED -> R.string.disabled
        },
    )
}

@Composable
private fun DeleteEventDialog(name: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete)) },
        text = { Text(stringResource(R.string.delete_source_confirmation, name)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun EventTemplateDialog(
    onDismiss: () -> Unit,
    onSelect: (EventCategory, String) -> Unit,
) {
    val heroArenaLabel = stringResource(R.string.template_hero_arena)
    val finalBossLabel = stringResource(R.string.template_final_boss)
    val chaosPvpLabel = stringResource(R.string.template_chaos_pvp)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.event_templates)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                TemplateButton(heroArenaLabel) {
                    onSelect(EventCategory.HERO_ARENA, heroArenaLabel)
                }
                TemplateButton(finalBossLabel) {
                    onSelect(EventCategory.FINAL_BOSS, finalBossLabel)
                }
                TemplateButton(chaosPvpLabel) {
                    onSelect(EventCategory.CHAOS_PVP, chaosPvpLabel)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun TemplateButton(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) { Text(label) }
}

@Composable
private fun SimpleEventDialog(
    startDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (OneTimeEventSource) -> Unit,
) = SimpleEventDialog(null, startDate, onDismiss, onSave)

@Composable
private fun SimpleEventDialog(
    existing: OneTimeEventSource?,
    startDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (OneTimeEventSource) -> Unit,
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var amount by remember(existing?.id) { mutableStateOf((existing?.amount ?: 0L).toString()) }
    var date by remember(existing?.id) { mutableStateOf(existing?.date ?: startDate) }
    var endDate by remember(existing?.id) { mutableStateOf(existing?.endDate?.toString().orEmpty()) }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: EventCategory.OTHER) }
    var note by remember(existing?.id) { mutableStateOf(existing?.note.orEmpty()) }
    var enabled by remember(existing?.id) { mutableStateOf(existing?.enabled ?: true) }
    var error by remember(existing?.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.event_simple)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.event_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.total_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                DateField(stringResource(R.string.delivery_date), date) { date = it }
                OutlinedTextField(
                    value = endDate,
                    onValueChange = { endDate = it },
                    label = { Text(stringResource(R.string.end_date)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.note)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.category))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EventCategory.entries) { value ->
                        FilterChip(
                            selected = category == value,
                            onClick = { category = value },
                            label = { Text(categoryLabel(value)) },
                        )
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.enabled), Modifier.weight(1f))
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                if (error) Text(stringResource(R.string.invalid_input), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedAmount = amount.toLongOrNull()
                    val parsedEnd = if (endDate.isBlank()) null else runCatching { LocalDate.parse(endDate) }.getOrNull()
                    if (parsedAmount == null || name.isBlank() || (endDate.isNotBlank() && parsedEnd == null)) {
                        error = true
                    } else {
                        onSave(
                            OneTimeEventSource(
                                id = existing?.id ?: UUID.randomUUID().toString(),
                                name = name.trim(),
                                date = date,
                                amount = parsedAmount,
                                enabled = enabled,
                                endDate = parsedEnd,
                                category = category,
                                note = note,
                            ),
                        )
                    }
                },
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun AdvancedEventDialog(
    startDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (AdvancedEventSource) -> Unit,
) = AdvancedEventDialog(null, startDate, onDismiss, onSave)

@Composable
private fun AdvancedEventDialog(
    existing: AdvancedEventSource?,
    startDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (AdvancedEventSource) -> Unit,
) {
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var amount by remember(existing?.id) { mutableStateOf((existing?.amount ?: 0L).toString()) }
    var date by remember(existing?.id) { mutableStateOf(existing?.startDateTime?.toLocalDate() ?: startDate) }
    var endDate by remember(existing?.id) { mutableStateOf(existing?.endDateTime?.toLocalDate()?.toString().orEmpty()) }
    var time by remember(existing?.id) { mutableStateOf((existing?.startDateTime?.toLocalTime() ?: LocalTime.MIDNIGHT).toString()) }
    var endTime by remember(existing?.id) { mutableStateOf((existing?.endDateTime?.toLocalTime() ?: LocalTime.MAX).toString()) }
    var recurrence by remember(existing?.id) { mutableStateOf(existing?.recurrence ?: RecurrenceType.ONCE) }
    var everyN by remember(existing?.id) { mutableStateOf((existing?.everyNDays ?: 1).toString()) }
    var weekdays by remember(existing?.id) { mutableStateOf(existing?.selectedWeekdays.orEmpty()) }
    var exactDates by remember(existing?.id) { mutableStateOf(existing?.exactDates.orEmpty().joinToString(",")) }
    var notes by remember(existing?.id) { mutableStateOf(existing?.notes.orEmpty()) }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: EventCategory.CUSTOM) }
    var rewardAmounts by remember(existing?.id) {
        mutableStateOf((existing?.rewards?.map { it.amount.toString() } ?: listOf("0")))
    }
    var enabled by remember(existing?.id) { mutableStateOf(existing?.enabled ?: true) }
    var include by remember(existing?.id) { mutableStateOf(existing?.includeInCalculation ?: true) }
    var error by remember(existing?.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.create_advanced_event)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.advanced_event_help))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.event_name)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(stringResource(R.string.note)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.total_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                DateField(stringResource(R.string.start_date), date) { date = it }
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text(stringResource(R.string.delivery_time)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = endDate,
                    onValueChange = { endDate = it },
                    label = { Text(stringResource(R.string.end_date)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = endTime,
                    onValueChange = { endTime = it },
                    label = { Text(stringResource(R.string.end_time)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(stringResource(R.string.recurrence))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(RecurrenceType.entries) { value ->
                        FilterChip(
                            selected = recurrence == value,
                            onClick = { recurrence = value },
                            label = { Text(recurrenceLabel(value)) },
                        )
                    }
                }
                if (recurrence == RecurrenceType.EVERY_N_DAYS) {
                    OutlinedTextField(
                        value = everyN,
                        onValueChange = { everyN = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.every_n_days)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (recurrence == RecurrenceType.SELECTED_WEEKDAYS) {
                    Text(stringResource(R.string.weekdays))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(JavaDayOfWeek.entries) { day ->
                            FilterChip(
                                selected = day in weekdays,
                                onClick = { weekdays = if (day in weekdays) weekdays - day else weekdays + day },
                                label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                            )
                        }
                    }
                }
                if (recurrence == RecurrenceType.EXACT_DATES) {
                    OutlinedTextField(
                        value = exactDates,
                        onValueChange = { exactDates = it },
                        label = { Text(stringResource(R.string.exact_dates_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text(stringResource(R.string.category))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(EventCategory.entries) { value ->
                        FilterChip(
                            selected = category == value,
                            onClick = { category = value },
                            label = { Text(categoryLabel(value)) },
                        )
                    }
                }
                Text(stringResource(R.string.reward_list))
                rewardAmounts.forEachIndexed { index, value ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = { newValue ->
                                rewardAmounts = rewardAmounts.toMutableList().also {
                                    it[index] = newValue.filter(Char::isDigit)
                                }
                            },
                            label = { Text(stringResource(R.string.reward_amount, index + 1)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = {
                            rewardAmounts = rewardAmounts.filterIndexed { rewardIndex, _ -> rewardIndex != index }
                        }) { Icon(Icons.Default.Delete, stringResource(R.string.delete)) }
                    }
                }
                TextButton(onClick = { rewardAmounts = rewardAmounts + "0" }) {
                    Text(stringResource(R.string.add_reward))
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.note)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.enabled), Modifier.weight(1f))
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Row(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.include_in_calculation), Modifier.weight(1f))
                    Switch(checked = include, onCheckedChange = { include = it })
                }
                if (error) Text(stringResource(R.string.invalid_input), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedAmount = amount.toLongOrNull()
                    val parsedTime = runCatching { LocalTime.parse(time) }.getOrNull()
                    val parsedEndDate = if (endDate.isBlank()) null else runCatching { LocalDate.parse(endDate) }.getOrNull()
                    val parsedEndTime = runCatching { LocalTime.parse(endTime) }.getOrNull()
                    val parsedEveryN = everyN.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val parsedDates = exactDates.split(',').map { it.trim() }.filter { it.isNotBlank() }
                        .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
                    val parsedRewards = rewardAmounts.mapIndexed { index, value ->
                        RewardRule("advanced_reward_${index + 1}", value.toLongOrNull() ?: 0L)
                    }
                    val invalidDate = endDate.isNotBlank() && (parsedEndDate == null || parsedEndTime == null)
                    if (parsedAmount == null || parsedTime == null || name.isBlank() || invalidDate) {
                        error = true
                    } else {
                        val endDateTime = parsedEndDate?.let { LocalDateTime.of(it, parsedEndTime ?: LocalTime.MAX) }
                        onSave(
                            AdvancedEventSource(
                                id = existing?.id ?: UUID.randomUUID().toString(),
                                name = name.trim(),
                                description = description,
                                category = category,
                                amount = parsedAmount,
                                startDateTime = LocalDateTime.of(date, parsedTime),
                                endDateTime = endDateTime,
                                zoneId = ZoneId.systemDefault().id,
                                recurrence = recurrence,
                                everyNDays = parsedEveryN,
                                deliveryTime = parsedTime,
                                selectedWeekdays = weekdays,
                                exactDates = parsedDates,
                                rewards = parsedRewards,
                                enabled = enabled,
                                includeInCalculation = include,
                                icon = SourceIcon.EVENT,
                                notes = notes,
                            ),
                        )
                    }
                },
            ) { Text(stringResource(R.string.save)) }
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
private fun recurrenceLabel(value: RecurrenceType): String = stringResource(
    when (value) {
        RecurrenceType.ONCE -> R.string.once
        RecurrenceType.DAILY -> R.string.daily
        RecurrenceType.EVERY_N_DAYS -> R.string.every_n_days
        RecurrenceType.WEEKLY -> R.string.weekly
        RecurrenceType.SELECTED_WEEKDAYS -> R.string.selected_weekdays
        RecurrenceType.EXACT_DATES -> R.string.exact_dates
    },
)
