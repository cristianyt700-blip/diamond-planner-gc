package io.github.cristianyt700blip.diamondplanner.domain

import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DateRangeAndEstimateTest {
    @Test
    fun includingStartDateCoversBothEndsOfThePeriod() {
        val target = TEST_START_DATE.plusDays(9)
        val projection = successfulProjection(
            calculationInput(
                targetDate = target,
                includeStartDate = true,
                sources = listOf(DailyMissionSource("daily", "Diarias", 4L)),
            ),
        )

        assertEquals(10L, projection.effectiveDays)
        assertEquals(target, projection.effectiveEndDate)
        assertEquals(10L, projection.breakdown.single().occurrences)
        assertEquals(40L, projection.additionalDiamonds)
    }

    @Test
    fun excludingStartDateOnlyDropsTheStartDate() {
        val target = TEST_START_DATE.plusDays(9)
        val projection = successfulProjection(
            calculationInput(
                targetDate = target,
                includeStartDate = false,
                sources = listOf(DailyMissionSource("daily", "Diarias", 4L)),
            ),
        )

        assertEquals(9L, projection.effectiveDays)
        assertEquals(target, projection.effectiveEndDate)
        assertEquals(9L, projection.breakdown.single().occurrences)
        assertEquals(36L, projection.additionalDiamonds)
    }

    @Test
    fun targetDateIsAlwaysIncludedWhenStartDateIsIncluded() {
        val eventOnTarget = TEST_START_DATE.plusDays(4)
        val projection = successfulProjection(
            calculationInput(
                targetDate = eventOnTarget,
                sources = listOf(OneTimeEventSource("event", "Evento", eventOnTarget, 60L)),
            ),
        )

        assertEquals(5L, projection.effectiveDays)
        assertEquals(1L, projection.breakdown.single().occurrences)
        assertEquals(60L, projection.additionalDiamonds)
    }

    @Test
    fun eventOnStartDateIsDroppedWhenStartDateIsExcluded() {
        val projection = successfulProjection(
            calculationInput(
                targetDate = TEST_START_DATE.plusDays(2),
                includeStartDate = false,
                sources = listOf(OneTimeEventSource("event", "Evento", TEST_START_DATE, 60L)),
            ),
        )

        assertEquals(0L, projection.breakdown.single().occurrences)
        assertEquals(0L, projection.additionalDiamonds)
    }

    @Test
    fun upcomingRewardsNeverExceedTheTargetDate() {
        val target = TEST_START_DATE.plusDays(3)
        val projection = successfulProjection(
            calculationInput(
                targetDate = target,
                sources = listOf(DailyMissionSource("daily", "Diarias", 4L)),
            ),
        )

        assertTrue(projection.upcomingRewards.all { !it.dateTime.toLocalDate().isAfter(target) })
    }
    @Test
    fun estimatedDaysUsesAverageRateAndIsSeparateFromPeriodDays() {
        val projection = successfulProjection(
            calculationInput(
                targetDate = TEST_START_DATE.plusDays(9),
                sources = listOf(DailyMissionSource("daily", "Diarias", 4L)),
                targetDiamonds = 100L,
            ),
        )

        // 10 days at 4 diamonds/day leaves 60 diamonds -> 15 more days at the same rate.
        assertEquals(10L, projection.effectiveDays)
        assertEquals(BigDecimal("4.00"), projection.averagePerDay)
        assertEquals(60L, projection.remainingDiamonds)
        assertEquals(15L, projection.estimatedDaysToTarget)
    }

    @Test
    fun estimatedDaysRoundsUpToWholeDays() {
        val projection = successfulProjection(
            calculationInput(
                currentDiamonds = 0L,
                targetDate = TEST_START_DATE.plusDays(2),
                sources = listOf(DailyMissionSource("daily", "Diarias", 3L)),
                targetDiamonds = 10L,
            ),
        )

        assertEquals(BigDecimal("3.00"), projection.averagePerDay)
        assertEquals(1L, projection.remainingDiamonds)
        assertEquals(1L, projection.estimatedDaysToTarget)
    }

    @Test
    fun noEstimateWhenTheGoalIsAlreadyReached() {
        val projection = successfulProjection(
            calculationInput(
                currentDiamonds = 500L,
                targetDate = TEST_START_DATE.plusDays(2),
                targetDiamonds = 100L,
            ),
        )

        assertEquals(true, projection.targetReached)
        assertEquals(0L, projection.remainingDiamonds)
        assertNull(projection.estimatedDaysToTarget)
    }

    @Test
    fun noEstimateWithoutTargetOrIncome() {
        val withoutTarget = successfulProjection(
            calculationInput(sources = listOf(DailyMissionSource("daily", "Diarias", 4L))),
        )
        val withoutIncome = successfulProjection(
            calculationInput(
                sources = listOf(DailyMissionSource("daily", "Diarias", 0L)),
                targetDiamonds = 100L,
            ),
        )

        assertNull(withoutTarget.estimatedDaysToTarget)
        assertNull(withoutIncome.estimatedDaysToTarget)
    }

    @Test
    fun pastStartDateDoesNotInflateThePeriod() {
        val projection = successfulProjection(
            calculationInput(
                startDate = TEST_START_DATE.minusDays(100),
                targetDate = TEST_START_DATE.plusDays(9),
                sources = listOf(DailyMissionSource("daily", "Diarias", 4L)),
            ),
        )

        assertEquals(10L, projection.effectiveDays)
        assertEquals(40L, projection.additionalDiamonds)
    }

    @Test
    fun periodSurvivesADateRangeCrossingMonths() {
        val start = LocalDate.of(2025, 1, 28)
        val target = LocalDate.of(2025, 3, 2)
        val projection = successfulProjection(
            calculationInput(
                startDate = start,
                targetDate = target,
                sources = listOf(DailyMissionSource("daily", "Diarias", 1L)),
            ),
        )

        assertEquals(34L, projection.effectiveDays)
        assertEquals(34L, projection.additionalDiamonds)
    }
}