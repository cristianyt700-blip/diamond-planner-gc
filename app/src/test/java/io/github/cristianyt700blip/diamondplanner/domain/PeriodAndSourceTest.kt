package io.github.cristianyt700blip.diamondplanner.domain

import java.time.DayOfWeek
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class PeriodAndSourceTest {
    @Test
    fun sameDayIncludedCountsOneDay() {
        val projection = successfulProjection(
            calculationInput(
                targetDate = TEST_START_DATE,
                sources = listOf(DailyMissionSource("daily", "Diarias", 4L)),
            ),
        )

        assertEquals(1L, projection.effectiveDays)
        assertEquals(TEST_START_DATE, projection.effectiveEndDate)
        assertEquals(4L, projection.additionalDiamonds)
        assertEquals(1L, projection.breakdown.single().occurrences)
    }

    @Test
    fun sameDayExcludedCountsNoDays() {
        val projection = successfulProjection(
            calculationInput(
                targetDate = TEST_START_DATE,
                includeStartDate = false,
                sources = listOf(DailyMissionSource("daily", "Diarias", 4L)),
            ),
        )

        assertEquals(0L, projection.effectiveDays)
        assertNull(projection.effectiveEndDate)
        assertEquals(0L, projection.additionalDiamonds)
        assertEquals(0L, projection.breakdown.single().occurrences)
    }

    @Test
    fun tenDaysWithFourDailyDiamonds() {
        val projection = successfulProjection(
            calculationInput(
                sources = listOf(DailyMissionSource("daily", "Diarias", 4L)),
            ),
        )

        assertEquals(10L, projection.effectiveDays)
        assertEquals(40L, projection.additionalDiamonds)
        assertEquals(40L, projection.projectedDiamonds)
    }

    @Test
    fun twoCompleteWeeksWithFiveWeeklyDiamonds() {
        val projection = successfulProjection(
            calculationInput(
                targetDate = TEST_START_DATE.plusDays(13),
                sources = listOf(WeeklyMissionSource("weekly", "Semanales", 5L)),
            ),
        )

        assertEquals(14L, projection.effectiveDays)
        assertEquals(2L, projection.breakdown.single().occurrences)
        assertEquals(10L, projection.additionalDiamonds)
    }

    @Test
    fun resetDayCountsConfiguredWeeklyDeliveries() {
        val weeklySource = WeeklyMissionSource("weekly", "Semanales", 5L)
        val resetProjection = successfulProjection(
            calculationInput(
                targetDate = TEST_START_DATE.plusDays(12),
                sources = listOf(weeklySource),
                weeklyCalculationMode = WeeklyCalculationMode.ResetDay(DayOfWeek.MONDAY),
            ),
        )
        val completeProjection = successfulProjection(
            calculationInput(
                targetDate = TEST_START_DATE.plusDays(12),
                sources = listOf(weeklySource),
            ),
        )

        assertEquals(2L, resetProjection.breakdown.single().occurrences)
        assertEquals(10L, resetProjection.additionalDiamonds)
        assertEquals(5L, completeProjection.additionalDiamonds)
    }

    @Test
    fun eventInsidePeriodIsIncluded() {
        val eventDate = TEST_START_DATE.plusDays(4)
        val projection = successfulProjection(
            calculationInput(
                sources = listOf(OneTimeEventSource("event", "Evento", eventDate, 25L)),
            ),
        )
        val line = projection.breakdown.single()

        assertEquals(1L, line.occurrences)
        assertEquals(25L, line.total)
        assertEquals(eventDate, line.eventDate)
        assertEquals(25L, projection.additionalDiamonds)
    }

    @Test
    fun eventsOutsidePeriodAreNotIncluded() {
        val projection = successfulProjection(
            calculationInput(
                sources = listOf(
                    OneTimeEventSource("before", "Antes", TEST_START_DATE.minusDays(1), 25L),
                    OneTimeEventSource("after", "Después", TEST_START_DATE.plusDays(10), 40L),
                ),
            ),
        )

        assertEquals(0L, projection.additionalDiamonds)
        assertEquals(2, projection.breakdown.size)
        assertEquals(0L, projection.breakdown[0].occurrences)
        assertEquals(0L, projection.breakdown[1].occurrences)
    }

    @Test
    fun multipleEnabledSourcesAreCalculatedTogether() {
        val projection = successfulProjection(
            calculationInput(
                sources = listOf(
                    DailyMissionSource("daily", "Diarias", 4L),
                    WeeklyMissionSource("weekly", "Semanales", 5L),
                    WeeklyPvpSource("pvp", "PvP", 10L, enabled = true),
                    LoginCycleSource("login", "Login", 2L, 0, 3),
                    CustomDailySource("custom-daily", "Personalizada diaria", 3L),
                    CustomWeeklySource("custom-weekly", "Personalizada semanal", 7L),
                    CustomOneTimeSource("custom-one", "Personalizada puntual", TEST_START_DATE.plusDays(2), 11L),
                    OneTimeEventSource("event", "Evento", TEST_START_DATE.plusDays(4), 25L),
                ),
            ),
        )

        assertEquals(8, projection.breakdown.size)
        assertEquals(134L, projection.additionalDiamonds)
        assertEquals(134L, projection.projectedDiamonds)
        assertEquals(3L, projection.breakdown.single { it.sourceId == "login" }.occurrences)
    }

    @Test
    fun disabledSourcesAreKeptInBreakdownButContributeZero() {
        val projection = successfulProjection(
            calculationInput(
                sources = listOf(
                    DailyMissionSource("daily", "Diarias", 100L, enabled = false),
                    OneTimeEventSource("event", "Evento", TEST_START_DATE.plusDays(2), 50L, enabled = false),
                ),
            ),
        )

        assertEquals(0L, projection.additionalDiamonds)
        assertEquals(2, projection.breakdown.size)
        assertFalse(projection.breakdown.any { it.included })
        assertEquals(0L, projection.breakdown[0].total)
        assertEquals(0L, projection.breakdown[1].total)
    }
}

