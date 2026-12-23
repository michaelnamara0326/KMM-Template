package com.michaelnamara.kmmtemplate.core.network.auth

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.storage.AuthTokens
import com.michaelnamara.kmmtemplate.core.storage.TokenStore
import io.ktor.client.plugins.auth.providers.BearerTokens

/**
 * 提供 token 給 Ktor 的 bearer 驗證（見 HttpClientFactory）。
 *
 * 帶上 token、401 時觸發刷新、重送原請求、讓同時多個 401 排隊刷新，都由 Ktor 處理；
 * 這裡只負責 Ktor 不知道的事：token 存在哪裡，以及刷新成功或失敗後要保存還是清掉。
 * 實際呼叫哪支刷新 API 由 [TokenRefresher] 提供。
 */
class AuthTokenProvider(
    private val refresher: TokenRefresher,
    private val tokenStore: TokenStore,
) {

    /** 沒有 token（未登入，或 App 不需要登入）時回傳 null，請求就不帶 token。 */
    suspend fun loadTokens(): BearerTokens? = tokenStore.get()?.toBearerTokens()

    /**
     * @param failedAccessToken 收到 401 的請求實際送出的 access token。
     * @return 新的 token；null 代表沒有刷新成功，原請求會以 [DataError.Network.Unauthorized] 結束。
     */
    suspend fun refreshTokens(failedAccessToken: String?): BearerTokens? {
        val current = tokenStore.get() ?: return null

        // 送出後 token 已被其他請求刷新過，直接用新的重送。
        // Ktor 會擋掉大部分的重複刷新，但剛刷新完的瞬間收到 401 時仍會漏掉
        if (failedAccessToken != null && failedAccessToken != current.accessToken) return current.toBearerTokens()

        val result = refresher.refresh(current.refreshToken)

        // 等待期間使用者已登出或重新登入：丟棄這次的結果，不覆蓋目前的狀態
        if (tokenStore.get() != current) return null

        return when (result) {
            is AppResult.Success -> {
                tokenStore.save(result.data)
                result.data.toBearerTokens()
            }
            is AppResult.Failure -> {
                // 只有 refresh token 本身失效才登出；網路問題、限流、後端故障都保留，讓使用者稍後重試
                if (result.error.isRefreshTokenRejected()) tokenStore.clear()
                null
            }
        }
    }

    private fun DataError.Network.isRefreshTokenRejected(): Boolean = when (this) {
        DataError.Network.Unauthorized -> true
        is DataError.Network.Http -> statusCode in RejectedStatusCodes
        // 沒有狀態碼代表 2xx 但 envelope 標示失敗，也就是後端明確拒絕
        is DataError.Network.Business -> statusCode == null || statusCode in RejectedStatusCodes
        else -> false
    }

    private companion object {
        val RejectedStatusCodes = setOf(400, 401, 403)
    }
}

private fun AuthTokens.toBearerTokens() = BearerTokens(accessToken = accessToken, refreshToken = refreshToken)
