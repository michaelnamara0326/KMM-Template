package com.michaelnamara.kmmtemplate.core.navigation

import androidx.navigation3.runtime.NavMetadataKey

/**
 * 標記這個頁面要隱藏底部 tab 列（例如結帳、全螢幕播放這類需要專注的頁面）。
 *
 * ```
 * entry<CheckoutKey>(metadata = metadata { put(HideTabBar, true) }) { … }
 * ```
 */
data object HideTabBar : NavMetadataKey<Boolean>
