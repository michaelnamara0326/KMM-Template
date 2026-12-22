package com.michaelnamara.kmmtemplate.feature.auth

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshots.Snapshot
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.testing.FakeAuthRepository
import com.michaelnamara.kmmtemplate.core.testing.MainDispatcherTest
import com.michaelnamara.kmmtemplate.core.repository.auth.SessionState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest : MainDispatcherTest() {

    @Test
    fun submitLogsInWithTrimmedUsername() = runTest(testDispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = LoginViewModel(repository)
        assertFalse(viewModel.canSubmit)

        viewModel.username.setTextAndPlaceCursorAtEnd(" ann ")
        viewModel.password.setTextAndPlaceCursorAtEnd("secret")
        assertTrue(viewModel.canSubmit)
        viewModel.onAction(LoginAction.Submit)
        advanceUntilIdle()

        assertEquals(listOf("ann" to "secret"), repository.loginCalls)
        assertEquals(SessionState.LoggedIn, repository.sessionState.value)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun failureIsShownAndClearedOnInput() = runTest(testDispatcher) {
        val repository = FakeAuthRepository(loginError = DataError.Network.Unauthorized)
        val viewModel = LoginViewModel(repository)
        viewModel.username.setTextAndPlaceCursorAtEnd("ann")
        viewModel.password.setTextAndPlaceCursorAtEnd("wrong")

        viewModel.onAction(LoginAction.Submit)
        advanceUntilIdle()
        assertEquals(DataError.Network.Unauthorized, viewModel.state.value.error)

        viewModel.password.setTextAndPlaceCursorAtEnd("right")
        // 測試中沒有 Compose runtime，需手動通知 snapshot 變更（App 執行時會自動處理）
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
        assertEquals(null, viewModel.state.value.error)
    }
}
