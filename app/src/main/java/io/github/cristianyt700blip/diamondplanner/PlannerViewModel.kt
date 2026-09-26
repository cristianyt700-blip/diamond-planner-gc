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
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomWeeklySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.AdvancedEventSource
import io.github.cristianyt700blip.diamondplanner.domain.defaultLoginRewards
import io.github.cristianyt700blip.diamondplanner.domain.DiamondStepErrors
import io.github.cristianyt700blip.diamondplanner.domain.FlowStep
import io.github.cristianyt700blip.diamondplanner.domain.PlannerDefaults
import io.github.cristianyt700blip.diamondplanner.domain.validateDiamondStep
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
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
    /** Position of the guided flow. Only the position is transient; the data itself lives here too. */
    val flowStep: FlowStep = FlowStep.FIRST,
    /** Validation messages stay hidden until the player asks to advance or to calculate. */
    val showFlowErrors: Boolean = false,
) {
    val weeklyResetDay: DayOfWeek get() = (weeklyCalculationMode as? WeeklyCalculationMode.ResetDay)?.dayOfWeek ?: DayOfWeek.MONDAY

    /** Errors of step 1, computed against today so a target date in the past is always rejected. */
    fun diamondStepErrors(today: LocalDate = LocalDate.now()): DiamondStepErrors =
        validateDiamondStep(currentDiamondsText, targetDiamondsText, targetDate, startDate, today)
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

    /**
     * Re-reads the stored configuration and adopts it, so the guided flow always works with the
     * latest data instead of the snapshot taken when the app was opened.
     *
     * The two amounts the player may be typing are deliberately left untouched, because switching
     * tabs must never discard an unfinished answer. Nothing is reset, restored or re-enabled here:
     * a source the player switched off stays off. The saved projection is re-read together with the
     * sources and marked stale when it no longer matches, so a result built from the previous
     * configuration is never presented as current.
     */
    fun refreshFromRepository() {
        viewModelScope.launch {
            val persisted = repository.state.first()
            _uiState.update { current ->
                if (current.isLoading) return@update current
                current.copy(
                    // The stored list is adopted as it is: it is the one the Fuentes tab just saved,
                    // so an external edit, a custom source and a source the player switched off all
                    // survive. The presets only come back on purpose, through restorePresetSources().
                    sources = persisted.input.sources,
                    startDate = persisted.input.startDate,
                    targetDate = persisted.input.targetDate,
                    includeStartDate = persisted.input.includeStartDate,
                    weeklyCalculationMode = persisted.input.weeklyCalculationMode,
                    lastProjection = persisted.lastProjection,
                    isProjectionStale = current.lastProjection != persisted.lastProjection,
                    isLoading = false,
                )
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

    // -----------------------------------------------------------------------
    // Guided flow navigation
    // -----------------------------------------------------------------------

    /**
     * Moving between steps never touches the form, so whatever the player typed survives going
     * forward and backward. Only the position changes.
     */
    fun goToStep(step: FlowStep) = _uiState.update { it.copy(flowStep = step) }

    /** Reveals the step 1 messages and stays put when something is wrong. */
    fun requestNextStep() {
        val state = _uiState.value
        if (state.flowStep == FlowStep.DIAMONDS && state.diamondStepErrors().hasAny) {
            _uiState.update { it.copy(showFlowErrors = true) }
            return
        }
        val next = state.flowStep.number + 1
        if (next > FlowStep.LAST.number) return
        _uiState.update { it.copy(flowStep = FlowStep.fromNumber(next), showFlowErrors = false) }
    }

    fun requestPreviousStep() {
        val previous = _uiState.value.flowStep.number - 1
        if (previous < FlowStep.FIRST.number) return
        _uiState.update { it.copy(flowStep = FlowStep.fromNumber(previous), showFlowErrors = false) }
    }

    /**
     * Step 4 calculates on demand only. While step 1 still has errors the button is disabled, so a
     * result can never be produced from a half filled form.
     */
    fun calculateFromReview() {
        if (_uiState.value.diamondStepErrors().hasAny) {
            _uiState.update { it.copy(showFlowErrors = true, flowStep = FlowStep.DIAMONDS) }
            return
        }
        calculate(save = true)
        _uiState.update { it.copy(flowStep = FlowStep.RESULT) }
    }

    fun revealFlowErrors() = _uiState.update { it.copy(showFlowErrors = true) }

    /**
     * Changes only the diamond amount of a source, keeping its identifier, its dates and its
     * enabled flag. It is the operation behind the amount field of the flow cards, so editing a
     * suggestion can never create a second copy of the source.
     *
     * The amount is kept in the state and persisted with the next calculation or save, so typing
     * does not write to storage on every keystroke.
     */
    fun updateSourceAmount(sourceId: String, amount: Long) {
        if (amount < 0L) return
        editForm { copy(sources = sources.map { if (it.id == sourceId) it.withAmount(amount) else it }) }
    }

    /**
     * Enables or disables a source by identifier, used by the switches of the flow cards.
     *
     * Switching off only excludes the source from the calculation: it stays stored, so switching it
     * back on restores exactly the same values.
     */
    fun setSourceEnabledById(sourceId: String, enabled: Boolean) {
        editForm { copy(sources = sources.map { if (it.id == sourceId) it.withEnabled(enabled) else it }) }
        saveConfiguration()
    }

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
        is DailyMissionSource -> copy(enabled = enabled)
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

    /**
     * Replaces only the diamond amount of a source.
     *
     * The login cycle keeps its own reward list, so its amount is the sum of the days and is
     * recomputed instead of being overwritten; every other source stores a single amount.
     */
    private fun DiamondSource.withAmount(amount: Long): DiamondSource = when (this) {
        is DailyMissionSource -> copy(amount = amount)
        is WeeklyMissionSource -> copy(amount = amount)
        is KnighthoodLoginSource -> copy(amount = amount)
        is WeeklyPvpSource -> copy(amount = amount)
        is LoginCycleSource -> copy(amount = amount)
        is LoginRewardSource -> copy(amount = totalConfiguredAmount())
        is SpecialLoginSource -> copy(amount = amount)
        is OneTimeEventSource -> copy(amount = amount)
        is CustomDailySource -> copy(amount = amount)
        is CustomWeeklySource -> copy(amount = amount)
        is CustomOneTimeSource -> copy(amount = amount)
        is AdvancedEventSource -> copy(amount = amount)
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
        DailyMissionSource("daily_missions", amount = PlannerDefaults.DAILY_MISSION_AMOUNT),
        WeeklyMissionSource("weekly_missions", amount = PlannerDefaults.WEEKLY_MISSION_AMOUNT),
        KnighthoodLoginSource("knighthood_login", amount = PlannerDefaults.KNIGHTHOOD_LOGIN_AMOUNT),
        LoginRewardSource("standard_login_reward", startDate = start, rewards = defaultLoginRewards(), enabled = false),
        // The preset is explicitly off: it carries no reward yet, so it must not reach the review
        // until the player gives it one and switches it on.
        SpecialLoginSource("special_login", startDate = start, enabled = false),
        WeeklyPvpSource("weekly_pvp", amount = PlannerDefaults.PVP_NORMAL_AMOUNT, enabled = false),
    )
    defaults.forEach { if (ids.add(it.id)) result += it }
    return result
}
