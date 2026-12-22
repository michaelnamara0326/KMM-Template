package com.michaelnamara.kmmtemplate.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

/**
 * ViewModel 測試的基底類別：把 Dispatchers.Main（viewModelScope 使用）換成測試 dispatcher。
 *
 * ```
 * class HomeViewModelTest : MainDispatcherTest() {
 *     @Test fun loads() = runTest { ... }
 * }
 * ```
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class MainDispatcherTest(
    val testDispatcher: TestDispatcher = StandardTestDispatcher(),
) {
    val testDispatchers = TestAppDispatchers(testDispatcher)

    @BeforeTest
    fun setUpMainDispatcher() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDownMainDispatcher() {
        Dispatchers.resetMain()
    }
}
