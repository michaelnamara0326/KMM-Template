package com.michaelnamara.kmmtemplate.feature.auth

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michaelnamara.kmmtemplate.core.common.onFailure
import com.michaelnamara.kmmtemplate.core.repository.auth.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 輸入框內容用 [TextFieldState] 放在 ViewModel：畫面重建時不會遺失，也不需要逐字送 Action。
 *
 * 登入成功後不需要自己導航：AuthRepository 的 sessionState 會變成 LoggedIn，
 * App 層據此切換到主畫面。
 */
class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    val username = TextFieldState()
    val password = TextFieldState()

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    val canSubmit: Boolean
        get() = username.text.isNotBlank() && password.text.isNotEmpty() && !_state.value.isLoading

    init {
        // 使用者修改輸入時清掉上一次的錯誤訊息
        viewModelScope.launch {
            snapshotFlow { username.text.toString() to password.text.toString() }
                .drop(1)
                .collect { _state.update { it.copy(error = null) } }
        }
    }

    fun onAction(action: LoginAction) {
        when (action) {
            LoginAction.Submit -> login()
        }
    }

    private fun login() {
        if (!canSubmit) return
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            authRepository.login(username.text.toString().trim(), password.text.toString())
                .onFailure { error -> _state.update { it.copy(error = error) } }
            _state.update { it.copy(isLoading = false) }
        }
    }
}
