package io.github.cristianyt700blip.diamondplanner.data

import io.github.cristianyt700blip.diamondplanner.domain.CalculationInput
import io.github.cristianyt700blip.diamondplanner.domain.CustomDailySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomWeeklySource
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.DiamondCalculationEngine
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleSource
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
}
