package io.github.cristianyt700blip.diamondplanner.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 2C: the review of step 4 must list every enabled source, and the result must be built from
 * that very same list.
 *
 * The regression these cover was a classification gap: the login reward, the special login and the
 * legacy login cycle were in neither [isPermanentSource] nor [isTemporaryEvent], so they were
 * silently absent from the review even while switched on.
 */
class ReviewSourcesTest {
    private val start = LocalDate.of(2026, 1, 1)

    private fun enabledLoginReward() = LoginRewardSource(
        id = "standard_login_reward",
        startDate = start,
        rewards = defaultLoginRewards(),
        enabled = true,
    )

    private fun enabledSpecialLogin() = SpecialLoginSource(
        id = "special_login",
        amount = 10L,
        startDate = start,
        enabled = true,
    )

    private fun enabledCustomSource() = CustomDailySource(
        id = "custom-1",
        name = "Regalo de la guild",
        amount = 12L,
        enabled = true,
    )

    // -----------------------------------------------------------------------
    // Nothing enabled may fall out of the review
    // -----------------------------------------------------------------------

    @Test
    fun theLoginRewardAndTheSpecialLoginArePermanentSourcesAndNotEvents() {
        // Both are repeatable incomes, so they belong with the missions and not with the events.
        assertTrue(isPermanentSource(enabledLoginReward()))
        assertTrue(isPermanentSource(enabledSpecialLogin()))
        assertFalse(isTemporaryEvent(enabledLoginReward()))
        assertFalse(isTemporaryEvent(enabledSpecialLogin()))
    }

    @Test
    fun everySourceTypeIsEitherAPermanentSourceOrATemporaryEvent() {
        // A type that is in neither list is the exact bug this phase fixes, so the whole sealed
        // interface is walked to prove no type can be dropped again.
        val everyType: List<DiamondSource> = listOf(
            DailyMissionSource("daily_missions"),
            WeeklyMissionSource("weekly_missions"),
            KnighthoodLoginSource("knighthood_login"),
            WeeklyPvpSource("weekly_pvp"),
            LoginCycleSource("legacy_login_cycle", amount = 1L, cycleStartOffsetDays = 0, cycleDurationDays = 14),
            enabledLoginReward(),
            enabledSpecialLogin(),
            CustomDailySource("c-daily", "Regalo diario"),
            CustomWeeklySource("c-weekly", "Regalo semanal"),
            OneTimeEventSource("event", "Evento", start, 5L),
            CustomOneTimeSource("c-once", "Uno", start, 5L),
            AdvancedEventSource("advanced", "Evento avanzado", startDateTime = LocalDateTime.of(start, LocalTime.MIDNIGHT)),
        )

        everyType.forEach { source ->
            assertTrue("${source::class.simpleName} is in no section", source.isClassified())
            assertFalse(
                "${source::class.simpleName} is in both sections",
                isPermanentSource(source) && isTemporaryEvent(source),
            )
        }
    }

    @Test
    fun everyEnabledSourceAppearsInTheReview() {
        val sources = listOf<DiamondSource>(
            DailyMissionSource("daily_missions", amount = 4L, enabled = true),
            WeeklyMissionSource("weekly_missions", amount = 4L, enabled = true),
            KnighthoodLoginSource("knighthood_login", amount = 1L, enabled = true),
            WeeklyPvpSource("weekly_pvp", amount = 50L, enabled = true),
            enabledLoginReward(),
            enabledSpecialLogin(),
            enabledCustomSource(),
        )

        val reviewed = sources.reviewSources().map { it.id } + sources.reviewEvents().map { it.id }

        assertEquals(
            listOf(
                "daily_missions",
                "weekly_missions",
                "knighthood_login",
                "weekly_pvp",
                "standard_login_reward",
                "special_login",
                "custom-1",
            ),
            reviewed,
        )
    }

    @Test
    fun theLoginRewardAndTheSpecialLoginKeepTheirStableIdSoTheRealNameIsShown() {
        // The review resolves the name later from the stable id, so the entry must carry it.
        val sources = listOf<DiamondSource>(enabledLoginReward(), enabledSpecialLogin())

        assertEquals(
            listOf("standard_login_reward", "special_login"),
            sources.reviewSources().map { it.id },
        )
    }

    @Test
    fun aCustomSourceKeepsTheNameThePlayerTyped() {
        val custom = enabledCustomSource()

        assertEquals("Regalo de la guild", custom.name)
        assertEquals(listOf(custom), listOf(custom).reviewSources())
    }

    // -----------------------------------------------------------------------
    // Disabled sources
    // -----------------------------------------------------------------------

    @Test
    fun aDisabledSourceStaysStoredButIsNeitherReviewedNorCounted() {
        val sources = listOf(
            DailyMissionSource("on", amount = 4L, enabled = true),
            DailyMissionSource("off", amount = 100L, enabled = false),
            enabledLoginReward().copy(enabled = false),
            enabledSpecialLogin().copy(enabled = false),
        )

        assertEquals(listOf("on"), sources.reviewSources().map { it.id })
        assertTrue(sources.reviewEvents().isEmpty())
        // Stored, never deleted.
        assertEquals(4, sources.size)

        val projection = successfulProjection(
            calculationInput(
                sources = sources,
                startDate = start,
                targetDate = start.plusDays(6),
                todayDate = start,
            ),
        )
        // Only the enabled daily source pays, four diamonds a day for seven days.
        assertEquals(28L, projection.additionalDiamonds)
    }

    @Test
    fun aDisabledSourceNeverReachesTheBreakdownEvenAfterAnEdit() {
        val sources = listOf(DailyMissionSource("daily_missions", amount = 4L, enabled = false))

        assertTrue(sources.reviewSources().isEmpty())
        assertTrue(
            successfulProjection(
                calculationInput(
                    sources = sources,
                    startDate = start,
                    targetDate = start.plusDays(6),
                    todayDate = start,
                ),
            ).breakdownRows().isEmpty(),
        )
    }

    // -----------------------------------------------------------------------
    // The review and the result use the same list
    // -----------------------------------------------------------------------

    @Test
    fun theResultUsesTheSameListTheReviewShows() {
        val sources = listOf<DiamondSource>(
            DailyMissionSource("daily_missions", amount = 4L, enabled = true),
            enabledLoginReward(),
            enabledCustomSource(),
            OneTimeEventSource("event", "Defensa", start, 40L, enabled = true),
            DailyMissionSource("off", amount = 900L, enabled = false),
        )

        val projection = successfulProjection(
            calculationInput(
                sources = sources,
                startDate = start,
                targetDate = start.plusDays(13),
                todayDate = start,
            ),
        )

        // The breakdown holds exactly the reviewed entries, and nothing that was switched off.
        val reviewedIds = (sources.reviewSources() + sources.reviewEvents()).map { it.id }.toSet()
        val breakdownIds = projection.breakdownRows().map { it.sourceId }.toSet()
        assertEquals(reviewedIds, breakdownIds)
        assertFalse(breakdownIds.contains("off"))
    }

    @Test
    fun editingASourceIsReflectedTheNextTimeTheFlowReadsTheList() {
        // The flow reads the live state every time, so a later read sees the edit. This is the
        // behaviour behind "edit a source, come back to Calcular and the summary is up to date".
        var sources = listOf<DiamondSource>(DailyMissionSource("daily_missions", amount = 4L, enabled = true))
        assertEquals(4L, sources.reviewSources().single().reviewAmount())

        sources = sources.map { (it as DailyMissionSource).copy(amount = 25L) }

        assertEquals(25L, sources.reviewSources().single().reviewAmount())
    }

    // -----------------------------------------------------------------------
    // Recompensa de acceso
    // -----------------------------------------------------------------------

    @Test
    fun theLoginRewardPaysFiveDiamondsOnDaysTwoSixNineAndThirteen() {
        val source = enabledLoginReward()
        // dayOfCycle is nullable, so the days are unwrapped before the order is compared.
        assertEquals(listOf(2, 6, 9, 13), source.rewards.mapNotNull { it.dayOfCycle }.sorted())
        assertTrue(source.rewards.all { it.amount == 5L })
        assertEquals(20L, source.totalConfiguredAmount())
        assertEquals(20L, source.reviewAmount())
    }

    @Test
    fun theLoginRewardPaysOnlyTheDaysThatFallInsideThePeriod() {
        // A 14 day cycle from day 1: the reward days are 2, 6, 9 and 13, so a period that ends on
        // day 9 can only contain three of them, 15 diamonds in total.
        val projection = successfulProjection(
            calculationInput(
                sources = listOf(enabledLoginReward()),
                startDate = start,
                targetDate = start.plusDays(8),
                todayDate = start,
            ),
        )

        assertEquals(3L, projection.breakdownRows().single().occurrences)
        assertEquals(15L, projection.breakdownRows().single().total)
        assertEquals(15L, projection.additionalDiamonds)
    }

    @Test
    fun theLoginRewardRepeatsOverSeveralCycles() {
        // 28 days is two full 14 day cycles, so eight payments of five diamonds are due.
        val projection = successfulProjection(
            calculationInput(
                sources = listOf(enabledLoginReward()),
                startDate = start,
                targetDate = start.plusDays(27),
                todayDate = start,
            ),
        )

        assertEquals(8L, projection.breakdownRows().single().occurrences)
        assertEquals(40L, projection.additionalDiamonds)
    }

    @Test
    fun aLoginRewardThatDoesNotRepeatOnlyPaysTheFirstCycle() {
        val source = enabledLoginReward().copy(repeats = false)

        val projection = successfulProjection(
            calculationInput(
                sources = listOf(source),
                startDate = start,
                targetDate = start.plusDays(27),
                todayDate = start,
            ),
        )

        assertEquals(4L, projection.breakdownRows().single().occurrences)
        assertEquals(20L, projection.additionalDiamonds)
    }

    @Test
    fun theLoginRewardIsReviewedEvenWhenNoDayMatchesTheStartOfThePeriod() {
        // Enabled and valid: it must be listed, because "no reward today" is not the same as "off".
        val source = enabledLoginReward()
        assertEquals(listOf("standard_login_reward"), listOf(source).reviewSources().map { it.id })
        assertTrue(source.isValidForCalculation())
    }

    @Test
    fun aLoginRewardWithNoValidDaysIsReportedAsIncomplete() {
        val broken = enabledLoginReward().copy(cycleDurationDays = 0)

        assertFalse(broken.isValidForCalculation())
        assertEquals(listOf(broken), listOf(broken).incompleteReviewSources())
    }

    // -----------------------------------------------------------------------
    // Login especial
    // -----------------------------------------------------------------------

    @Test
    fun anEnabledSpecialLoginIsReviewedAndPaysItsConfiguredAmount() {
        val source = enabledSpecialLogin()

        assertEquals(listOf("special_login"), listOf(source).reviewSources().map { it.id })

        val projection = successfulProjection(
            calculationInput(
                sources = listOf(source),
                startDate = start,
                targetDate = start.plusDays(6),
                todayDate = start,
            ),
        )
        // A single delivery, so it pays once whatever the length of the period is.
        assertEquals(1L, projection.breakdownRows().single().occurrences)
        assertEquals(10L, projection.additionalDiamonds)
    }

    @Test
    fun aSpecialLoginWithNoRewardIsReportedAsIncompleteAndPaysNothing() {
        val empty = enabledSpecialLogin().copy(amount = 0L, rewards = emptyList())

        assertEquals(0L, empty.effectiveRewardAmount())
        assertFalse(empty.isValidForCalculation())
        assertEquals(listOf(empty), listOf(empty).incompleteReviewSources())
    }

    @Test
    fun aSpecialLoginOnlyPaysOnItsRealDates() {
        // A daily special login pays once per day of the period, not once in total.
        val daily = enabledSpecialLogin().copy(recurrence = RecurrenceType.DAILY)

        val projection = successfulProjection(
            calculationInput(
                sources = listOf(daily),
                startDate = start,
                targetDate = start.plusDays(20),
                todayDate = start,
            ),
        )

        assertEquals(21L, projection.breakdownRows().single().occurrences)
        assertEquals(210L, projection.additionalDiamonds)
    }

    @Test
    fun noBreakdownLineIsEverShownForAZeroDiamondReward() {
        val sources = listOf(
            enabledSpecialLogin().copy(amount = 0L, rewards = emptyList()),
            DailyMissionSource("daily", amount = 3L),
        )

        val rows = successfulProjection(
            calculationInput(
                sources = sources,
                startDate = start,
                targetDate = start.plusDays(3),
                todayDate = start,
            ),
        ).breakdownRows()

        // A source with no reward contributes nothing, so it never becomes a line of zero diamonds.
        assertTrue(rows.all { it.total > 0L })
        assertFalse(rows.any { it.sourceId == "special_login" })
    }

    // -----------------------------------------------------------------------
    // No duplication between the two sections
    // -----------------------------------------------------------------------

    @Test
    fun aPermanentSourceIsNeverRepeatedAsAnEvent() {
        val sources = listOf(
            DailyMissionSource("daily_missions", amount = 4L),
            enabledLoginReward(),
            enabledSpecialLogin(),
            enabledCustomSource(),
            OneTimeEventSource("event", "Defensa", start, 40L),
            CustomOneTimeSource("c-once", "Uno", start, 10L),
        )

        val sourceIds = sources.reviewSources().map { it.id }
        val eventIds = sources.reviewEvents().map { it.id }

        assertEquals(emptyList<String>(), sourceIds.intersect(eventIds.toSet()).toList())
        // The union still covers every enabled entry exactly once.
        assertEquals(sources.size, (sourceIds + eventIds).toSet().size)
    }

    @Test
    fun sourcesStayInTheSourcesSectionAndEventsStayInTheEventsSection() {
        val sources = listOf(
            enabledCustomSource(),
            OneTimeEventSource("event", "Defensa", start, 40L),
        )

        assertEquals(listOf("custom-1"), sources.reviewSources().map { it.id })
        assertEquals(listOf("event"), sources.reviewEvents().map { it.id })
    }

    // -----------------------------------------------------------------------
    // Amounts printed by the review
    // -----------------------------------------------------------------------

    @Test
    fun theReviewAlwaysPrintsTheCycleTotalOfTheLoginReward() {
        // The stored `amount` can be stale after the cycle is edited in the sources tab, so the
        // review recomputes it from the reward days instead of trusting the field.
        val stale = enabledLoginReward().copy(amount = 999L)

        assertEquals(20L, stale.reviewAmount())
    }

    @Test
    fun theReviewPrintsTheRewardOfASpecialLoginThatUsesRules() {
        val withRules = enabledSpecialLogin().copy(
            amount = 0L,
            rewards = listOf(RewardRule("d1", 7L), RewardRule("d2", 3L)),
        )

        assertEquals(10L, withRules.reviewAmount())
    }

    @Test
    fun everyOtherSourcePrintsItsOwnAmount() {
        assertEquals(4L, DailyMissionSource("d", amount = 4L).reviewAmount())
        assertEquals(50L, WeeklyPvpSource("p", amount = 50L).reviewAmount())
        assertEquals(12L, enabledCustomSource().reviewAmount())
    }
}
