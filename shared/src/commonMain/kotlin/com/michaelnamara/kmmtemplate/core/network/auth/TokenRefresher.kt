package com.michaelnamara.kmmtemplate.core.network.auth

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.storage.AuthTokens

/**
 * 呼叫後端的刷新 API。由 AuthRepository 的實作提供，網路層因此不需要知道 API 的路徑與欄位。
 * 何時刷新、結果如何保存由 [AuthTokenProvider] 決定，其他地方不要直接呼叫。
 */
fun interface TokenRefresher {
    suspend fun refresh(refreshToken: String): AppResult<AuthTokens, DataError.Network>
}
