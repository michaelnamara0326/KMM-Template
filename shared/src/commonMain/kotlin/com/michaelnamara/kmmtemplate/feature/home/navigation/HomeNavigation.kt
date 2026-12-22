package com.michaelnamara.kmmtemplate.feature.home.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.michaelnamara.kmmtemplate.feature.home.HomeRoute
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

/** Home 的導航目的地。沒有參數用 data object，有參數用 data class。 */
@Serializable
data object HomeKey : NavKey

/** 註冊此 feature 所有 NavKey 的序列化器（iOS 還原 back stack 需要）。 */
fun PolymorphicModuleBuilder<NavKey>.homeNavKeys() {
    subclass(HomeKey::class, HomeKey.serializer())
}

/**
 * 把 Home 畫面加進 entryProvider。
 * 要去哪裡由呼叫端（navigation/AppNavigation.kt）決定，feature 本身不認識其他 feature。
 */
fun EntryProviderScope<NavKey>.homeEntry(
    onOpenDetail: (itemId: String) -> Unit,
) {
    entry<HomeKey> {
        HomeRoute(onOpenDetail = onOpenDetail)
    }
}
