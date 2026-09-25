package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.PlannerUiState
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun SettingsScreen(
    state: PlannerUiState,
    onWeeklyModeChanged: (WeeklyCalculationMode) -> Unit,
    onResetDayChanged: (DayOfWeek) -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Ajustes", style = MaterialTheme.typography.headlineSmall)
        Text("Cálculo semanal", style = MaterialTheme.typography.titleMedium)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    RadioButton(
                        selected = state.weeklyCalculationMode is WeeklyCalculationMode.CompleteWeeks,
                        onClick = { onWeeklyModeChanged(WeeklyCalculationMode.CompleteWeeks) },
                    )
                    Text("Semanas completas de siete días")
                }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    RadioButton(
                        selected = state.weeklyCalculationMode is WeeklyCalculationMode.ResetDay,
                        onClick = {
                            onWeeklyModeChanged(WeeklyCalculationMode.ResetDay(state.weeklyResetDay))
                        },
                    )
                    Text("Día específico de reinicio")
                }
            }
        }
        Text("Día de reinicio", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DayOfWeek.values().forEach { day ->
                OutlinedButton(
                    onClick = { onResetDayChanged(day) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault()))
                }
            }
        }
        Text(
            "El método de reinicio se aplica a misiones semanales, PvP y fuentes personalizadas semanales.",
            style = MaterialTheme.typography.bodySmall,
        )
        Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text("Guardar ajustes") }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Acerca de", style = MaterialTheme.typography.titleMedium)
                Text("Diamond Planner GC - No oficial")
                Text("No está afiliada al desarrollador del juego.")
                Text("Los cálculos son estimaciones manuales basadas en los datos que introduces.")
                Text("La aplicación no se conecta al juego ni necesita Internet.")
            }
        }
    }
}
