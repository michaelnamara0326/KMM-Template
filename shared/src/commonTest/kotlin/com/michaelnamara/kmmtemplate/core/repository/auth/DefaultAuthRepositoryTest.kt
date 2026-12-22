package com.michaelnamara.kmmtemplate.core.repository.auth

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.testing.FakeTokenStore
import com.michaelnamara.kmmtemplate.core.network.api.auth.AuthApiService
import com.michaelnamara.kmmtemplate.core.network.api.auth.request.LoginRequest
import com.michaelnamara.kmmtemplate.core.network.api.auth.request.RefreshTokenRequest
import com.michaelnamara.kmmtemplate.core.network.api.auth.response.TokenResponse
import com.michaelnamara.kmmtemplate.core.storage.AuthTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class DefaultAuthRepositoryTest {

    private val stored = AuthTokens(accessToken = "a1", refreshToken = "r1")

    @Test
    fun loginSavesTokensAndUpdatesSession() = runTest {
        val tokenStore = FakeTokenStore()
        val repository = DefaultAuthRepository(FakeAuthApi(), tokenStore)
        assertEquals(SessionState.LoggedOut, repository.sessionState.first())

        val result = repository.login("ann", "secret")

        assertEquals(AppResult.Success(Unit), result)
        assertEquals(AuthTokens("login-access", "login-refresh"), tokenStore.tokens.value)
        assertEquals(SessionState.LoggedIn, repository.sessionState.first())
    }

    @Test
    fun failedLoginKeepsLoggedOut() = runTest {
        val tokenStore = FakeTokenStore()
        val api = FakeAuthApi(loginResult = AppResult.Failure(DataError.Network.Unauthorized))
        val repository = DefaultAuthRepository(api, tokenStore)

        val result = repository.login("ann", "wrong")

        assertEquals(AppResult.Failure(DataError.Network.Unauthorized), result)
        assertNull(tokenStore.tokens.value)
    }

    @Test
    fun refreshSavesNewTokens() = runTest {
        val tokenStore = FakeTokenStore(stored)
        val api = FakeAuthApi()
        val repository = DefaultAuthRepository(api, tokenStore)

        val tokens = repository.refreshTokens(failedAccessToken = "a1")

        assertEquals("new-access" to "new-refresh", tokens?.accessToken to tokens?.refreshToken)
        assertEquals(listOf("r1"), api.refreshCalls)
        assertEquals(AuthTokens("new-access", "new-refresh"), tokenStore.tokens.value)
    }

    @Test
    fun refreshIsSkippedWhenAnotherRequestAlreadyRefreshed() = runTest {
        // 401 的請求用的是 a0，但儲存的已經是 a1（被其他請求刷新過）
        val tokenStore = FakeTokenStore(stored)
        val api = FakeAuthApi()
        val repository = DefaultAuthRepository(api, tokenStore)

        val tokens = repository.refreshTokens(failedAccessToken = "a0")

        assertEquals("a1" to "r1", tokens?.accessToken to tokens?.refreshToken)
        assertEquals(emptyList(), api.refreshCalls)
    }

    @Test
    fun rejectedRefreshTokenLogsOut() = runTest {
        val tokenStore = FakeTokenStore(stored)
        val api = FakeAuthApi(refreshResult = AppResult.Failure(DataError.Network.Unauthorized))
        val repository = DefaultAuthRepository(api, tokenStore)

        assertNull(repository.refreshTokens(failedAccessToken = "a1"))
        assertNull(tokenStore.tokens.value)
        assertEquals(SessionState.LoggedOut, repository.sessionState.first())
    }

    @Test
    fun networkFailureDuringRefreshKeepsSession() = runTest {
        val tokenStore = FakeTokenStore(stored)
        val api = FakeAuthApi(refreshResult = AppResult.Failure(DataError.Network.NoInternet))
        val repository = DefaultAuthRepository(api, tokenStore)

        assertNull(repository.refreshTokens(failedAccessToken = "a1"))
        assertEquals(stored, tokenStore.tokens.value)
    }

    private class FakeAuthApi(
        val loginResult: AppResult<TokenResponse, DataError.Network> =
            AppResult.Success(TokenResponse("login-access", "login-refresh")),
        val refreshResult: AppResult<TokenResponse, DataError.Network> =
            AppResult.Success(TokenResponse("new-access", "new-refresh")),
    ) : AuthApiService {
        val refreshCalls = mutableListOf<String>()

        override suspend fun login(bodyParams: LoginRequest) = loginResult

        override suspend fun refresh(bodyParams: RefreshTokenRequest): AppResult<TokenResponse, DataError.Network> {
            refreshCalls += bodyParams.refreshToken
            return refreshResult
        }
    }
}
