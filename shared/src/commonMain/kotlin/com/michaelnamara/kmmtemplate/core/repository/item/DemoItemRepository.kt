package com.michaelnamara.kmmtemplate.core.repository.item

import com.michaelnamara.kmmtemplate.core.common.AppDispatchers
import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.model.Item
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * 不需後端就能跑的示範實作（目前 App 預設使用）。
 * 接上真正的後端後，到 RepositoryModule 把 ItemRepository 換成 DefaultItemRepository 即可，feature 不用改。
 */
internal class DemoItemRepository(
    private val dispatchers: AppDispatchers,
) : ItemRepository {

    private val items = List(20) { index ->
        val number = index + 1
        Item(
            id = "item-$number",
            title = "Item $number",
            description = "這是第 $number 筆示範資料，來自 DemoItemRepository。",
        )
    }

    override suspend fun getItems(): AppResult<List<Item>, DataError> = withContext(dispatchers.io) {
        delay(SIMULATED_LATENCY_MS)
        AppResult.Success(items)
    }

    override suspend fun getItem(id: String): AppResult<Item, DataError> = withContext(dispatchers.io) {
        delay(SIMULATED_LATENCY_MS)
        items.firstOrNull { it.id == id }
            ?.let { AppResult.Success(it) }
            ?: AppResult.Failure(DataError.Local.NOT_FOUND)
    }

    private companion object {
        const val SIMULATED_LATENCY_MS = 300L
    }
}
