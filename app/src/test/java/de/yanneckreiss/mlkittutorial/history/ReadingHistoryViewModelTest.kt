package de.yanneckreiss.mlkittutorial.history

import androidx.lifecycle.SavedStateHandle
import de.yanneckreiss.mlkittutorial.entry.data.local.Entry
import de.yanneckreiss.mlkittutorial.entry.data.local.UtilityType
import de.yanneckreiss.mlkittutorial.entry.domain.repository.IEntryRepository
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReadingHistoryViewModelTest {

    private val repo = mockk<IEntryRepository>(relaxed = true)

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())
    @After fun tearDown() = Dispatchers.resetMain()

    private fun vm(arg: String?) = ReadingHistoryViewModel(repo, SavedStateHandle(mapOf(ReadingHistoryViewModel.ARG_UTILITY to arg)))

    @Test
    fun opensOnTheRequestedUtilityAndSwitches() = runTest {
        every { repo.getAllEntries() } returns MutableStateFlow(listOf(Entry(id = 7, date = "2026-11-20", meterReading = 5.0, description = "Water [L]")))
        val vm = vm("WATER")
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        assertEquals(UtilityType.WATER, vm.uiState.value.utility)
        assertEquals(listOf(7), vm.uiState.value.rows.map { it.id })
        vm.selectUtility(UtilityType.ELECTRICITY)
        assertTrue(vm.uiState.value.rows.isEmpty())
        assertEquals(UtilityType.ELECTRICITY, vm("PROPANE").uiState.value.utility) // gas isn't offered
    }

    @Test
    fun deleteRemovesTheReadingAndUnlocksTheDialog() = runTest {
        every { repo.getAllEntries() } returns MutableStateFlow(emptyList())
        val vm = vm(null)
        var closed = false
        vm.delete(42) { closed = true }
        coVerify(exactly = 1) { repo.deleteById(42) }
        assertTrue(closed)
        assertNull(vm.deleting.value)
    }
}
