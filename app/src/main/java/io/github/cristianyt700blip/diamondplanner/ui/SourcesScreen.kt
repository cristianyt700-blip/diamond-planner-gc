package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.PlannerUiState
import io.github.cristianyt700blip.diamondplanner.domain.CustomDailySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomWeeklySource
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleSource
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import java.time.LocalDate
import java.util.UUID

@Composable
fun SourcesScreen(
    state: PlannerUiState,
    onEditSource: (DiamondSource) -> Unit,
    onAddSource: () -> Unit,
    onToggleSource: (DiamondSource, Boolean) -> Unit,
    onDeleteSource: (DiamondSource) -> Unit,
) {
    val standard = state.sources.filter {
        it is DailyMissionSource || it is WeeklyMissionSource || it is WeeklyPvpSource || it is LoginCycleSource
    }
    val events = state.sources.filterIsInstance<OneTimeEventSource>()
    val custom = state.sources.filter {
        it is CustomDailySource || it is CustomWeeklySource || it is CustomOneTimeSource
    }
    var pendingDelete by remember { mutableStateOf<DiamondSource?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Fuentes", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Activa o desactiva cada fuente. Los identificadores únicos evitan duplicados.",
            style = MaterialTheme.typography.bodyMedium,
        )
        SectionTitle("Misiones estándar")
        standard.forEach { source ->
            SourceRow(
                source = source,
                onEdit = { onEditSource(source) },
                onToggle = { enabled -> onToggleSource(source, enabled) },
                onDelete = null,
            )
        }
        SectionTitle("Eventos puntuales")
        if (events.isEmpty()) {
            EmptyMessage("Todavía no hay eventos configurados.")
        } else {
            events.forEach { source ->
                SourceRow(
                    source = source,
                    onEdit = { onEditSource(source) },
                    onToggle = { enabled -> onToggleSource(source, enabled) },
                    onDelete = { pendingDelete = source },
                )
            }
        }
        SectionTitle("Fuentes personalizadas")
        if (custom.isEmpty()) {
            EmptyMessage("Todavía no hay fuentes personalizadas.")
        } else {
            custom.forEach { source ->
                SourceRow(
                    source = source,
                    onEdit = { onEditSource(source) },
                    onToggle = { enabled -> onToggleSource(source, enabled) },
                    onDelete = { pendingDelete = source },
                )
            }
        }
        Button(onClick = onAddSource, modifier = Modifier.fillMaxWidth()) {
            Text("Añadir evento o fuente personalizada")
        }
    }

    pendingDelete?.let { source ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Eliminar fuente") },
            text = { Text("¿Eliminar «${source.name}»? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSource(source)
                        pendingDelete = null
                    },
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun EmptyMessage(text: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(text, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun SourceRow(
    source: DiamondSource,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: (() -> Unit)?,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(source.name, style = MaterialTheme.typography.titleSmall)
                Text(sourceSubtitle(source), style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = source.enabled, onCheckedChange = onToggle)
            TextButton(onClick = onEdit) { Text("Editar") }
            if (onDelete != null) {
                TextButton(onClick = onDelete) { Text("Eliminar") }
            }
        }
    }
}

private fun sourceSubtitle(source: DiamondSource): String = when (source) {
    is DailyMissionSource -> "${formatDiamonds(source.amount)} por día"
    is WeeklyMissionSource -> "${formatDiamonds(source.amount)} por entrega semanal"
    is WeeklyPvpSource -> "${formatDiamonds(source.amount)} por entrega PvP"
    is LoginCycleSource ->
        "${formatDiamonds(source.amount)} por día · ciclo de ${source.cycleDurationDays} días"
    is OneTimeEventSource -> "${formatDiamonds(source.amount)} · ${formatDate(source.date)}"
    is CustomDailySource -> "${formatDiamonds(source.amount)} por día"
    is CustomWeeklySource -> "${formatDiamonds(source.amount)} por entrega semanal"
    is CustomOneTimeSource -> "${formatDiamonds(source.amount)} · ${formatDate(source.date)}"
}

fun newSource(kind: AddSourceKind, date: LocalDate): DiamondSource {
    val id = UUID.randomUUID().toString()
    return when (kind) {
        AddSourceKind.EVENT -> OneTimeEventSource(id, "Nuevo evento", date, 0L)
        AddSourceKind.CUSTOM_DAILY -> CustomDailySource(id, "Nueva fuente diaria", 0L)
        AddSourceKind.CUSTOM_WEEKLY -> CustomWeeklySource(id, "Nueva fuente semanal", 0L)
        AddSourceKind.CUSTOM_ONE_TIME -> CustomOneTimeSource(id, "Nueva fuente puntual", date, 0L)
    }
}

@Composable
fun AddSourceDialog(
    onDismiss: () -> Unit,
    onSelect: (AddSourceKind) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Añadir fuente") },
        text = {
            Column {
                TextButton(onClick = { onSelect(AddSourceKind.EVENT) }) { Text("Evento puntual") }
                TextButton(onClick = { onSelect(AddSourceKind.CUSTOM_DAILY) }) { Text("Personalizada diaria") }
                TextButton(onClick = { onSelect(AddSourceKind.CUSTOM_WEEKLY) }) { Text("Personalizada semanal") }
                TextButton(onClick = { onSelect(AddSourceKind.CUSTOM_ONE_TIME) }) { Text("Personalizada puntual") }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

