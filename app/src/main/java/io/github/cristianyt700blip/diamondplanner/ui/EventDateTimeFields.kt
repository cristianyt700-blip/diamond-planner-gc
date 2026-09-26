package io.github.cristianyt700blip.diamondplanner.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.cristianyt700blip.diamondplanner.R
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Read only field that opens a calendar. The date is never typed by hand, so an invalid
 * format is impossible and the localized format of the selected language is always used.
 *
 * [selectableDates] can restrict the calendar, for example to keep a target date from being earlier
 * than today. The field itself is a button, so it never opens the keyboard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    date: LocalDate?,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    isError: Boolean = false,
    selectableDates: SelectableDates = DatePickerDefaults.AllDates,
) {
    var showPicker by remember { mutableStateOf(false) }
    Column(modifier) {
        OutlinedButton(
            onClick = { showPicker = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(
                text = date?.let { formatDate(it) } ?: stringResource(R.string.select_date),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Text(
            text = listOfNotNull(label, supportingText).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp),
        )
    }
    if (showPicker) {
        // The Material date picker works with UTC millis, so both conversions use UTC and the
        // day the user taps is exactly the LocalDate that reaches the form.
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (date ?: LocalDate.now()).toEpochUtcMillis(),
            selectableDates = selectableDates,
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { onDateSelected(it.toLocalDate()) }
                    showPicker = false
                }) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        ) { DatePicker(state = pickerState) }
    }
}

/** Read only field that opens a clock picker, so the reset time is never typed by hand. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(
    label: String,
    time: LocalTime?,
    onTimeSelected: (LocalTime) -> Unit,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    isError: Boolean = false,
) {
    var showPicker by remember { mutableStateOf(false) }
    Column(modifier) {
        OutlinedButton(
            onClick = { showPicker = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(
                text = time?.let { formatTime(it) } ?: stringResource(R.string.select_time),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Text(
            text = listOfNotNull(label, supportingText).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp),
        )
    }
    if (showPicker) {
        val initial = time ?: LocalTime.MIDNIGHT
        val timeState = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = is24HourFormat())
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(label) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    onTimeSelected(LocalTime.of(timeState.hour, timeState.minute))
                    showPicker = false
                }) { Text(stringResource(R.string.confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

/** Times follow the 12 or 24 hour convention configured on the device. */
@Composable
private fun is24HourFormat(): Boolean =
    DateFormat.is24HourFormat(LocalContext.current)

/**
 * Blocks every day before [minimum], so an impossible target date cannot be picked at all.
 * The comparison is done on the UTC day, matching the millis the picker works with.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberSelectableDates(minimum: LocalDate? = null, maximum: LocalDate? = null): SelectableDates =
    remember(minimum, maximum) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val day = java.time.Instant.ofEpochMilli(utcTimeMillis).atZone(java.time.ZoneOffset.UTC).toLocalDate()
                if (minimum != null && day.isBefore(minimum)) return false
                if (maximum != null && day.isAfter(maximum)) return false
                return true
            }

            override fun isSelectableYear(year: Int): Boolean {
                if (minimum != null && year < minimum.year) return false
                if (maximum != null && year > maximum.year) return false
                return true
            }
        }
    }

/** Localized time, for example "12:00 a. m." in Spanish and "12:00 AM" in English. */
fun formatTime(time: LocalTime): String =
    time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault()))

