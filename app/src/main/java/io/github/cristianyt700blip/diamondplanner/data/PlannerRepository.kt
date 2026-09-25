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
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString


val Context.plannerDataStore: DataStore<Preferences> by preferencesDataStore(name = "planner_state")

data class PlannerAppState(
    val input: CalculationInput,
    val lastProjection: io.github.cristianyt700blip.diamondplanner.domain.Projection? = null,
)

interface PlannerRepository {
    val state: Flow<PlannerAppState>

    suspend fun save(state: PlannerAppState)
}

class DefaultPlannerRepository(
    private val dataStore: DataStore<Preferences>,
) : PlannerRepository {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val stateKey = stringPreferencesKey("planner_state_v1")

    override val state: Flow<PlannerAppState> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences -> decode(preferences[stateKey]) ?: defaultState() }

    override suspend fun save(state: PlannerAppState) {
        dataStore.edit { preferences ->
            preferences[stateKey] = json.encodeToString(state.toStored())
        }
    }

    private fun decode(raw: String?): PlannerAppState? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            json.decodeFromString<StoredPlannerState>(raw)
        }.getOrNull()?.takeIf { it.schemaVersion == CURRENT_SCHEMA_VERSION }?.toDomain()
    }
}

private fun PlannerAppState.toStored(): StoredPlannerState {
    val mode = input.weeklyCalculationMode
    val resetDay = if (mode is io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode.ResetDay) {
        mode.dayOfWeek.name
    } else {
        "MONDAY"
    }
    return StoredPlannerState(
        currentDiamonds = input.currentDiamonds,
        startDate = input.startDate.toString(),
        targetDate = input.targetDate.toString(),
        includeStartDate = input.includeStartDate,
        targetDiamonds = input.targetDiamonds,
        weeklyMode = if (mode is io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode.ResetDay) {
            RESET_DAY_MODE
        } else {
            COMPLETE_WEEKS_MODE
        },
        weeklyResetDay = resetDay,
        sources = input.sources.map { it.toStored() },
        lastProjection = lastProjection?.toStored(),
    )
}

private fun StoredPlannerState.toDomain(): PlannerAppState? {
    val mode = weeklyModeFromStored(weeklyMode, weeklyResetDay) ?: return null
    val sources = sources.map { it.toDomain() ?: return null }
    val start = runCatching { java.time.LocalDate.parse(startDate) }.getOrNull() ?: return null
    val target = runCatching { java.time.LocalDate.parse(targetDate) }.getOrNull() ?: return null
    val projection = if (lastProjection == null) null else lastProjection.toDomain() ?: return null
    return PlannerAppState(
        input = CalculationInput(
            currentDiamonds = currentDiamonds,
            startDate = start,
            targetDate = target,
            includeStartDate = includeStartDate,
            sources = sources,
            targetDiamonds = targetDiamonds,
            weeklyCalculationMode = mode,
        ),
        lastProjection = projection,
    )
}

private fun defaultState(): PlannerAppState {
    val today = LocalDate.now()
    return PlannerAppState(
        input = CalculationInput(
            currentDiamonds = 0L,
            startDate = today,
            targetDate = today.plusDays(30),
            sources = defaultSources(),
        ),
    )
}

private fun defaultSources() = listOf(
    DailyMissionSource("daily-missions", "Misiones diarias", 4L),
    WeeklyMissionSource("weekly-missions", "Misiones semanales", 5L),
    WeeklyPvpSource("weekly-pvp", "Recompensa PvP semanal", 0L, enabled = false),
    LoginCycleSource("login-cycle", "Inicio de sesión", 0L, 0, 7, enabled = false),
)
