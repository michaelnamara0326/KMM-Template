package com.michaelnamara.kmmtemplate.core.network.auth

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.storage.AuthTokens
import com.michaelnamara.kmmtemplate.core.testing.FakeTokenStore
import com.michaelnamara.kmmtemplate.core.testing.MockHttp
import com.michaelnamara.kmmtemplate.core.testing.respondJson
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** token 自動刷新的測試；刷新 API 本身（路徑、欄位）在 DefaultAuthRepositoryTest。 */
class AuthTokenProviderTest {

    private val stored = AuthTokens(accessToken = "a1", refreshToken = "r1")
    private val renewed = AuthTokens(accessToken = "a2", refreshToken = "r2")

    // ── 搭配 HttpClient：重送與併發由 Ktor 處理，這裡確認設定正確、升級 Ktor 後行為不變 ────

    @Test
    fun expiredTokenIsRefreshedAndRequestIsResent() = runTest {
        val tokenStore = FakeTokenStore(stored)
        val refresher = FakeRefresher(AppResult.Success(renewed))
        val http = expiringHttp(refresher, tokenStore)

        assertEquals(AppResult.Success(Unit), http.network.get<Unit>(path = "items"))

        assertEquals(listOf("Bearer a1", "Bearer a2"), http.requests.map { it.headers[HttpHeaders.Authorization] })
        assertEquals(listOf("r1"), refresher.calls)
        assertEquals(renewed, tokenStore.tokens.value)
    }

    @Test
    fun concurrentRequestsRefreshOnlyOnce() = runTest {
        val refresher = FakeRefresher(AppResult.Success(renewed), delayMillis = 50)
        // 回應時間錯開：有些 401 在刷新途中收到，有些在刷新完成後才收到
        val http = expiringHttp(refresher, FakeTokenStore(stored), responseDelayMillis = { index -> index * 20L })

        val results = getConcurrently(http)

        assertEquals(List(CONCURRENT_REQUESTS) { AppResult.Success(Unit) }, results)
        assertEquals(listOf("r1"), refresher.calls)
    }

    @Test
    fun tokenRefreshedByAnotherRequestIsReusedWithoutRefreshing() = runTest {
        val tokenStore = FakeTokenStore(stored)
        val refresher = FakeRefresher(AppResult.Success(AuthTokens("a3", "r3")))
        val http = MockHttp(tokenProvider = AuthTokenProvider(refresher, tokenStore)) { request ->
            if (request.headers[HttpHeaders.Authorization] == "Bearer a2") {
                respondJson("{}")
            } else {
                // 這個請求以 a1 送出後、收到 401 之前，其他請求已經換成 a2
                tokenStore.save(renewed)
                respondJson("{}", HttpStatusCode.Unauthorized)
            }
        }

        assertEquals(AppResult.Success(Unit), http.network.get<Unit>(path = "items"))
        assertEquals(emptyList(), refresher.calls)
        assertEquals(renewed, tokenStore.tokens.value)
    }

    @Test
    fun concurrentRequestsStopAfterRefreshTokenIsRejected() = runTest {
        val refresher = FakeRefresher(AppResult.Failure(DataError.Network.Unauthorized), delayMillis = 50)
        val http = expiringHttp(refresher, FakeTokenStore(stored))

        val results = getConcurrently(http)

        assertEquals(List(CONCURRENT_REQUESTS) { AppResult.Failure(DataError.Network.Unauthorized) }, results)
        assertEquals(listOf("r1"), refresher.calls)
    }

    /** App 不需要登入時，AuthenticatedApi client 就是一般的 client。 */
    @Test
    fun withoutTokensRequestsAreSentPlainAndNeverRefreshed() = runTest {
        val refresher = FakeRefresher(AppResult.Success(renewed))
        val http = MockHttp(tokenProvider = AuthTokenProvider(refresher, FakeTokenStore())) {
            respondJson("{}", HttpStatusCode.Unauthorized)
        }

        val result = http.network.get<Unit>(path = "items")

        assertEquals(AppResult.Failure(DataError.Network.Unauthorized), result)
        assertNull(http.requests.single().headers[HttpHeaders.Authorization])
        assertEquals(emptyList(), refresher.calls)
    }

    // ── 刷新規則 ─────────────────────────────────────────────────────

    @Test
    fun rejectedRefreshTokenClearsTokens() = runTest {
        listOf(
            DataError.Network.Unauthorized,
            DataError.Network.Http(400),
            DataError.Network.Http(403),
            DataError.Network.Business("INVALID_TOKEN"),
            DataError.Network.Business("INVALID_TOKEN", statusCode = 401),
        ).forEach { error -> assertNull(tokensAfterFailedRefresh(error), "$error") }
    }

    @Test
    fun temporaryFailureKeepsTokens() = runTest {
        listOf(
            DataError.Network.NoInternet,
            DataError.Network.Timeout,
            DataError.Network.Http(408),
            DataError.Network.Http(429),
            DataError.Network.Http(500),
            DataError.Network.Business("INTERNAL", statusCode = 500),
        ).forEach { error -> assertEquals(stored, tokensAfterFailedRefresh(error), "$error") }
    }

    @Test
    fun logoutDuringRefreshIsNotUndone() = runTest {
        val tokenStore = FakeTokenStore(stored)
        val refresher = TokenRefresher {
            tokenStore.clear()
            AppResult.Success(renewed)
        }

        assertNull(AuthTokenProvider(refresher, tokenStore).refreshTokens(failedAccessToken = "a1"))
        assertNull(tokenStore.tokens.value)
    }

    private suspend fun tokensAfterFailedRefresh(error: DataError.Network): AuthTokens? {
        val tokenStore = FakeTokenStore(stored)
        val provider = AuthTokenProvider(FakeRefresher(AppResult.Failure(error)), tokenStore)
        assertNull(provider.refreshTokens(failedAccessToken = "a1"))
        return tokenStore.tokens.value
    }

    /** 後端只接受新的 token（a2），其餘一律 401。path 的最後一段是請求編號。 */
    private fun expiringHttp(
        refresher: TokenRefresher,
        tokenStore: FakeTokenStore,
        responseDelayMillis: (index: Int) -> Long = { 0 },
    ) = MockHttp(tokenProvider = AuthTokenProvider(refresher, tokenStore)) { request ->
        delay(responseDelayMillis(request.url.encodedPath.substringAfterLast('/').toIntOrNull() ?: 0))
        val authorized = request.headers[HttpHeaders.Authorization] == "Bearer a2"
        respondJson("{}", if (authorized) HttpStatusCode.OK else HttpStatusCode.Unauthorized)
    }

    /** 用真實的 dispatcher 執行：runTest 的虛擬時間會跳過 delay，請求就不會真的重疊。 */
    private suspend fun getConcurrently(http: MockHttp) = withContext(Dispatchers.Default) {
        List(CONCURRENT_REQUESTS) { index -> async { http.network.get<Unit>(path = "$index") } }.awaitAll()
    }

    private class FakeRefresher(
        private val result: AppResult<AuthTokens, DataError.Network>,
        private val delayMillis: Long = 0,
    ) : TokenRefresher {
        val calls = mutableListOf<String>()

        override suspend fun refresh(refreshToken: String): AppResult<AuthTokens, DataError.Network> {
            calls += refreshToken
            delay(delayMillis)
            return result
        }
    }

    private companion object {
        const val CONCURRENT_REQUESTS = 5
    }
}
