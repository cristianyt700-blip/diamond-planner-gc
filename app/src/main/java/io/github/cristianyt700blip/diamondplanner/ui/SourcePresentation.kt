package io.github.cristianyt700blip.diamondplanner.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import io.github.cristianyt700blip.diamondplanner.R
import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventSource
import io.github.cristianyt700blip.diamondplanner.domain.BreakdownSection
import io.github.cristianyt700blip.diamondplanner.domain.CustomDailySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomWeeklySource
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.EventStatus
import io.github.cristianyt700blip.diamondplanner.domain.KnighthoodLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginRewardSource
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.RecurrenceType
import io.github.cristianyt700blip.diamondplanner.domain.SourceGroup
import io.github.cristianyt700blip.diamondplanner.domain.SpecialLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import io.github.cristianyt700blip.diamondplanner.ui.components.Tone

/** The heading of a source group. */
@Composable
fun groupLabel(group: SourceGroup): String = stringResource(
    when (group) {
        SourceGroup.MISSIONS -> R.string.group_missions
        SourceGroup.WEEKLY -> R.string.group_weekly
        SourceGroup.PVP -> R.string.group_pvp
        SourceGroup.LOGIN -> R.string.group_login
        SourceGroup.EVENTS_OTHER -> R.string.group_events_other
    },
)

/** The icon that goes with a source group, decorative next to its heading. */
fun groupIcon(group: SourceGroup): ImageVector = when (group) {
    SourceGroup.MISSIONS -> Icons.Filled.Today
    SourceGroup.WEEKLY -> Icons.Filled.CalendarMonth
    SourceGroup.PVP -> Icons.Filled.EmojiEvents
    SourceGroup.LOGIN -> Icons.Filled.Login
    SourceGroup.EVENTS_OTHER -> Icons.Filled.Tune
}

/** The heading of a breakdown block. */
@Composable
fun sectionLabel(section: BreakdownSection): String = stringResource(
    when (section) {
        BreakdownSection.SOURCES -> R.string.result_section_sources
        BreakdownSection.EVENTS -> R.string.result_section_events
        BreakdownSection.LOGIN -> R.string.result_section_login
    },
)

/** The icon that goes with a breakdown block, decorative next to its heading. */
fun sectionIcon(section: BreakdownSection): ImageVector = when (section) {
    BreakdownSection.SOURCES -> Icons.Filled.Tune
    BreakdownSection.EVENTS -> Icons.Filled.Event
    BreakdownSection.LOGIN -> Icons.Filled.Login
}

/** The word printed on the status chip, so the state never depends on colour alone. */
@Composable
fun eventStatusLabel(status: EventStatus): String = stringResource(
    when (status) {
        EventStatus.UPCOMING -> R.string.upcoming
        EventStatus.ACTIVE -> R.string.active
        EventStatus.FINISHED -> R.string.finished
        EventStatus.DISABLED -> R.string.disabled
    },
)

/** The tone of the status chip, always paired with the word and the icon below. */
fun eventStatusTone(status: EventStatus): Tone = when (status) {
    EventStatus.UPCOMING -> Tone.INFO
    EventStatus.ACTIVE -> Tone.SUCCESS
    EventStatus.FINISHED -> Tone.NEUTRAL
    EventStatus.DISABLED -> Tone.MUTED
}

/** The icon of the status chip, so the state is also readable without colour. */
fun eventStatusIcon(status: EventStatus): ImageVector = when (status) {
    EventStatus.UPCOMING -> Icons.Filled.NotificationsActive
    EventStatus.ACTIVE -> Icons.Filled.CheckCircle
    EventStatus.FINISHED -> Icons.Filled.History
    EventStatus.DISABLED -> Icons.Filled.Warning
}


/**
 * How often the source pays, in plain words.
 *
 * A dated one-off source shows its own day rather than a frequency, because the specific date is
 * the only thing the player can act on.
 */
@Composable
fun sourceFrequency(source: DiamondSource): String = when (source) {
    is DailyMissionSource, is CustomDailySource, is KnighthoodLoginSource ->
        stringResource(R.string.flow_frequency_daily)
    is WeeklyMissionSource, is CustomWeeklySource, is WeeklyPvpSource ->
        stringResource(R.string.flow_frequency_weekly)
    is LoginCycleSource -> stringResource(R.string.flow_frequency_cycle, source.cycleDurationDays)
    is LoginRewardSource -> stringResource(R.string.flow_frequency_cycle, source.cycleDurationDays)
    is SpecialLoginSource -> when (source.recurrence) {
        RecurrenceType.ONCE -> formatDate(source.startDate)
        RecurrenceType.DAILY -> stringResource(R.string.flow_frequency_daily)
        RecurrenceType.EVERY_N_DAYS -> stringResource(R.string.flow_frequency_cycle, source.everyNDays)
        RecurrenceType.WEEKLY -> stringResource(R.string.flow_frequency_weekly)
        else -> recurrenceLabel(source.recurrence)
    }
    is OneTimeEventSource -> formatDate(source.date)
    is CustomOneTimeSource -> formatDate(source.date)
    is AdvancedEventSource -> if (source.recurrence == RecurrenceType.ONCE) {
        formatDate(source.startDateTime.toLocalDate())
    } else {
        recurrenceLabel(source.recurrence)
    }
}
