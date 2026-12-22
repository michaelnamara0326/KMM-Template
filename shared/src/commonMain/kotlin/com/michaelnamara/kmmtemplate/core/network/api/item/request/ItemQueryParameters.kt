package com.michaelnamara.kmmtemplate.core.network.api.item.request

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** null 欄位不會送出；參數名與欄位名不同時用 @SerialName。 */
@Serializable
data class ItemQueryParameters(
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 20,
    val keyword: String? = null,
)
