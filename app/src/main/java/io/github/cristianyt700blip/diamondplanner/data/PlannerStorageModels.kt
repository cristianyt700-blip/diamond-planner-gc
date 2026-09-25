package io.github.cristianyt700blip.diamondplanner.data

import kotlinx.serialization.Serializable
import io.github.cristianyt700blip.diamondplanner.domain.BreakdownLine
import io.github.cristianyt700blip.diamondplanner.domain.CalculationInput
import io.github.cristianyt700blip.diamondplanner.domain.CustomDailySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomWeeklySource
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleSource
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.Projection
import io.github.cristianyt700blip.diamondplanner.domain.SourceType
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate


const val CURRENT_SCHEMA_VERSION = 1
const val COMPLETE_WEEKS_MODE = "complete_weeks"
const val RESET_DAY_MODE = "reset_day"

@Serializable
data class StoredPlannerState(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val currentDiamonds: Long = 0L,
    val startDate: String,
    val targetDate: String,
    val includeStartDate: Boolean = true,
    val targetDiamonds: Long? = null,
    val weeklyMode: String = COMPLETE_WEEKS_MODE,
    val weeklyResetDay: String = "MONDAY",
    val sources: List<StoredSource> = emptyList(),
    val lastProjection: StoredProjection? = null,
)

@Serializable
data class StoredSource(
    val id: String,
    val kind: String,
    val name: String,
    val amount: Long,
    val enabled: Boolean = true,
    val date: String? = null,
    val cycleStartOffsetDays: Int? = null,
    val cycleDurationDays: Int? = null,
)

@Serializable
data class StoredProjection(
    val currentDiamonds: Long,
    val startDate: String,
    val targetDate: String,
    val effectiveEndDate: String?,
    val includeStartDate: Boolean,
    val effectiveDays: Long,
    val weeklyMode: String,
    val weeklyResetDay: String,
    val breakdown: List<StoredBreakdownLine>,
    val additionalDiamonds: Long,
    val projectedDiamonds: Long,
    val targetDiamonds: Long?,
    val remainingDiamonds: Long,
    val excessDiamonds: Long,
    val progressPercent: String?,
    val targetReached: Boolean?,
)

@Serializable
data class StoredBreakdownLine(
    val sourceId: String,
    val name: String,
    val type: String,
    val enabled: Boolean,
    val included: Boolean,
    val occurrences: Long,
    val amountPerOccurrence: Long,
    val total: Long,
    val eventDate: String? = null,
    val loginCycleStartDate: String? = null,
    val loginCycleDurationDays: Int? = null,
)

internal fun StoredSource.toDomain(): DiamondSource? {
    val parsedDate = date?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    return when (kind) {
        "daily_mission" -> DailyMissionSource(id, name, amount, enabled)
        "weekly_mission" -> WeeklyMissionSource(id, name, amount, enabled)
        "weekly_pvp" -> WeeklyPvpSource(id, name, amount, enabled)
        "login_cycle" -> LoginCycleSource(
            id,
            name,
            amount,
            cycleStartOffsetDays ?: return null,
            cycleDurationDays ?: return null,
            enabled,
        )
        "event" -> OneTimeEventSource(id, name, parsedDate ?: return null, amount, enabled)
        "custom_daily" -> CustomDailySource(id, name, amount, enabled)
        "custom_weekly" -> CustomWeeklySource(id, name, amount, enabled)
        "custom_one_time" -> CustomOneTimeSource(id, name, parsedDate ?: return null, amount, enabled)
        else -> null
    }
}

internal fun DiamondSource.toStored(): StoredSource = when (this) {
    is DailyMissionSource -> StoredSource(id, "daily_mission", name, amount, enabled)
    is WeeklyMissionSource -> StoredSource(id, "weekly_mission", name, amount, enabled)
    is WeeklyPvpSource -> StoredSource(id, "weekly_pvp", name, amount, enabled)
    is LoginCycleSource -> StoredSource(
        id,
        "login_cycle",
        name,
        amount,
        enabled,
        cycleStartOffsetDays = cycleStartOffsetDays,
        cycleDurationDays = cycleDurationDays,
    )
    is OneTimeEventSource -> StoredSource(id, "event", name, amount, enabled, date.toString())
    is CustomDailySource -> StoredSource(id, "custom_daily", name, amount, enabled)
    is CustomWeeklySource -> StoredSource(id, "custom_weekly", name, amount, enabled)
    is CustomOneTimeSource -> StoredSource(id, "custom_one_time", name, amount, enabled, date.toString())
}

internal fun StoredBreakdownLine.toDomain(): BreakdownLine? {
    val parsedType = runCatching { SourceType.valueOf(type) }.getOrNull() ?: return null
    return BreakdownLine(
        sourceId = sourceId,
        name = name,
        type = parsedType,
        enabled = enabled,
        included = included,
        occurrences = occurrences,
        amountPerOccurrence = amountPerOccurrence,
        total = total,
        eventDate = eventDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        loginCycleStartDate = loginCycleStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        loginCycleDurationDays = loginCycleDurationDays,
    )
}

internal fun BreakdownLine.toStored(): StoredBreakdownLine = StoredBreakdownLine(
    sourceId = sourceId,
    name = name,
    type = type.name,
    enabled = enabled,
    included = included,
    occurrences = occurrences,
    amountPerOccurrence = amountPerOccurrence,
    total = total,
    eventDate = eventDate?.toString(),
    loginCycleStartDate = loginCycleStartDate?.toString(),
    loginCycleDurationDays = loginCycleDurationDays,
)

internal fun StoredProjection.toDomain(): Projection? {
    val mode = weeklyModeFromStored(weeklyMode, weeklyResetDay) ?: return null
    val lines = breakdown.mapNotNull { it.toDomain() }
    if (lines.size != breakdown.size) return null
    val parsedProgress = progressPercent?.let { runCatching { BigDecimal(it) }.getOrNull() }
    return Projection(
        currentDiamonds = currentDiamonds,
        startDate = runCatching { LocalDate.parse(startDate) }.getOrNull() ?: return null,
        targetDate = runCatching { LocalDate.parse(targetDate) }.getOrNull() ?: return null,
        effectiveEndDate = effectiveEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
        includeStartDate = includeStartDate,
        effectiveDays = effectiveDays,
        weeklyCalculationMode = mode,
        breakdown = lines,
        additionalDiamonds = additionalDiamonds,
        projectedDiamonds = projectedDiamonds,
        targetDiamonds = targetDiamonds,
        remainingDiamonds = remainingDiamonds,
        excessDiamonds = excessDiamonds,
        progressPercent = parsedProgress,
        targetReached = targetReached,
    )
}

internal fun Projection.toStored(): StoredProjection {
    val mode = weeklyCalculationMode
    val resetDay = if (mode is WeeklyCalculationMode.ResetDay) mode.dayOfWeek.name else "MONDAY"
    return StoredProjection(
        currentDiamonds = currentDiamonds,
        startDate = startDate.toString(),
        targetDate = targetDate.toString(),
        effectiveEndDate = effectiveEndDate?.toString(),
        includeStartDate = includeStartDate,
        effectiveDays = effectiveDays,
        weeklyMode = if (mode is WeeklyCalculationMode.ResetDay) RESET_DAY_MODE else COMPLETE_WEEKS_MODE,
        weeklyResetDay = resetDay,
        breakdown = breakdown.map { it.toStored() },
        additionalDiamonds = additionalDiamonds,
        projectedDiamonds = projectedDiamonds,
        targetDiamonds = targetDiamonds,
        remainingDiamonds = remainingDiamonds,
        excessDiamonds = excessDiamonds,
        progressPercent = progressPercent?.toPlainString(),
        targetReached = targetReached,
    )
}

internal fun weeklyModeFromStored(mode: String, resetDay: String): WeeklyCalculationMode? = when (mode) {
    COMPLETE_WEEKS_MODE -> WeeklyCalculationMode.CompleteWeeks
    RESET_DAY_MODE -> runCatching { WeeklyCalculationMode.ResetDay(DayOfWeek.valueOf(resetDay)) }.getOrNull()
    else -> null
}

