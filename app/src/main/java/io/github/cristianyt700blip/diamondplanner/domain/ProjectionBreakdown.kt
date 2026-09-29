package io.github.cristianyt700blip.diamondplanner.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * The three blocks the result breakdown is split into.
 *
 * The order is the reading order: permanent sources, then events, then the login rewards.
 */
enum class BreakdownSection { SOURCES, EVENTS, LOGIN }

/** One block of the breakdown: the lines that belong to it and the total they add up to. */
data class BreakdownGroup(
    val section: BreakdownSection,
    val rows: List<BreakdownRow>,
) {
    /** Always recomputed from the rows, so the header can never disagree with the lines below it. */
    val total: Long get() = rows.sumOf { it.total }
}

/** A source that is switched on but contributes nothing to this period, and why. */
data class ExcludedLine(
    val sourceId: String,
    val name: String,
    /** True when the player switched it off, false when it is on but simply pays nothing here. */
    val disabled: Boolean,
)

/** Which block a breakdown line belongs to. */
private fun sectionOf(type: SourceType): BreakdownSection = when (type) {
    SourceType.LOGIN_REWARD, SourceType.LOGIN_CYCLE, SourceType.SPECIAL_LOGIN -> BreakdownSection.LOGIN
    SourceType.EVENT, SourceType.ADVANCED_EVENT, SourceType.CUSTOM_ONE_TIME -> BreakdownSection.EVENTS
    else -> BreakdownSection.SOURCES
}

/**
 * The breakdown split into the three blocks.
 *
 * Only lines that really contribute are kept, using the very same rule as [breakdownRows], so the
 * block totals always add up to `Projection.additionalDiamonds`. Empty blocks are kept, because the
 * note under the title explains that a block can legitimately pay nothing.
 */
fun Projection.breakdownGroups(): List<BreakdownGroup> = BreakdownSection.entries.map { section ->
    val rows = breakdown
        .filter { it.included && it.occurrences > 0L && it.total > 0L && sectionOf(it.type) == section }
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
    BreakdownGroup(section, rows)
}

/**
 * The sources that were left out of the result, so nothing looks silently forgotten.
 *
 * A source that never pays in this period is listed next to one that was switched off; both are
 * named, because a dropped entry is exactly what makes a projection hard to trust.
 */
fun Projection.excludedLines(): List<ExcludedLine> = breakdown
    .filter { !it.included }
    .sortedBy { it.name }
    .map { ExcludedLine(sourceId = it.sourceId, name = it.name, disabled = !it.enabled) }

/**
 * How much of the goal is covered, as a fraction between 0 and 1.
 *
 * Null when no goal was set, or when the goal is zero, because there is no meaningful bar to draw in
 * either case. The value is derived from the projection, never recomputed by the screen.
 */
fun Projection.goalProgressFraction(): Float? {
    val goal = targetDiamonds ?: return null
    if (goal <= 0L) return null
    val fraction = BigDecimal.valueOf(projectedDiamonds)
        .divide(BigDecimal.valueOf(goal), 6, RoundingMode.HALF_UP)
    return fraction.toFloat().coerceIn(0f, 1f)
}
