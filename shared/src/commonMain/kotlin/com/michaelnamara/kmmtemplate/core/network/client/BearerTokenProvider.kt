package com.michaelnamara.kmmtemplate.core.network.client

import io.ktor.client.plugins.auth.providers.BearerTokens

/**
 * 網路層向資料層取得 token 的介面，由 AuthRepository 實作。
 *
 * 只給「需要登入」的 HttpClient 使用；login / refresh 走另一個沒有驗證的 client，
 * 避免「刷新 token 的請求本身又要刷新 token」的循環。
 */
interface BearerTokenProvider {

    /** 每次送出請求前呼叫；未登入回傳 null。 */
    suspend fun loadTokens(): BearerTokens?

    /**
     * 收到 401 時呼叫。
     * @param failedAccessToken 這次失敗所使用的 access token，用來判斷是否已被其他請求刷新過。
     * @return 新的 token；回傳 null 代表刷新失敗，該請求會以 [com.michaelnamara.kmmtemplate.core.common.DataError.Network.Unauthorized] 結束。
     */
    suspend fun refreshTokens(failedAccessToken: String?): BearerTokens?
}
