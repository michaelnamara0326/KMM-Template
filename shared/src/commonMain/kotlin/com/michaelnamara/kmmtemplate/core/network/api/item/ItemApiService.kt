package com.michaelnamara.kmmtemplate.core.network.api.item

import com.michaelnamara.kmmtemplate.core.common.AppResult
import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.network.client.NetworkService
import com.michaelnamara.kmmtemplate.core.network.api.item.request.CreateItemRequest
import com.michaelnamara.kmmtemplate.core.network.api.item.request.ItemPathParameters
import com.michaelnamara.kmmtemplate.core.network.api.item.request.ItemQueryParameters
import com.michaelnamara.kmmtemplate.core.network.api.item.response.ItemResponse

/**
 * Item API 的契約。Repository 只依賴這個介面，測試時可直接替換。
 *
 * 新增一支 API 的步驟：
 * 1. 在同資料夾新增 Request / Response / Parameters model
 * 2. 在這個介面宣告方法
 * 3. 在下方 Impl 描述請求（method + path + 參數）
 */
interface ItemApiService {

    suspend fun getItems(
        queryParams: ItemQueryParameters,
    ): AppResult<List<ItemResponse>, DataError.Network>

    suspend fun getItem(
        pathParams: ItemPathParameters,
    ): AppResult<ItemResponse, DataError.Network>

    suspend fun createItem(
        bodyParams: CreateItemRequest,
    ): AppResult<ItemResponse, DataError.Network>

    suspend fun deleteItem(
        pathParams: ItemPathParameters,
    ): AppResult<Unit, DataError.Network>
}

internal class ItemApiServiceImpl(
    network: NetworkService,
) : ItemApiService {

    // 這個 service 的所有 API 都在 /items 底下
    private val network = network.withRootPath("items")

    override suspend fun getItems(
        queryParams: ItemQueryParameters,
    ): AppResult<List<ItemResponse>, DataError.Network> =
        network.get(
            path = "",
            queryParams = queryParams,
        )

    override suspend fun getItem(
        pathParams: ItemPathParameters,
    ): AppResult<ItemResponse, DataError.Network> =
        network.get(
            path = "{id}",
            pathParams = pathParams,
        )

    override suspend fun createItem(
        bodyParams: CreateItemRequest,
    ): AppResult<ItemResponse, DataError.Network> =
        network.post(
            path = "",
            body = bodyParams,
        )

    override suspend fun deleteItem(
        pathParams: ItemPathParameters,
    ): AppResult<Unit, DataError.Network> =
        network.delete(
            path = "{id}",
            pathParams = pathParams,
        )
}
