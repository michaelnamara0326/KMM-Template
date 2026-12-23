package com.michaelnamara.kmmtemplate.core.network.client

import co.touchlab.kermit.Logger as KermitLogger
import com.michaelnamara.kmmtemplate.core.network.auth.AuthTokenProvider
import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.statement.request
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.serialization.kotlinx.json.json
import kotlinx.io.IOException
import kotlinx.serialization.json.Json

/** App 共用的 JSON 設定：容忍後端新增欄位、送出預設值、省略 null。 */
val AppJson: Json = Json {
    ignoreUnknownKeys = true
    // 有預設值的欄位也送出，不依賴後端的預設值與 App 一致
    encodeDefaults = true
    explicitNulls = false
    isLenient = true
}

/**
 * 建立並設定 Ktor [HttpClient]。每項設定是一個 private function，要調整時只看這個檔案。
 * HttpClient 的生命週期交給 DI（單例，關閉 App 時 close）。
 */
object HttpClientFactory {

    /**
     * @param engine 正式環境用 [platformHttpEngine]，測試時傳入 MockEngine。
     * @param tokenProvider 有提供時才安裝 bearer 驗證（需要登入的 API 用）。
     */
    fun create(
        config: NetworkConfig,
        engine: HttpClientEngine = platformHttpEngine(),
        tokenProvider: AuthTokenProvider? = null,
    ): HttpClient = HttpClient(engine) {
        // 非 2xx 不拋例外，交給 NetworkService 統一轉成 AppResult
        expectSuccess = false

        configureDefaultRequest(config)
        configureSerialization()
        configureTimeout(config)
        configureRetry(config)
        tokenProvider?.let { configureAuthentication(it) }
        configureLogging(config)
    }

    private fun HttpClientConfig<*>.configureDefaultRequest(config: NetworkConfig) {
        defaultRequest {
            url(config.baseUrl)
        }
    }

    private fun HttpClientConfig<*>.configureSerialization() {
        install(ContentNegotiation) {
            json(AppJson)
        }
    }

    private fun HttpClientConfig<*>.configureTimeout(config: NetworkConfig) {
        install(HttpTimeout) {
            requestTimeoutMillis = config.requestTimeoutMillis
            connectTimeoutMillis = config.connectTimeoutMillis
            socketTimeoutMillis = config.socketTimeoutMillis
        }
    }

    /** 只重試可安全重送的請求，避免 POST（例如建立訂單）被重複送出。 */
    private fun HttpClientConfig<*>.configureRetry(config: NetworkConfig) {
        if (config.maxRetries <= 0) return
        install(HttpRequestRetry) {
            retryIf(config.maxRetries) { request, response ->
                request.method in IdempotentMethods && response.status.value in 500..599
            }
            // 逾時不重試：整體等待時間會變成 timeout × 重試次數
            retryOnExceptionIf(config.maxRetries) { request, cause ->
                request.method in IdempotentMethods &&
                    cause is IOException &&
                    cause !is HttpRequestTimeoutException
            }
            delayMillis { retry -> config.retryBaseDelayMillis * (1L shl (retry - 1)) }
        }
    }

    private fun HttpClientConfig<*>.configureAuthentication(tokenProvider: AuthTokenProvider) {
        install(Auth) {
            bearer {
                // 不快取：每次都從 TokenStore 讀（KSafe 有記憶體快取），登出後不會殘留舊 token
                cacheTokens = false
                loadTokens { tokenProvider.loadTokens() }
                refreshTokens {
                    // 不用 oldTokens：cacheTokens = false 時它是「現在」存的 token，不是這次請求送出的
                    val sentToken = response.request.headers[HttpHeaders.Authorization]?.removePrefix("Bearer ")
                    tokenProvider.refreshTokens(failedAccessToken = sentToken)
                }
            }
        }
    }

    private fun HttpClientConfig<*>.configureLogging(config: NetworkConfig) {
        if (!config.enableLogging) return
        install(Logging) {
            level = LogLevel.INFO
            logger = object : Logger {
                override fun log(message: String) {
                    KermitLogger.withTag("HttpClient").d { message }
                }
            }
            // 不把 token 寫進 log
            sanitizeHeader { header -> header == HttpHeaders.Authorization }
        }
    }

    private val IdempotentMethods = setOf(
        HttpMethod.Get,
        HttpMethod.Head,
        HttpMethod.Put,
        HttpMethod.Delete,
        HttpMethod.Options,
    )
}
