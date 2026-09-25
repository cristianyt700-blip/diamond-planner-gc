package io.github.cristianyt700blip.diamondplanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.cristianyt700blip.diamondplanner.data.PlannerAppState
import io.github.cristianyt700blip.diamondplanner.data.PlannerRepository
import io.github.cristianyt700blip.diamondplanner.domain.CalculationInput
import io.github.cristianyt700blip.diamondplanner.domain.CalculationResult
import io.github.cristianyt700blip.diamondplanner.domain.CustomDailySource
import io.github.cristianyt700blip.diamondplanner.domain.CustomOneTimeSource
import io.github.cristianyt700blip.diamondplanner.domain.CustomWeeklySource
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.DiamondCalculationEngine
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.LoginCycleSource
import io.github.cristianyt700blip.diamondplanner.domain.OneTimeEventSource
import io.github.cristianyt700blip.diamondplanner.domain.Projection
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyCalculationMode
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.WeeklyPvpSource
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect


data class PlannerUiState(
    val currentDiamondsText: String = "0",
    val targetDiamondsText: String = "",
    val startDate: LocalDate = LocalDate.now(),
    val targetDate: LocalDate = LocalDate.now().plusDays(30),
    val includeStartDate: Boolean = true,
    val sources: List<DiamondSource> = emptyList(),
    val weeklyCalculationMode: WeeklyCalculationMode = WeeklyCalculationMode.CompleteWeeks,
    val lastProjection: Projection? = null,
    val isProjectionStale: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val statusMessage: String? = null,
) {
    val weeklyResetDay: DayOfWeek
        get() = (weeklyCalculationMode as? WeeklyCalculationMode.ResetDay)?.dayOfWeek ?: DayOfWeek.MONDAY
}

class PlannerViewModel(
    private val repository: PlannerRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PlannerUiState())
    val uiState: StateFlow<PlannerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.state.collect { persisted ->
                _uiState.update { current ->
                    if (current.isLoading) persisted.toUiState() else current
                }
            }
        }
    }

    fun updateCurrentDiamonds(value: String) = editForm { copy(currentDiamondsText = value) }

    fun updateTargetDiamonds(value: String) = editForm { copy(targetDiamondsText = value) }

    fun updateStartDate(value: LocalDate) = editForm { copy(startDate = value) }

    fun updateTargetDate(value: LocalDate) = editForm { copy(targetDate = value) }

    fun updateIncludeStartDate(value: Boolean) = editForm { copy(includeStartDate = value) }

    fun updateWeeklyMode(value: WeeklyCalculationMode) = editForm { copy(weeklyCalculationMode = value) }

    fun updateWeeklyResetDay(value: DayOfWeek) = editForm {
        copy(weeklyCalculationMode = WeeklyCalculationMode.ResetDay(value))
    }

    fun addSource(source: DiamondSource) {
        if (_uiState.value.sources.any { it.id == source.id }) {
            showError("Ya existe una fuente con ese identificador.")
            return
        }
        editForm { copy(sources = sources + source) }
    }

    fun updateSource(source: DiamondSource) {
        editForm { copy(sources = sources.map { if (it.id == source.id) source else it }) }
    }

    fun removeSource(sourceId: String) {
        editForm { copy(sources = sources.filterNot { it.id == sourceId }) }
    }

    fun setSourceEnabled(source: DiamondSource, enabled: Boolean) {
        updateSource(source.withEnabled(enabled))
        saveConfiguration()
    }

    fun saveConfiguration() {
        val snapshot = _uiState.value
        val input = buildInput(snapshot) ?: return showInputError()
        val projection = if (snapshot.isProjectionStale) null else snapshot.lastProjection
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                repository.save(PlannerAppState(input, projection))
                _uiState.update {
                    it.copy(isSaving = false, statusMessage = "Configuración guardada localmente.")
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, errorMessage = error.message ?: "No se pudo guardar.")
                }
            }
        }
    }

    fun calculate(save: Boolean) {
        val input = buildInput(_uiState.value) ?: return showInputError()
        when (val result = DiamondCalculationEngine.calculate(input)) {
            is CalculationResult.Success -> {
                _uiState.update {
                    it.copy(
                        lastProjection = result.projection,
                        isProjectionStale = false,
                        errorMessage = null,
                        statusMessage = if (save) "Guardando cálculo..." else "Cálculo actualizado.",
                        isSaving = save,
                    )
                }
                if (save) saveProjection(input, result.projection)
            }
            is CalculationResult.Failure -> showError(result.error.message)
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, statusMessage = null) }
    }

    private fun saveProjection(input: CalculationInput, projection: Projection) {
        viewModelScope.launch {
            try {
                repository.save(PlannerAppState(input, projection))
                _uiState.update {
                    it.copy(isSaving = false, statusMessage = "Cálculo guardado localmente.")
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isSaving = false, errorMessage = error.message ?: "No se pudo guardar el cálculo.")
                }
            }
        }
    }

    private fun buildInput(state: PlannerUiState): CalculationInput? {
        val current = state.currentDiamondsText.trim().ifEmpty { "0" }.toLongOrNull() ?: return null
        val targetText = state.targetDiamondsText.trim()
        val target = if (targetText.isEmpty()) null else targetText.toLongOrNull() ?: return null
        return CalculationInput(
            currentDiamonds = current,
            startDate = state.startDate,
            targetDate = state.targetDate,
            includeStartDate = state.includeStartDate,
            sources = state.sources,
            targetDiamonds = target,
            weeklyCalculationMode = state.weeklyCalculationMode,
        )
    }

    private fun editForm(transform: PlannerUiState.() -> PlannerUiState) {
        _uiState.update { current ->
            current.transform().copy(
                errorMessage = null,
                statusMessage = null,
                isProjectionStale = current.lastProjection != null,
            )
        }
    }

    private fun showInputError() {
        showError("Introduce cantidades enteras válidas. Los campos no pueden contener letras.")
    }

    private fun showError(message: String) {
        _uiState.update { it.copy(errorMessage = message, statusMessage = null, isSaving = false) }
    }

    private fun PlannerAppState.toUiState(): PlannerUiState = PlannerUiState(
        currentDiamondsText = input.currentDiamonds.toString(),
        targetDiamondsText = input.targetDiamonds?.toString().orEmpty(),
        startDate = input.startDate,
        targetDate = input.targetDate,
        includeStartDate = input.includeStartDate,
        sources = input.sources,
        weeklyCalculationMode = input.weeklyCalculationMode,
        lastProjection = lastProjection,
        isLoading = false,
    )

    private fun DiamondSource.withEnabled(enabled: Boolean): DiamondSource = when (this) {
        is DailyMissionSource -> copy(enabled = enabled)
        is WeeklyMissionSource -> copy(enabled = enabled)
        is WeeklyPvpSource -> copy(enabled = enabled)
        is LoginCycleSource -> copy(enabled = enabled)
        is OneTimeEventSource -> copy(enabled = enabled)
        is CustomDailySource -> copy(enabled = enabled)
        is CustomWeeklySource -> copy(enabled = enabled)
        is CustomOneTimeSource -> copy(enabled = enabled)
    }

    companion object {
        fun factory(repository: PlannerRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    if (modelClass.isAssignableFrom(PlannerViewModel::class.java)) {
                        return PlannerViewModel(repository) as T
                    }
                    throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
                }
            }
    }
}

