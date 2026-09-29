package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.runtime.Composable
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/**
 * Shared formatting helpers.
 *
 * Every visible number and date goes through one of these, so the same value is never written two
 * different ways in two different screens.
 */

@Composable
fun formatDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()))

fun formatDateTime(value: java.time.Instant): String =
    DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
        .withLocale(Locale.getDefault()).withZone(ZoneId.systemDefault()).format(value)

fun formatDateTime(value: java.time.LocalDateTime): String =
    value.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(Locale.getDefault()))

fun formatNumber(value: Long): String =
    java.text.NumberFormat.getIntegerInstance(Locale.getDefault()).format(value)

/**
 * The Material date picker works with UTC millis, so the conversion out and back uses UTC too.
 * Going through the system zone would move the day whenever the offset is not zero.
 */
fun LocalDate.toEpochUtcMillis(): Long = atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()

fun Long.toLocalDate(): LocalDate = java.time.Instant.ofEpochMilli(this).atZone(java.time.ZoneOffset.UTC).toLocalDate()

/** Decimal values produced by the engine (average per day, percentages), with up to two decimals. */
fun formatDecimal(value: java.math.BigDecimal): String =
    java.text.NumberFormat.getNumberInstance(Locale.getDefault()).apply {
        maximumFractionDigits = 2
        minimumFractionDigits = 0
    }.format(value)
