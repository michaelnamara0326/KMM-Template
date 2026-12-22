package com.michaelnamara.kmmtemplate.core.network.di

import com.michaelnamara.kmmtemplate.core.common.AppBuildConfig
import com.michaelnamara.kmmtemplate.core.network.client.HttpClientFactory
import com.michaelnamara.kmmtemplate.core.network.client.NetworkConfig
import com.michaelnamara.kmmtemplate.core.network.client.NetworkService
import com.michaelnamara.kmmtemplate.core.network.api.auth.AuthApiService
import com.michaelnamara.kmmtemplate.core.network.api.auth.AuthApiServiceImpl
import com.michaelnamara.kmmtemplate.core.network.api.item.ItemApiService
import com.michaelnamara.kmmtemplate.core.network.api.item.ItemApiServiceImpl
import io.ktor.client.HttpClient
import org.koin.core.module.dsl.onClose
import org.koin.core.module.dsl.withOptions
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * 同一個後端有兩組 client：
 * - [AuthenticatedApi]：自動帶 bearer token、401 時自動刷新。一般 API 都用這個。
 * - [PublicApi]：不帶 token。給 login / refresh token 這類「取得 token 本身」的 API 用，
 *   避免刷新 token 時又觸發刷新。
 *
 * 要串第二個後端（例如第三方 API）：再定義一組 qualifier、NetworkConfig 與對應的 ResponseDecoder。
 */
val AuthenticatedApi = named("AuthenticatedApi")
val PublicApi = named("PublicApi")

val networkModule = module {
    // ── Client ───────────────────────────────────────────────────
    single {
        NetworkConfig(
            baseUrl = AppBuildConfig.BASE_URL,
            enableLogging = AppBuildConfig.IS_DEBUG,
        )
    }

    single<HttpClient>(PublicApi) {
        HttpClientFactory.create(config = get())
    } withOptions { onClose { it?.close() } }

    single<HttpClient>(AuthenticatedApi) {
        HttpClientFactory.create(config = get(), tokenProvider = get())
    } withOptions { onClose { it?.close() } }

    single(PublicApi) { NetworkService(client = get(PublicApi)) }
    single(AuthenticatedApi) { NetworkService(client = get(AuthenticatedApi)) }

    // ── API services：App 用到的所有後端 API 一覽 ───────────────────
    single<AuthApiService> { AuthApiServiceImpl(network = get(PublicApi)) }
    single<ItemApiService> { ItemApiServiceImpl(network = get(AuthenticatedApi)) }
}
