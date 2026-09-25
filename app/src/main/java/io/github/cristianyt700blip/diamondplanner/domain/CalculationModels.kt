package io.github.cristianyt700blip.diamondplanner.domain

import java.math.BigDecimal
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

data class RewardRule(val id: String, val amount: Long, val dayOfCycle: Int? = null, val date: LocalDate? = null)
enum class RecurrenceType { ONCE, DAILY, EVERY_N_DAYS, WEEKLY, SELECTED_WEEKDAYS, EXACT_DATES }
enum class EventCategory { CHAOS_PVP, HERO_ARENA, FINAL_BOSS, LOGIN_EVENT, STORY, OTHER, CUSTOM }
enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class SourceIcon { DAILY, WEEKLY, SHIELD, LOGIN, SPECIAL, TROPHY, EVENT, CUSTOM, DIAMOND }
enum class EventStatus { UPCOMING, ACTIVE, FINISHED, DISABLED }

sealed interface DiamondSource {
    val id: String
    val name: String
    val amount: Long
    val enabled: Boolean
    val includeInCalculation: Boolean get() = true
}

data class DailyMissionSource(override val id: String, override val name: String = "", override val amount: Long = 4L, override val enabled: Boolean = true) : DiamondSource
data class WeeklyMissionSource(override val id: String, override val name: String = "", override val amount: Long = 4L, override val enabled: Boolean = true) : DiamondSource
data class KnighthoodLoginSource(override val id: String, override val name: String = "", override val amount: Long = 1L, override val enabled: Boolean = true) : DiamondSource
data class WeeklyPvpSource(override val id: String, override val name: String = "", override val amount: Long = 0L, override val enabled: Boolean = false) : DiamondSource
data class LoginCycleSource(override val id: String, override val name: String = "", override val amount: Long, val cycleStartOffsetDays: Int, val cycleDurationDays: Int, override val enabled: Boolean = true) : DiamondSource

data class LoginRewardSource(
    override val id: String,
    override val name: String = "",
    override val amount: Long = 20L,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val repeats: Boolean = true,
    val cycleDurationDays: Int = 14,
    val rewards: List<RewardRule> = defaultLoginRewards(),
    override val enabled: Boolean = false,
) : DiamondSource {
    fun totalConfiguredAmount(): Long = rewards.fold(0L) { total, reward ->
        Math.addExact(total, reward.amount)
    }
}

data class SpecialLoginSource(
    override val id: String,
    override val name: String = "",
    override val amount: Long = 0L,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val recurrence: RecurrenceType = RecurrenceType.ONCE,
    val everyNDays: Int = 1,
    val deliveryTime: LocalTime = LocalTime.MIDNIGHT,
    val selectedWeekdays: Set<DayOfWeek> = emptySet(),
    val exactDates: List<LocalDate> = emptyList(),
    val rewards: List<RewardRule> = emptyList(),
    override val enabled: Boolean = false,
    override val includeInCalculation: Boolean = true,
) : DiamondSource

data class OneTimeEventSource(
    override val id: String,
    override val name: String = "",
    val date: LocalDate,
    override val amount: Long = 0L,
    override val enabled: Boolean = true,
    val endDate: LocalDate? = null,
    val category: EventCategory = EventCategory.OTHER,
    val note: String = "",
    override val includeInCalculation: Boolean = true,
    val icon: SourceIcon = SourceIcon.EVENT,
) : DiamondSource

data class CustomDailySource(override val id: String, override val name: String, override val amount: Long = 0L, override val enabled: Boolean = true) : DiamondSource
data class CustomWeeklySource(override val id: String, override val name: String, override val amount: Long = 0L, override val enabled: Boolean = true) : DiamondSource
data class CustomOneTimeSource(override val id: String, override val name: String, val date: LocalDate, override val amount: Long = 0L, override val enabled: Boolean = true) : DiamondSource

data class AdvancedEventSource(
    override val id: String,
    override val name: String,
    val description: String = "",
    val category: EventCategory = EventCategory.CUSTOM,
    override val amount: Long = 0L,
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime? = null,
    val zoneId: String = ZoneId.systemDefault().id,
    val recurrence: RecurrenceType = RecurrenceType.ONCE,
    val everyNDays: Int = 1,
    val deliveryTime: LocalTime = LocalTime.MIDNIGHT,
    val selectedWeekdays: Set<DayOfWeek> = emptySet(),
    val exactDates: List<LocalDate> = emptyList(),
    val rewards: List<RewardRule> = emptyList(),
    override val enabled: Boolean = true,
    override val includeInCalculation: Boolean = true,
    val icon: SourceIcon = SourceIcon.EVENT,
    val colorArgb: Long? = null,
    val notes: String = "",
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
    val weeklyCalculationMode: WeeklyCalculationMode = WeeklyCalculationMode.ResetDay(DayOfWeek.MONDAY),
    val zoneId: String = ZoneId.systemDefault().id,
    val currentUpdatedAt: Instant? = null,
)

enum class SourceType { DAILY_MISSION, WEEKLY_MISSION, KNIGHTHOOD_LOGIN, WEEKLY_PVP, LOGIN_REWARD, LOGIN_CYCLE, SPECIAL_LOGIN, EVENT, ADVANCED_EVENT, CUSTOM_DAILY, CUSTOM_WEEKLY, CUSTOM_ONE_TIME }
data class BreakdownLine(val sourceId: String, val name: String, val type: SourceType, val enabled: Boolean, val included: Boolean, val occurrences: Long, val amountPerOccurrence: Long, val total: Long, val eventDate: LocalDate? = null, val loginCycleStartDate: LocalDate? = null, val loginCycleDurationDays: Int? = null, val category: EventCategory = EventCategory.OTHER, val nextRewardDates: List<LocalDateTime> = emptyList())
data class UpcomingReward(val sourceId: String, val name: String, val amount: Long, val dateTime: LocalDateTime, val category: EventCategory, val icon: SourceIcon)
data class Projection(val currentDiamonds: Long, val startDate: LocalDate, val targetDate: LocalDate, val effectiveEndDate: LocalDate?, val includeStartDate: Boolean, val effectiveDays: Long, val weeklyCalculationMode: WeeklyCalculationMode, val breakdown: List<BreakdownLine>, val additionalDiamonds: Long, val projectedDiamonds: Long, val targetDiamonds: Long?, val remainingDiamonds: Long, val excessDiamonds: Long, val progressPercent: BigDecimal?, val targetReached: Boolean?, val averagePerDay: BigDecimal? = null, val daysRemaining: Long = 0L, val categoryTotals: Map<EventCategory, Long> = emptyMap(), val upcomingRewards: List<UpcomingReward> = emptyList())
enum class CalculationErrorCode { INVALID_DATE_RANGE, NEGATIVE_CURRENT_DIAMONDS, NEGATIVE_TARGET_DIAMONDS, NEGATIVE_AMOUNT, DUPLICATE_SOURCE_ID, INVALID_SOURCE_ID, INVALID_LOGIN_CYCLE, INVALID_EVENT, OVERFLOW, INVALID_INPUT }
data class CalculationError(val code: CalculationErrorCode, val message: String = "", val sourceId: String? = null)
sealed interface CalculationResult { data class Success(val projection: Projection) : CalculationResult; data class Failure(val error: CalculationError) : CalculationResult }

fun defaultLoginRewards(): List<RewardRule> = listOf(RewardRule("login_day_2", 5L, 2), RewardRule("login_day_5", 5L, 5), RewardRule("login_day_8", 5L, 8), RewardRule("login_day_11", 5L, 11))
fun DiamondSource.category(): EventCategory = when (this) { is OneTimeEventSource -> category; is AdvancedEventSource -> category; is WeeklyPvpSource -> EventCategory.CHAOS_PVP; is LoginRewardSource, is SpecialLoginSource, is LoginCycleSource -> EventCategory.LOGIN_EVENT; is CustomDailySource, is CustomWeeklySource, is CustomOneTimeSource -> EventCategory.CUSTOM; else -> EventCategory.OTHER }
fun DiamondSource.icon(): SourceIcon = when (this) { is DailyMissionSource -> SourceIcon.DAILY; is WeeklyMissionSource -> SourceIcon.WEEKLY; is KnighthoodLoginSource -> SourceIcon.SHIELD; is WeeklyPvpSource -> SourceIcon.TROPHY; is LoginRewardSource -> SourceIcon.LOGIN; is SpecialLoginSource -> SourceIcon.SPECIAL; is OneTimeEventSource -> icon; is AdvancedEventSource -> icon; is CustomDailySource, is CustomWeeklySource, is CustomOneTimeSource -> SourceIcon.CUSTOM; is LoginCycleSource -> SourceIcon.LOGIN }
