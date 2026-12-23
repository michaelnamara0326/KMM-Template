package com.michaelnamara.kmmtemplate.core.repository.auth.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 登入與刷新共用。有些後端刷新時不會回傳新的 refresh_token，所以是 nullable。 */
@Serializable
data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
)
