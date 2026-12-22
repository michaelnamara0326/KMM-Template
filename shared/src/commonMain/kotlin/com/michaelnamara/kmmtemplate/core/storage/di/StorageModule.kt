package com.michaelnamara.kmmtemplate.core.storage.di

import com.michaelnamara.kmmtemplate.core.common.AppDispatchers
import com.michaelnamara.kmmtemplate.core.storage.KSafeTokenStore
import com.michaelnamara.kmmtemplate.core.storage.TokenStore
import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.Settings
import com.russhwolf.settings.coroutines.FlowSettings
import com.russhwolf.settings.coroutines.toFlowSettings
import org.koin.dsl.module

/**
 * 本機儲存：
 * - 機敏資料（token 等）：KSafe 加密保存，KSafe 實例由 [platformStorageModule] 提供
 * - 一般設定：multiplatform-settings（Android 為 SharedPreferences，iOS 為 NSUserDefaults）
 */
@OptIn(ExperimentalSettingsApi::class)
val storageModule = module {
    single<TokenStore> { KSafeTokenStore(ksafe = get()) }

    single<ObservableSettings> { Settings() as ObservableSettings }
    single<Settings> { get<ObservableSettings>() }
    single<FlowSettings> { get<ObservableSettings>().toFlowSettings(get<AppDispatchers>().io) }
}
