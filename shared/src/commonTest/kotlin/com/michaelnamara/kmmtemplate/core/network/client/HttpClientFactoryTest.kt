package com.michaelnamara.kmmtemplate.core.network.client

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.testing.MockHttp
import com.michaelnamara.kmmtemplate.core.testing.respondJson
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.http.HttpHeaders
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

    @Test
    fun bearerTokenIsAttachedAndRefreshedOn401() = runTest {
        val tokens = RecordingTokenProvider()
        val http = MockHttp(tokenProvider = tokens) { request ->
            if (request.headers[HttpHeaders.Authorization] == "Bearer fresh") {
                respondJson("{}")
            } else {
                respondJson("{}", HttpStatusCode.Unauthorized)
            }
        }

        val result = http.network.get<Unit>(path = "me")

        assertEquals(AppResult.Success(Unit), result)
        assertEquals(listOf("Bearer stale", "Bearer fresh"), http.requests.map { it.headers[HttpHeaders.Authorization] })
        assertEquals(listOf<String?>("stale"), tokens.refreshCalls)
    }

    @Test
    fun failedRefreshEndsAsUnauthorized() = runTest {
        val tokens = RecordingTokenProvider(refreshed = null)
        val http = MockHttp(tokenProvider = tokens) { respondJson("{}", HttpStatusCode.Unauthorized) }

        val result = http.network.get<Unit>(path = "me")

        assertEquals(AppResult.Failure(DataError.Network.Unauthorized), result)
        assertEquals(1, http.requests.size)
    }

    private class RecordingTokenProvider(
        private val refreshed: BearerTokens? = BearerTokens("fresh", "refresh-2"),
    ) : BearerTokenProvider {
        private var current: BearerTokens? = BearerTokens("stale", "refresh-1")
        val refreshCalls = mutableListOf<String?>()

        override suspend fun loadTokens(): BearerTokens? = current

        override suspend fun refreshTokens(failedAccessToken: String?): BearerTokens? {
            refreshCalls += failedAccessToken
            current = refreshed
            return refreshed
        }
    }
}
