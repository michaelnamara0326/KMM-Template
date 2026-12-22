package com.michaelnamara.kmmtemplate.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michaelnamara.kmmtemplate.core.repository.auth.AuthRepository
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    /** 登出後 sessionState 變成 LoggedOut，App 層會自動回到登入頁。 */
    fun logout() {
        viewModelScope.launch { authRepository.logout() }
    }
}
