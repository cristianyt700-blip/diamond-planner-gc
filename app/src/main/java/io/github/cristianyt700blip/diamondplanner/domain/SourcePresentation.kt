package io.github.cristianyt700blip.diamondplanner.domain

import java.time.LocalDate

/**
 * The sections the sources are listed in.
 *
 * The order is the reading order of the app: what you always receive, what arrives every so often,
 * the ranked PvP, the logins, and finally the rest. [groupedForDisplay] keeps it.
 */
enum class SourceGroup { MISSIONS, WEEKLY, PVP, LOGIN, EVENTS_OTHER }

/** How a source is split between the two sections of the sources tab and step 2. */
fun groupOf(source: DiamondSource): SourceGroup = when (source) {
    is DailyMissionSource, is KnighthoodLoginSource, is CustomDailySource -> SourceGroup.MISSIONS
    is WeeklyMissionSource, is CustomWeeklySource -> SourceGroup.WEEKLY
    is WeeklyPvpSource -> SourceGroup.PVP
    is LoginRewardSource, is SpecialLoginSource, is LoginCycleSource -> SourceGroup.LOGIN
    is OneTimeEventSource, is AdvancedEventSource, is CustomOneTimeSource -> SourceGroup.EVENTS_OTHER
}

/**
 * The sources grouped for display, with the empty groups already dropped.
 *
 * Nothing is filtered out: a source that is switched off or has no reward yet is still listed, so it
 * can be found and edited. The order inside a group is the order of the stored list.
 */
fun List<DiamondSource>.groupedForDisplay(): List<Pair<SourceGroup, List<DiamondSource>>> =
    SourceGroup.entries.mapNotNull { group -> this.filter { groupOf(it) == group }.takeIf { it.isNotEmpty() }?.let { group to it } }

/** True when the source is one of the presets the app installed, false for anything the player added. */
fun DiamondSource.isPreconfigured(): Boolean = when (this) {
    is DailyMissionSource, is WeeklyMissionSource, is KnighthoodLoginSource, is WeeklyPvpSource,
    is LoginRewardSource, is SpecialLoginSource, is LoginCycleSource,
    -> true
    is CustomDailySource, is CustomWeeklySource, is CustomOneTimeSource,
    is OneTimeEventSource, is AdvancedEventSource,
    -> false
}

/** The first day the source can deliver, or null when it is not a dated source. */
fun DiamondSource.eventStartDate(): LocalDate? = when (this) {
    is OneTimeEventSource -> date
    is CustomOneTimeSource -> date
    is AdvancedEventSource -> startDateTime.toLocalDate()
    is LoginRewardSource -> startDate
    is SpecialLoginSource -> startDate
    is DailyMissionSource, is WeeklyMissionSource, is KnighthoodLoginSource,
    is WeeklyPvpSource, is LoginCycleSource, is CustomDailySource, is CustomWeeklySource,
    -> null
}

/** The last day the source can deliver, or null when it does not end on a stored date. */
fun DiamondSource.eventEndDate(): LocalDate? = when (this) {
    is OneTimeEventSource -> endDate
    is AdvancedEventSource -> endDateTime?.toLocalDate()
    // A repeating cycle never ends; only a cycle configured not to repeat has a real last day.
    is LoginRewardSource -> if (repeats) null else endDate
    // Same rule for a special login: a recurring one has no last day, a one-off does.
    is SpecialLoginSource -> if (recurrence == RecurrenceType.ONCE) endDate else null
    is CustomOneTimeSource, is DailyMissionSource, is WeeklyMissionSource,
    is KnighthoodLoginSource, is WeeklyPvpSource, is LoginCycleSource,
    is CustomDailySource, is CustomWeeklySource,
    -> null
}

/**
 * Where the source stands on [today].
 *
 * A source that is switched off is [EventStatus.DISABLED] whatever its dates say, because that is
 * the state the player controls from the card.
 */
fun DiamondSource.eventStatusOn(today: LocalDate): EventStatus {
    if (!enabled) return EventStatus.DISABLED
    val start = eventStartDate()
    val end = eventEndDate()
    return when {
        start != null && today.isBefore(start) -> EventStatus.UPCOMING
        end != null && today.isAfter(end) -> EventStatus.FINISHED
        else -> EventStatus.ACTIVE
    }
}

/**
 * The enabled login sources, listed on their own in step 4.
 *
 * They are a permanent source as well, so this is a subset of [reviewSources]; the review takes them
 * out of the main block instead of repeating them in two places.
 */
fun List<DiamondSource>.reviewLoginRewards(): List<DiamondSource> =
    reviewSources().filter { groupOf(it) == SourceGroup.LOGIN }
