package de.yanneckreiss.mlkittutorial.reports

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.gas.data.GasCylinderRepository
import de.yanneckreiss.mlkittutorial.reports.domain.util.TrendsProjectionEngine
import de.yanneckreiss.mlkittutorial.reports.viewmodel.ReportsViewModel
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Progress 8.12: Reports never writes sample readings, and shows loading until Room answers. */
@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModelTest {

    private val repo = mockk<IEntryRepository>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun viewModel(initial: List<Entry>): ReportsViewModel {
        every { repo.getAllEntries() } returns MutableStateFlow(initial)
        return ReportsViewModel(repo, mockk<GasCylinderRepository>(relaxed = true), TrendsProjectionEngine())
    }

    @Test
    fun `empty database stays empty`() = runTest {
        val vm = viewModel(emptyList())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        coVerify(exactly = 0) { repo.insertList(any()) }
        coVerify(exactly = 0) { repo.insertSingle(any()) }
        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(0, state.loggedReadingsCount)
        assertFalse(state.dailyUsage.hasEnoughData)
    }

    @Test
    fun `real readings are shown as they are`() = runTest {
        val vm = viewModel(listOf(Entry(id = 1, date = "2026-11-01", meterReading = 100.0, description = "Electricity [kWh]")))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        coVerify(exactly = 0) { repo.insertList(any()) }
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun `loading until the first emission`() {
        every { repo.getAllEntries() } returns kotlinx.coroutines.flow.emptyFlow()
        val vm = ReportsViewModel(repo, mockk(relaxed = true), TrendsProjectionEngine())
        assertTrue(vm.uiState.value.isLoading)
    }
}
