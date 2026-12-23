package com.michaelnamara.kmmtemplate.core.repository.auth

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.storage.AuthTokens
import com.michaelnamara.kmmtemplate.core.testing.FakeTokenStore
import com.michaelnamara.kmmtemplate.core.testing.MockHttp
import com.michaelnamara.kmmtemplate.core.testing.bodyText
import com.michaelnamara.kmmtemplate.core.testing.respondJson
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DefaultAuthRepositoryTest {

    @Test
    fun loginSavesTokensAndLogoutClearsThem() = runTest {
        val tokenStore = FakeTokenStore()
        val http = MockHttp { respondJson("""{"access_token":"login-access","refresh_token":"login-refresh"}""") }
        val repository = DefaultAuthRepository(http.network, tokenStore)
        assertFalse(repository.isLoggedIn.first())

        assertEquals(AppResult.Success(Unit), repository.login("ann", "secret"))
        assertEquals("/v1/auth/login", http.lastRequest.url.encodedPath)
        assertEquals("""{"username":"ann","password":"secret"}""", http.lastRequest.bodyText)
        assertEquals(AuthTokens("login-access", "login-refresh"), tokenStore.tokens.value)
        assertTrue(repository.isLoggedIn.first())

        repository.logout()
        assertNull(tokenStore.tokens.value)
        assertFalse(repository.isLoggedIn.first())
    }

    @Test
    fun refreshCallsApiAndReturnsNewTokens() = runTest {
        val http = MockHttp { respondJson("""{"access_token":"a2","refresh_token":"r2"}""") }

        val result = DefaultAuthRepository(http.network, FakeTokenStore()).refresh("r1")

        assertEquals(AppResult.Success(AuthTokens("a2", "r2")), result)
        assertEquals("/v1/auth/refresh", http.lastRequest.url.encodedPath)
        assertEquals("""{"refresh_token":"r1"}""", http.lastRequest.bodyText)
    }

    @Test
    fun refreshKeepsOldRefreshTokenWhenBackendDoesNotRotateIt() = runTest {
        val http = MockHttp { respondJson("""{"access_token":"a2"}""") }

        val result = DefaultAuthRepository(http.network, FakeTokenStore()).refresh("r1")

        assertEquals(AppResult.Success(AuthTokens("a2", "r1")), result)
    }

    @Test
    fun failedLoginKeepsLoggedOut() = runTest {
        val tokenStore = FakeTokenStore()
        val http = MockHttp { respondJson("{}", HttpStatusCode.Unauthorized) }
        val repository = DefaultAuthRepository(http.network, tokenStore)

        assertEquals(AppResult.Failure(DataError.Network.Unauthorized), repository.login("ann", "wrong"))
        assertNull(tokenStore.tokens.value)
    }
}
