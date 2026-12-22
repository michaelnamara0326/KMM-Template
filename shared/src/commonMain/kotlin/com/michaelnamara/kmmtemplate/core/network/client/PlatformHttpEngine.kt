package com.michaelnamara.kmmtemplate.core.network.client

import io.ktor.client.engine.HttpClientEngine

/** Android 用 OkHttp，iOS 用 Darwin (NSURLSession)。 */
expect fun platformHttpEngine(): HttpClientEngine
