package com.michaelnamara.kmmtemplate.core.network.client

/** 一個後端的連線設定。要串第二個後端時，建立另一份 config 即可。 */
data class NetworkConfig(
    val baseUrl: String,
    val requestTimeoutMillis: Long = 30_000,
    val connectTimeoutMillis: Long = 10_000,
    val socketTimeoutMillis: Long = 30_000,
    val enableLogging: Boolean = false,
    /** 只對可安全重送的請求（GET / PUT / DELETE …）在 5xx 或連線失敗時重試。 */
    val maxRetries: Int = 2,
    /** 第 n 次重試前等待 retryBaseDelayMillis × 2^(n-1)。 */
    val retryBaseDelayMillis: Long = 500,
)
