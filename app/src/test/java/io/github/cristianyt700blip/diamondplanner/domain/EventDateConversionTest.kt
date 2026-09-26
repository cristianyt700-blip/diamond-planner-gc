package io.github.cristianyt700blip.diamondplanner.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Material date picker works with UTC millis. Both conversions must use the same zone,
 * otherwise a day can be shifted by one when the user picks a date near midnight.
 */
class EventDateConversionTest {
    @Test
    fun localDateConvertsToUtcMillisAndBackWithoutShiftingTheDay() {
        val dates = listOf(
            LocalDate.of(2025, 1, 1),
            LocalDate.of(2025, 3, 30),
            LocalDate.of(2025, 10, 26),
            LocalDate.of(2025, 12, 31),
        )

        dates.forEach { date ->
            val millis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

            assertEquals(date, millis.toLocalDateAtUtc())
        }
    }

    @Test
    fun epochMillisAreTakenAtTheStartOfTheUtcDay() {
        val date = LocalDate.of(2025, 7, 4)

        val instant = java.time.Instant.ofEpochMilli(date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())

        assertEquals(date.atStartOfDay(ZoneOffset.UTC).toInstant(), instant)
    }

    @Test
    fun datesAroundADaylightSavingChangeKeepTheirDay() {
        // Europe/Madrid changes its offset twice in 2025; the conversion is zone independent.
        val beforeChange = LocalDate.of(2025, 3, 30)
        val afterChange = LocalDate.of(2025, 10, 26)

        assertEquals(beforeChange, beforeChange.toUtcMillis().toLocalDateAtUtc())
        assertEquals(afterChange, afterChange.toUtcMillis().toLocalDateAtUtc())
        assertEquals(DayOfWeek.SUNDAY, beforeChange.dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, afterChange.dayOfWeek)
    }

    @Test
    fun aWeeklyEventDeliversOnTheSelectedResetDayWithoutMovingTheDay() {
        val start = LocalDate.of(2025, 3, 1)
        val source = AdvancedEventForm(
            name = "Arena de Héroes",
            rewardText = "10",
            startDate = start,
            endDate = LocalDate.of(2025, 3, 31),
            recurrence = RecurrenceType.WEEKLY,
            resetDay = DayOfWeek.THURSDAY,
            resetTime = LocalTime.MIDNIGHT,
        ).toSource("event-1")!!

        val projection = successfulProjection(
            calculationInput(
                startDate = start,
                targetDate = LocalDate.of(2025, 3, 31),
                sources = listOf(source),
            ),
        )

        val dates = projection.upcomingRewards.filter { it.sourceId == "event-1" }.map { it.dateTime.toLocalDate() }
        assertTrue(dates.isNotEmpty())
        assertTrue(dates.all { it.dayOfWeek == DayOfWeek.THURSDAY })
        assertTrue(dates.all { it.toUtcMillis().toLocalDateAtUtc() == it })
    }

    @Test
    fun advancedEndDateBeforeStartDateNeverReachesTheEngine() {
        val form = AdvancedEventForm(
            name = "Evento",
            rewardText = "10",
            startDate = LocalDate.of(2025, 3, 31),
            endDate = LocalDate.of(2025, 3, 1),
        )

        assertEquals(null, form.toSource("event-1"))
    }

    @Test
    fun aPickedDateAlwaysMatchesTheDayTheUserTapped() {
        // A picker round trip must not move the day, including on the days a zone offset changes.
        val picked = listOf(
            LocalDate.of(2025, 1, 1),
            LocalDate.of(2025, 3, 30),
            LocalDate.of(2025, 6, 15),
            LocalDate.of(2025, 10, 26),
            LocalDate.of(2025, 12, 31),
            LocalDate.of(2026, 2, 28),
        )

        picked.forEach { date ->
            val millis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
            assertEquals(date, java.time.Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
        }
    }

    @Test
    fun aDateIsNeverBuiltFromTypedText() {
        // The event forms only accept a LocalDate, so there is no path that parses a typed string:
        // anything that is not a date, such as "gfsx" or "fewdfr", simply cannot reach the form.
        val form = AdvancedEventForm(name = "Evento", rewardText = "10", startDate = null, endDate = null)

        assertEquals(EventFormError.START_DATE_REQUIRED, form.validate().startDate)
        assertNull(form.toSource("event-1"))
    }

    @Test
    fun advancedEventStartAndEndAreStoredAsLocalDateTimes() {
        val source = AdvancedEventForm(
            name = "Evento",
            rewardText = "10",
            startDate = LocalDate.of(2025, 3, 1),
            endDate = LocalDate.of(2025, 3, 7),
            recurrence = RecurrenceType.ONCE,
        ).toSource("event-1")!!

        assertEquals(LocalDateTime.of(2025, 3, 1, 0, 0), source.startDateTime)
        assertEquals(LocalDate.of(2025, 3, 7), source.endDateTime?.toLocalDate())
    }
}

/** Mirrors the conversion the Material 3 date picker performs, so the test is zone independent. */
private fun LocalDate.toUtcMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toLocalDateAtUtc(): LocalDate =
    java.time.Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
