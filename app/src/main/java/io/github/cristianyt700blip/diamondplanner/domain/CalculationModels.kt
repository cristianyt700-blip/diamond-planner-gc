package io.github.cristianyt700blip.diamondplanner.domain

import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate

sealed interface DiamondSource {
    val id: String
    val name: String
    val amount: Long
    val enabled: Boolean
}

data class DailyMissionSource(
    override val id: String,
    override val name: String,
    override val amount: Long = 4L,
    override val enabled: Boolean = true,
) : DiamondSource

data class WeeklyMissionSource(
    override val id: String,
    override val name: String,
    override val amount: Long = 5L,
    override val enabled: Boolean = true,
) : DiamondSource

data class WeeklyPvpSource(
    override val id: String,
    override val name: String,
    override val amount: Long = 0L,
    override val enabled: Boolean = true,
) : DiamondSource

data class LoginCycleSource(
    override val id: String,
    override val name: String,
    override val amount: Long,
    val cycleStartOffsetDays: Int,
    val cycleDurationDays: Int,
    override val enabled: Boolean = true,
) : DiamondSource

data class OneTimeEventSource(
    override val id: String,
    override val name: String,
    val date: LocalDate,
    override val amount: Long,
    override val enabled: Boolean = true,
) : DiamondSource

data class CustomDailySource(
    override val id: String,
    override val name: String,
    override val amount: Long,
    override val enabled: Boolean = true,
) : DiamondSource

data class CustomWeeklySource(
    override val id: String,
    override val name: String,
    override val amount: Long,
    override val enabled: Boolean = true,
) : DiamondSource

data class CustomOneTimeSource(
    override val id: String,
    override val name: String,
    val date: LocalDate,
    override val amount: Long,
    override val enabled: Boolean = true,
) : DiamondSource

sealed interface WeeklyCalculationMode {
    data object CompleteWeeks : WeeklyCalculationMode

    data class ResetDay(val dayOfWeek: DayOfWeek) : WeeklyCalculationMode
}

data class CalculationInput(
    val currentDiamonds: Long,
    val startDate: LocalDate,
    val targetDate: LocalDate,
    val includeStartDate: Boolean = true,
    val sources: List<DiamondSource> = emptyList(),
    val targetDiamonds: Long? = null,
    val weeklyCalculationMode: WeeklyCalculationMode = WeeklyCalculationMode.CompleteWeeks,
)

enum class SourceType {
    DAILY_MISSION,
    WEEKLY_MISSION,
    WEEKLY_PVP,
    LOGIN_CYCLE,
    EVENT,
    CUSTOM_DAILY,
    CUSTOM_WEEKLY,
    CUSTOM_ONE_TIME,
}

data class BreakdownLine(
    val sourceId: String,
    val name: String,
    val type: SourceType,
    val enabled: Boolean,
    val included: Boolean,
    val occurrences: Long,
    val amountPerOccurrence: Long,
    val total: Long,
    val eventDate: LocalDate? = null,
    val loginCycleStartDate: LocalDate? = null,
    val loginCycleDurationDays: Int? = null,
)

data class Projection(
    val currentDiamonds: Long,
    val startDate: LocalDate,
    val targetDate: LocalDate,
    val effectiveEndDate: LocalDate?,
    val includeStartDate: Boolean,
    val effectiveDays: Long,
    val weeklyCalculationMode: WeeklyCalculationMode,
    val breakdown: List<BreakdownLine>,
    val additionalDiamonds: Long,
    val projectedDiamonds: Long,
    val targetDiamonds: Long?,
    val remainingDiamonds: Long,
    val excessDiamonds: Long,
    val progressPercent: BigDecimal?,
    val targetReached: Boolean?,
)

enum class CalculationErrorCode {
    INVALID_DATE_RANGE,
    NEGATIVE_CURRENT_DIAMONDS,
    NEGATIVE_TARGET_DIAMONDS,
    NEGATIVE_AMOUNT,
    DUPLICATE_SOURCE_ID,
    INVALID_SOURCE_ID,
    INVALID_LOGIN_CYCLE,
    OVERFLOW,
}

data class CalculationError(
    val code: CalculationErrorCode,
    val message: String,
    val sourceId: String? = null,
)

sealed interface CalculationResult {
    data class Success(val projection: Projection) : CalculationResult

    data class Failure(val error: CalculationError) : CalculationResult
}
