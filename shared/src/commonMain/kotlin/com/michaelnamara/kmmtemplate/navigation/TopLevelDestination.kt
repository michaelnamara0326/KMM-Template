package com.michaelnamara.kmmtemplate.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import com.michaelnamara.kmmtemplate.feature.home.navigation.HomeKey
import com.michaelnamara.kmmtemplate.feature.settings.navigation.SettingsKey

/**
 * 底部 tab。順序就是顯示順序；第一個是起始 tab（Android 按返回時最後會回到這裡）。
 * 新增 tab：在這裡加一項，並在 AppNavigation 的 entryProvider 接上它的 entry。
 */
internal enum class TopLevelDestination(
    val key: NavKey,
    val label: String,
    val icon: ImageVector,
) {
    HOME(HomeKey, "Home", Icons.Filled.Home),
    SETTINGS(SettingsKey, "Settings", Icons.Filled.Settings),
    ;

    companion object {
        val start: TopLevelDestination = entries.first()
    }
}
