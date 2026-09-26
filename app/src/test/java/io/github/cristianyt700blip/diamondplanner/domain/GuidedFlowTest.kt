package io.github.cristianyt700blip.diamondplanner.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 2B rules of the guided flow.
 *
 * These cover what the player sees and cannot do: the step 1 validation, the separation between
 * permanent sources and temporary events, the wording of the breakdown, the hiding of worthless
 * upcoming rewards, and the login reward cycle editor.
 */
class GuidedFlowTest {
    private val today = LocalDate.of(2026, 9, 26)

    // -----------------------------------------------------------------------
    // Step 1
    // -----------------------------------------------------------------------

    @Test
    fun theFlowHasFiveOrderedSteps() {
        assertEquals(5, FlowStep.entries.size)
        assertEquals(FlowStep.DIAMONDS, FlowStep.FIRST)
        assertEquals(FlowStep.RESULT, FlowStep.LAST)
        assertEquals(listOf(1, 2, 3, 4, 5), FlowStep.entries.map { it.number })
    }

    @Test
    fun anUnknownStepNumberFallsBackToTheFirstStep() {
        assertEquals(FlowStep.FIRST, FlowStep.fromNumber(0))
        assertEquals(FlowStep.FIRST, FlowStep.fromNumber(99))
        assertEquals(FlowStep.FIRST, FlowStep.fromNumber(-1))
    }

    @Test
    fun aZeroBalanceIsValidAndABlankBalanceIsNot() {
        assertNull(validateDiamondStep("0", "100", today.plusDays(7), today, today).current)
        assertEquals(
            DiamondFieldError.CURRENT_NOT_A_NUMBER,
            validateDiamondStep("", "100", today.plusDays(7), today, today).current,
        )
        assertEquals(
            DiamondFieldError.CURRENT_NOT_A_NUMBER,
            validateDiamondStep("abc", "100", today.plusDays(7), today, today).current,
        )
    }

    @Test
    fun theGoalMustBeAWholeNumberGreaterThanZero() {
        val valid = validateDiamondStep("750", "1000", today.plusDays(7), today, today)
        assertFalse(valid.hasAny)

        assertEquals(
            DiamondFieldError.GOAL_REQUIRED,
            validateDiamondStep("750", "", today.plusDays(7), today, today).goal,
        )
        assertEquals(
            DiamondFieldError.GOAL_NOT_A_NUMBER,
            validateDiamondStep("750", "abc", today.plusDays(7), today, today).goal,
        )
        assertEquals(
            DiamondFieldError.GOAL_NOT_POSITIVE,
            validateDiamondStep("750", "0", today.plusDays(7), today, today).goal,
        )
    }

    @Test
    fun aTargetDateInThePastIsRejectedAndTodayIsAccepted() {
        assertEquals(
            DiamondFieldError.TARGET_DATE_IN_PAST,
            validateDiamondStep("750", "1000", today.minusDays(1), today, today).targetDate,
        )
        assertNull(validateDiamondStep("750", "1000", today, today, today).targetDate)
        assertEquals(
            DiamondFieldError.TARGET_DATE_BEFORE_START,
            validateDiamondStep("750", "1000", today, today.plusDays(5), today).targetDate,
        )
        assertEquals(
            DiamondFieldError.TARGET_DATE_REQUIRED,
            validateDiamondStep("750", "1000", null, today, today).targetDate,
        )
    }
    // -----------------------------------------------------------------------
    // Step 2 and step 3 separation
    // -----------------------------------------------------------------------

    @Test
    fun theRegularPvpIsAPermanentSourceAndNeverATemporaryEvent() {
        val pvp = WeeklyPvpSource("weekly_pvp", amount = PlannerDefaults.PVP_NORMAL_AMOUNT)

        assertTrue(isPermanentSource(pvp))
        assertFalse(isTemporaryEvent(pvp))
        assertTrue(listOf(pvp).permanentSources().contains(pvp))
        assertTrue(listOf(pvp).temporaryEvents().isEmpty())
    }

    @Test
    fun theDefaultPvpRewardIsFiftyDiamonds() {
        assertEquals(50L, PlannerDefaults.PVP_NORMAL_AMOUNT)
    }

    @Test
    fun permanentAndTemporarySourcesAreSplitCorrectly() {
        val sources = listOf<DiamondSource>(
            DailyMissionSource("daily_missions", amount = 4L),
            WeeklyMissionSource("weekly_missions", amount = 4L),
            KnighthoodLoginSource("knighthood_login", amount = 1L),
            WeeklyPvpSource("weekly_pvp", amount = 50L),
            OneTimeEventSource("event-1", "Defensa de Liones", today, 40L),
            AdvancedEventSource("event-2", "PvP Caos", startDateTime = LocalDateTime.of(today, LocalTime.MIDNIGHT)),
        )

        assertEquals(
            listOf("daily_missions", "weekly_missions", "knighthood_login", "weekly_pvp"),
            sources.permanentSources().map { it.id },
        )
        assertEquals(listOf("event-1", "event-2"), sources.temporaryEvents().map { it.id })
    }

    @Test
    fun theLoginRewardAndTheSpecialLoginAreSplitAsPermanentSources() {
        // They used to be in neither list, which is why step 4 silently dropped them.
        val sources = listOf<DiamondSource>(
            LoginRewardSource("standard_login_reward", startDate = today, rewards = defaultLoginRewards()),
            SpecialLoginSource("special_login", amount = 5L, startDate = today),
        )

        assertEquals(
            listOf("standard_login_reward", "special_login"),
            sources.permanentSources().map { it.id },
        )
        assertTrue(sources.temporaryEvents().isEmpty())
    }

    @Test
    fun disabledSourcesAndEventsAreExcludedFromTheEnabledList() {
        val sources = listOf<DiamondSource>(
            DailyMissionSource("on", amount = 4L),
            DailyMissionSource("off", amount = 100L, enabled = false),
            OneTimeEventSource("event-off", "Evento", today, 50L, enabled = false),
        )

        val active = sources.enabledOnly()

        assertEquals(listOf("on"), active.map { it.id })
        // A disabled source is excluded from the calculation, never deleted from the list.
        assertEquals(3, sources.size)
    }

    @Test
    fun disablingASourceRemovesItFromTheGainsButKeepsItStored() {
        // The concrete type is what makes copy() available: DiamondSource is a sealed interface and
        // declares no copy() of its own, so the list is kept as DailyMissionSource.
        val enabled = listOf(DailyMissionSource("daily", "Diarias", 4L))
        val disabled: List<DailyMissionSource> = listOf(enabled.first().copy(enabled = false))

        val withIt = successfulProjection(calculationInput(sources = enabled))
        val withoutIt = successfulProjection(calculationInput(sources = disabled))

        assertEquals(40L, withIt.additionalDiamonds)
        assertEquals(0L, withoutIt.additionalDiamonds)
        // Editing the switch keeps every other field, and it never adds a second entry.
        assertEquals("daily", disabled.single().id)
        assertEquals("Diarias", disabled.single().name)
        assertEquals(4L, disabled.single().amount)
        assertEquals(1, disabled.size)
    }

    @Test
    fun aDisabledEventIsExcludedFromTheGains() {
        val event = OneTimeEventSource("event-1", "Defensa de Liones", TEST_START_DATE.plusDays(2), 40L)

        val on = successfulProjection(calculationInput(sources = listOf(event)))
        val off = successfulProjection(calculationInput(sources = listOf(event.copy(enabled = false))))

        assertEquals(40L, on.additionalDiamonds)
        assertEquals(0L, off.additionalDiamonds)
    }
    // -----------------------------------------------------------------------
    // Step 5
    // -----------------------------------------------------------------------

    @Test
    fun theEstimatedTotalIsTheBalancePlusTheGainsOfThePeriod() {
        val projection = successfulProjection(
            calculationInput(
                currentDiamonds = 750L,
                targetDate = TEST_START_DATE.plusDays(9),
                sources = listOf(DailyMissionSource("daily", "Diarias", 4L)),
            ),
        )

        val result = projection.explain()

        assertEquals(750L, result.currentBalance)
        assertEquals(40L, result.additionalDiamonds)
        assertEquals(790L, result.totalEstimated)
        // The three cards can never disagree: the total is the sum of the first two.
        assertEquals(result.currentBalance + result.additionalDiamonds, result.totalEstimated)
    }

    @Test
    fun aReachedGoalReportsTheSurplusAndAMissingGoalReportsTheShortfall() {
        val reached = successfulProjection(
            calculationInput(currentDiamonds = 100L, targetDiamonds = 80L),
        ).explain()
        val missing = successfulProjection(
            calculationInput(
                currentDiamonds = 10L,
                targetDiamonds = 100L,
                sources = listOf(DailyMissionSource("daily", "Diarias", 4L)),
            ),
        ).explain()

        assertEquals(true, reached.goalReached)
        assertEquals(20L, reached.surplusDiamonds)
        assertEquals(0L, reached.missingDiamonds)
        assertEquals(false, missing.goalReached)
        assertEquals(50L, missing.missingDiamonds)
    }

    @Test
    fun aMissingGoalReportsTheExtraDaysThatWouldStillBeNeeded() {
        // 10 days at 4 diamonds/day leaves 60 diamonds, so 15 more days at the same rate.
        val result = successfulProjection(
            calculationInput(
                targetDate = TEST_START_DATE.plusDays(9),
                sources = listOf(DailyMissionSource("daily", "Diarias", 4L)),
                targetDiamonds = 100L,
            ),
        ).explain()

        assertEquals(15L, result.extraDaysNeeded)
    }

    // -----------------------------------------------------------------------
    // Upcoming rewards
    // -----------------------------------------------------------------------

    private fun reward(
        id: String,
        name: String,
        amount: Long,
        date: LocalDate,
        time: LocalTime = LocalTime.MIDNIGHT,
    ) = UpcomingReward(id, name, amount, LocalDateTime.of(date, time), EventCategory.OTHER, SourceIcon.EVENT)

    @Test
    fun rewardsWorthZeroNeverAppearAsUpcomingRewards() {
        val groups = upcomingRewardGroups(
            listOf(
                reward("login", "Login especial", 0L, TEST_START_DATE),
                reward("arena", "Arena de Héroes", 0L, TEST_START_DATE),
                reward("misiones", "Misiones diarias", 4L, TEST_START_DATE),
            ),
        )

        assertEquals(1, groups.size)
        assertEquals(listOf("misiones"), groups.single().entries.map { it.sourceId })
    }

    @Test
    fun rewardsAreSortedChronologicallyAndGroupedByDay() {
        val groups = upcomingRewardGroups(
            listOf(
                reward("c", "Tarde", 5L, TEST_START_DATE.plusDays(2)),
                reward("a", "Mañana", 5L, TEST_START_DATE.plusDays(1)),
                reward("b", "Hoy 1", 5L, TEST_START_DATE),
                reward("d", "Hoy 2", 5L, TEST_START_DATE),
            ),
        )

        assertEquals(
            listOf(TEST_START_DATE, TEST_START_DATE.plusDays(1), TEST_START_DATE.plusDays(2)),
            groups.map { it.date },
        )
        assertEquals(2, groups.first().entries.size)
    }

    @Test
    fun midnightIsNotShownAsATimeButAnyOtherTimeIs() {
        val entries = upcomingRewardGroups(
            listOf(
                reward("a", "Medianoche", 5L, TEST_START_DATE, LocalTime.MIDNIGHT),
                reward("b", "Tarde", 5L, TEST_START_DATE, LocalTime.of(18, 30)),
            ),
        ).single().entries

        assertFalse(entries.first { it.sourceId == "a" }.showsTime)
        assertTrue(entries.first { it.sourceId == "b" }.showsTime)
    }
    // -----------------------------------------------------------------------
    // Breakdown
    // -----------------------------------------------------------------------

    @Test
    fun oneOccurrenceUsesTheSingularAndManyUseThePlural() {
        assertEquals(OccurrenceForm.ONE, occurrenceForm(1L))
        assertEquals(OccurrenceForm.MANY, occurrenceForm(0L))
        assertEquals(OccurrenceForm.MANY, occurrenceForm(2L))
        assertEquals(OccurrenceForm.MANY, occurrenceForm(14L))

        assertEquals("1 vez", occurrenceText(1L, "vez", "veces"))
        assertEquals("2 veces", occurrenceText(2L, "vez", "veces"))
        assertEquals("14 veces", occurrenceText(14L, "vez", "veces"))
    }

    @Test
    fun theBreakdownNeverShowsALineThatNeverHappens() {
        val projection = successfulProjection(
            calculationInput(
                sources = listOf(
                    DailyMissionSource("daily", "Diarias", 4L),
                    // Outside the period: zero occurrences, so it explains nothing.
                    OneTimeEventSource("far", "Lejano", TEST_START_DATE.plusDays(60), 50L),
                ),
            ),
        )

        val rows = projection.breakdownRows()

        assertEquals(listOf("daily"), rows.map { it.sourceId })
        assertTrue(rows.none { it.occurrences == 0L })
    }

    @Test
    fun theVisibleBreakdownSumsUpToTheEstimatedGains() {
        val projection = successfulProjection(
            calculationInput(
                sources = listOf(
                    DailyMissionSource("daily", "Diarias", 4L),
                    WeeklyMissionSource("weekly", "Semanales", 4L),
                    WeeklyPvpSource("pvp", "PvP", 50L, enabled = true),
                    DailyMissionSource("off", "Desactivada", 900L, enabled = false),
                ),
            ),
        )

        val rows = projection.breakdownRows()

        // A disabled source is left out, and what remains explains the whole estimated gain.
        assertFalse(rows.any { it.sourceId == "off" })
        assertEquals(projection.additionalDiamonds, rows.sumOf { it.total })
    }

    @Test
    fun theNameAndTheOccurrencesAreSeparateValuesOnABreakdownRow() {
        val projection = successfulProjection(
            calculationInput(sources = listOf(DailyMissionSource("daily_missions", "Misiones", 4L))),
        )

        val row = projection.breakdownRows().single()

        // The count and the name are separate fields, so they can never be printed glued together.
        assertEquals("Misiones", row.name)
        assertEquals(10L, row.occurrences)
        assertEquals(40L, row.total)
    }
    // -----------------------------------------------------------------------
    // Login reward cycle
    // -----------------------------------------------------------------------

    @Test
    fun theLoginCycleStartsWithDaysTwoSixNineAndThirteenWorthTwenty() {
        val input = defaultLoginCycleInput()

        assertEquals(listOf(2, 6, 9, 13), input.days.map { it.day })
        assertTrue(input.days.all { it.amountText == "5" })
        assertEquals(20L, input.totalPerCycle())
        assertEquals("14", input.durationText)
        assertTrue(input.repeats)
        assertFalse(validateLoginCycle(input).hasAny)
        assertEquals(20L, input.toRewards()!!.sumOf { it.amount })
    }

    @Test
    fun theCycleRejectsADayOutsideItsDuration() {
        val errors = validateLoginCycle(
            LoginCycleInput(
                durationText = "10",
                repeats = true,
                days = listOf(LoginCycleDayInput(2, "5"), LoginCycleDayInput(13, "5")),
            ),
        )

        assertEquals(LoginCycleError.DAY_OUTSIDE_CYCLE, errors.dayErrors[13])
        assertNull(errors.dayErrors[2])
    }

    @Test
    fun theCycleRejectsADuplicatedDay() {
        val errors = validateLoginCycle(
            LoginCycleInput(
                durationText = "14",
                repeats = true,
                days = listOf(LoginCycleDayInput(2, "5"), LoginCycleDayInput(2, "7")),
            ),
        )

        assertEquals(LoginCycleError.DUPLICATE_DAY, errors.dayErrors[2])
    }

    @Test
    fun theCycleRejectsNegativeRewardsButAcceptsZero() {
        val negativeInput = LoginCycleInput("14", true, listOf(LoginCycleDayInput(2, "-5")))
        val zeroInput = LoginCycleInput("14", true, listOf(LoginCycleDayInput(2, "0")))
        val negative = validateLoginCycle(negativeInput)
        val zero = validateLoginCycle(zeroInput)

        assertEquals(LoginCycleError.AMOUNT_NEGATIVE, negative.dayErrors[2])
        assertNull(zero.dayErrors[2])
        // toRewards() is an extension on LoginCycleInput, so it is called on the editor state itself.
        assertNotNull(zeroInput.toRewards())
        assertNull(negativeInput.toRewards())
    }

    @Test
    fun anInvalidCycleIsNeverConvertedIntoStoredRewards() {
        val invalid = LoginCycleInput("0", true, listOf(LoginCycleDayInput(2, "5")))

        assertEquals(LoginCycleError.DURATION_TOO_SMALL, validateLoginCycle(invalid).duration)
        assertNull(invalid.toRewards())
    }

    @Test
    fun aStoredCycleOpensWithItsOwnValuesAndSurvivesAReopen() {
        val stored = LoginRewardSource(
            id = "standard_login_reward",
            startDate = TEST_START_DATE,
            cycleDurationDays = 28,
            rewards = listOf(
                RewardRule("login_day_3", 11L, 3),
                RewardRule("login_day_20", 4L, 20),
            ),
        )

        val input = stored.toCycleInput()

        assertEquals("28", input.durationText)
        assertEquals(listOf(3, 20), input.days.map { it.day })
        assertEquals(listOf("11", "4"), input.days.map { it.amountText })
        // Reopening and saving again keeps the custom values instead of restoring the defaults.
        assertEquals(stored.rewards, input.toRewards())
    }

    @Test
    fun aStoredCycleWithNoDaysFallsBackToTheDefaultDays() {
        val stored = LoginRewardSource("standard_login_reward", startDate = TEST_START_DATE, rewards = emptyList())

        assertEquals(listOf(2, 6, 9, 13), stored.toCycleInput().days.map { it.day })
    }
    // -----------------------------------------------------------------------
    // Suggested event amounts
    // -----------------------------------------------------------------------

    @Test
    fun theSuggestedEventAmountsMatchTheDocumentedDefaults() {
        assertEquals(40L, PlannerDefaults.suggestedEventAmount(EventTemplateId.LION_DEFENSE))
        assertEquals(35L, PlannerDefaults.suggestedEventAmount(EventTemplateId.FINAL_BOSS))
        assertEquals(40L, PlannerDefaults.suggestedEventAmount(EventTemplateId.UNDERGROUND_LABYRINTH))
        assertEquals(0L, PlannerDefaults.suggestedEventAmount(EventTemplateId.HERO_ARENA))
        assertEquals(0L, PlannerDefaults.suggestedEventAmount(EventTemplateId.CHAOS_PVP))
    }

    @Test
    fun aSuggestedAmountNeverCreatesAnEventOnItsOwn() {
        val template = eventTemplates().first { it.id == EventTemplateId.LION_DEFENSE }

        // The suggestion only pre-fills an editable field, so the form is still incomplete.
        val form = template.toForm("Defensa de Liones")
            .copy(rewardText = PlannerDefaults.suggestedEventAmount(EventTemplateId.LION_DEFENSE).toString())

        assertTrue(form.validate().hasAny)
        assertNull(form.toSource("template-id"))
    }

    @Test
    fun theDefaultCycleLengthMatchesTheLoginRewardPreset() {
        assertEquals(14, PlannerDefaults.LOGIN_CYCLE_DAYS)
        assertEquals(
            PlannerDefaults.LOGIN_CYCLE_DAYS,
            LoginRewardSource("x", startDate = TEST_START_DATE).cycleDurationDays,
        )
    }
}