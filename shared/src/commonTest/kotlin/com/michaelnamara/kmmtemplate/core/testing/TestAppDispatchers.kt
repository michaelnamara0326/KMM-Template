package com.michaelnamara.kmmtemplate.core.testing

import com.michaelnamara.kmmtemplate.core.common.AppDispatchers
import kotlinx.coroutines.test.TestDispatcher

/** 所有 dispatcher 都指向同一個 [TestDispatcher]，讓 runTest 能控制虛擬時間。 */
class TestAppDispatchers(dispatcher: TestDispatcher) : AppDispatchers {
    override val main = dispatcher
    override val io = dispatcher
    override val default = dispatcher
}
