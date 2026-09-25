package io.github.cristianyt700blip.diamondplanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.cristianyt700blip.diamondplanner.data.PlannerAppState
import io.github.cristianyt700blip.diamondplanner.data.PlannerRepository
import io.github.cristianyt700blip.diamondplanner.domain.CalculationInput
import io.github.cristianyt700blip.diamondplanner.domain.CalculationResult
import io.github.cristianyt700blip.diamondplanner.domain.DiamondCalculationEngine
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.KnighthoodLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginRewardSource
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.Projection
import io.github.cristianyt700blip.diamondplanner.domain.SpecialLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomDailySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomWeeklySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventSource
import io.github.cristianyt700blip.diamondplanner.domain.defaultLoginRewards
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlannerUiState(
    val currentDiamondsText: String = "0",
    val targetDiamondsText: String = "",
    val startDate: LocalDate = LocalDate.now(),
    val targetDate: LocalDate = LocalDate.now().plusDays(30),
    val includeStartDate: Boolean = true,
    val sources: List<DiamondSource> = emptyList(),
    val weeklyCalculationMode: WeeklyCalculationMode = WeeklyCalculationMode.ResetDay(DayOfWeek.MONDAY),
    val lastProjection: Projection? = null,
    val isProjectionStale: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
    val language: String = "system",
    val themeMode: String = "SYSTEM",
    val tutorialCompleted: Boolean = false,
    val tutorialStep: Int = 0,
    val currentUpdatedAt: Instant? = null,
) {
    val weeklyResetDay: DayOfWeek get() = (weeklyCalculationMode as? WeeklyCalculationMode.ResetDay)?.dayOfWeek ?: DayOfWeek.MONDAY
}

class PlannerViewModel(private val repository: PlannerRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(PlannerUiState())
    val uiState: StateFlow<PlannerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.state.collect { persisted ->
                _uiState.update { current -> if (current.isLoading) persisted.toUiState() else current }
            }
        }
    }

    fun updateCurrentDiamonds(value: String) = editForm { copy(currentDiamondsText = value.filter { it.isDigit() }, currentUpdatedAt = Instant.now()) }
    fun updateTargetDiamonds(value: String) = editForm { copy(targetDiamondsText = value.filter { it.isDigit() }) }
    fun updateStartDate(value: LocalDate) = editForm { copy(startDate = value) }
    fun updateTargetDate(value: LocalDate) = editForm { copy(targetDate = value) }
    fun updateIncludeStartDate(value: Boolean) = editForm { copy(includeStartDate = value) }
    fun updateWeeklyMode(value: WeeklyCalculationMode) = editForm { copy(weeklyCalculationMode = value) }
    fun updateWeeklyResetDay(value: DayOfWeek) = editForm { copy(weeklyCalculationMode = WeeklyCalculationMode.ResetDay(value)) }
    fun updateLanguage(value: String) { editSettings { copy(language = value) }; saveConfiguration() }
    fun updateTheme(value: String) { editSettings { copy(themeMode = value) }; saveConfiguration() }
    fun setTutorialStep(value: Int) { editSettings { copy(tutorialStep = value.coerceIn(0, 4)) }; saveConfiguration() }
    fun finishTutorial() { editSettings { copy(tutorialCompleted = true, tutorialStep = 4) }; saveConfiguration() }
    fun restartTutorial() { editSettings { copy(tutorialCompleted = false, tutorialStep = 0) }; saveConfiguration() }

    fun addSource(source: DiamondSource) {
        if (_uiState.value.sources.any { it.id == source.id }) return showError("source_exists")
        editForm { copy(sources = sources + source) }
        saveConfiguration()
    }

    fun updateSource(source: DiamondSource) {
        editForm { copy(sources = sources.map { if (it.id == source.id) source else it }) }
        saveConfiguration()
    }

    fun removeSource(sourceId: String) {
        editForm { copy(sources = sources.filterNot { it.id == sourceId }) }
        saveConfiguration()
    }
    fun setSourceEnabled(source: DiamondSource, enabled: Boolean) {
        updateSource(source.withEnabled(enabled))
    }
    fun restorePresetSources() {
        editForm { copy(sources = mergePresets(sources, startDate)) }
        saveConfiguration()
    }
    fun deleteFinishedEvents() {
        val today = LocalDate.now()
        editForm { copy(sources = sources.filterNot { it.isFinishedOn(today) }) }
        saveConfiguration()
    }
    fun resetApplication() {
        val today = LocalDate.now()
        _uiState.value = PlannerUiState(startDate = today, targetDate = today.plusDays(30), sources = mergePresets(emptyList(), today), isLoading = false)
        saveConfiguration()
    }

    fun saveConfiguration() {
        val snapshot = _uiState.value
        val input = buildInput(snapshot) ?: return showError("invalid_amount")
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching { repository.save(snapshot.toAppState(input)) }
                .onSuccess { _uiState.update { it.copy(isSaving = false, statusMessage = "saved") } }
                .onFailure { _uiState.update { it.copy(isSaving = false, errorMessage = "save_error") } }
        }
    }

    fun calculate(save: Boolean) {
        val input = buildInput(_uiState.value) ?: return showError("invalid_amount")
        when (val result = DiamondCalculationEngine.calculate(input)) {
            is CalculationResult.Success -> {
                _uiState.update { it.copy(lastProjection = result.projection, isProjectionStale = false, errorMessage = null, statusMessage = if (save) "saving" else "calculated") }
                if (save) saveProjection(input, result.projection)
            }
            is CalculationResult.Failure -> showError(result.error.code.name)
        }
    }

    fun clearMessages() = _uiState.update { it.copy(errorMessage = null, statusMessage = null) }

    private fun saveProjection(input: CalculationInput, projection: Projection) {
        viewModelScope.launch {
            runCatching { repository.save(_uiState.value.toAppState(input, projection)) }
                .onSuccess { _uiState.update { it.copy(isSaving = false, statusMessage = "saved") } }
                .onFailure { _uiState.update { it.copy(isSaving = false, errorMessage = "save_error") } }
        }
    }

    private fun buildInput(state: PlannerUiState): CalculationInput? {
        val current = state.currentDiamondsText.trim().ifEmpty { "0" }.toLongOrNull() ?: return null
        val target = state.targetDiamondsText.trim().ifEmpty { null }?.toLongOrNull() ?: if (state.targetDiamondsText.isBlank()) null else return null
        return CalculationInput(current, state.startDate, state.targetDate, state.includeStartDate, state.sources, target, state.weeklyCalculationMode, currentUpdatedAt = state.currentUpdatedAt, todayDate = LocalDate.now())
    }

    private fun editForm(transform: PlannerUiState.() -> PlannerUiState) = _uiState.update { current ->
        current.transform().copy(errorMessage = null, statusMessage = null, isProjectionStale = current.lastProjection != null)
    }
    private fun editSettings(transform: PlannerUiState.() -> PlannerUiState) = _uiState.update { current -> current.transform().copy(errorMessage = null, statusMessage = null) }
    private fun showError(code: String) = _uiState.update { it.copy(errorMessage = code, statusMessage = null, isSaving = false) }

    private fun PlannerAppState.toUiState() = PlannerUiState(
        currentDiamondsText = input.currentDiamonds.toString(), targetDiamondsText = input.targetDiamonds?.toString().orEmpty(),
        startDate = input.startDate, targetDate = input.targetDate, includeStartDate = input.includeStartDate,
        sources = input.sources, weeklyCalculationMode = input.weeklyCalculationMode, lastProjection = lastProjection,
        isLoading = false, language = language, themeMode = themeMode, tutorialCompleted = tutorialCompleted,
        tutorialStep = tutorialStep, currentUpdatedAt = input.currentUpdatedAt,
    )

    private fun PlannerUiState.toAppState(input: CalculationInput, projection: Projection? = lastProjection) = PlannerAppState(input, projection, language, themeMode, tutorialCompleted, tutorialStep)

    private fun DiamondSource.withEnabled(enabled: Boolean): DiamondSource = when (this) {
        is io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource -> copy(enabled = enabled)
        is WeeklyMissionSource -> copy(enabled = enabled)
        is KnighthoodLoginSource -> copy(enabled = enabled)
        is WeeklyPvpSource -> copy(enabled = enabled)
        is LoginCycleSource -> copy(enabled = enabled)
        is LoginRewardSource -> copy(enabled = enabled)
        is SpecialLoginSource -> copy(enabled = enabled)
        is OneTimeEventSource -> copy(enabled = enabled)
        is CustomDailySource -> copy(enabled = enabled)
        is CustomWeeklySource -> copy(enabled = enabled)
        is CustomOneTimeSource -> copy(enabled = enabled)
        is AdvancedEventSource -> copy(enabled = enabled)
    }

    private fun DiamondSource.isFinishedOn(today: LocalDate): Boolean = when (this) {
        is OneTimeEventSource -> (endDate ?: date).isBefore(today)
        is CustomOneTimeSource -> date.isBefore(today)
        is AdvancedEventSource -> endDateTime?.toLocalDate()?.isBefore(today) == true
        else -> false
    }

    companion object {
        fun factory(repository: PlannerRepository): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = PlannerViewModel(repository) as T
        }
    }
}

private fun mergePresets(current: List<DiamondSource>, start: LocalDate): List<DiamondSource> {
    val result = current.toMutableList()
    val ids = current.map { it.id }.toMutableSet()
    val defaults = listOf(
        io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource("daily_missions", amount = 4L),
        WeeklyMissionSource("weekly_missions", amount = 4L),
        KnighthoodLoginSource("knighthood_login", amount = 1L),
        LoginRewardSource("standard_login_reward", startDate = start, rewards = defaultLoginRewards(), enabled = false),
        SpecialLoginSource("special_login", startDate = start),
        WeeklyPvpSource("weekly_pvp", enabled = false),
    )
    defaults.forEach { if (ids.add(it.id)) result += it }
    return result
}
