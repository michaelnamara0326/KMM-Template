package com.michaelnamara.kmmtemplate.core.testing

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.model.Item
import com.michaelnamara.kmmtemplate.core.repository.item.ItemRepository

/** 可控制回傳值的 [ItemRepository]，給 ViewModel 測試使用。 */
class FakeItemRepository(
    var items: List<Item> = sampleItems,
    var error: DataError? = null,
) : ItemRepository {

    var getItemsCallCount = 0
        private set

    override suspend fun getItems(): AppResult<List<Item>, DataError> {
        getItemsCallCount++
        return error?.let { AppResult.Failure(it) } ?: AppResult.Success(items)
    }

    override suspend fun getItem(id: String): AppResult<Item, DataError> {
        error?.let { return AppResult.Failure(it) }
        return items.firstOrNull { it.id == id }
            ?.let { AppResult.Success(it) }
            ?: AppResult.Failure(DataError.Local.NOT_FOUND)
    }

    companion object {
        val sampleItems = listOf(
            Item(id = "1", title = "First", description = "First item"),
            Item(id = "2", title = "Second", description = "Second item"),
        )
    }
}
