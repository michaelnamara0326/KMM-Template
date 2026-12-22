package com.michaelnamara.kmmtemplate.core.network.api.item.response

import kotlinx.serialization.Serializable

/** 後端傳輸格式，欄位跟著後端走。轉成 App 內部的 model 由 ItemRepository 負責。 */
@Serializable
data class ItemResponse(
    val id: String,
    val title: String,
    val description: String? = null,
)
