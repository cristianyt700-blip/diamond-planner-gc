package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.PlannerViewModel
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class AppDestination { PLANNER, SOURCES, SETTINGS }

enum class AddSourceKind { EVENT, CUSTOM_DAILY, CUSTOM_WEEKLY, CUSTOM_ONE_TIME }

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PlannerApp(viewModel: PlannerViewModel) {
    val state by viewModel.uiState.collectAsState()
    var destination by rememberSaveable { mutableStateOf(AppDestination.PLANNER) }
    var sourceToEdit by remember { mutableStateOf<DiamondSource?>(null) }
    var showAddSource by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Diamond Planner GC") },
                actions = {
                    if (state.isSaving) {
                        Text(
                            text = "Guardando…",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(end = 16.dp),
                        )
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = destination == AppDestination.PLANNER,
                    onClick = { destination = AppDestination.PLANNER },
                    icon = { Text("P") },
                    label = { Text("Planificador") },
                )
                NavigationBarItem(
                    selected = destination == AppDestination.SOURCES,
                    onClick = { destination = AppDestination.SOURCES },
                    icon = { Text("F") },
                    label = { Text("Fuentes") },
                )
                NavigationBarItem(
                    selected = destination == AppDestination.SETTINGS,
                    onClick = { destination = AppDestination.SETTINGS },
                    icon = { Text("A") },
                    label = { Text("Ajustes") },
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (destination) {
                AppDestination.PLANNER -> PlannerScreen(state, viewModel)
                AppDestination.SOURCES -> SourcesScreen(
                    state = state,
                    onEditSource = { sourceToEdit = it },
                    onAddSource = { showAddSource = true },
                    onToggleSource = viewModel::setSourceEnabled,
                    onDeleteSource = { source ->
                        viewModel.removeSource(source.id)
                        viewModel.saveConfiguration()
                    },
                )
                AppDestination.SETTINGS -> SettingsScreen(
                    state = state,
                    onWeeklyModeChanged = viewModel::updateWeeklyMode,
                    onResetDayChanged = viewModel::updateWeeklyResetDay,
                    onSave = viewModel::saveConfiguration,
                )
            }
        }
    }

    sourceToEdit?.let { source ->
        SourceEditorDialog(
            source = source,
            onDismiss = { sourceToEdit = null },
            onSave = { updated ->
                if (state.sources.any { it.id == updated.id }) {
                    viewModel.updateSource(updated)
                } else {
                    viewModel.addSource(updated)
                }
                viewModel.saveConfiguration()
                sourceToEdit = null
            },
        )
    }

    if (showAddSource) {
        AddSourceDialog(
            onDismiss = { showAddSource = false },
            onSelect = { kind ->
                sourceToEdit = newSource(kind, state.startDate)
                showAddSource = false
            },
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    date: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    androidx.compose.material3.OutlinedButton(
        onClick = { showPicker = true },
        modifier = Modifier.fillMaxWidth(),
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = androidx.compose.ui.Alignment.Start,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(formatDate(date), style = MaterialTheme.typography.bodyLarge)
        }
    }
    if (showPicker) {
        val pickerState = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = date.toUtcMillis(),
        )
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { onDateSelected(it.toLocalDate()) }
                        showPicker = false
                    },
                ) { Text("Aceptar") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showPicker = false }) {
                    Text("Cancelar")
                }
            },
        ) {
            androidx.compose.material3.DatePicker(state = pickerState)
        }
    }
}

fun formatDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault()))

fun formatDiamonds(value: Long): String =
    NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)

fun LocalDate.toUtcMillis(): Long =
    atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun Long.toLocalDate(): LocalDate =
    Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

