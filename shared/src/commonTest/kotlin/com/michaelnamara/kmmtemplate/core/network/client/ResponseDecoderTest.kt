package com.michaelnamara.kmmtemplate.core.network.client

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.testing.MockHttp
import com.michaelnamara.kmmtemplate.core.testing.respondJson
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * 示範專案如何依後端格式自訂 [ResponseDecoder]：Repository 不需要任何修改。
 * 這裡的 envelope 只是範例格式，實際專案照後端文件定義。
 */
class ResponseDecoderTest {

    @Serializable
    private data class Envelope<T>(val success: Boolean, val data: T? = null, val error: EnvelopeError? = null)

    @Serializable
    private data class EnvelopeError(val code: String, val message: String? = null)

    private class EnvelopeResponseDecoder(private val json: Json = AppJson) : ResponseDecoder {

        override fun <T> decodeSuccess(body: String, serializer: KSerializer<T>): AppResult<T, DataError.Network> =
            decodeOrError(json, body, Envelope.serializer(serializer)) { envelope ->
                val data = envelope.data
                if (envelope.success && data != null) {
                    AppResult.Success(data)
                } else {
                    AppResult.Failure(envelope.error.toNetworkError())
                }
            }

        override fun decodeError(statusCode: Int, body: String): DataError.Network =
            runCatching { json.decodeFromString(Envelope.serializer(JsonElement.serializer()), body).error }
                .getOrNull()
                ?.toNetworkError(statusCode)
                ?: super.decodeError(statusCode, body)

        private fun EnvelopeError?.toNetworkError(statusCode: Int? = null) =
            DataError.Network.Business(code = this?.code ?: "UNKNOWN", message = this?.message, statusCode = statusCode)
    }

    @Serializable
    private data class Profile(val name: String)

    @Test
    fun envelopeDataIsUnwrapped() = runTest {
        val http = MockHttp(decoder = EnvelopeResponseDecoder()) {
            respondJson("""{"success":true,"data":{"name":"Ann"}}""")
        }

        assertEquals(AppResult.Success(Profile("Ann")), http.network.get<Profile>(path = "me"))
    }

    @Test
    fun envelopeFailureBecomesBusinessError() = runTest {
        val http = MockHttp(decoder = EnvelopeResponseDecoder()) {
            respondJson("""{"success":false,"error":{"code":"E1001","message":"Account locked"}}""")
        }

        assertEquals(
            AppResult.Failure(DataError.Network.Business("E1001", "Account locked")),
            http.network.get<Profile>(path = "me"),
        )
    }

    @Test
    fun errorBodyIsParsedForNon2xx() = runTest {
        val http = MockHttp(decoder = EnvelopeResponseDecoder()) {
            respondJson("""{"success":false,"error":{"code":"E422"}}""", HttpStatusCode.UnprocessableEntity)
        }

        assertEquals(
            AppResult.Failure(DataError.Network.Business("E422", null, statusCode = 422)),
            http.network.get<Profile>(path = "me"),
        )
    }

    @Test
    fun unparseableErrorBodyFallsBackToStatusCode() = runTest {
        val http = MockHttp(decoder = EnvelopeResponseDecoder()) {
            respondJson("<html>Bad gateway</html>", HttpStatusCode.BadGateway)
        }

        assertEquals(
            AppResult.Failure(DataError.Network.Http(502)),
            http.network.post<Profile>(path = "me"),
        )
    }
}
