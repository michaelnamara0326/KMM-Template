package com.michaelnamara.kmmtemplate.core.repository.auth

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.common.EmptyResult
import com.michaelnamara.kmmtemplate.core.common.asEmptyResult
import com.michaelnamara.kmmtemplate.core.common.map
import com.michaelnamara.kmmtemplate.core.common.onSuccess
import com.michaelnamara.kmmtemplate.core.network.auth.TokenRefresher
import com.michaelnamara.kmmtemplate.core.network.client.NetworkService
import com.michaelnamara.kmmtemplate.core.repository.auth.request.LoginRequest
import com.michaelnamara.kmmtemplate.core.repository.auth.request.RefreshTokenRequest
import com.michaelnamara.kmmtemplate.core.repository.auth.response.TokenResponse
import com.michaelnamara.kmmtemplate.core.storage.AuthTokens
import com.michaelnamara.kmmtemplate.core.storage.TokenStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * 登入功能的入口，模板本身沒有畫面使用它。要做登入時，登入頁呼叫 [login]、App.kt 觀察 [isLoggedIn] 即可；
 * 帶 token 與 401 刷新由網路層的 AuthTokenProvider 處理。
 */
interface AuthRepository {
    /** 登入、登出，或 refresh token 失效時都會發出新值。 */
    val isLoggedIn: Flow<Boolean>
    suspend fun login(username: String, password: String): EmptyResult<DataError>
    suspend fun logout()
}

/**
 * 刷新 API 也在這裡，但只透過 [TokenRefresher] 提供給網路層，不放進 [AuthRepository]：
 * 刷新是自動的，feature 不需要也不應該自己呼叫。
 */
internal class DefaultAuthRepository(
    network: NetworkService,
    private val tokenStore: TokenStore,
) : AuthRepository, TokenRefresher {

    // login / refresh 都用不帶 token 的 PublicApi（見 RepositoryModule），否則刷新時 401 又會觸發刷新
    private val network = network.withRootPath("auth")

    override val isLoggedIn: Flow<Boolean> = tokenStore.observe()
        .map { it != null }
        .distinctUntilChanged()

    override suspend fun login(username: String, password: String): EmptyResult<DataError> =
        network.post<TokenResponse, LoginRequest>(path = "login", body = LoginRequest(username, password))
            // 後端沒有提供 refresh token 時存空字串：access token 過期後刷新會被拒絕，回到未登入
            .map { AuthTokens(accessToken = it.accessToken, refreshToken = it.refreshToken.orEmpty()) }
            .onSuccess { tokenStore.save(it) }
            .asEmptyResult()

    override suspend fun refresh(refreshToken: String): AppResult<AuthTokens, DataError.Network> =
        network.post<TokenResponse, RefreshTokenRequest>(path = "refresh", body = RefreshTokenRequest(refreshToken))
            // 有些後端刷新時不會換發新的 refresh token，沿用原本的
            .map { AuthTokens(accessToken = it.accessToken, refreshToken = it.refreshToken ?: refreshToken) }

    override suspend fun logout() {
        // 若後端有登出 API（作廢 refresh token），在這裡先呼叫
        tokenStore.clear()
    }
}
