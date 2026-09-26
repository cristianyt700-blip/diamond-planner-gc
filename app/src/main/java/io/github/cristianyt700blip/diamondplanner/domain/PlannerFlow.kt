package io.github.cristianyt700blip.diamondplanner.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * Pure logic of the guided configuration flow.
 *
 * Everything here is free of Android and Compose types so the flow rules (step validation, result
 * explanation, upcoming rewards and the breakdown wording) can be verified by plain unit tests.
 */

/** The five steps of the guided flow, in the order the player walks through them. */
enum class FlowStep(val number: Int) {
    DIAMONDS(1),
    PERMANENT_SOURCES(2),
    TEMPORARY_EVENTS(3),
    REVIEW(4),
    RESULT(5),
    ;

    companion object {
        val FIRST: FlowStep = DIAMONDS
        val LAST: FlowStep = RESULT

        /** Unknown numbers fall back to the first step, so a restored value can never break the flow. */
        fun fromNumber(value: Int): FlowStep = entries.firstOrNull { it.number == value } ?: FIRST
    }
}

/** Values suggested the first time a source or an event is seen. Never applied over stored data. */
object PlannerDefaults {
    const val DAILY_MISSION_AMOUNT: Long = 4L
    const val WEEKLY_MISSION_AMOUNT: Long = 4L
    const val KNIGHTHOOD_LOGIN_AMOUNT: Long = 1L

    /** Regular PvP is a permanent source, so it ships enabled with its own reward. */
    const val PVP_NORMAL_AMOUNT: Long = 50L

    const val LION_DEFENSE_AMOUNT: Long = 40L
    const val CHAOS_PVP_AMOUNT: Long = 0L
    const val FINAL_BOSS_AMOUNT: Long = 35L
    const val UNDERGROUND_LABYRINTH_AMOUNT: Long = 40L
    const val HERO_ARENA_AMOUNT: Long = 0L

    const val LOGIN_CYCLE_DAYS: Int = 14

    /**
     * Suggested reward for a temporary event. The value only pre-fills an editable field: the player
     * confirms it before anything is stored, and a value of zero simply stays an editable blank.
     */
    fun suggestedEventAmount(id: EventTemplateId): Long = when (id) {
        EventTemplateId.LION_DEFENSE -> LION_DEFENSE_AMOUNT
        EventTemplateId.CHAOS_PVP -> CHAOS_PVP_AMOUNT
        EventTemplateId.HERO_ARENA -> HERO_ARENA_AMOUNT
        EventTemplateId.FINAL_BOSS -> FINAL_BOSS_AMOUNT
        EventTemplateId.UNDERGROUND_LABYRINTH -> UNDERGROUND_LABYRINTH_AMOUNT
    }
}

// ---------------------------------------------------------------------------
// Step 1: "Tus diamantes"
// ---------------------------------------------------------------------------

enum class DiamondFieldError {
    CURRENT_NOT_A_NUMBER,
    CURRENT_NEGATIVE,
    GOAL_REQUIRED,
    GOAL_NOT_A_NUMBER,
    GOAL_NOT_POSITIVE,
    TARGET_DATE_REQUIRED,
    TARGET_DATE_IN_PAST,
    TARGET_DATE_BEFORE_START,
}

/** Validation of step 1. A null field means that field is valid. */
data class DiamondStepErrors(
    val current: DiamondFieldError? = null,
    val goal: DiamondFieldError? = null,
    val targetDate: DiamondFieldError? = null,
) {
    val hasAny: Boolean get() = current != null || goal != null || targetDate != null
}

/**
 * Step 1 rules: the balance is a whole number of zero or more, the goal is a whole number greater
 * than zero, and the target date is today or later and never before the start of the period.
 */
fun validateDiamondStep(
    currentDiamondsText: String,
    goalDiamondsText: String,
    targetDate: LocalDate?,
    startDate: LocalDate,
    today: LocalDate,
): DiamondStepErrors {
    val current = when {
        currentDiamondsText.isBlank() -> DiamondFieldError.CURRENT_NOT_A_NUMBER
        else -> {
            val value = currentDiamondsText.trim().toLongOrNull()
            when {
                value == null -> DiamondFieldError.CURRENT_NOT_A_NUMBER
                value < 0L -> DiamondFieldError.CURRENT_NEGATIVE
                else -> null
            }
        }
    }

    val goal = when {
        goalDiamondsText.isBlank() -> DiamondFieldError.GOAL_REQUIRED
        else -> {
            val value = goalDiamondsText.trim().toLongOrNull()
            when {
                value == null -> DiamondFieldError.GOAL_NOT_A_NUMBER
                value <= 0L -> DiamondFieldError.GOAL_NOT_POSITIVE
                else -> null
            }
        }
    }

    val date = when {
        targetDate == null -> DiamondFieldError.TARGET_DATE_REQUIRED
        targetDate.isBefore(today) -> DiamondFieldError.TARGET_DATE_IN_PAST
        targetDate.isBefore(startDate) -> DiamondFieldError.TARGET_DATE_BEFORE_START
        else -> null
    }

    return DiamondStepErrors(current, goal, date)
}

// ---------------------------------------------------------------------------
// Which sources belong to which step
// ---------------------------------------------------------------------------

/**
 * Step 2 shows the permanent sources and step 3 the temporary ones.
 *
 * The regular PvP is a permanent source: it is a repeatable income, never a dated event, so it must
 * never be listed as a temporary event.
 *
 * Every recurring source belongs here, including the login reward cycle, the special login and the
 * legacy login cycle. They are repeatable incomes just like the daily missions, and a source that
 * is in neither bucket would silently disappear from steps 2, 4 and 5.
 */
fun isPermanentSource(source: DiamondSource): Boolean = when (source) {
    is DailyMissionSource, is WeeklyMissionSource, is KnighthoodLoginSource, is WeeklyPvpSource -> true
    is CustomDailySource, is CustomWeeklySource -> true
    is LoginCycleSource, is LoginRewardSource, is SpecialLoginSource -> true
    is OneTimeEventSource, is AdvancedEventSource, is CustomOneTimeSource -> false
}

/**
 * A dated or scheduled reward the player created from the events tab.
 *
 * Only the three event types qualify, so no permanent source is ever reclassified as an event and
 * the two lists can never show the same entry twice.
 */
fun isTemporaryEvent(source: DiamondSource): Boolean = when (source) {
    is OneTimeEventSource, is AdvancedEventSource, is CustomOneTimeSource -> true
    else -> false
}

fun List<DiamondSource>.permanentSources(): List<DiamondSource> = filter(::isPermanentSource)
fun List<DiamondSource>.temporaryEvents(): List<DiamondSource> = filter(::isTemporaryEvent)

/**
 * The sources a source is allowed to hide from the review without being switched off, such as a
 * custom source the player never gave a reward to.
 */
fun DiamondSource.isValidForCalculation(): Boolean = when (this) {
    is LoginRewardSource -> cycleDurationDays > 0 && rewards.isNotEmpty() && rewards.all { it.dayOfCycle != null && it.dayOfCycle in 1..cycleDurationDays }
    is SpecialLoginSource -> effectiveRewardAmount() > 0L
    is DailyMissionSource, is WeeklyMissionSource, is KnighthoodLoginSource, is WeeklyPvpSource,
    is LoginCycleSource, is OneTimeEventSource, is AdvancedEventSource,
    is CustomDailySource, is CustomWeeklySource, is CustomOneTimeSource,
    -> true
}

/** The reward a special login really pays: the sum of its rules, or its plain amount. */
fun SpecialLoginSource.effectiveRewardAmount(): Long =
    if (rewards.isEmpty()) amount else rewards.sumOf { it.amount }

/** A source is either a permanent source or a temporary event, never both and never neither. */
fun DiamondSource.isClassified(): Boolean = isPermanentSource(this) || isTemporaryEvent(this)

/** Steps 4 and 5 never mention a source or an event the player switched off. */
fun List<DiamondSource>.enabledOnly(): List<DiamondSource> = filter { it.enabled && it.includeInCalculation }

/**
 * The amount step 4 prints next to a source.
 *
 * The login reward stores the sum of its cycle days in `amount`, but the cycle can be edited from
 * the sources tab without that field being rewritten, so the total is always recomputed from the
 * days themselves. Every other source simply shows its own amount.
 */
fun DiamondSource.reviewAmount(): Long = when (this) {
    is LoginRewardSource -> totalConfiguredAmount()
    is SpecialLoginSource -> effectiveRewardAmount()
    else -> amount
}

/**
 * The complete list step 4 reviews: every enabled source, split into permanent sources and events.
 *
 * It is derived from the live view model state, so an edit made in the sources tab is already
 * reflected here. The two lists are disjoint by construction, because [isPermanentSource] and
 * [isTemporaryEvent] never accept the same type.
 */
fun List<DiamondSource>.reviewSources(): List<DiamondSource> = enabledOnly().permanentSources()

fun List<DiamondSource>.reviewEvents(): List<DiamondSource> = enabledOnly().temporaryEvents()

/**
 * Enabled sources that cannot take part in the calculation as they are.
 *
 * Step 4 lists them anyway, with a message pointing at the sources tab, because a source the player
 * switched on must never look like it was silently dropped.
 */
fun List<DiamondSource>.incompleteReviewSources(): List<DiamondSource> =
    enabledOnly().filter { !it.isValidForCalculation() }

// ---------------------------------------------------------------------------
// Step 5: explaining the result
// ---------------------------------------------------------------------------

/**
 * The result rewritten as five separate facts, so the player never has to guess what
 * "Total estimado" is made of.
 */
data class ResultExplanation(
    val currentBalance: Long,
    val additionalDiamonds: Long,
    val totalEstimated: Long,
    val goalDiamonds: Long?,
    val missingDiamonds: Long,
    val surplusDiamonds: Long,
    val goalReached: Boolean?,
    val extraDaysNeeded: Long?,
    val targetDate: LocalDate,
    val periodDays: Long,
)

/**
 * Builds the explanation from the projection.
 *
 * `totalEstimated` is always the balance plus the gains of the period, which is exactly how the
 * engine computes the projected amount, so the three cards can never disagree.
 */
fun Projection.explain(): ResultExplanation = ResultExplanation(
    currentBalance = currentDiamonds,
    additionalDiamonds = additionalDiamonds,
    totalEstimated = projectedDiamonds,
    goalDiamonds = targetDiamonds,
    missingDiamonds = remainingDiamonds,
    surplusDiamonds = excessDiamonds,
    goalReached = targetReached,
    extraDaysNeeded = estimatedDaysToTarget,
    targetDate = targetDate,
    periodDays = effectiveDays,
)

// ---------------------------------------------------------------------------
// Upcoming rewards
// ---------------------------------------------------------------------------

/**
 * One row of "Próximas recompensas". The clock is kept only when it carries information, so the
 * list never repeats "12:00 a. m." for rewards delivered at midnight.
 */
data class UpcomingRewardEntry(
    val sourceId: String,
    val name: String,
    val amount: Long,
    val date: LocalDate,
    val time: LocalTime,
    val category: EventCategory,
    val icon: SourceIcon,
) {
    /** Midnight is an implementation detail, not something worth printing on every row. */
    val showsTime: Boolean get() = time != LocalTime.MIDNIGHT
}

data class UpcomingRewardGroup(val date: LocalDate, val entries: List<UpcomingRewardEntry>)

/**
 * Groups the rewards by day, sorted chronologically, dropping anything worth zero diamonds.
 *
 * A reward of 0 is never worth an "upcoming" entry, and grouping by day lets the UI draw a
 * separator between the days instead of repeating the same date on every row.
 */
fun upcomingRewardGroups(
    upcoming: List<UpcomingReward>,
    minimumAmount: Long = 1L,
): List<UpcomingRewardGroup> = upcoming
    .filter { it.amount >= minimumAmount }
    .sortedWith(compareBy({ it.dateTime }, { it.name }))
    .map {
        UpcomingRewardEntry(
            sourceId = it.sourceId,
            name = it.name,
            amount = it.amount,
            date = it.dateTime.toLocalDate(),
            time = it.dateTime.toLocalTime(),
            category = it.category,
            icon = it.icon,
        )
    }
    .groupBy { it.date }
    .map { (date, entries) -> UpcomingRewardGroup(date, entries) }

// ---------------------------------------------------------------------------
// Breakdown
// ---------------------------------------------------------------------------

/** "1 vez" and "N veces" are different words, so the count decides which one is used. */
enum class OccurrenceForm { ONE, MANY }

fun occurrenceForm(count: Long): OccurrenceForm = if (count == 1L) OccurrenceForm.ONE else OccurrenceForm.MANY

/** Joins a count and its wording without ever gluing the number to another word. */
fun occurrenceText(count: Long, one: String, many: String): String =
    if (occurrenceForm(count) == OccurrenceForm.ONE) "1 $one" else "$count $many"

/** One breakdown line, already split into the columns the UI prints on separate rows. */
data class BreakdownRow(
    val sourceId: String,
    val name: String,
    val occurrences: Long,
    val amountPerOccurrence: Long,
    val total: Long,
    val form: OccurrenceForm,
    val eventDate: LocalDate?,
)

/**
 * Lines worth showing.
 *
 * A line that never happens ("0 ocurrencias · +0") explains nothing, and a disabled source is not
 * part of the estimated gains, so both are left out. The remainder always sums up to
 * `Projection.additionalDiamonds`, which is why the header says the breakdown is part of the gains.
 */
fun Projection.breakdownRows(): List<BreakdownRow> = breakdown
    .filter { it.included && it.occurrences > 0L && it.total > 0L }
    .sortedByDescending { it.total }
    .map {
        BreakdownRow(
            sourceId = it.sourceId,
            name = it.name,
            occurrences = it.occurrences,
            amountPerOccurrence = it.amountPerOccurrence,
            total = it.total,
            form = occurrenceForm(it.occurrences),
            eventDate = it.eventDate,
        )
    }

// ---------------------------------------------------------------------------
// Login reward cycle editor
// ---------------------------------------------------------------------------

/** One editable cycle day: the day number the player typed and the amount typed next to it. */
data class LoginCycleDayInput(val day: Int, val amountText: String)

/** The whole "Recompensa de acceso" editor: cycle length, repetition, and the days that pay out. */
data class LoginCycleInput(
    val durationText: String,
    val repeats: Boolean,
    val days: List<LoginCycleDayInput>,
) {
    val duration: Int? get() = durationText.trim().toIntOrNull()

    /** Diamonds granted by one full cycle, ignoring what the player is currently typing. */
    fun totalPerCycle(): Long = days.sumOf { it.amountText.trim().toLongOrNull() ?: 0L }
}

enum class LoginCycleError {
    DURATION_REQUIRED,
    DURATION_NOT_A_NUMBER,
    DURATION_TOO_SMALL,
    DUPLICATE_DAY,
    DAY_OUTSIDE_CYCLE,
    AMOUNT_REQUIRED,
    AMOUNT_NOT_A_NUMBER,
    AMOUNT_NEGATIVE,
}

data class LoginCycleErrors(
    val duration: LoginCycleError? = null,
    val dayErrors: Map<Int, LoginCycleError> = emptyMap(),
) {
    val hasAny: Boolean get() = duration != null || dayErrors.isNotEmpty()
}

/**
 * A day is only valid once, and only while it still fits inside the cycle; a reward is valid from
 * zero upwards. A day outside the cycle is only reported when the duration itself is already valid,
 * otherwise the player would see two errors for a single mistake.
 */
fun validateLoginCycle(input: LoginCycleInput): LoginCycleErrors {
    val duration = input.durationText.trim().toIntOrNull()
    val durationError = when {
        input.durationText.isBlank() -> LoginCycleError.DURATION_REQUIRED
        duration == null -> LoginCycleError.DURATION_NOT_A_NUMBER
        duration < 1 -> LoginCycleError.DURATION_TOO_SMALL
        else -> null
    }

    val seen = mutableSetOf<Int>()
    val dayErrors = mutableMapOf<Int, LoginCycleError>()
    input.days.forEach { entry ->
        val amount = entry.amountText.trim().toLongOrNull()
        val error = when {
            !seen.add(entry.day) -> LoginCycleError.DUPLICATE_DAY
            durationError == null && duration != null && (entry.day < 1 || entry.day > duration) ->
                LoginCycleError.DAY_OUTSIDE_CYCLE
            entry.amountText.isBlank() -> LoginCycleError.AMOUNT_REQUIRED
            amount == null -> LoginCycleError.AMOUNT_NOT_A_NUMBER
            amount < 0L -> LoginCycleError.AMOUNT_NEGATIVE
            else -> null
        }
        if (error != null) dayErrors[entry.day] = error
    }

    return LoginCycleErrors(durationError, dayErrors)
}

/** The initial editor content: days 2, 6, 9 and 13 with 5 diamonds, in a 14 day cycle. */
fun defaultLoginCycleInput(): LoginCycleInput = LoginCycleInput(
    durationText = PlannerDefaults.LOGIN_CYCLE_DAYS.toString(),
    repeats = true,
    days = defaultLoginRewards().map { LoginCycleDayInput(it.dayOfCycle ?: 0, it.amount.toString()) },
)

/**
 * Loads a stored source into the editor. A source whose day list is empty opens on the default days
 * instead of on an empty form, and the stored amounts are always kept.
 */
fun LoginRewardSource.toCycleInput(): LoginCycleInput {
    val days = rewards
        .filter { it.dayOfCycle != null && it.date == null }
        .map { LoginCycleDayInput(it.dayOfCycle ?: 0, it.amount.toString()) }
        .sortedBy { it.day }
    return LoginCycleInput(
        durationText = cycleDurationDays.toString(),
        repeats = repeats,
        days = days.ifEmpty { defaultLoginCycleInput().days },
    )
}

/** Returns null while the editor is invalid, so a broken cycle can never be stored. */
fun LoginCycleInput.toRewards(): List<RewardRule>? {
    if (validateLoginCycle(this).hasAny) return null
    return days
        .sortedBy { it.day }
        .map { RewardRule("login_day_${it.day}", it.amountText.trim().toLongOrNull() ?: 0L, it.day) }
}