package com.michaelnamara.kmmtemplate.core.repository.auth

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.common.EmptyResult
import com.michaelnamara.kmmtemplate.core.network.client.BearerTokenProvider
import com.michaelnamara.kmmtemplate.core.storage.AuthTokens
import com.michaelnamara.kmmtemplate.core.storage.TokenStore
import io.ktor.client.plugins.auth.providers.BearerTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 不需後端就能跑的示範登入（目前 App 預設使用）：任何帳號、非空密碼都能登入，
 * token 一樣加密保存在 TokenStore，所以重開 App 仍維持登入。
 * 接上真正的後端後，到 RepositoryModule 換成 DefaultAuthRepository。
 */
internal class DemoAuthRepository(
    private val tokenStore: TokenStore,
) : AuthRepository, BearerTokenProvider {

    override val sessionState: Flow<SessionState> = tokenStore.observe()
        .map { if (it == null) SessionState.LoggedOut else SessionState.LoggedIn }

    override suspend fun login(username: String, password: String): EmptyResult<DataError> {
        delay(500)
        if (password.isBlank()) {
            return AppResult.Failure(DataError.Network.Business(code = "INVALID_CREDENTIALS", message = "請輸入密碼"))
        }
        tokenStore.save(AuthTokens(accessToken = "demo-access-$username", refreshToken = "demo-refresh"))
        return AppResult.Success(Unit)
    }

    override suspend fun logout() = tokenStore.clear()

    override suspend fun loadTokens(): BearerTokens? =
        tokenStore.get()?.let { BearerTokens(it.accessToken, it.refreshToken) }

    override suspend fun refreshTokens(failedAccessToken: String?): BearerTokens? = loadTokens()
}
