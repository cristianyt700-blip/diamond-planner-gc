package io.github.cristianyt700blip.diamondplanner.domain

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class GoalsAndValidationTest {
    @Test
    fun targetReachedReportsNoRemainingAndExcess() {
        val projection = successfulProjection(
            calculationInput(
                currentDiamonds = 100L,
                targetDiamonds = 80L,
            ),
        )

        assertEquals(100L, projection.projectedDiamonds)
        assertEquals(0L, projection.remainingDiamonds)
        assertEquals(20L, projection.excessDiamonds)
        assertEquals(true, projection.targetReached)
        assertEquals(BigDecimal("100.00"), projection.progressPercent)
    }

    @Test
    fun targetNotReachedReportsRemainingAndProgress() {
        val projection = successfulProjection(
            calculationInput(
                currentDiamonds = 10L,
                targetDiamonds = 100L,
            ),
        )

        assertEquals(10L, projection.projectedDiamonds)
        assertEquals(90L, projection.remainingDiamonds)
        assertEquals(0L, projection.excessDiamonds)
        assertEquals(false, projection.targetReached)
        assertEquals(BigDecimal("10.00"), projection.progressPercent)
    }

    @Test
    fun targetBeforeStartReturnsDateRangeError() {
        val error = calculationError(
            calculationInput(
                startDate = TEST_START_DATE.plusDays(2),
                targetDate = TEST_START_DATE,
            ),
        )

        assertEquals(CalculationErrorCode.INVALID_DATE_RANGE, error.code)
    }

    @Test
    fun negativeSourceAmountReturnsNegativeAmountError() {
        val error = calculationError(
            calculationInput(
                sources = listOf(DailyMissionSource("daily", "Diarias", -1L)),
            ),
        )

        assertEquals(CalculationErrorCode.NEGATIVE_AMOUNT, error.code)
        assertEquals("daily", error.sourceId)
    }

    @Test
    fun negativeCurrentAmountReturnsCurrentAmountError() {
        val error = calculationError(calculationInput(currentDiamonds = -1L))

        assertEquals(CalculationErrorCode.NEGATIVE_CURRENT_DIAMONDS, error.code)
    }

    @Test
    fun negativeTargetReturnsTargetAmountError() {
        val error = calculationError(calculationInput(targetDiamonds = -1L))

        assertEquals(CalculationErrorCode.NEGATIVE_TARGET_DIAMONDS, error.code)
    }

    @Test
    fun arithmeticOverflowReturnsOverflowError() {
        val error = calculationError(
            calculationInput(
                targetDate = TEST_START_DATE.plusDays(1),
                sources = listOf(DailyMissionSource("daily", "Diarias", Long.MAX_VALUE)),
            ),
        )

        assertEquals(CalculationErrorCode.OVERFLOW, error.code)
        assertEquals("daily", error.sourceId)
    }

    @Test
    fun duplicateSourceIdentifiersAreRejectedBeforeCalculation() {
        val error = calculationError(
            calculationInput(
                sources = listOf(
                    DailyMissionSource("same-id", "Primera", 4L),
                    DailyMissionSource("same-id", "Segunda", 5L),
                ),
            ),
        )

        assertEquals(CalculationErrorCode.DUPLICATE_SOURCE_ID, error.code)
        assertEquals("same-id", error.sourceId)
    }

    @Test
    fun distinctEventsMayShareDateAndAmount() {
        val eventDate = TEST_START_DATE.plusDays(2)
        val projection = successfulProjection(
            calculationInput(
                sources = listOf(
                    OneTimeEventSource("event-a", "Evento A", eventDate, 25L),
                    OneTimeEventSource("event-b", "Evento B", eventDate, 25L),
                ),
            ),
        )

        assertEquals(50L, projection.additionalDiamonds)
        assertEquals(2, projection.breakdown.size)
        assertEquals(1L, projection.breakdown[0].occurrences)
        assertEquals(1L, projection.breakdown[1].occurrences)
    }

    @Test
    fun invalidLoginCycleIsRejected() {
        val error = calculationError(
            calculationInput(
                sources = listOf(LoginCycleSource("login", "Login", 2L, 0, 0)),
            ),
        )

        assertEquals(CalculationErrorCode.INVALID_LOGIN_CYCLE, error.code)
    }
}
