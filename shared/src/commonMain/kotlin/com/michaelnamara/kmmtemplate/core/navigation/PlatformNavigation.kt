package com.michaelnamara.kmmtemplate.core.navigation

/** 各平台的導航慣例。 */
expect object PlatformNavigation {
    /**
     * 在 tab 第一頁按返回時，是否回到起始 tab。
     * Android（Material 慣例）：是，再按一次才離開 App。
     * iOS（HIG 慣例）：否，tab 第一頁沒有返回，切換 tab 不算「上一頁」。
     */
    val backNavigatesToStartTab: Boolean

    /**
     * 切換 tab 時是否使用 Nav3 的預設轉場。
     * Android 預設是淡入淡出，切 tab 也適用；iOS 預設是推頁的滑動，切 tab 時會像進入下一頁，
     * 所以 iOS 改為直接切換（與 UITabBarController 一致）。
     */
    val animateTabSwitch: Boolean
}
