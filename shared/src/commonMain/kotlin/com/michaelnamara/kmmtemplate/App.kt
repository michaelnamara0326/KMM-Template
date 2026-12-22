package com.michaelnamara.kmmtemplate

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.michaelnamara.kmmtemplate.core.designsystem.theme.AppTheme
import com.michaelnamara.kmmtemplate.feature.auth.LoginRoute
import com.michaelnamara.kmmtemplate.navigation.AppNavigation
import com.michaelnamara.kmmtemplate.core.repository.auth.AuthRepository
import com.michaelnamara.kmmtemplate.core.repository.auth.SessionState
import org.koin.compose.koinInject

/**
 * Android 與 iOS 共用的根 Composable。Koin 需在呼叫前由平台端啟動（見 initKoin）。
 *
 * 依登入狀態切換登入頁與主畫面。登出（或 token 刷新失敗）時 AppNavigation 被移除，
 * 各 tab 的返回堆疊會一併清空，重新登入後從頭開始。
 * App 不需要登入時，直接呼叫 AppNavigation() 即可。
 */
@Composable
fun App() {
    AppTheme {
        val authRepository = koinInject<AuthRepository>()
        val session by authRepository.sessionState.collectAsStateWithLifecycle(SessionState.Unknown)
        when (session) {
            // 讀取儲存的 token 只需要幾毫秒，先顯示空白背景避免閃過登入頁
            SessionState.Unknown -> Surface(Modifier.fillMaxSize()) {}
            SessionState.LoggedOut -> LoginRoute()
            SessionState.LoggedIn -> AppNavigation()
        }
    }
}
