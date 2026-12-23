package com.michaelnamara.kmmtemplate

import androidx.compose.runtime.Composable
import com.michaelnamara.kmmtemplate.core.designsystem.theme.AppTheme
import com.michaelnamara.kmmtemplate.navigation.AppNavigation

/**
 * Android 與 iOS 共用的根 Composable。Koin 需在呼叫前由平台端啟動（見 initKoin）。
 *
 * 需要登入的 App：在這裡依 AuthRepository.isLoggedIn 切換登入頁與主畫面，寫法見 README「加上登入」。
 */
@Composable
fun App() {
    AppTheme {
        AppNavigation()
    }
}
