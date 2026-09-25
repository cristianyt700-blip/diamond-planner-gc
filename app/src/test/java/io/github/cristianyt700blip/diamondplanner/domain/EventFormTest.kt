package io.github.cristianyt700blip.diamondplanner.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EventFormTest {
    private val start = LocalDate.of(2025, 3, 1)
    private val end = LocalDate.of(2025, 3, 14)

    private fun validSimple() = SimpleEventForm(
        name = "Defensa de Liones",
        rewardText = "50",
        deliveryDate = start,
    )

    private fun validWeekly() = AdvancedEventForm(
        name = "Arena de Héroes",
        rewardText = "30",
        startDate = start,
        endDate = end,
        recurrence = RecurrenceType.WEEKLY,
        resetDay = DayOfWeek.THURSDAY,
        resetTime = LocalTime.MIDNIGHT,
    )

    @Test
    fun validSimpleEventProducesAOneTimeSource() {
        val source = validSimple().toSource("event-1")

        assertNotNull(source)
        assertEquals("event-1", source!!.id)
        assertEquals("Defensa de Liones", source.name)
        assertEquals(50L, source.amount)
        assertEquals(start, source.date)
        assertFalse(validSimple().validate().hasAny)
    }

    @Test
    fun emptyNameIsReported() {
        val errors = validSimple().copy(name = "  ").validate()

        assertEquals(EventFormError.NAME_REQUIRED, errors.name)
        assertTrue(errors.hasAny)
        assertNull(validSimple().copy(name = " ").toSource("event-1"))
    }

    @Test
    fun missingDeliveryDateIsReported() {
        val errors = validSimple().copy(deliveryDate = null).validate()

        assertEquals(EventFormError.DELIVERY_DATE_REQUIRED, errors.deliveryDate)
        assertNull(validSimple().copy(deliveryDate = null).toSource("event-1"))
    }

    @Test
    fun emptyZeroAndNegativeRewardsAreReportedSeparately() {
        assertEquals(EventFormError.REWARD_REQUIRED, validSimple().copy(rewardText = "").validate().reward)
        assertEquals(EventFormError.REWARD_ZERO, validSimple().copy(rewardText = "0").validate().reward)
        assertEquals(EventFormError.REWARD_NEGATIVE, validSimple().copy(rewardText = "-5").validate().reward)
        assertEquals(EventFormError.REWARD_NOT_A_NUMBER, rewardAmountError("12a"))
        assertNull(validSimple().copy(rewardText = "0").toSource("event-1"))
        assertNull(validSimple().copy(rewardText = "-5").toSource("event-1"))
    }

    @Test
    fun validWeeklyEventIsAccepted() {
        val source = validWeekly().toSource("event-2")

        assertNotNull(source)
        assertEquals("event-2", source!!.id)
        assertEquals(RecurrenceType.WEEKLY, source.recurrence)
        assertEquals(LocalTime.MIDNIGHT, source.deliveryTime)
        assertEquals(30L, source.amount)
        // 2025-03-01 is a Saturday, so the weekly start moves to the first Thursday.
        assertEquals(DayOfWeek.THURSDAY, source.startDateTime.dayOfWeek)
        assertFalse(source.startDateTime.toLocalDate().isBefore(start))
    }

    @Test
    fun endDateBeforeStartDateIsRejected() {
        val form = validWeekly().copy(startDate = end, endDate = start)

        assertEquals(EventFormError.END_BEFORE_START, form.validate().endDate)
        assertNull(form.toSource("event-2"))
    }

    @Test
    fun sameDayStartAndEndIsAccepted() {
        val form = validWeekly().copy(startDate = start, endDate = start)

        assertNull(form.validate().endDate)
        assertNotNull(form.toSource("event-2"))
    }

    @Test
    fun missingStartAndEndDatesAreReported() {
        assertEquals(EventFormError.START_DATE_REQUIRED, validWeekly().copy(startDate = null).validate().startDate)
        assertEquals(EventFormError.END_DATE_REQUIRED, validWeekly().copy(endDate = null).validate().endDate)
    }

    @Test
    fun oneTimeEventDoesNotRequireResetDayOrResetTime() {
        val form = validWeekly().copy(recurrence = RecurrenceType.ONCE, resetDay = null, resetTime = null)
        val errors = form.validate()

        assertFalse(form.requiresResetDay())
        assertFalse(form.requiresResetTime())
        assertNull(errors.resetDay)
        assertNull(errors.resetTime)
        assertNotNull(form.toSource("event-2"))
    }

    @Test
    fun weeklyEventRequiresResetDayAndResetTime() {
        assertEquals(EventFormError.RESET_DAY_REQUIRED, validWeekly().copy(resetDay = null).validate().resetDay)
        assertEquals(EventFormError.TIME_REQUIRED, validWeekly().copy(resetTime = null).validate().resetTime)
    }

    @Test
    fun editingAnEventKeepsItsIdentifierInsteadOfCreatingACopy() {
        val stored = validSimple().toSource("stored-id")!!

        val updated = stored.toForm().copy(name = "Nombre editado", rewardText = "75").toSource(stored.id)

        assertEquals("stored-id", updated!!.id)
        assertEquals("Nombre editado", updated.name)
        assertEquals(75L, updated.amount)
        assertEquals(start, updated.date)
    }

    @Test
    fun editingAnAdvancedEventKeepsItsIdentifierAndRecurrence() {
        val stored = validWeekly().toSource("advanced-id")!!

        val updated = stored.toForm().toSource(stored.id)

        assertEquals("advanced-id", updated!!.id)
        assertEquals(RecurrenceType.WEEKLY, updated.recurrence)
        assertEquals(stored.startDateTime, updated.startDateTime)
        assertEquals(DayOfWeek.THURSDAY, updated.startDateTime.dayOfWeek)
    }

    @Test
    fun editingPreservesTheStoredRewardListUntilTheRewardIsEdited() {
        val stored = validSimple().toSource("stored-id")!!.copy(rewards = listOf(RewardRule("r1", 10L)))

        assertEquals(stored.rewards, stored.toForm().toSource(stored.id)!!.rewards)
        assertTrue(
            stored.toForm().copy(rewardText = "99", rewardTouched = true).toSource(stored.id)!!.rewards.isEmpty(),
        )
    }

    @Test
    fun availableRecurrencesNeverHidesTheRecurrenceOfAStoredEvent() {
        assertEquals(BASE_RECURRENCES, availableRecurrences(null))
        assertEquals(BASE_RECURRENCES, availableRecurrences(RecurrenceType.WEEKLY))
        assertTrue(availableRecurrences(RecurrenceType.EXACT_DATES).contains(RecurrenceType.EXACT_DATES))
    }

    @Test
    fun startDateForResetDayNeverMovesBackwards() {
        assertEquals(start, startDateForResetDay(start, DayOfWeek.SATURDAY))
        assertEquals(LocalDate.of(2025, 3, 6), startDateForResetDay(start, DayOfWeek.THURSDAY))
    }

    @Test
    fun rewardInputFilterKeepsDigitsAndTheLeadingMinus() {
        assertEquals("-12", rewardInputFilter("-1a2"))
        assertEquals("", rewardInputFilter("abc"))
    }
}

    @Test
    fun weeklyEventRequiresResetDayAndResetTime() {
        assertEquals(EventFormError.RESET_DAY_REQUIRED, validWeekly().copy(resetDay = null).validate().resetDay)
        assertEquals(EventFormError.TIME_REQUIRED, validWeekly().copy(resetTime = null).validate().resetTime)
    }
}
