package com.michaelnamara.kmmtemplate.core.network.client

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * 把後端回應轉成 [AppResult]。每個後端格式不同，所以模板不預設 envelope，
 * 只提供這個介面與「body 本身就是資料」的預設實作 [PlainResponseDecoder]。
 *
 * 後端有 envelope 時，寫一個 decoder 即可，所有 API 共用，例如後端格式為
 * `{ "success": true, "data": {...}, "error": { "code": "...", "message": "..." } }`：
 *
 * ```
 * @Serializable data class Envelope<T>(val success: Boolean, val data: T? = null, val error: EnvelopeError? = null)
 * @Serializable data class EnvelopeError(val code: String, val message: String? = null)
 *
 * class EnvelopeResponseDecoder(private val json: Json = AppJson) : ResponseDecoder {
 *     override fun <T> decodeSuccess(body: String, serializer: KSerializer<T>): AppResult<T, DataError.Network> =
 *         decodeOrError(json, body, Envelope.serializer(serializer)) { envelope ->
 *             when {
 *                 envelope.success && envelope.data != null -> AppResult.Success(envelope.data)
 *                 else -> AppResult.Failure(envelope.error.toBusinessError())
 *             }
 *         }
 *
 *     override fun decodeError(statusCode: Int, body: String): DataError.Network =
 *         runCatching { json.decodeFromString(Envelope.serializer(JsonElement.serializer()), body).error }
 *             .getOrNull()?.toBusinessError(statusCode) ?: super.decodeError(statusCode, body)
 * }
 * ```
 * 一個 NetworkService 對應一個後端，所以不同後端（自家 API、第三方 API）可以各用不同的 decoder。
 */
interface ResponseDecoder {

    /** 2xx 且有內容時呼叫。可以回傳 Failure（例如 envelope 標示失敗）。 */
    fun <T> decodeSuccess(body: String, serializer: KSerializer<T>): AppResult<T, DataError.Network>

    /** 非 2xx 時呼叫。覆寫它來解析後端的錯誤 body；預設只看 HTTP 狀態碼。 */
    fun decodeError(statusCode: Int, body: String): DataError.Network = when (statusCode) {
        401 -> DataError.Network.Unauthorized
        else -> DataError.Network.Http(statusCode)
    }
}

/** 預設：response body 直接就是資料（沒有 envelope）。 */
class PlainResponseDecoder(private val json: Json = AppJson) : ResponseDecoder {
    override fun <T> decodeSuccess(body: String, serializer: KSerializer<T>): AppResult<T, DataError.Network> =
        decodeOrError(json, body, serializer) { AppResult.Success(it) }
}

/** 解析 JSON，解析失敗時轉成 [DataError.Network.Serialization]。給自訂 decoder 共用。 */
inline fun <T, R> decodeOrError(
    json: Json,
    body: String,
    serializer: KSerializer<T>,
    onDecoded: (T) -> AppResult<R, DataError.Network>,
): AppResult<R, DataError.Network> {
    val decoded = try {
        json.decodeFromString(serializer, body)
    } catch (e: SerializationException) {
        return AppResult.Failure(DataError.Network.Serialization(e))
    } catch (e: IllegalArgumentException) {
        // MissingFieldException 等也屬於 IllegalArgumentException
        return AppResult.Failure(DataError.Network.Serialization(e))
    }
    return onDecoded(decoded)
}
