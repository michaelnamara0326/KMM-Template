package com.michaelnamara.kmmtemplate.core.repository.item

import com.michaelnamara.kmmtemplate.core.common.AppDispatchers
import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest

class DemoItemRepositoryTest {

    @Test
    fun getItemReturnsNotFoundForUnknownId() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = DemoItemRepository(object : AppDispatchers {
            override val main = dispatcher
            override val io = dispatcher
            override val default = dispatcher
        })

        assertIs<AppResult.Success<*>>(repository.getItem("item-1"))
        assertEquals(AppResult.Failure(DataError.Network.Http(404)), repository.getItem("missing"))
    }
}
