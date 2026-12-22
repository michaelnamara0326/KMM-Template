package com.michaelnamara.kmmtemplate.di

import com.michaelnamara.kmmtemplate.core.common.AppDispatchers
import com.michaelnamara.kmmtemplate.core.network.client.BearerTokenProvider
import com.michaelnamara.kmmtemplate.core.network.di.AuthenticatedApi
import com.michaelnamara.kmmtemplate.core.network.di.PublicApi
import com.michaelnamara.kmmtemplate.core.testing.FakeTokenStore
import com.michaelnamara.kmmtemplate.core.testing.MainDispatcherTest
import com.michaelnamara.kmmtemplate.feature.auth.LoginViewModel
import com.michaelnamara.kmmtemplate.feature.detail.DetailViewModel
import com.michaelnamara.kmmtemplate.feature.home.HomeViewModel
import com.michaelnamara.kmmtemplate.feature.settings.SettingsViewModel
import com.michaelnamara.kmmtemplate.core.network.api.auth.AuthApiService
import com.michaelnamara.kmmtemplate.core.network.api.item.ItemApiService
import com.michaelnamara.kmmtemplate.core.repository.auth.AuthRepository
import com.michaelnamara.kmmtemplate.core.repository.item.ItemRepository
import com.michaelnamara.kmmtemplate.core.storage.TokenStore
import com.russhwolf.settings.MapSettings
import com.russhwolf.settings.ObservableSettings
import io.ktor.client.HttpClient
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertSame
import org.koin.core.Koin
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module

/**
 * 確認 DI 圖能組起來：漏綁定、參數型別錯誤會在這裡失敗，而不是在 App 執行時。
 * 新增 ViewModel 時也在這裡解析一次。
 */
class AppModulesTest : MainDispatcherTest() {

    private fun createKoin(): Koin = koinApplication {
        allowOverride(true)
        // 平台相關的儲存（SharedPreferences / KSafe）換成記憶體版本
        modules(
            appModules + module {
                single<ObservableSettings> { MapSettings() }
                single<TokenStore> { FakeTokenStore() }
            },
        )
    }.koin

    @Test
    fun coreDefinitionsResolve() {
        val koin = createKoin()
        assertNotNull(koin.get<AppDispatchers>())
        assertNotNull(koin.get<ItemRepository>())
        assertNotNull(koin.get<AuthRepository>())
        // AuthRepository 與 BearerTokenProvider 必須是同一個實例，token 狀態才會一致
        assertSame<Any>(koin.get<AuthRepository>(), koin.get<BearerTokenProvider>())
        assertNotNull(koin.get<HttpClient>(PublicApi))
        assertNotNull(koin.get<HttpClient>(AuthenticatedApi))
        assertNotNull(koin.get<ItemApiService>())
        assertNotNull(koin.get<AuthApiService>())
    }

    @Test
    fun viewModelsResolve() {
        val koin = createKoin()
        assertNotNull(koin.get<LoginViewModel>())
        assertNotNull(koin.get<SettingsViewModel>())
        assertNotNull(koin.get<HomeViewModel>())
        // 導航參數經由 parametersOf 傳入，對應 DetailRoute 的 koinViewModel { parametersOf(itemId) }
        assertNotNull(koin.get<DetailViewModel> { parametersOf("item-1") })
    }
}
