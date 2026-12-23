package com.michaelnamara.kmmtemplate.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import com.michaelnamara.kmmtemplate.core.resources.Res
import com.michaelnamara.kmmtemplate.core.resources.home_title
import com.michaelnamara.kmmtemplate.core.resources.settings_title
import com.michaelnamara.kmmtemplate.feature.home.navigation.HomeKey
import com.michaelnamara.kmmtemplate.feature.settings.navigation.SettingsKey
import org.jetbrains.compose.resources.StringResource

/**
 * 底部 tab。順序就是顯示順序；第一個是起始 tab（Android 按返回時最後會回到這裡）。
 * 新增 tab：在這裡加一項，並在 AppNavigation 的 entryProvider 接上它的 entry。
 */
internal enum class TopLevelDestination(
    val key: NavKey,
    val label: StringResource,
    val icon: ImageVector,
) {
    HOME(HomeKey, Res.string.home_title, Icons.Filled.Home),
    SETTINGS(SettingsKey, Res.string.settings_title, Icons.Filled.Settings),
    ;

    companion object {
        val start: TopLevelDestination = entries.first()
    }
}
