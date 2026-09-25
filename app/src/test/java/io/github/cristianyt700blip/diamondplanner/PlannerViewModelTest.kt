package io.github.cristianyt700blip.diamondplanner

import io.github.cristianyt700blip.diamondplanner.data.PlannerAppState
import io.github.cristianyt700blip.diamondplanner.data.PlannerRepository
import io.github.cristianyt700blip.diamondplanner.domain.CalculationInput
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
