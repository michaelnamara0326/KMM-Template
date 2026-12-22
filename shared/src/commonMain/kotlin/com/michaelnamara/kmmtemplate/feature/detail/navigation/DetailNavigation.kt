package com.michaelnamara.kmmtemplate.feature.detail.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.michaelnamara.kmmtemplate.feature.detail.DetailRoute
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder

/** 帶參數的目的地：參數就是 key 的欄位，型別安全、可序列化。 */
@Serializable
data class DetailKey(val itemId: String) : NavKey

fun PolymorphicModuleBuilder<NavKey>.detailNavKeys() {
    subclass(DetailKey::class, DetailKey.serializer())
}

fun EntryProviderScope<NavKey>.detailEntry(
    onBack: () -> Unit,
) {
    entry<DetailKey> { key ->
        DetailRoute(itemId = key.itemId, onBack = onBack)
    }
}
