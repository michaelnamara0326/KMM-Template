package com.michaelnamara.kmmtemplate.core.network.api.auth.request

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val username: String,
    val password: String,
)
