package com.michaelnamara.kmmtemplate.core.network.api.auth

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.network.client.NetworkService
import com.michaelnamara.kmmtemplate.core.network.api.auth.request.LoginRequest
import com.michaelnamara.kmmtemplate.core.network.api.auth.request.RefreshTokenRequest
import com.michaelnamara.kmmtemplate.core.network.api.auth.response.TokenResponse

/** 取得 token 的 API。使用不帶 token 的 PublicApi client（見 NetworkModule）。 */
interface AuthApiService {

    suspend fun login(
        bodyParams: LoginRequest,
    ): AppResult<TokenResponse, DataError.Network>

    suspend fun refresh(
        bodyParams: RefreshTokenRequest,
    ): AppResult<TokenResponse, DataError.Network>
}

internal class AuthApiServiceImpl(
    network: NetworkService,
) : AuthApiService {

    private val network = network.withRootPath("auth")

    override suspend fun login(
        bodyParams: LoginRequest,
    ): AppResult<TokenResponse, DataError.Network> =
        network.post(
            path = "login",
            body = bodyParams,
        )

    override suspend fun refresh(
        bodyParams: RefreshTokenRequest,
    ): AppResult<TokenResponse, DataError.Network> =
        network.post(
            path = "refresh",
            body = bodyParams,
        )
}
