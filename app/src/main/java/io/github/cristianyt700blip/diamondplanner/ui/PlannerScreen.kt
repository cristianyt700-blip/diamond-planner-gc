package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.PlannerUiState
import io.github.cristianyt700blip.diamondplanner.PlannerViewModel
import io.github.cristianyt700blip.diamondplanner.domain.Projection

@Composable
fun PlannerScreen(
    state: PlannerUiState,
    viewModel: PlannerViewModel,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Planificador manual", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Introduce tus cantidades y fechas. No se consulta ningún servicio.",
            style = MaterialTheme.typography.bodyMedium,
        )
        OutlinedTextField(
            value = state.currentDiamondsText,
            onValueChange = viewModel::updateCurrentDiamonds,
            label = { Text("Diamantes actuales") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = state.targetDiamondsText,
            onValueChange = viewModel::updateTargetDiamonds,
            label = { Text("Objetivo de diamantes (opcional)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        DateField("Fecha inicial", state.startDate, viewModel::updateStartDate)
        DateField("Fecha objetivo", state.targetDate, viewModel::updateTargetDate)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Incluir fecha inicial")
                Text(
                    "La fecha objetivo siempre está incluida.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Switch(
                checked = state.includeStartDate,
                onCheckedChange = viewModel::updateIncludeStartDate,
            )
        }
        state.errorMessage?.let { MessageCard(it, isError = true) }
        state.statusMessage?.let { MessageCard(it, isError = false) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { viewModel.calculate(save = false) },
                enabled = !state.isSaving,
                modifier = Modifier.weight(1f),
            ) { Text("Calcular") }
            Button(
                onClick = { viewModel.calculate(save = true) },
                enabled = !state.isSaving,
                modifier = Modifier.weight(1f),
            ) { Text("Guardar y calcular") }
        }
        state.lastProjection?.let { projection ->
            Spacer(modifier = Modifier.height(4.dp))
            ProjectionCard(projection, state.isProjectionStale, onEdit = { })
        }
    }
}

@Composable
private fun MessageCard(text: String, isError: Boolean) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isError) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            color = if (isError) MaterialTheme.colorScheme.onErrorContainer
            else MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}

@Composable
private fun ProjectionCard(
    projection: Projection,
    isStale: Boolean,
    onEdit: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Resultado", style = MaterialTheme.typography.titleLarge)
            if (isStale) {
                Text(
                    "El resultado guardado está desactualizado.",
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text("Actuales: ${formatDiamonds(projection.currentDiamonds)}")
            Text("Adicionales: ${formatDiamonds(projection.additionalDiamonds)}")
            Text("Proyectados: ${formatDiamonds(projection.projectedDiamonds)}")
            projection.targetDiamonds?.let { target ->
                Text("Objetivo: ${formatDiamonds(target)}")
                if (projection.remainingDiamonds > 0L) {
                    Text("Faltan: ${formatDiamonds(projection.remainingDiamonds)}")
                } else {
                    Text("Objetivo alcanzado. Exceso: ${formatDiamonds(projection.excessDiamonds)}")
                }
                val percent = projection.progressPercent?.toFloat() ?: 0f
                LinearProgressIndicator(progress = { percent / 100f })
                Text("Progreso: ${projection.progressPercent ?: "—"}%")
            }
            Text("Desglose", style = MaterialTheme.typography.titleMedium)
            projection.breakdown.forEach { line ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(line.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (line.included) {
                                "${line.occurrences} ocurrencias × ${formatDiamonds(line.amountPerOccurrence)} = ${formatDiamonds(line.total)}"
                            } else {
                                "Excluida · ${formatDiamonds(line.total)}"
                            },
                        )
                        line.eventDate?.let { Text("Fecha: ${formatDate(it)}") }
                    }
                }
            }
            OutlinedButton(onClick = onEdit) { Text("Volver a editar los datos") }
        }
    }
}

