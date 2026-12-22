package com.michaelnamara.kmmtemplate.core.repository.auth

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.common.EmptyResult
import com.michaelnamara.kmmtemplate.core.common.asEmptyResult
import com.michaelnamara.kmmtemplate.core.common.map
import com.michaelnamara.kmmtemplate.core.common.onSuccess
import com.michaelnamara.kmmtemplate.core.network.client.BearerTokenProvider
import com.michaelnamara.kmmtemplate.core.network.api.auth.AuthApiService
import com.michaelnamara.kmmtemplate.core.network.api.auth.request.LoginRequest
import com.michaelnamara.kmmtemplate.core.network.api.auth.request.RefreshTokenRequest
import com.michaelnamara.kmmtemplate.core.network.api.auth.response.TokenResponse
import com.michaelnamara.kmmtemplate.core.storage.AuthTokens
import com.michaelnamara.kmmtemplate.core.storage.TokenStore
import io.ktor.client.plugins.auth.providers.BearerTokens
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class SessionState {
    /** 啟動時尚未讀到儲存的 token。 */
    Unknown,
    LoggedIn,
    LoggedOut,
}

/**
 * 登入狀態的唯一來源。App 依 [sessionState] 決定顯示登入頁或主畫面；
 * token 失效且刷新失敗時會自動變成 [SessionState.LoggedOut]。
 */
interface AuthRepository {
    val sessionState: Flow<SessionState>
    suspend fun login(username: String, password: String): EmptyResult<DataError>
    suspend fun logout()
}

/**
 * 走後端 API 的實作。同時實作 [BearerTokenProvider]，讓 token 的讀取、保存、刷新集中在一處。
 */
internal class DefaultAuthRepository(
    private val authApi: AuthApiService,
    private val tokenStore: TokenStore,
) : AuthRepository, BearerTokenProvider {

    private val refreshMutex = Mutex()

    override val sessionState: Flow<SessionState> = tokenStore.observe()
        .map { tokens -> if (tokens == null) SessionState.LoggedOut else SessionState.LoggedIn }
        .distinctUntilChanged()

    override suspend fun login(username: String, password: String): EmptyResult<DataError> =
        authApi.login(LoginRequest(username = username, password = password))
            .map { it.toAuthTokens() }
            .onSuccess { tokenStore.save(it) }
            .asEmptyResult()

    override suspend fun logout() {
        // 若後端有登出 API（作廢 refresh token），在這裡先呼叫
        tokenStore.clear()
    }

    override suspend fun loadTokens(): BearerTokens? = tokenStore.get()?.toBearerTokens()

    override suspend fun refreshTokens(failedAccessToken: String?): BearerTokens? = refreshMutex.withLock {
        val current = tokenStore.get() ?: return null

        // 多個請求同時 401 時，只有第一個真的去刷新；其餘直接使用已刷新的 token
        if (failedAccessToken != null && current.accessToken != failedAccessToken) {
            return current.toBearerTokens()
        }

        when (val result = authApi.refresh(RefreshTokenRequest(current.refreshToken))) {
            is AppResult.Success -> {
                val refreshed = result.data.toAuthTokens()
                tokenStore.save(refreshed)
                refreshed.toBearerTokens()
            }
            is AppResult.Failure -> {
                // refresh token 本身失效 → 登出；網路問題則保留，讓使用者稍後重試
                if (result.error.isSessionExpired()) tokenStore.clear()
                null
            }
        }
    }

    private fun DataError.Network.isSessionExpired(): Boolean = when (this) {
        DataError.Network.Unauthorized -> true
        is DataError.Network.Http -> statusCode in 400..499
        is DataError.Network.Business -> true
        else -> false
    }
}

private fun AuthTokens.toBearerTokens() = BearerTokens(accessToken = accessToken, refreshToken = refreshToken)

private fun TokenResponse.toAuthTokens() = AuthTokens(accessToken = accessToken, refreshToken = refreshToken)
