package com.michaelnamara.kmmtemplate.feature.auth

import com.michaelnamara.kmmtemplate.core.common.DataError

data class LoginUiState(
    val isLoading: Boolean = false,
    val error: DataError? = null,
)

sealed interface LoginAction {
    data object Submit : LoginAction
}
