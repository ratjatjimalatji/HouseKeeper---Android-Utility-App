package de.yanneckreiss.mlkittutorial.reports

import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
import de.yanneckreiss.mlkittutorial.gas.data.GasCylinderRepository
import de.yanneckreiss.mlkittutorial.reports.viewmodel.ReportsViewModel
import de.yanneckreiss.mlkittutorial.tariff.TariffStore
import de.yanneckreiss.mlkittutorial.tariff.Tariffs
import de.yanneckreiss.mlkittutorial.topup.data.TopUpRepository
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
    private val gasRepo = mockk<GasCylinderRepository>(relaxed = true).also {
        every { it.cylinderHistory } returns MutableStateFlow(emptyList())
    }
    private val tariffStore = mockk<TariffStore>().also {
        every { it.tariffs } returns MutableStateFlow(Tariffs())
    }
    private val topUpRepo = mockk<TopUpRepository>().also {
        every { it.topUps } returns MutableStateFlow(emptyList())
    }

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
        return ReportsViewModel(repo, gasRepo, tariffStore, topUpRepo)
    }

    @Test
    fun `empty database stays empty`() = runTest {
        val vm = viewModel(emptyList())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        coVerify(exactly = 0) { repo.insertList(any()) }
        coVerify(exactly = 0) { repo.insertSingle(any()) }
        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertEquals(0, state.stats.readingsInMonth)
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
        val vm = ReportsViewModel(repo, gasRepo, tariffStore, topUpRepo)
        assertTrue(vm.uiState.value.isLoading)
    }
}
