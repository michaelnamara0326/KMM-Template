package com.michaelnamara.kmmtemplate.core.testing

import com.michaelnamara.kmmtemplate.core.network.client.BearerTokenProvider
import com.michaelnamara.kmmtemplate.core.network.client.HttpClientFactory
import com.michaelnamara.kmmtemplate.core.network.client.NetworkConfig
import com.michaelnamara.kmmtemplate.core.network.client.NetworkService
import com.michaelnamara.kmmtemplate.core.network.client.PlainResponseDecoder
import com.michaelnamara.kmmtemplate.core.network.client.ResponseDecoder
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf

const val TEST_BASE_URL = "https://api.test/v1/"

val TestNetworkConfig = NetworkConfig(baseUrl = TEST_BASE_URL, retryBaseDelayMillis = 0)

/** 以 MockEngine 建立和正式環境相同設定的 [NetworkService]，並記錄送出的請求。 */
class MockHttp(
    config: NetworkConfig = TestNetworkConfig,
    decoder: ResponseDecoder = PlainResponseDecoder(),
    tokenProvider: BearerTokenProvider? = null,
    handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
) {
    val requests = mutableListOf<HttpRequestData>()

    val engine = MockEngine { request ->
        requests += request
        handler(request)
    }

    val client = HttpClientFactory.create(config = config, engine = engine, tokenProvider = tokenProvider)

    val network = NetworkService(client = client, decoder = decoder)

    val lastRequest: HttpRequestData get() = requests.last()
}

fun MockRequestHandleScope.respondJson(
    json: String,
    status: HttpStatusCode = HttpStatusCode.OK,
): HttpResponseData = respond(
    content = json,
    status = status,
    headers = headersOf(HttpHeaders.ContentType, "application/json"),
)

/** 請求 body 的文字內容（NetworkService 送出的是 [TextContent]）。 */
val HttpRequestData.bodyText: String?
    get() = (body as? TextContent)?.text ?: (body as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString()
