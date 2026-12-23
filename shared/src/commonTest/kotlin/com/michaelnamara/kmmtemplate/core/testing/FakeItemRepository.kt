package com.michaelnamara.kmmtemplate.core.testing

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.repository.item.request.CreateItemRequest
import com.michaelnamara.kmmtemplate.core.repository.item.request.ItemQueryParameters
import com.michaelnamara.kmmtemplate.core.repository.item.response.ItemResponse
import com.michaelnamara.kmmtemplate.core.repository.item.ItemRepository

/** 可控制回傳值的 [ItemRepository]，給 ViewModel 測試使用。 */
class FakeItemRepository(
    var items: List<ItemResponse> = sampleItems,
    var error: DataError? = null,
) : ItemRepository {

    var getItemsCallCount = 0
        private set

    override suspend fun getItems(queryParams: ItemQueryParameters): AppResult<List<ItemResponse>, DataError> {
        getItemsCallCount++
        return error?.let { AppResult.Failure(it) } ?: AppResult.Success(items)
    }

    override suspend fun getItem(id: String): AppResult<ItemResponse, DataError> {
        error?.let { return AppResult.Failure(it) }
        return items.firstOrNull { it.id == id }
            ?.let { AppResult.Success(it) }
            ?: AppResult.Failure(DataError.Network.Http(404))
    }

    override suspend fun createItem(body: CreateItemRequest): AppResult<ItemResponse, DataError> {
        error?.let { return AppResult.Failure(it) }
        val item = ItemResponse(id = "${items.size + 1}", title = body.title, description = body.description)
        items = items + item
        return AppResult.Success(item)
    }

    override suspend fun deleteItem(id: String): AppResult<Unit, DataError> {
        error?.let { return AppResult.Failure(it) }
        items = items.filterNot { it.id == id }
        return AppResult.Success(Unit)
    }

    companion object {
        val sampleItems = listOf(
            ItemResponse(id = "1", title = "First", description = "First item"),
            ItemResponse(id = "2", title = "Second", description = "Second item"),
        )
    }
}
