package com.michaelnamara.kmmtemplate.core.repository.item

import com.michaelnamara.kmmtemplate.core.common.AppDispatchers
import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.repository.item.request.CreateItemRequest
import com.michaelnamara.kmmtemplate.core.repository.item.request.ItemQueryParameters
import com.michaelnamara.kmmtemplate.core.repository.item.response.ItemResponse
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * 不需後端就能跑的示範實作（目前 App 預設使用），資料只存在記憶體，不處理分頁與搜尋參數。
 * 接上真正的後端後，到 RepositoryModule 把 ItemRepository 換成 DefaultItemRepository 即可，feature 不用改。
 */
internal class DemoItemRepository(
    private val dispatchers: AppDispatchers,
) : ItemRepository {

    private var nextNumber = 21
    private val items = MutableStateFlow(
        List(20) { index ->
            val number = index + 1
            ItemResponse(
                id = "item-$number",
                title = "Item $number",
                description = "這是第 $number 筆示範資料，來自 DemoItemRepository。",
            )
        },
    )

    override suspend fun getItems(queryParams: ItemQueryParameters): AppResult<List<ItemResponse>, DataError> =
        simulateRequest { AppResult.Success(items.value) }

    override suspend fun getItem(id: String): AppResult<ItemResponse, DataError> = simulateRequest {
        items.value.firstOrNull { it.id == id }
            ?.let { AppResult.Success(it) }
            ?: AppResult.Failure(DataError.Network.Http(404))
    }

    override suspend fun createItem(body: CreateItemRequest): AppResult<ItemResponse, DataError> = simulateRequest {
        val item = ItemResponse(id = "item-${nextNumber++}", title = body.title, description = body.description)
        items.update { it + item }
        AppResult.Success(item)
    }

    override suspend fun deleteItem(id: String): AppResult<Unit, DataError> = simulateRequest {
        items.update { list -> list.filterNot { it.id == id } }
        AppResult.Success(Unit)
    }

    private suspend fun <T> simulateRequest(
        block: () -> AppResult<T, DataError>,
    ): AppResult<T, DataError> = withContext(dispatchers.io) {
        delay(SIMULATED_LATENCY_MS)
        block()
    }

    private companion object {
        const val SIMULATED_LATENCY_MS = 300L
    }
}
