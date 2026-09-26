package io.github.cristianyt700blip.diamondplanner.data

import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventSource
import io.github.cristianyt700blip.diamondplanner.domain.CalculationInput
import io.github.cristianyt700blip.diamondplanner.domain.CustomDailySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomWeeklySource
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.DiamondCalculationEngine
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.EventCategory
import io.github.cristianyt700blip.diamondplanner.domain.LOGIN_REWARD_CYCLE_TOTAL
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginRewardSource
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.RecurrenceType
import io.github.cristianyt700blip.diamondplanner.domain.RewardRule
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import io.github.cristianyt700blip.diamondplanner.domain.defaultLoginRewards
import io.github.cristianyt700blip.diamondplanner.domain.eventTemplates
import io.github.cristianyt700blip.diamondplanner.domain.toForm
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

class PlannerStorageModelsTest {
    private val json = Json { encodeDefaults = true }
    private val start = LocalDate.of(2025, 1, 1)

    @Test
    fun storedStateRoundTripsWithVersionAndSources() {
        val sources = listOf(
            DailyMissionSource("daily", "Diarias", 4L),
            WeeklyMissionSource("weekly", "Semanales", 5L),
            WeeklyPvpSource("pvp", "PvP", 10L),
            LoginCycleSource("login", "Login", 2L, 1, 5),
            OneTimeEventSource("event", "Evento", start.plusDays(2), 20L),
            CustomDailySource("custom-d", "Diaria", 3L),
            CustomWeeklySource("custom-w", "Semanal", 7L),
            CustomOneTimeSource("custom-o", "Puntual", start.plusDays(3), 11L),
        )
        val stored = StoredPlannerState(
            currentDiamonds = 12L,
            startDate = start.toString(),
            targetDate = start.plusDays(9).toString(),
            includeStartDate = false,
            targetDiamonds = 100L,
            weeklyMode = RESET_DAY_MODE,
            weeklyResetDay = DayOfWeek.MONDAY.name,
            sources = sources.map { it.toStored() },
        )

        val decoded = json.decodeFromString<StoredPlannerState>(json.encodeToString(stored))

        assertEquals(CURRENT_SCHEMA_VERSION, decoded.schemaVersion)
        assertEquals(stored, decoded)
        sources.forEach { source -> assertEquals(source, source.toStored().toDomain()) }
    }

    @Test
    fun storedProjectionRoundTripsWithBreakdown() {
        val input = CalculationInput(
            currentDiamonds = 100L,
            startDate = start,
            targetDate = start.plusDays(9),
            targetDiamonds = 200L,
            sources = listOf(DailyMissionSource("daily", "Diarias", 4L)),
            weeklyCalculationMode = WeeklyCalculationMode.ResetDay(DayOfWeek.MONDAY),
        )
        val projection = (DiamondCalculationEngine.calculate(input) as io.github.cristianyt700blip.diamondplanner.domain.CalculationResult.Success).projection
        val stored = projection.toStored()

        val decoded = stored.toDomain()

        assertNotNull(decoded)
        assertEquals(projection, decoded)
    }

    @Test
    fun persistedLegacyLoginRewardsAreMigratedToTheNewCycle() {
        val stored = StoredSource(
            id = "standard_login_reward",
            kind = "login_reward",
            amount = LOGIN_REWARD_CYCLE_TOTAL,
            date = start.toString(),
            cycleDurationDays = 14,
            rewards = listOf(
                StoredRewardRule("login_day_2", 5L, 2),
                StoredRewardRule("login_day_5", 5L, 5),
                StoredRewardRule("login_day_8", 5L, 8),
                StoredRewardRule("login_day_11", 5L, 11),
            ),
        )

        val source = stored.toDomain(start) as LoginRewardSource

        assertEquals(defaultLoginRewards(), source.rewards)
        assertEquals(listOf(2, 6, 9, 13), source.rewards.map { it.dayOfCycle })
        assertEquals(LOGIN_REWARD_CYCLE_TOTAL, source.totalConfiguredAmount())
    }

    @Test
    fun persistedCustomLoginRewardsArePreserved() {
        val custom = listOf(
            StoredRewardRule("login_day_2", 7L, 2),
            StoredRewardRule("login_day_5", 5L, 5),
            StoredRewardRule("login_day_8", 5L, 8),
            StoredRewardRule("login_day_11", 5L, 11),
        )
        val stored = StoredSource(
            id = "standard_login_reward",
            kind = "login_reward",
            amount = 22L,
            date = start.toString(),
            cycleDurationDays = 14,
            rewards = custom,
        )

        val source = stored.toDomain(start) as LoginRewardSource

        assertEquals(custom.map { RewardRule(it.id, it.amount, it.dayOfCycle) }, source.rewards)
        assertEquals(22L, source.totalConfiguredAmount())
    }

    @Test
    fun storedEventsKeepTheirIdentifierAndDataThroughAFormRoundTrip() {
        val simple = OneTimeEventSource(
            id = "event-1",
            name = "Defensa de Liones",
            date = start.plusDays(2),
            amount = 45L,
            endDate = start.plusDays(5),
            category = EventCategory.OTHER,
        )
        val advanced = AdvancedEventSource(
            id = "advanced-1",
            name = "Arena de Héroes",
            category = EventCategory.HERO_ARENA,
            amount = 20L,
            startDateTime = LocalDateTime.of(start.plusDays(1), LocalTime.MIDNIGHT),
            endDateTime = LocalDateTime.of(start.plusDays(8), LocalTime.MAX),
            recurrence = RecurrenceType.WEEKLY,
        )

        listOf<DiamondSource>(simple, advanced).forEach { source ->
            val restored = source.toStored().toDomain(start)
            // Each event kind has its own form, so the round trip is checked per type to keep the result a DiamondSource.
            val saved: DiamondSource? = when (restored) {
                is OneTimeEventSource -> restored.toForm().toSource(source.id)
                is AdvancedEventSource -> restored.toForm().toSource(source.id)
                else -> null
            }

            assertNotNull(saved)
            assertEquals(source.id, saved!!.id)
            assertEquals(source.name, saved.name)
            assertEquals(source.amount, saved.amount)
            assertEquals(source, saved)
        }
    }

    @Test
    fun templatesDoNotModifyOrRemoveExistingCustomEvents() {
        val custom = listOf(
            OneTimeEventSource("event-1", "Defensa de Liones", start.plusDays(2), 45L),
            AdvancedEventSource(
                id = "advanced-1",
                name = "PvP Caos",
                amount = 10L,
                startDateTime = LocalDateTime.of(start, LocalTime.MIDNIGHT),
            ),
        )
        val stored = custom.map { it.toStored() }

        // Building a template form must not touch the persisted list of events.
        eventTemplates().forEach { it.toForm("Nombre") }

        val reloaded = migrateStoredSources(stored, start)
        // The stored events are restored first and untouched. The presets the migration appends are
        // permanent sources, never events, so no template can turn them into extra events either.
        val reloadedEvents = reloaded.filter { it is OneTimeEventSource || it is AdvancedEventSource }

        assertEquals(2, reloadedEvents.size)
        assertEquals(listOf("event-1", "advanced-1"), reloadedEvents.map { it.id })
        assertEquals(custom, reloadedEvents)
        assertEquals(listOf("event-1", "advanced-1"), reloaded.take(2).map { it.id })
        // No template draft ever reached the persisted list: no new id, no duplicate and nothing removed.
        assertEquals(reloaded.size, reloaded.map { it.id }.distinct().size)
        assertTrue(reloadedEvents.none { it.name == "Nombre" })
    }

    @Test
    fun restorePresetsKeepsUserSourcesAndUsesTheNewLoginCycle() {
        val custom = listOf(CustomDailySource("custom-d", "Mi fuente", 9L))
        val sources = migrateStoredSources(custom.map { it.toStored() }, start)

        val login = sources.single { it.id == "standard_login_reward" } as LoginRewardSource
        assertEquals(defaultLoginRewards(), login.rewards)
        assertEquals(LOGIN_REWARD_CYCLE_TOTAL, login.totalConfiguredAmount())
        assertEquals(9L, sources.single { it.id == "custom-d" }.amount)
        assertEquals(
            listOf(
                "custom-d",
                "daily_missions",
                "weekly_missions",
                "knighthood_login",
                "standard_login_reward",
                "special_login",
                "weekly_pvp",
            ),
            sources.map { it.id },
        )
        assertEquals(sources.size, sources.map { it.id }.distinct().size)
    }

    @Test
    fun theMigrationAppliesDefaultsOnlyToSourcesThePlayerNeverStored() {
        // A player who customized the daily reward keeps it, while a brand new one gets the default.
        val customized = listOf(DailyMissionSource("daily_missions", "Misiones", 9L))
        val kept = migrateStoredSources(customized.map { it.toStored() }, start)

        assertEquals(9L, kept.single { it.id == "daily_missions" }.amount)
    }

    @Test
    fun theRegularPvpDefaultsToFiftyDiamondsForNewDataOnly() {
        val fresh = migrateStoredSources(emptyList(), start).single { it.id == "weekly_pvp" } as WeeklyPvpSource
        val customized = WeeklyPvpSource("weekly_pvp", "PvP normal", 12L, enabled = true)
        val kept = migrateStoredSources(listOf(customized.toStored()), start).single { it.id == "weekly_pvp" }

        assertEquals(50L, fresh.amount)
        assertEquals(12L, kept.amount)
        assertEquals(true, kept.enabled)
    }

    @Test
    fun theMigrationIsIdempotentAndKeepsCustomEvents() {
        val stored = listOf(
            OneTimeEventSource("event-1", "Defensa de Liones", start.plusDays(2), 40L),
            OneTimeEventSource("event-2", "Jefe Final", start.plusDays(5), 35L),
        ).map { it.toStored() }

        val once = migrateStoredSources(stored, start)
        val twice = migrateStoredSources(once.map { it.toStored() }, start)

        // Running the migration again changes nothing and duplicates nothing.
        assertEquals(once.map { it.id }, twice.map { it.id })
        assertEquals(once.map { it.toStored() }, twice.map { it.toStored() })
        assertEquals(
            listOf("event-1", "event-2"),
            twice.filterIsInstance<OneTimeEventSource>().map { it.id },
        )
    }

    @Test
    fun editingAStoredEventUpdatesItInPlaceWithoutDuplicating() {
        val stored = OneTimeEventSource("event-1", "Defensa de Liones", start.plusDays(2), 40L)
        val edited = stored.toForm().copy(name = "Defensa de Liones II", rewardText = "55").toSource(stored.id)!!

        // Editing keeps the same identifier, so the stored list still holds a single event.
        val reloaded = migrateStoredSources(listOf(edited.toStored()), start)
        val events = reloaded.filterIsInstance<OneTimeEventSource>()

        assertEquals(1, events.size)
        assertEquals("event-1", events.single().id)
        assertEquals("Defensa de Liones II", events.single().name)
        assertEquals(55L, events.single().amount)
    }

    @Test
    fun theLoginCycleKeepsItsCustomDaysThroughTheMigration() {
        val customized = LoginRewardSource(
            id = "standard_login_reward",
            startDate = start,
            cycleDurationDays = 28,
            rewards = listOf(RewardRule("login_day_3", 11L, 3), RewardRule("login_day_20", 4L, 20)),
        )

        val reloaded = migrateStoredSources(listOf(customized.toStored()), start)
            .single { it.id == "standard_login_reward" } as LoginRewardSource

        // Custom days are never replaced by the 2/6/9/13 default.
        assertEquals(customized.rewards, reloaded.rewards)
        assertEquals(28, reloaded.cycleDurationDays)
    }
}
