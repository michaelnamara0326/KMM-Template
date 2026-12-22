package com.michaelnamara.kmmtemplate.core.network.client

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.testing.MockHttp
import com.michaelnamara.kmmtemplate.core.testing.bodyText
import com.michaelnamara.kmmtemplate.core.testing.respondJson
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

class NetworkServiceTest {

    @Serializable
    private data class UserResponse(val id: String, val name: String)

    @Serializable
    private data class UserPathParameters(val groupId: String, @SerialName("user_id") val userId: Int)

    @Serializable
    private data class SearchQueryParameters(
        val keyword: String? = null,
        @SerialName("page_size") val pageSize: Int = 20,
        val tags: List<String> = emptyList(),
        val active: Boolean? = null,
    )

    @Serializable
    private data class UpdateUserRequest(val name: String, val nickname: String? = null)

    private val userJson = """{"id":"u1","name":"Ann","extra":"ignored"}"""

    @Test
    fun pathParametersAreSubstitutedAndEncoded() = runTest {
        val http = MockHttp { respondJson(userJson) }

        val result = http.network.get<UserResponse>(
            path = "groups/{groupId}/users/{user_id}",
            pathParams = UserPathParameters(groupId = "a b/c", userId = 7),
        )

        assertEquals(AppResult.Success(UserResponse("u1", "Ann")), result)
        assertEquals(HttpMethod.Get, http.lastRequest.method)
        assertEquals("/v1/groups/a%20b%2Fc/users/7", http.lastRequest.url.encodedPath)
    }

    @Test
    fun unresolvedPathPlaceholderThrows() = runTest {
        val http = MockHttp { respondJson(userJson) }

        val error = assertFailsWith<IllegalArgumentException> {
            http.network.get<UserResponse>(path = "users/{id}")
        }
        assertEquals("Unresolved path parameter {id} in 'users/{id}'", error.message)
        assertEquals(0, http.requests.size)
    }

    @Test
    fun nonSerializableParametersThrow() = runTest {
        val http = MockHttp { respondJson(userJson) }

        assertFailsWith<IllegalArgumentException> {
            http.network.get<UserResponse>(path = "users", queryParams = mapOf("a" to "b"))
        }
    }

    @Test
    fun queryParametersOmitNullsAndExpandLists() = runTest {
        val http = MockHttp { respondJson("[]") }

        http.network.get<List<UserResponse>>(
            path = "users",
            queryParams = SearchQueryParameters(keyword = "kotlin", tags = listOf("a", "b")),
        )

        val parameters = http.lastRequest.url.parameters
        assertEquals("kotlin", parameters["keyword"])
        assertEquals("20", parameters["page_size"])
        assertEquals(listOf("a", "b"), parameters.getAll("tags"))
        assertNull(parameters["active"])
    }

    @Test
    fun bodyIsSerializedAsJson() = runTest {
        val http = MockHttp { respondJson(userJson) }

        http.network.patch<UserResponse, UpdateUserRequest>(
            path = "users/me",
            body = UpdateUserRequest(name = "Ann"),
        )

        assertEquals(HttpMethod.Patch, http.lastRequest.method)
        assertEquals("""{"name":"Ann"}""", http.lastRequest.bodyText)
        assertEquals("application/json", http.lastRequest.body.contentType?.withoutParameters().toString())
    }

    @Test
    fun rootPathIsPrepended() = runTest {
        val http = MockHttp { respondJson(userJson) }

        http.network.withRootPath("/users/").get<UserResponse>(path = "me")

        assertEquals("/v1/users/me", http.lastRequest.url.encodedPath)
    }

    @Test
    fun unitResponseIgnoresEmptyBody() = runTest {
        val http = MockHttp { respond("", HttpStatusCode.NoContent) }

        val result = http.network.delete<Unit>(path = "users/me")

        assertEquals(AppResult.Success(Unit), result)
    }

    @Test
    fun httpErrorsAreMappedByStatusCode() = runTest {
        val notFound = MockHttp { respondJson("""{"message":"nope"}""", HttpStatusCode.NotFound) }
        assertEquals(
            AppResult.Failure(DataError.Network.Http(404)),
            notFound.network.get<UserResponse>(path = "users/1"),
        )

        val unauthorized = MockHttp { respondJson("{}", HttpStatusCode.Unauthorized) }
        assertEquals(
            AppResult.Failure(DataError.Network.Unauthorized),
            unauthorized.network.get<UserResponse>(path = "users/1"),
        )
    }

    @Test
    fun malformedBodyIsSerializationError() = runTest {
        val http = MockHttp { respondJson("""{"id":"u1"}""") }

        val result = http.network.get<UserResponse>(path = "users/1")

        assertIs<DataError.Network.Serialization>((result as AppResult.Failure).error)
    }

    @Test
    fun connectionFailuresAreMapped() = runTest {
        val offline = MockHttp { throw IOException("offline") }
        assertEquals(AppResult.Failure(DataError.Network.NoInternet), offline.network.post<Unit>(path = "ping"))

        val timeout = MockHttp { throw HttpRequestTimeoutException("ping", 1) }
        assertEquals(AppResult.Failure(DataError.Network.Timeout), timeout.network.get<Unit>(path = "ping"))
    }
}
