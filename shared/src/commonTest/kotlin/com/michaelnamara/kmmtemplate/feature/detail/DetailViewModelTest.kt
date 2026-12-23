package com.michaelnamara.kmmtemplate.feature.detail

import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.testing.FakeItemRepository
import com.michaelnamara.kmmtemplate.core.testing.MainDispatcherTest
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class DetailViewModelTest : MainDispatcherTest() {

    @Test
    fun loadsItemById() = runTest(testDispatcher) {
        val viewModel = DetailViewModel("2", FakeItemRepository())
        testScheduler.advanceUntilIdle()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(FakeItemRepository.sampleItems[1], state.item)
    }

    @Test
    fun unknownIdShowsNotFound() = runTest(testDispatcher) {
        val viewModel = DetailViewModel("missing", FakeItemRepository())
        testScheduler.advanceUntilIdle()

        assertEquals(DataError.Network.Http(404), viewModel.state.value.error)
    }
}
