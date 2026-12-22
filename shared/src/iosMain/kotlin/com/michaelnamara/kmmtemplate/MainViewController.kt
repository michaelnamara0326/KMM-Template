package com.michaelnamara.kmmtemplate

import androidx.compose.ui.window.ComposeUIViewController
import com.michaelnamara.kmmtemplate.di.initKoin

/** iOS 進入點：在 iOSApp.init() 呼叫，Swift 名稱為 `MainViewControllerKt.doInitKoinIos()`。 */
fun initKoinIos() {
    initKoin()
}

fun MainViewController() = ComposeUIViewController { App() }
