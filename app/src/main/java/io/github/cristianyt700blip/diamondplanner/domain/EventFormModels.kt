package io.github.cristianyt700blip.diamondplanner.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * Form problems that must be shown next to the field that caused them.
 * They are plain identifiers so the UI can map them to a localized string.
 */
enum class EventFormError {
    NAME_REQUIRED,
    REWARD_REQUIRED,
    REWARD_NOT_A_NUMBER,
    REWARD_ZERO,
    REWARD_NEGATIVE,
    DELIVERY_DATE_REQUIRED,
    START_DATE_REQUIRED,
    END_DATE_REQUIRED,
    END_BEFORE_START,
    RESET_DAY_REQUIRED,
    TIME_REQUIRED,
    WEEKDAYS_REQUIRED,
    EXACT_DATES_REQUIRED,
}

/** Validation result of an event form. A null field means the field is valid. */
data class EventFormErrors(
    val name: EventFormError? = null,
    val reward: EventFormError? = null,
    val deliveryDate: EventFormError? = null,
    val startDate: EventFormError? = null,
    val endDate: EventFormError? = null,
    val resetDay: EventFormError? = null,
    val resetTime: EventFormError? = null,
    val weekdays: EventFormError? = null,
    val exactDates: EventFormError? = null,
) {
    val hasAny: Boolean
        get() = name != null || reward != null || deliveryDate != null || startDate != null || endDate != null ||
            resetDay != null || resetTime != null || weekdays != null || exactDates != null
}

/** Keeps only the characters that can build a signed whole number, so the field stays numeric. */
fun rewardInputFilter(text: String): String = text.filter { it.isDigit() || it == '-' }

/** Distinguishes empty, non numeric, zero and negative rewards. */
fun rewardAmountError(rewardText: String): EventFormError? {
    val trimmed = rewardText.trim()
    if (trimmed.isEmpty()) return EventFormError.REWARD_REQUIRED
    val value = trimmed.toLongOrNull() ?: return EventFormError.REWARD_NOT_A_NUMBER
    return when {
        value < 0L -> EventFormError.REWARD_NEGATIVE
        value == 0L -> EventFormError.REWARD_ZERO
        else -> null
    }
}

/** Only a positive whole number is accepted as a diamond reward. */
fun rewardAmountOrNull(rewardText: String): Long? = rewardText.trim().toLongOrNull()?.takeIf { it > 0L }

/** First day on or after [start] that matches [day], used to honour the weekly reset day. */
fun startDateForResetDay(start: LocalDate, day: DayOfWeek): LocalDate = start.with(TemporalAdjusters.nextOrSame(day))


/** State of the "Recompensa única" form. */
data class SimpleEventForm(
    val name: String = "",
    val rewardText: String = "",
    val deliveryDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val category: EventCategory = EventCategory.OTHER,
    val note: String = "",
    val enabled: Boolean = true,
) {
    fun validate(): EventFormErrors = EventFormErrors(
        name = if (name.isBlank()) EventFormError.NAME_REQUIRED else null,
        reward = rewardAmountError(rewardText),
        deliveryDate = if (deliveryDate == null) EventFormError.DELIVERY_DATE_REQUIRED else null,
    )

    /** Returns null while the form is invalid, so an event can never be stored half filled. */
    fun toSource(id: String): OneTimeEventSource? {
        if (validate().hasAny) return null
        return OneTimeEventSource(
            id = id,
            name = name.trim(),
            date = deliveryDate ?: return null,
            amount = rewardAmountOrNull(rewardText) ?: 0L,
            enabled = enabled,
            endDate = endDate,
            category = category,
            note = note,
        )
    }
}


/** State of the "Evento con duración o reinicio" form. */
data class AdvancedEventForm(
    val name: String = "",
    val rewardText: String = "",
    val startDate: LocalDate? = null,
    val endDate: LocalDate? = null,
    val recurrence: RecurrenceType = RecurrenceType.ONCE,
    val everyNDaysText: String = "1",
    val resetDay: DayOfWeek? = null,
    val resetTime: LocalTime? = null,
    val weekdays: Set<DayOfWeek> = emptySet(),
    val exactDates: List<LocalDate> = emptyList(),
    val rewards: List<RewardRule> = emptyList(),
    val rewardTouched: Boolean = false,
    val description: String = "",
    val category: EventCategory = EventCategory.CUSTOM,
    val note: String = "",
    val enabled: Boolean = true,
    val includeInCalculation: Boolean = true,
) {
    /** A one time delivery does not repeat, so it never asks for a reset day or a reset time. */
    fun requiresResetTime(): Boolean = recurrence != RecurrenceType.ONCE

    fun requiresResetDay(): Boolean = recurrence == RecurrenceType.WEEKLY

    fun validate(): EventFormErrors {
        val endError = when {
            endDate == null -> EventFormError.END_DATE_REQUIRED
            startDate != null && endDate.isBefore(startDate) -> EventFormError.END_BEFORE_START
            else -> null
        }
        return EventFormErrors(
            name = if (name.isBlank()) EventFormError.NAME_REQUIRED else null,
            reward = rewardAmountError(rewardText),
            startDate = if (startDate == null) EventFormError.START_DATE_REQUIRED else null,
            endDate = endError,
            resetDay = if (requiresResetDay() && resetDay == null) EventFormError.RESET_DAY_REQUIRED else null,
            resetTime = if (requiresResetTime() && resetTime == null) EventFormError.TIME_REQUIRED else null,
            weekdays = if (recurrence == RecurrenceType.SELECTED_WEEKDAYS && weekdays.isEmpty()) EventFormError.WEEKDAYS_REQUIRED else null,
            exactDates = if (recurrence == RecurrenceType.EXACT_DATES && exactDates.isEmpty()) EventFormError.EXACT_DATES_REQUIRED else null,
        )
    }

    /** Returns null while the form is invalid. The identifier is always the one provided by the caller. */
    fun toSource(id: String): AdvancedEventSource? {
        if (validate().hasAny) return null
        val start = startDate ?: return null
        val end = endDate ?: return null
        val time = resetTime ?: LocalTime.MIDNIGHT
        val alignedStart = if (requiresResetDay() && resetDay != null) startDateForResetDay(start, resetDay) else start
        return AdvancedEventSource(
            id = id,
            name = name.trim(),
            description = description,
            category = category,
            amount = rewardAmountOrNull(rewardText) ?: 0L,
            startDateTime = LocalDateTime.of(alignedStart, time),
            endDateTime = LocalDateTime.of(end, LocalTime.MAX),
            zoneId = ZoneId.systemDefault().id,
            recurrence = recurrence,
            everyNDays = everyNDaysText.trim().toIntOrNull()?.coerceAtLeast(1) ?: 1,
            deliveryTime = time,
            selectedWeekdays = weekdays,
            exactDates = exactDates,
            // A reward list configured previously is preserved until the user edits the single reward field.
            rewards = if (rewards.isNotEmpty() && !rewardTouched) rewards else emptyList(),
            enabled = enabled,
            includeInCalculation = includeInCalculation,
            icon = SourceIcon.EVENT,
            notes = note,
        )
    }
}


fun OneTimeEventSource.toForm(): SimpleEventForm = SimpleEventForm(
    name = name,
    rewardText = amount.toString(),
    deliveryDate = date,
    endDate = endDate,
    category = category,
    note = note,
    enabled = enabled,
)

fun AdvancedEventSource.toForm(): AdvancedEventForm = AdvancedEventForm(
    name = name,
    rewardText = amount.toString(),
    startDate = startDateTime.toLocalDate(),
    endDate = endDateTime?.toLocalDate(),
    recurrence = recurrence,
    everyNDaysText = everyNDays.toString(),
    resetDay = if (recurrence == RecurrenceType.WEEKLY) startDateTime.dayOfWeek else null,
    resetTime = deliveryTime,
    weekdays = selectedWeekdays,
    exactDates = exactDates,
    rewards = rewards,
    rewardTouched = false,
    description = description,
    category = category,
    note = notes,
    enabled = enabled,
    includeInCalculation = includeInCalculation,
)

/** Delivery types offered for a new event. */
val BASE_RECURRENCES: List<RecurrenceType> = listOf(
    RecurrenceType.ONCE,
    RecurrenceType.DAILY,
    RecurrenceType.WEEKLY,
    RecurrenceType.EVERY_N_DAYS,
)

/**
 * Keeps the delivery types understandable for players, but never hides the recurrence an
 * existing event already uses, so stored events stay editable without changing their data.
 */
fun availableRecurrences(current: RecurrenceType?): List<RecurrenceType> = when {
    current == null || current in BASE_RECURRENCES -> BASE_RECURRENCES
    else -> BASE_RECURRENCES + current
}

/** Short identifier of an event template. The visible name is resolved from resources. */
enum class EventTemplateId { LION_DEFENSE, CHAOS_PVP, HERO_ARENA, FINAL_BOSS, UNDERGROUND_LABYRINTH }

/**
 * A ready to use starting point for the advanced event form.
 *
 * Templates never invent a diamond amount and never invent a start or end date, so the user always
 * confirms the reward and the dates before anything is stored.
 */
data class EventTemplate(
    val id: EventTemplateId,
    val category: EventCategory,
    val recurrence: RecurrenceType = RecurrenceType.ONCE,
    val resetDay: DayOfWeek? = null,
    val resetTime: LocalTime? = null,
) {
    fun toForm(localizedName: String): AdvancedEventForm = AdvancedEventForm(
        name = localizedName,
        rewardText = "",
        startDate = null,
        endDate = null,
        recurrence = recurrence,
        resetDay = resetDay,
        resetTime = resetTime,
        category = category,
    )
}

/**
 * Templates offered to the player.
 *
 * The regular weekly PvP is deliberately absent because it already exists as a permanent source.
 */
fun eventTemplates(): List<EventTemplate> = listOf(
    EventTemplate(EventTemplateId.LION_DEFENSE, EventCategory.OTHER),
    EventTemplate(EventTemplateId.CHAOS_PVP, EventCategory.CHAOS_PVP),
    EventTemplate(
        EventTemplateId.HERO_ARENA,
        EventCategory.HERO_ARENA,
        recurrence = RecurrenceType.WEEKLY,
        resetDay = DayOfWeek.THURSDAY,
        resetTime = LocalTime.MIDNIGHT,
    ),
    EventTemplate(
        EventTemplateId.FINAL_BOSS,
        EventCategory.FINAL_BOSS,
        recurrence = RecurrenceType.WEEKLY,
        resetDay = DayOfWeek.THURSDAY,
        resetTime = LocalTime.MIDNIGHT,
    ),
    EventTemplate(EventTemplateId.UNDERGROUND_LABYRINTH, EventCategory.OTHER),
)

