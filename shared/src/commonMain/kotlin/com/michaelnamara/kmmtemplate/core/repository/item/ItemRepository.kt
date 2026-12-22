package com.michaelnamara.kmmtemplate.core.repository.item

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.common.map
import com.michaelnamara.kmmtemplate.core.model.Item
import com.michaelnamara.kmmtemplate.core.network.api.item.ItemApiService
import com.michaelnamara.kmmtemplate.core.network.api.item.request.ItemPathParameters
import com.michaelnamara.kmmtemplate.core.network.api.item.request.ItemQueryParameters
import com.michaelnamara.kmmtemplate.core.network.api.item.response.ItemResponse

/**
 * Feature 取得 Item 資料的唯一入口。Feature 不直接使用 API service（由邊界檢查保證），
 * 所以後端格式改變時，只需要改 data 層。
 */
interface ItemRepository {
    suspend fun getItems(): AppResult<List<Item>, DataError>
    suspend fun getItem(id: String): AppResult<Item, DataError>
}

/** 走後端 API 的實作：呼叫 API、把傳輸格式轉成 domain model。 */
internal class DefaultItemRepository(
    private val itemApi: ItemApiService,
) : ItemRepository {

    override suspend fun getItems(): AppResult<List<Item>, DataError> =
        itemApi.getItems(ItemQueryParameters())
            .map { responses -> responses.map { it.toItem() } }

    override suspend fun getItem(id: String): AppResult<Item, DataError> =
        itemApi.getItem(ItemPathParameters(id))
            .map { it.toItem() }
}

/** 後端格式 → App 內部的 model。後端欄位改變時只需要改這裡。 */
private fun ItemResponse.toItem(): Item = Item(
    id = id,
    title = title,
    description = description.orEmpty(),
)
