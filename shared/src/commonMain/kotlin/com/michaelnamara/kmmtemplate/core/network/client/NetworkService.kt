package com.michaelnamara.kmmtemplate.core.network.client

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.serializer

/**
 * 執行 HTTP 請求並把結果轉成 [AppResult]：組 URL → 套參數 → 送出 → 解析 → 錯誤處理。
 *
 * API Service 只需描述請求：
 * ```
 * override suspend fun getItem(pathParams: ItemPathParameters): AppResult<ItemResponse, DataError.Network> =
 *     network.get(path = "{id}", pathParams = pathParams)
 * ```
 *
 * 參數規則：
 * - pathParams / queryParams 是 `@Serializable` 的 class，欄位名（或 `@SerialName`）就是參數名
 * - path 中的 `{name}` 由 pathParams 替換並做 URL encoding；有沒被替換的 `{name}` 會直接拋出例外（程式錯誤）
 * - queryParams 的 null 欄位會被省略，List 欄位會展開成重複參數（`?tag=a&tag=b`）
 * - body 以 kotlinx.serialization 轉成 JSON
 * - 回應型別為 `Unit` 時不解析 body（例如 204 No Content）
 *
 * 一個 NetworkService 對應一個後端（HttpClient + [ResponseDecoder]）。
 */
class NetworkService(
    @PublishedApi internal val client: HttpClient,
    @PublishedApi internal val decoder: ResponseDecoder = PlainResponseDecoder(),
    @PublishedApi internal val json: Json = AppJson,
    private val rootPath: String = "",
) {

    /** 回傳一個所有 path 都以 [path] 開頭的 NetworkService，讓 API Service 宣告一次自己的根路徑。 */
    fun withRootPath(path: String): NetworkService =
        NetworkService(client, decoder, json, joinPath(rootPath, path))

    suspend inline fun <reified T> get(
        path: String,
        pathParams: Any? = null,
        queryParams: Any? = null,
        headers: Map<String, String> = emptyMap(),
    ): AppResult<T, DataError.Network> =
        execute(HttpMethod.Get, path, pathParams, queryParams, null, headers, serializer<T>())

    suspend inline fun <reified T> delete(
        path: String,
        pathParams: Any? = null,
        queryParams: Any? = null,
        headers: Map<String, String> = emptyMap(),
    ): AppResult<T, DataError.Network> =
        execute(HttpMethod.Delete, path, pathParams, queryParams, null, headers, serializer<T>())

    suspend inline fun <reified T, reified B> post(
        path: String,
        body: B,
        pathParams: Any? = null,
        queryParams: Any? = null,
        headers: Map<String, String> = emptyMap(),
    ): AppResult<T, DataError.Network> =
        execute(HttpMethod.Post, path, pathParams, queryParams, jsonBody(body, serializer<B>()), headers, serializer<T>())

    /** 沒有 body 的 POST（例如觸發某個動作）。 */
    suspend inline fun <reified T> post(
        path: String,
        pathParams: Any? = null,
        queryParams: Any? = null,
        headers: Map<String, String> = emptyMap(),
    ): AppResult<T, DataError.Network> =
        execute(HttpMethod.Post, path, pathParams, queryParams, null, headers, serializer<T>())

    suspend inline fun <reified T, reified B> put(
        path: String,
        body: B,
        pathParams: Any? = null,
        queryParams: Any? = null,
        headers: Map<String, String> = emptyMap(),
    ): AppResult<T, DataError.Network> =
        execute(HttpMethod.Put, path, pathParams, queryParams, jsonBody(body, serializer<B>()), headers, serializer<T>())

    suspend inline fun <reified T, reified B> patch(
        path: String,
        body: B,
        pathParams: Any? = null,
        queryParams: Any? = null,
        headers: Map<String, String> = emptyMap(),
    ): AppResult<T, DataError.Network> =
        execute(HttpMethod.Patch, path, pathParams, queryParams, jsonBody(body, serializer<B>()), headers, serializer<T>())

    // ── 以下為實際執行流程（非 inline，避免在每個呼叫處複製整段程式碼） ──────────────

    @PublishedApi
    internal fun <B> jsonBody(body: B, serializer: KSerializer<B>): TextContent =
        TextContent(json.encodeToString(serializer, body), ContentType.Application.Json)

    @PublishedApi
    internal suspend fun <T> execute(
        method: HttpMethod,
        path: String,
        pathParams: Any?,
        queryParams: Any?,
        body: TextContent?,
        headers: Map<String, String>,
        responseSerializer: KSerializer<T>,
    ): AppResult<T, DataError.Network> {
        // 參數錯誤屬於程式錯誤，直接拋出，不轉成 AppResult
        val url = buildPath(path, pathParams)
        val query = toQueryParameters(queryParams)

        val response = try {
            client.request {
                this.method = method
                url(url)
                query.forEach { (name, value) -> parameter(name, value) }
                headers.forEach { (name, value) -> header(name, value) }
                body?.let { setBody(it) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpRequestTimeoutException) {
            return AppResult.Failure(DataError.Network.Timeout)
        } catch (e: IOException) {
            return AppResult.Failure(DataError.Network.NoInternet)
        } catch (e: Exception) {
            return AppResult.Failure(DataError.Network.Unknown(e))
        }
        return parseResponse(response, responseSerializer)
    }

    private suspend fun <T> parseResponse(
        response: HttpResponse,
        serializer: KSerializer<T>,
    ): AppResult<T, DataError.Network> {
        val body = try {
            response.bodyAsText()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return AppResult.Failure(DataError.Network.NoInternet)
        }

        if (!response.status.isSuccess()) {
            return AppResult.Failure(decoder.decodeError(response.status.value, body))
        }
        if (serializer.descriptor.serialName == UNIT_SERIAL_NAME) {
            @Suppress("UNCHECKED_CAST")
            return AppResult.Success(Unit as T)
        }
        return decoder.decodeSuccess(body, serializer)
    }

    private fun buildPath(path: String, pathParams: Any?): String {
        var resolved = path
        toParameterMap(pathParams).forEach { (name, values) ->
            val value = values.singleOrNull()
                ?: throw IllegalArgumentException("Path parameter '$name' must be a single value")
            resolved = resolved.replace("{$name}", value.encodeURLPathPart())
        }
        PLACEHOLDER.find(resolved)?.let {
            throw IllegalArgumentException("Unresolved path parameter ${it.value} in '$path'")
        }
        return joinPath(rootPath, resolved)
    }

    private fun toQueryParameters(queryParams: Any?): List<Pair<String, String>> =
        toParameterMap(queryParams).flatMap { (name, values) -> values.map { name to it } }

    /** 把 `@Serializable` 物件轉成「參數名 → 值」；null 省略，List 展開。 */
    @OptIn(ExperimentalSerializationApi::class)
    private fun toParameterMap(params: Any?): Map<String, List<String>> {
        if (params == null) return emptyMap()
        val serializer = try {
            json.serializersModule.serializer(params::class, emptyList(), false)
        } catch (e: SerializationException) {
            throw IllegalArgumentException("${params::class.simpleName} must be annotated with @Serializable", e)
        }
        val element = json.encodeToJsonElement(serializer, params)
        require(element is JsonObject) { "${params::class.simpleName} must serialize to a JSON object" }
        return element.mapNotNull { (name, value) ->
            val values = when (value) {
                is JsonNull -> return@mapNotNull null
                is JsonPrimitive -> listOf(value.content)
                is JsonArray -> value.map { item ->
                    require(item is JsonPrimitive) { "Parameter '$name' must contain only primitive values" }
                    item.content
                }
                is JsonObject -> throw IllegalArgumentException("Parameter '$name' cannot be a nested object")
            }
            name to values
        }.toMap()
    }

    private companion object {
        const val UNIT_SERIAL_NAME = "kotlin.Unit"
        val PLACEHOLDER = Regex("""\{[^}]+\}""")

        fun joinPath(root: String, path: String): String = when {
            root.isEmpty() -> path.trimStart('/')
            path.isEmpty() -> root.trim('/')
            else -> root.trim('/') + "/" + path.trimStart('/')
        }
    }
}
