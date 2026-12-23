package com.michaelnamara.kmmtemplate.core.repository.item

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.testing.MockHttp
import com.michaelnamara.kmmtemplate.core.testing.bodyText
import com.michaelnamara.kmmtemplate.core.testing.respondJson
import com.michaelnamara.kmmtemplate.core.repository.item.request.CreateItemRequest
import com.michaelnamara.kmmtemplate.core.repository.item.request.ItemQueryParameters
import com.michaelnamara.kmmtemplate.core.repository.item.response.ItemResponse
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

/** Repository 測試：確認每支 API 送出的 method / path / 參數 / body 與後端文件一致。 */
class DefaultItemRepositoryTest {

    private val itemJson = """{"id":"42","title":"Answer"}"""

    @Test
    fun getItemsSendsQueryParameters() = runTest {
        val http = MockHttp { respondJson("[$itemJson]") }
        val repository = DefaultItemRepository(http.network)

        val result = repository.getItems(ItemQueryParameters(page = 2, keyword = "k"))

        assertEquals(AppResult.Success(listOf(ItemResponse("42", "Answer"))), result)
        with(http.lastRequest) {
            assertEquals(HttpMethod.Get, method)
            assertEquals("/v1/items", url.encodedPath)
            assertEquals("page=2&page_size=20&keyword=k", url.encodedQuery)
        }
    }

    @Test
    fun getItemUsesPathParameter() = runTest {
        val http = MockHttp { respondJson(itemJson) }
        val repository = DefaultItemRepository(http.network)

        repository.getItem(id = "42")

        assertEquals("/v1/items/42", http.lastRequest.url.encodedPath)
    }

    @Test
    fun createItemPostsBody() = runTest {
        val http = MockHttp { respondJson(itemJson, HttpStatusCode.Created) }
        val repository = DefaultItemRepository(http.network)

        repository.createItem(CreateItemRequest(title = "T", description = "D"))

        with(http.lastRequest) {
            assertEquals(HttpMethod.Post, method)
            assertEquals("/v1/items", url.encodedPath)
            assertEquals("""{"title":"T","description":"D"}""", bodyText)
        }
    }

    @Test
    fun deleteItemAcceptsNoContent() = runTest {
        val http = MockHttp { respond("", HttpStatusCode.NoContent) }
        val repository = DefaultItemRepository(http.network)

        val result = repository.deleteItem(id = "42")

        assertEquals(AppResult.Success(Unit), result)
        assertEquals(HttpMethod.Delete, http.lastRequest.method)
        assertEquals("/v1/items/42", http.lastRequest.url.encodedPath)
    }
}
