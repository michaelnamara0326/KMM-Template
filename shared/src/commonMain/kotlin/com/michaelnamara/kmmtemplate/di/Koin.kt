package com.michaelnamara.kmmtemplate.di

import co.touchlab.kermit.Logger
import co.touchlab.kermit.Severity
import com.michaelnamara.kmmtemplate.core.common.AppBuildConfig
import com.michaelnamara.kmmtemplate.core.common.di.commonModule
import com.michaelnamara.kmmtemplate.core.network.di.networkModule
import com.michaelnamara.kmmtemplate.core.repository.di.repositoryModule
import com.michaelnamara.kmmtemplate.core.storage.di.platformStorageModule
import com.michaelnamara.kmmtemplate.core.storage.di.storageModule
import com.michaelnamara.kmmtemplate.feature.auth.di.authModule
import com.michaelnamara.kmmtemplate.feature.detail.di.detailModule
import com.michaelnamara.kmmtemplate.feature.home.di.homeModule
import com.michaelnamara.kmmtemplate.feature.settings.di.settingsModule
import org.koin.core.KoinApplication
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration

/** 所有 Koin 模組。新增 feature 時把它的 module 加進來。 */
val appModules: List<Module> = listOf(
    // core
    commonModule,
    networkModule,
    storageModule,
    platformStorageModule,
    repositoryModule,
    // feature
    authModule,
    homeModule,
    detailModule,
    settingsModule,
)

/**
 * 由平台端呼叫一次：Android 在 Application.onCreate，iOS 在 App init。
 * @param platformConfig 平台專屬設定，例如 Android 的 androidContext()。
 */
fun initKoin(platformConfig: KoinAppDeclaration = {}): KoinApplication {
    Logger.setMinSeverity(if (AppBuildConfig.IS_DEBUG) Severity.Verbose else Severity.Warn)
    Logger.i { "Starting app, environment=${AppBuildConfig.ENVIRONMENT}" }
    return startKoin {
        platformConfig()
        modules(appModules)
    }
}
