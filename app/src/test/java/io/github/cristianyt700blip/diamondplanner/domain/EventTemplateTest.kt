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

/**
 * Templates must only pre-fill what can be suggested safely. They never store an event by
 * themselves, never invent a diamond amount and never invent a date.
 */
class EventTemplateTest {
    private val templates = eventTemplates()

    private fun template(id: EventTemplateId): EventTemplate = templates.single { it.id == id }

    @Test
    fun theFivePlayerTemplatesAreOffered() {
        assertEquals(
            listOf(
                EventTemplateId.LION_DEFENSE,
                EventTemplateId.CHAOS_PVP,
                EventTemplateId.HERO_ARENA,
                EventTemplateId.FINAL_BOSS,
                EventTemplateId.UNDERGROUND_LABYRINTH,
            ),
            templates.map { it.id },
        )
    }

    @Test
    fun theRegularWeeklyPvpIsNotOfferedAsAnExtraEvent() {
        assertFalse(templates.any { it.id.name.contains("WEEKLY_PVP") })
        assertEquals(5, templates.size)
    }

    @Test
    fun noTemplateInventsADiamondAmount() {
        templates.forEach { template ->
            val form = template.toForm("Nombre")

            assertEquals("", form.rewardText)
            assertTrue(form.validate().hasAny)
            assertNull(form.toSource("template-id"))
        }
    }

    @Test
    fun noTemplateInventsStartOrEndDates() {
        templates.forEach { template ->
            val form = template.toForm("Nombre")

            assertNull(form.startDate)
            assertNull(form.endDate)
        }
    }

    @Test
    fun heroArenaSuggestsThursdayAtMidnightAndKeepsItEditable() {
        val form = template(EventTemplateId.HERO_ARENA).toForm("Arena de Héroes")

        assertEquals(EventCategory.HERO_ARENA, form.category)
        assertEquals(RecurrenceType.WEEKLY, form.recurrence)
        assertEquals(DayOfWeek.THURSDAY, form.resetDay)
        assertEquals(LocalTime.MIDNIGHT, form.resetTime)
        // The suggestion is only a default: the player can replace it.
        assertEquals(DayOfWeek.MONDAY, form.copy(resetDay = DayOfWeek.MONDAY).resetDay)
    }

    @Test
    fun finalBossSuggestsThursdayAtMidnight() {
        val form = template(EventTemplateId.FINAL_BOSS).toForm("Jefe Final")

        assertEquals(EventCategory.FINAL_BOSS, form.category)
        assertEquals(DayOfWeek.THURSDAY, form.resetDay)
        assertEquals(LocalTime.MIDNIGHT, form.resetTime)
    }

    @Test
    fun chaosPvpHasNoPresetDateAndNoResetDay() {
        val form = template(EventTemplateId.CHAOS_PVP).toForm("PvP Caos")

        assertEquals(EventCategory.CHAOS_PVP, form.category)
        assertEquals(RecurrenceType.ONCE, form.recurrence)
        assertNull(form.resetDay)
        assertFalse(form.requiresResetDay())
    }

    @Test
    fun defenseOfLionesAndLabyrinthHaveNoPresetRewardOrDates() {
        listOf(EventTemplateId.LION_DEFENSE, EventTemplateId.UNDERGROUND_LABYRINTH).forEach { id ->
            val form = template(id).toForm("Nombre")

            assertEquals(RecurrenceType.ONCE, form.recurrence)
            assertNull(form.resetDay)
            assertNull(form.resetTime)
            assertEquals("", form.rewardText)
            assertNull(form.startDate)
            assertNull(form.endDate)
        }
    }

    @Test
    fun everyTemplateFieldRemainsEditableAndOnlySavesOnceConfirmed() {
        val arena = template(EventTemplateId.HERO_ARENA)

        // Choosing a template only pre-fills the form: a draft cannot be stored on its own.
        val draft = arena.toForm("Arena de Héroes")
        assertTrue(draft.validate().hasAny)
        assertNull(draft.toSource("event-1"))

        // Every suggested field is replaced by the value the player types.
        val userStart = TEST_START_DATE
        val userEnd = TEST_START_DATE.plusDays(6)
        val userTime = LocalTime.of(18, 30)
        val form = draft.copy(
            name = "Arena de Héroes",
            rewardText = "20",
            startDate = userStart,
            endDate = userEnd,
            // The reset day belongs to the player too, so the start date is kept exactly as typed.
            resetDay = userStart.dayOfWeek,
            resetTime = userTime,
        )

        // Confirming the form stores the event once, and only then.
        val confirmed = form.toSource("event-1")

        assertNotNull(confirmed)
        assertEquals("event-1", confirmed!!.id)
        assertEquals("Arena de Héroes", confirmed.name)
        assertEquals(20L, confirmed.amount)
        assertEquals(userStart, confirmed.startDateTime.toLocalDate())
        assertEquals(userEnd, confirmed.endDateTime?.toLocalDate())
        assertEquals(RecurrenceType.WEEKLY, confirmed.recurrence)
        assertEquals(userTime, confirmed.deliveryTime)

        // Cancelling discards the draft, so it never reaches the stored list.
        assertNull(draft.toSource("event-2"))

        // The weekly suggestion is only a default: with the suggested Thursday the start moves forward
        // to the first Thursday (2025-01-01 is a Wednesday), never backwards, and the reset day is still
        // the one the player confirms.
        val onSuggestedDay = form.copy(resetDay = DayOfWeek.THURSDAY).toSource("event-3")!!
        assertEquals(LocalDate.of(2025, 1, 2), onSuggestedDay.startDateTime.toLocalDate())
        assertEquals(DayOfWeek.THURSDAY, onSuggestedDay.startDateTime.dayOfWeek)
        assertFalse(onSuggestedDay.startDateTime.toLocalDate().isBefore(userStart))
    }
}
