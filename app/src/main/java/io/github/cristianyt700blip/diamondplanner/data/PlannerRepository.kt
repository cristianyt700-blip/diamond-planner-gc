package io.github.cristianyt700blip.diamondplanner.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.cristianyt700blip.diamondplanner.domain.CalculationInput
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.KnighthoodLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginRewardSource
import io.github.cristianyt700blip.diamondplanner.domain.SpecialLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.PlannerDefaults
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import io.github.cristianyt700blip.diamondplanner.domain.defaultLoginRewards
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

val Context.plannerDataStore: DataStore<Preferences> by preferencesDataStore(name = "planner_state")

data class PlannerAppState(
    val input: CalculationInput,
    val lastProjection: io.github.cristianyt700blip.diamondplanner.domain.Projection? = null,
    val language: String = SYSTEM_LANGUAGE,
    val themeMode: String = "SYSTEM",
    val tutorialCompleted: Boolean = false,
    val tutorialStep: Int = 0,
)

interface PlannerRepository {
    val state: Flow<PlannerAppState>
    suspend fun save(state: PlannerAppState)
}

class DefaultPlannerRepository(private val dataStore: DataStore<Preferences>) : PlannerRepository {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val stateKey = stringPreferencesKey("planner_state_v1")

    override val state: Flow<PlannerAppState> = dataStore.data
        .catch { exception -> if (exception is IOException) emit(emptyPreferences()) else throw exception }
        .map { preferences -> decode(preferences[stateKey]) ?: defaultState() }

    override suspend fun save(state: PlannerAppState) {
        dataStore.edit { preferences -> preferences[stateKey] = json.encodeToString(state.toStored()) }
    }

    private fun decode(raw: String?): PlannerAppState? {
        if (raw.isNullOrBlank()) return null
        return runCatching { json.decodeFromString<StoredPlannerState>(raw) }.getOrNull()?.toDomain()
    }
}

private fun PlannerAppState.toStored(): StoredPlannerState {
    val mode = input.weeklyCalculationMode
    return StoredPlannerState(
        currentDiamonds = input.currentDiamonds,
        startDate = input.startDate.toString(),
        targetDate = input.targetDate.toString(),
        includeStartDate = input.includeStartDate,
        targetDiamonds = input.targetDiamonds,
        weeklyMode = if (mode is WeeklyCalculationMode.ResetDay) RESET_DAY_MODE else COMPLETE_WEEKS_MODE,
        weeklyResetDay = (mode as? WeeklyCalculationMode.ResetDay)?.dayOfWeek?.name ?: "MONDAY",
        sources = input.sources.map { it.toStored() },
        lastProjection = lastProjection?.toStored(),
        language = language,
        themeMode = themeMode,
        tutorialCompleted = tutorialCompleted,
        tutorialStep = tutorialStep,
        currentUpdatedAt = input.currentUpdatedAt?.toString(),
    )
}

private fun StoredPlannerState.toDomain(): PlannerAppState? {
    val start = runCatching { LocalDate.parse(startDate) }.getOrNull() ?: return null
    val target = runCatching { LocalDate.parse(targetDate) }.getOrNull() ?: return null
    val mode = weeklyModeFromStored(weeklyMode, weeklyResetDay) ?: return null
    return PlannerAppState(
        input = CalculationInput(
            currentDiamonds = currentDiamonds,
            startDate = start,
            targetDate = target,
            includeStartDate = includeStartDate,
            sources = migrateSources(sources, start),
            targetDiamonds = targetDiamonds,
            weeklyCalculationMode = mode,
            currentUpdatedAt = currentUpdatedAt?.let { runCatching { java.time.Instant.parse(it) }.getOrNull() },
        ),
        lastProjection = lastProjection?.toDomain(),
        language = language,
        themeMode = themeMode,
        tutorialCompleted = tutorialCompleted || schemaVersion < 2,
        tutorialStep = tutorialStep,
    )
}

private fun migrateSources(stored: List<StoredSource>, start: LocalDate): List<io.github.cristianyt700blip.diamondplanner.domain.DiamondSource> {
    val existing = stored.mapNotNull { it.toDomain(start) }.distinctBy { it.id }
    val ids = existing.map { it.id }.toMutableSet()
    // The regular PvP is a permanent source with a 50 diamond reward, and it is only appended when
    // the player has never stored it, so a customized value is never overwritten.
    val defaults = listOf(
        DailyMissionSource("daily_missions", amount = PlannerDefaults.DAILY_MISSION_AMOUNT),
        WeeklyMissionSource("weekly_missions", amount = PlannerDefaults.WEEKLY_MISSION_AMOUNT),
        KnighthoodLoginSource("knighthood_login", amount = PlannerDefaults.KNIGHTHOOD_LOGIN_AMOUNT),
        LoginRewardSource("standard_login_reward", startDate = start, rewards = defaultLoginRewards(), enabled = false),
        // Shipped off, exactly like the login cycle and the regular PvP: a preset with no reward
        // must not be counted, and the player is the one who switches it on.
        SpecialLoginSource("special_login", startDate = start, enabled = false),
        WeeklyPvpSource("weekly_pvp", amount = PlannerDefaults.PVP_NORMAL_AMOUNT, enabled = false),
    )
    return existing + defaults.filter { ids.add(it.id) }
}

private fun defaultState(): PlannerAppState {
    val today = LocalDate.now()
    return PlannerAppState(
        input = CalculationInput(
            currentDiamonds = 0L,
            startDate = today,
            targetDate = today.plusDays(30),
            sources = migrateSources(emptyList(), today),
            weeklyCalculationMode = WeeklyCalculationMode.ResetDay(DayOfWeek.MONDAY),
        ),
    )
}

/** Visible for migration tests; stable IDs are upserted without discarding custom sources. */
fun migrateStoredSources(stored: List<StoredSource>, start: LocalDate) = migrateSources(stored, start)
