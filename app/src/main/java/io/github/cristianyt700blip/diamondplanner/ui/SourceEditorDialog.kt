package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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

@Composable
fun SourceEditorDialog(
    source: DiamondSource,
    onDismiss: () -> Unit,
    onSave: (DiamondSource) -> Unit,
) {
    var name by remember(source.id) { mutableStateOf(source.name) }
    var amountText by remember(source.id) { mutableStateOf(source.amount.toString()) }
    var enabled by remember(source.id) { mutableStateOf(source.enabled) }
    var date by remember(source.id) { mutableStateOf(sourceDate(source)) }
    var offsetText by remember(source.id) {
        mutableStateOf((source as? LoginCycleSource)?.cycleStartOffsetDays?.toString().orEmpty())
    }
    var durationText by remember(source.id) {
        mutableStateOf((source as? LoginCycleSource)?.cycleDurationDays?.toString().orEmpty())
    }
    var errorMessage by remember(source.id) { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar fuente") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Cantidad de diamantes") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Fuente activada", modifier = Modifier.weight(1f))
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                if (source is LoginCycleSource) {
                    OutlinedTextField(
                        value = offsetText,
                        onValueChange = { offsetText = it },
                        label = { Text("Inicio del ciclo (días después de la fecha inicial)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it },
                        label = { Text("Duración del ciclo en días") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (source is OneTimeEventSource || source is CustomOneTimeSource) {
                    DateField("Fecha de la fuente", date) { date = it }
                }
                errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val updated = updatedSource(
                        source, name, amountText, enabled, date, offsetText, durationText,
                    )
                    if (updated == null) {
                        errorMessage = "Revisa el nombre, la cantidad y los datos del ciclo."
                    } else {
                        onSave(updated)
                    }
                },
            ) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

private fun sourceDate(source: DiamondSource): LocalDate = when (source) {
    is OneTimeEventSource -> source.date
    is CustomOneTimeSource -> source.date
    else -> LocalDate.now()
}

private fun updatedSource(
    source: DiamondSource,
    name: String,
    amountText: String,
    enabled: Boolean,
    date: LocalDate,
    offsetText: String,
    durationText: String,
): DiamondSource? {
    val cleanName = name.trim()
    val amount = amountText.trim().toLongOrNull() ?: return null
    if (cleanName.isEmpty() || amount < 0L) return null
    return when (source) {
        is DailyMissionSource -> source.copy(name = cleanName, amount = amount, enabled = enabled)
        is WeeklyMissionSource -> source.copy(name = cleanName, amount = amount, enabled = enabled)
        is WeeklyPvpSource -> source.copy(name = cleanName, amount = amount, enabled = enabled)
        is CustomDailySource -> source.copy(name = cleanName, amount = amount, enabled = enabled)
        is CustomWeeklySource -> source.copy(name = cleanName, amount = amount, enabled = enabled)
        is OneTimeEventSource -> source.copy(
            name = cleanName,
            date = date,
            amount = amount,
            enabled = enabled,
        )
        is CustomOneTimeSource -> source.copy(
            name = cleanName,
            date = date,
            amount = amount,
            enabled = enabled,
        )
        is LoginCycleSource -> {
            val offset = offsetText.trim().toIntOrNull() ?: return null
            val duration = durationText.trim().toIntOrNull() ?: return null
            if (offset < 0 || duration <= 0) return null
            source.copy(
                name = cleanName,
                amount = amount,
                cycleStartOffsetDays = offset,
                cycleDurationDays = duration,
                enabled = enabled,
            )
        }
    }
}

