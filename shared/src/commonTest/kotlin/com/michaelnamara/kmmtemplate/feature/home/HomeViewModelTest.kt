package com.michaelnamara.kmmtemplate.feature.home

import app.cash.turbine.test
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.testing.FakeItemRepository
import com.michaelnamara.kmmtemplate.core.testing.MainDispatcherTest
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HomeViewModelTest : MainDispatcherTest() {

    private val repository = FakeItemRepository()

    @Test
    fun loadsItemsOnInit() = runTest(testDispatcher) {
        val viewModel = HomeViewModel(repository)

        viewModel.state.test {
            assertEquals(HomeUiState(), awaitItem())
            assertTrue(awaitItem().isLoading)
            val loaded = awaitItem()
            assertEquals(FakeItemRepository.sampleItems, loaded.items)
            assertNull(loaded.error)
        }
    }

    @Test
    fun exposesErrorAndRecoversOnRefresh() = runTest(testDispatcher) {
        repository.error = DataError.Network.NoInternet
        val viewModel = HomeViewModel(repository)
        testScheduler.advanceUntilIdle()
        assertEquals(DataError.Network.NoInternet, viewModel.state.value.error)

        repository.error = null
        viewModel.onAction(HomeAction.Refresh)
        testScheduler.advanceUntilIdle()

        assertNull(viewModel.state.value.error)
        assertEquals(FakeItemRepository.sampleItems, viewModel.state.value.items)
        assertEquals(2, repository.getItemsCallCount)
    }
}
