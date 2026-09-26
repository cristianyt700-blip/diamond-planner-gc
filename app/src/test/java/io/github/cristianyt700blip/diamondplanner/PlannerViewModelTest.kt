package io.github.cristianyt700blip.diamondplanner

import io.github.cristianyt700blip.diamondplanner.data.PlannerAppState
import io.github.cristianyt700blip.diamondplanner.data.PlannerRepository
import io.github.cristianyt700blip.diamondplanner.domain.CalculationInput
import io.github.cristianyt700blip.diamondplanner.domain.DailyMissionSource
import io.github.cristianyt700blip.diamondplanner.domain.DiamondSource
import io.github.cristianyt700blip.diamondplanner.domain.FlowStep
import io.github.cristianyt700blip.diamondplanner.domain.SpecialLoginSource
import io.github.cristianyt700blip.diamondplanner.domain.reviewAmount
import io.github.cristianyt700blip.diamondplanner.domain.reviewSources
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlannerViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun formAndCalculationStateAreExposedByViewModel() = runTest(dispatcher) {
        val repository = FakePlannerRepository()
        val viewModel = PlannerViewModel(repository)
        advanceUntilIdle()

        viewModel.updateCurrentDiamonds("42")
        viewModel.calculate(save = false)

        assertEquals("42", viewModel.uiState.value.currentDiamondsText)
        assertEquals(42L, viewModel.uiState.value.lastProjection?.projectedDiamonds)
    }

    @Test
    fun theFlowRefusesToLeaveStepOneWhileTheDiamondsAreInvalid() = runTest(dispatcher) {
        val viewModel = PlannerViewModel(FakePlannerRepository())
        advanceUntilIdle()

        // A blank goal is invalid, so "next" only reveals the messages and stays on step 1.
        viewModel.requestNextStep()

        assertEquals(FlowStep.DIAMONDS, viewModel.uiState.value.flowStep)
        assertTrue(viewModel.uiState.value.showFlowErrors)
        assertTrue(viewModel.uiState.value.diamondStepErrors().hasAny)
    }

    @Test
    fun movingForwardAndBackwardKeepsEverythingThePlayerTyped() = runTest(dispatcher) {
        val viewModel = PlannerViewModel(FakeRepositoryWithSources())
        advanceUntilIdle()

        viewModel.updateCurrentDiamonds("750")
        viewModel.updateTargetDiamonds("1000")
        viewModel.updateSourceAmount("daily_missions", 7L)

        viewModel.requestNextStep()
        assertEquals(FlowStep.PERMANENT_SOURCES, viewModel.uiState.value.flowStep)

        viewModel.requestPreviousStep()
        assertEquals(FlowStep.DIAMONDS, viewModel.uiState.value.flowStep)

        // Going back and forth never loses a single value.
        assertEquals("750", viewModel.uiState.value.currentDiamondsText)
        assertEquals("1000", viewModel.uiState.value.targetDiamondsText)
        assertEquals(7L, viewModel.uiState.value.sources.single { it.id == "daily_missions" }.amount)
    }

    @Test
    fun theFirstStepCannotBeWentBackFromAndTheLastOneCannotBeLeft() = runTest(dispatcher) {
        val viewModel = PlannerViewModel(FakePlannerRepository())
        advanceUntilIdle()

        viewModel.requestPreviousStep()
        assertEquals(FlowStep.DIAMONDS, viewModel.uiState.value.flowStep)

        viewModel.goToStep(FlowStep.RESULT)
        viewModel.requestNextStep()
        assertEquals(FlowStep.RESULT, viewModel.uiState.value.flowStep)
    }

    @Test
    fun calculatingFromTheReviewIsBlockedWhileStepOneHasErrors() = runTest(dispatcher) {
        val viewModel = PlannerViewModel(FakePlannerRepository())
        advanceUntilIdle()
        viewModel.goToStep(FlowStep.REVIEW)

        // No goal typed yet, so the flow sends the player back to step 1 and calculates nothing.
        viewModel.calculateFromReview()

        assertEquals(FlowStep.DIAMONDS, viewModel.uiState.value.flowStep)
        assertEquals(null, viewModel.uiState.value.lastProjection)
    }

    @Test
    fun calculatingFromTheReviewStoresTheResultAndOpensTheLastStep() = runTest(dispatcher) {
        val viewModel = PlannerViewModel(FakePlannerRepository())
        advanceUntilIdle()
        viewModel.updateCurrentDiamonds("750")
        viewModel.updateTargetDiamonds("1000")
        // The stored period already ended, so a future target is needed before the flow allows it.
        viewModel.updateTargetDate(LocalDate.now().plusDays(30))
        viewModel.goToStep(FlowStep.REVIEW)

        viewModel.calculateFromReview()

        assertEquals(FlowStep.RESULT, viewModel.uiState.value.flowStep)
        assertEquals(750L, viewModel.uiState.value.lastProjection?.currentDiamonds)
    }

    @Test
    fun switchingASourceOffByIdKeepsItStoredAndOnlyExcludesIt() = runTest(dispatcher) {
        val viewModel = PlannerViewModel(FakeRepositoryWithSources())
        advanceUntilIdle()
        val before = viewModel.uiState.value.sources.size

        viewModel.setSourceEnabledById("daily_missions", false)

        val sources = viewModel.uiState.value.sources
        assertEquals(before, sources.size)
        assertEquals(false, sources.single { it.id == "daily_missions" }.enabled)
    }

    @Test
    fun aNegativeAmountIsNeverStoredInASource() = runTest(dispatcher) {
        val viewModel = PlannerViewModel(FakeRepositoryWithSources())
        advanceUntilIdle()
        val before = viewModel.uiState.value.sources.single { it.id == "daily_missions" }.amount

        viewModel.updateSourceAmount("daily_missions", -5L)

        assertEquals(before, viewModel.uiState.value.sources.single { it.id == "daily_missions" }.amount)
    }

    @Test
    fun theFlowPicksUpASourceEditedOutsideIt() = runTest(dispatcher) {
        val repository = FakeRepositoryWithSources()
        val viewModel = PlannerViewModel(repository)
        advanceUntilIdle()

        // The player edits the source from the Fuentes tab and comes back to Calcular.
        repository.replaceSources(
            listOf(
                DailyMissionSource("daily_missions", amount = 11L),
                SpecialLoginSource("special_login", amount = 7L, startDate = LocalDate.now()),
            ),
        )
        viewModel.refreshFromRepository()
        advanceUntilIdle()

        val reviewed = viewModel.uiState.value.sources.reviewSources().map { it.id }
        assertEquals(listOf("daily_missions", "special_login"), reviewed)
        assertEquals(11L, viewModel.uiState.value.sources.reviewSources().first().reviewAmount())
    }

    @Test
    fun refreshingKeepsWhatThePlayerIsTypingAndNeverResetsASource() = runTest(dispatcher) {
        val repository = FakeRepositoryWithSources()
        val viewModel = PlannerViewModel(repository)
        advanceUntilIdle()
        viewModel.updateCurrentDiamonds("750")
        viewModel.setSourceEnabledById("daily_missions", false)

        viewModel.refreshFromRepository()
        advanceUntilIdle()

        // The unfinished answer survives, and no source is switched back on or deleted.
        assertEquals("750", viewModel.uiState.value.currentDiamondsText)
        assertEquals(false, viewModel.uiState.value.sources.single { it.id == "daily_missions" }.enabled)
    }

    @Test
    fun aSourceDisabledInTheFlowIsSavedAndStaysDisabledOnTheNextRead() = runTest(dispatcher) {
        val repository = FakeRepositoryWithSources()
        val viewModel = PlannerViewModel(repository)
        advanceUntilIdle()

        viewModel.setSourceEnabledById("daily_missions", false)
        viewModel.saveConfiguration()
        viewModel.refreshFromRepository()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.sources.reviewSources().isEmpty())
    }
}

private class FakePlannerRepository : PlannerRepository {
    private val stateFlow = MutableStateFlow(
        PlannerAppState(
            input = CalculationInput(
                currentDiamonds = 5L,
                startDate = LocalDate.of(2025, 1, 1),
                targetDate = LocalDate.of(2025, 1, 1),
            ),
        ),
    )

    override val state: Flow<PlannerAppState> = stateFlow

    override suspend fun save(state: PlannerAppState) {
        stateFlow.value = state
    }
}

/**
 * A repository whose stored period still runs, so the flow validation of the target date passes and
 * the preset sources can be edited.
 */
private class FakeRepositoryWithSources : PlannerRepository {
    private val stateFlow = MutableStateFlow(
        PlannerAppState(
            input = CalculationInput(
                currentDiamonds = 5L,
                startDate = LocalDate.now(),
                targetDate = LocalDate.now().plusDays(30),
                sources = listOf(DailyMissionSource("daily_missions", amount = 4L)),
            ),
        ),
    )

    override val state: Flow<PlannerAppState> = stateFlow

    override suspend fun save(state: PlannerAppState) {
        stateFlow.value = state
    }

    /** Simulates an edit made outside the guided flow, as the Fuentes tab does. */
    fun replaceSources(sources: List<DiamondSource>) {
        stateFlow.value = stateFlow.value.copy(
            input = stateFlow.value.input.copy(sources = sources),
        )
    }
}
