package io.github.cristianyt700blip.diamondplanner.data

import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventSource
import io.github.cristianyt700blip.diamondplanner.domain.BreakdownLine
import io.github.cristianyt700blip.diamondplanner.domain.CustomDailySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomWeeklySource
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.EventCategory
import io.github.cristianyt700blip.diamondplanner.domain.KnighthoodLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginRewardSource
import io.github.cristianyt700blip.diamondplanner.domain.migrateLoginRewards
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.Projection
import io.github.cristianyt700blip.diamondplanner.domain.RecurrenceType
import io.github.cristianyt700blip.diamondplanner.domain.RewardRule
import io.github.cristianyt700blip.diamondplanner.domain.SourceIcon
import io.github.cristianyt700blip.diamondplanner.domain.SourceType
import io.github.cristianyt700blip.diamondplanner.domain.SpecialLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.UpcomingReward
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.serialization.Serializable

const val CURRENT_SCHEMA_VERSION = 2
const val COMPLETE_WEEKS_MODE = "complete_weeks"
const val RESET_DAY_MODE = "reset_day"
const val SYSTEM_LANGUAGE = "system"
const val SPANISH_LANGUAGE = "es"
const val ENGLISH_LANGUAGE = "en"

@Serializable
data class StoredPlannerState(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val currentDiamonds: Long = 0L,
    val startDate: String,
    val targetDate: String,
    val includeStartDate: Boolean = true,
    val targetDiamonds: Long? = null,
    val weeklyMode: String = RESET_DAY_MODE,
    val weeklyResetDay: String = "MONDAY",
    val sources: List<StoredSource> = emptyList(),
    val lastProjection: StoredProjection? = null,
    val language: String = SYSTEM_LANGUAGE,
    val themeMode: String = "SYSTEM",
    val tutorialCompleted: Boolean = false,
    val tutorialStep: Int = 0,
    val currentUpdatedAt: String? = null,
)

@Serializable
data class StoredSource(
    val id: String,
    val kind: String,
    val name: String = "",
    val amount: Long = 0L,
    val enabled: Boolean = true,
    val date: String? = null,
    val endDate: String? = null,
    val cycleStartOffsetDays: Int? = null,
    val cycleDurationDays: Int? = null,
    val repeats: Boolean? = null,
    val rewards: List<StoredRewardRule> = emptyList(),
    val recurrence: String? = null,
    val everyNDays: Int? = null,
    val deliveryTime: String? = null,
    val selectedWeekdays: List<String> = emptyList(),
    val exactDates: List<String> = emptyList(),
    val startDateTime: String? = null,
    val endDateTime: String? = null,
    val zoneId: String? = null,
    val description: String = "",
    val category: String? = null,
    val note: String = "",
    val includeInCalculation: Boolean = true,
    val icon: String? = null,
    val colorArgb: Long? = null,
    val notes: String = "",
)

@Serializable
data class StoredRewardRule(val id: String, val amount: Long, val dayOfCycle: Int? = null, val date: String? = null)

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
    val averagePerDay: String? = null,
    val daysRemaining: Long = 0L,
    val categoryTotals: Map<String, Long> = emptyMap(),
    val upcomingRewards: List<StoredUpcomingReward> = emptyList(),
    val estimatedDaysToTarget: Long? = null,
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
    val category: String = "OTHER",
    val nextRewardDates: List<String> = emptyList(),
)

@Serializable
data class StoredUpcomingReward(
    val sourceId: String,
    val name: String,
    val amount: Long,
    val dateTime: String,
    val category: String,
    val icon: String,
)

private fun canonicalId(raw: String): String = when (raw) {
    "daily-missions" -> "daily_missions"
    "weekly-missions" -> "weekly_missions"
    "weekly-pvp" -> "weekly_pvp"
    "login-cycle" -> "legacy_login_cycle"
    else -> raw
}

private fun canonicalName(id: String, stored: String): String = when (id) {
    "daily_missions", "weekly_missions", "knighthood_login", "standard_login_reward",
    "special_login", "weekly_pvp" -> ""
    else -> stored
}

private fun parseDate(value: String?): LocalDate? = value?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
private fun parseDateTime(value: String?): LocalDateTime? = value?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }
private fun parseTime(value: String?): LocalTime = value?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: LocalTime.MIDNIGHT
private fun parseEnum(value: String?, fallback: RecurrenceType): RecurrenceType = value?.let { runCatching { RecurrenceType.valueOf(it) }.getOrNull() } ?: fallback
private fun parseCategory(value: String?): EventCategory = value?.let { runCatching { EventCategory.valueOf(it) }.getOrNull() } ?: EventCategory.OTHER
private fun parseIcon(value: String?): SourceIcon = value?.let { runCatching { SourceIcon.valueOf(it) }.getOrNull() } ?: SourceIcon.EVENT

internal fun StoredRewardRule.toDomain(): RewardRule = RewardRule(id, amount, dayOfCycle, parseDate(date))
internal fun RewardRule.toStored(): StoredRewardRule = StoredRewardRule(id, amount, dayOfCycle, date?.toString())

internal fun StoredSource.toDomain(fallbackStart: LocalDate = LocalDate.now()): DiamondSource? {
    val id = canonicalId(this.id)
    val name = canonicalName(id, this.name)
    val date = parseDate(this.date)
    val endDate = parseDate(this.endDate)
    val rules = rewards.map { it.toDomain() }
    val weekdays = selectedWeekdays.mapNotNull { runCatching { DayOfWeek.valueOf(it) }.getOrNull() }.toSet()
    val exactDates = exactDates.mapNotNull { parseDate(it) }
    val recurrence = parseEnum(recurrence, RecurrenceType.ONCE)
    val time = parseTime(deliveryTime)
    return when (kind) {
        "daily_mission" -> DailyMissionSource(id, name, amount, enabled)
        "weekly_mission" -> WeeklyMissionSource(id, name, amount, enabled)
        "knighthood_login" -> KnighthoodLoginSource(id, name, amount, enabled)
        "weekly_pvp" -> WeeklyPvpSource(id, name, amount, enabled)
        "login_reward" -> LoginRewardSource(id, name, amount, date ?: fallbackStart, endDate, repeats ?: true, cycleDurationDays ?: 14, migrateLoginRewards(rules), enabled)
        "login_cycle" -> LoginCycleSource(id, name, amount, cycleStartOffsetDays ?: 0, cycleDurationDays ?: 7, enabled)
        "special_login" -> SpecialLoginSource(id, name, amount, date ?: fallbackStart, endDate, recurrence, everyNDays ?: 1, time, weekdays, exactDates, rules, enabled, includeInCalculation)
        "event" -> OneTimeEventSource(id, name, date ?: return null, amount, enabled, endDate, parseCategory(category), note, includeInCalculation, parseIcon(icon))
        "custom_daily" -> CustomDailySource(id, name, amount, enabled)
        "custom_weekly" -> CustomWeeklySource(id, name, amount, enabled)
        "custom_one_time" -> CustomOneTimeSource(id, name, date ?: return null, amount, enabled)
        "advanced_event" -> AdvancedEventSource(id, name, description, parseCategory(category), amount, parseDateTime(startDateTime) ?: return null, parseDateTime(endDateTime), zoneId ?: ZoneId.systemDefault().id, recurrence, everyNDays ?: 1, time, weekdays, exactDates, rules, enabled, includeInCalculation, parseIcon(icon), colorArgb, notes)
        else -> null
    }
}

internal fun DiamondSource.toStored(): StoredSource = when (this) {
    is DailyMissionSource -> StoredSource(id, "daily_mission", name, amount, enabled)
    is WeeklyMissionSource -> StoredSource(id, "weekly_mission", name, amount, enabled)
    is KnighthoodLoginSource -> StoredSource(id, "knighthood_login", name, amount, enabled)
    is WeeklyPvpSource -> StoredSource(id, "weekly_pvp", name, amount, enabled)
    is LoginCycleSource -> StoredSource(id, "login_cycle", name, amount, enabled, cycleStartOffsetDays = cycleStartOffsetDays, cycleDurationDays = cycleDurationDays)
    is LoginRewardSource -> StoredSource(id, "login_reward", name, amount, enabled, date = startDate.toString(), endDate = endDate?.toString(), repeats = repeats, cycleDurationDays = cycleDurationDays, rewards = rewards.map { it.toStored() })
    is SpecialLoginSource -> StoredSource(id, "special_login", name, amount, enabled, date = startDate.toString(), endDate = endDate?.toString(), rewards = rewards.map { it.toStored() }, recurrence = recurrence.name, everyNDays = everyNDays, deliveryTime = deliveryTime.toString(), selectedWeekdays = selectedWeekdays.map { it.name }, exactDates = exactDates.map { it.toString() }, includeInCalculation = includeInCalculation)
    is OneTimeEventSource -> StoredSource(id, "event", name, amount, enabled, date = date.toString(), endDate = endDate?.toString(), category = category.name, note = note, includeInCalculation = includeInCalculation, icon = icon.name)
    is CustomDailySource -> StoredSource(id, "custom_daily", name, amount, enabled)
    is CustomWeeklySource -> StoredSource(id, "custom_weekly", name, amount, enabled)
    is CustomOneTimeSource -> StoredSource(id, "custom_one_time", name, amount, enabled, date = date.toString())
    is AdvancedEventSource -> StoredSource(id, "advanced_event", name, amount, enabled, startDateTime = startDateTime.toString(), endDateTime = endDateTime?.toString(), zoneId = zoneId, recurrence = recurrence.name, everyNDays = everyNDays, deliveryTime = deliveryTime.toString(), selectedWeekdays = selectedWeekdays.map { it.name }, exactDates = exactDates.map { it.toString() }, rewards = rewards.map { it.toStored() }, description = description, category = category.name, includeInCalculation = includeInCalculation, icon = icon.name, colorArgb = colorArgb, notes = notes)
}

internal fun BreakdownLine.toStored(): StoredBreakdownLine = StoredBreakdownLine(
    sourceId, name, type.name, enabled, included, occurrences, amountPerOccurrence, total,
    eventDate?.toString(), loginCycleStartDate?.toString(), loginCycleDurationDays, category.name,
    nextRewardDates.map { it.toString() },
)

internal fun StoredBreakdownLine.toDomain(): BreakdownLine? = BreakdownLine(
    sourceId, name, SourceType.valueOf(type), enabled, included, occurrences, amountPerOccurrence, total,
    eventDate?.let { parseDate(it) }, loginCycleStartDate?.let { parseDate(it) }, loginCycleDurationDays,
    parseCategory(category), nextRewardDates.mapNotNull { runCatching { LocalDateTime.parse(it) }.getOrNull() },
)

internal fun Projection.toStored(): StoredProjection {
    val mode = weeklyCalculationMode
    return StoredProjection(
        currentDiamonds, startDate.toString(), targetDate.toString(), effectiveEndDate?.toString(), includeStartDate,
        effectiveDays, if (mode is WeeklyCalculationMode.ResetDay) RESET_DAY_MODE else COMPLETE_WEEKS_MODE,
        (mode as? WeeklyCalculationMode.ResetDay)?.dayOfWeek?.name ?: "MONDAY", breakdown.map { it.toStored() },
        additionalDiamonds, projectedDiamonds, targetDiamonds, remainingDiamonds, excessDiamonds,
        progressPercent?.toPlainString(), targetReached, averagePerDay?.toPlainString(), daysRemaining,
        categoryTotals.mapKeys { it.key.name }, upcomingRewards.map { it.toStored() }, estimatedDaysToTarget,
    )
}

internal fun StoredProjection.toDomain(): Projection? {
    val mode = weeklyModeFromStored(weeklyMode, weeklyResetDay) ?: return null
    val lines = breakdown.map { it.toDomain() }
    if (lines.any { it == null }) return null
    return Projection(
        currentDiamonds, LocalDate.parse(startDate), LocalDate.parse(targetDate), effectiveEndDate?.let { LocalDate.parse(it) },
        includeStartDate, effectiveDays, mode, lines.filterNotNull(), additionalDiamonds, projectedDiamonds,
        targetDiamonds, remainingDiamonds, excessDiamonds, progressPercent?.let { BigDecimal(it) }, targetReached,
        averagePerDay?.let { BigDecimal(it) }, daysRemaining,
        categoryTotals.mapNotNull { (key, value) -> runCatching { EventCategory.valueOf(key) to value }.getOrNull() }.toMap(),
        upcomingRewards.mapNotNull { it.toDomain() }, estimatedDaysToTarget,
    )
}

internal fun UpcomingReward.toStored(): StoredUpcomingReward = StoredUpcomingReward(sourceId, name, amount, dateTime.toString(), category.name, icon.name)
internal fun StoredUpcomingReward.toDomain(): UpcomingReward? = runCatching {
    UpcomingReward(sourceId, name, amount, LocalDateTime.parse(dateTime), EventCategory.valueOf(category), SourceIcon.valueOf(icon))
}.getOrNull()

internal fun weeklyModeFromStored(mode: String, resetDay: String): WeeklyCalculationMode? = when (mode) {
    COMPLETE_WEEKS_MODE -> WeeklyCalculationMode.CompleteWeeks
    RESET_DAY_MODE -> runCatching { WeeklyCalculationMode.ResetDay(DayOfWeek.valueOf(resetDay)) }.getOrNull()
    else -> null
}
