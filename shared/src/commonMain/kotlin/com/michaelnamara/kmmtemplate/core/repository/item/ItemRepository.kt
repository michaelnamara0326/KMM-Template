package com.michaelnamara.kmmtemplate.core.repository.item

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.network.client.NetworkService
import com.michaelnamara.kmmtemplate.core.repository.item.request.CreateItemRequest
import com.michaelnamara.kmmtemplate.core.repository.item.request.ItemPathParameters
import com.michaelnamara.kmmtemplate.core.repository.item.request.ItemQueryParameters
import com.michaelnamara.kmmtemplate.core.repository.item.response.ItemResponse

/**
 * Item 相關的後端 API：一支方法對應一支 API，直接回傳 Response。業務邏輯放在 ViewModel。
 *
 * 新增一支 API 的步驟：
 * 1. 在 request / response 資料夾新增 model
 * 2. 在這個介面宣告方法
 * 3. 在下方 Default 實作描述請求（method + path + 參數）
 */
interface ItemRepository {

    suspend fun getItems(
        queryParams: ItemQueryParameters = ItemQueryParameters(),
    ): AppResult<List<ItemResponse>, DataError>

    suspend fun getItem(id: String): AppResult<ItemResponse, DataError>

    suspend fun createItem(body: CreateItemRequest): AppResult<ItemResponse, DataError>

    suspend fun deleteItem(id: String): AppResult<Unit, DataError>
}

internal class DefaultItemRepository(
    network: NetworkService,
) : ItemRepository {

    // 這個 repository 的所有 API 都在 /items 底下
    private val network = network.withRootPath("items")

    override suspend fun getItems(
        queryParams: ItemQueryParameters,
    ): AppResult<List<ItemResponse>, DataError> =
        network.get(path = "", queryParams = queryParams)

    override suspend fun getItem(id: String): AppResult<ItemResponse, DataError> =
        network.get(path = "{id}", pathParams = ItemPathParameters(id))

    override suspend fun createItem(body: CreateItemRequest): AppResult<ItemResponse, DataError> =
        network.post(path = "", body = body)

    override suspend fun deleteItem(id: String): AppResult<Unit, DataError> =
        network.delete(path = "{id}", pathParams = ItemPathParameters(id))
}
