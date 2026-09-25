package io.github.cristianyt700blip.diamondplanner.domain

import java.time.LocalDate
import org.junit.Assert.assertTrue

internal val TEST_START_DATE: LocalDate = LocalDate.of(2025, 1, 1)

internal fun calculationInput(
    currentDiamonds: Long = 0L,
    startDate: LocalDate = TEST_START_DATE,
    targetDate: LocalDate = startDate.plusDays(9),
    includeStartDate: Boolean = true,
    sources: List<DiamondSource> = emptyList(),
    targetDiamonds: Long? = null,
    weeklyCalculationMode: WeeklyCalculationMode = WeeklyCalculationMode.CompleteWeeks,
): CalculationInput = CalculationInput(
    currentDiamonds = currentDiamonds,
    startDate = startDate,
    targetDate = targetDate,
    includeStartDate = includeStartDate,
    sources = sources,
    targetDiamonds = targetDiamonds,
    weeklyCalculationMode = weeklyCalculationMode,
)

internal fun successfulProjection(input: CalculationInput): Projection {
    val result = DiamondCalculationEngine.calculate(input)
    assertTrue("Expected successful calculation: $result", result is CalculationResult.Success)
    return (result as CalculationResult.Success).projection
}

internal fun calculationError(input: CalculationInput): CalculationError {
    val result = DiamondCalculationEngine.calculate(input)
    assertTrue("Expected failed calculation: $result", result is CalculationResult.Failure)
    return (result as CalculationResult.Failure).error
}
