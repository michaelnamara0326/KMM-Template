package com.michaelnamara.kmmtemplate.core.repository.auth.request

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val username: String,
    val password: String,
)
