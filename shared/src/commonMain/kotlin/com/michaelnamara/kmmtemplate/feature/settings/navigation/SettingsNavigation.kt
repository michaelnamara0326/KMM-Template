package com.michaelnamara.kmmtemplate.feature.settings.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.metadata
import com.michaelnamara.kmmtemplate.core.navigation.HideTabBar
import com.michaelnamara.kmmtemplate.feature.settings.AboutScreen
import com.michaelnamara.kmmtemplate.feature.settings.SettingsScreen
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

/** Settings tab 的根頁面。 */
@Serializable
data object SettingsKey : NavKey

@Serializable
data object AboutKey : NavKey

fun PolymorphicModuleBuilder<NavKey>.settingsNavKeys() {
    subclass(SettingsKey::class, SettingsKey.serializer())
    subclass(AboutKey::class, AboutKey.serializer())
}

/**
 * 同一個 feature 內的跳轉（Settings → About）也透過 callback，
 * 讓 App 層統一決定要推進哪個 tab 的 stack。
 */
fun EntryProviderScope<NavKey>.settingsEntries(
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
) {
    entry<SettingsKey> {
        SettingsScreen(onOpenAbout = onOpenAbout)
    }
    entry<AboutKey>(metadata = metadata { put(HideTabBar, true) }) {
        AboutScreen(onBack = onBack)
    }
}
