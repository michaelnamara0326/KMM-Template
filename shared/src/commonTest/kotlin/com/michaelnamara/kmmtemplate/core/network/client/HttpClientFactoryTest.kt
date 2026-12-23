package com.michaelnamara.kmmtemplate.core.network.client

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.testing.MockHttp
import com.michaelnamara.kmmtemplate.core.testing.respondJson
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class HttpClientFactoryTest {

    @Test
    fun idempotentRequestsAreRetriedOnServerError() = runTest {
        var calls = 0
        val http = MockHttp {
            calls++
            if (calls < 3) respondJson("{}", HttpStatusCode.ServiceUnavailable) else respondJson("{}")
        }

        val result = http.network.get<Unit>(path = "ping")

        assertEquals(AppResult.Success(Unit), result)
        assertEquals(3, http.requests.size)
    }

    @Test
    fun postIsNeverRetried() = runTest {
        val http = MockHttp { respondJson("{}", HttpStatusCode.ServiceUnavailable) }

        val result = http.network.post<Unit>(path = "orders")

        assertEquals(AppResult.Failure(DataError.Network.Http(503)), result)
        assertEquals(1, http.requests.size)
    }
}
