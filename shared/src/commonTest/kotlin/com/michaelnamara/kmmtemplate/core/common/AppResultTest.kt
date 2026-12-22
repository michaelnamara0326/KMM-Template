package com.michaelnamara.kmmtemplate.core.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AppResultTest {

    @Test
    fun mapTransformsSuccess() {
        val result: AppResult<Int, DataError> = AppResult.Success(2)
        assertEquals(AppResult.Success(4), result.map { it * 2 })
    }

    @Test
    fun mapKeepsFailure() {
        val result: AppResult<Int, DataError> = AppResult.Failure(DataError.Network.NoInternet)
        assertEquals(AppResult.Failure(DataError.Network.NoInternet), result.map { it * 2 })
        assertNull(result.getOrNull())
    }

    @Test
    fun callbacksRunOnMatchingBranchOnly() {
        var success = 0
        var failure = 0
        AppResult.Success(1).onSuccess { success++ }.onFailure { failure++ }
        AppResult.Failure(DataError.Local.UNKNOWN).onSuccess { success++ }.onFailure { failure++ }
        assertEquals(1, success)
        assertEquals(1, failure)
    }
}
