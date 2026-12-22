package com.michaelnamara.kmmtemplate.core.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * 建立 back stack 的序列化設定。所有 NavKey 子類別都要在 [registerKeys] 註冊，
 * 否則 iOS 儲存狀態時會 crash。
 *
 * ```
 * navKeySavedStateConfiguration {
 *     homeNavKeys()
 *     detailNavKeys()
 * }
 * ```
 */
fun navKeySavedStateConfiguration(
    registerKeys: PolymorphicModuleBuilder<NavKey>.() -> Unit,
): SavedStateConfiguration = SavedStateConfiguration {
    serializersModule = navKeySerializersModule(registerKeys)
}

fun navKeySerializersModule(
    registerKeys: PolymorphicModuleBuilder<NavKey>.() -> Unit,
): SerializersModule = SerializersModule {
    polymorphic(NavKey::class) {
        registerKeys()
    }
}
