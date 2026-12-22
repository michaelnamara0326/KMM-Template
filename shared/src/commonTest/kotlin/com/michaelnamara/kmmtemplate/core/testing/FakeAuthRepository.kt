package com.michaelnamara.kmmtemplate.core.testing

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.common.EmptyResult
import com.michaelnamara.kmmtemplate.core.repository.auth.AuthRepository
import com.michaelnamara.kmmtemplate.core.repository.auth.SessionState
import kotlinx.coroutines.flow.MutableStateFlow

/** 可控制登入結果的 [AuthRepository]，給 ViewModel 測試使用。 */
class FakeAuthRepository(
    var loginError: DataError? = null,
) : AuthRepository {

    override val sessionState = MutableStateFlow(SessionState.LoggedOut)

    val loginCalls = mutableListOf<Pair<String, String>>()
    var logoutCount = 0
        private set

    override suspend fun login(username: String, password: String): EmptyResult<DataError> {
        loginCalls += username to password
        loginError?.let { return AppResult.Failure(it) }
        sessionState.value = SessionState.LoggedIn
        return AppResult.Success(Unit)
    }

    override suspend fun logout() {
        logoutCount++
        sessionState.value = SessionState.LoggedOut
    }
}
