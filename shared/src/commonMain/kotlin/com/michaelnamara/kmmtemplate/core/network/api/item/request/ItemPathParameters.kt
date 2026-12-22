package com.michaelnamara.kmmtemplate.core.network.api.item.request

import kotlinx.serialization.Serializable

/** 欄位名對應 path 中的 `{id}`。 */
@Serializable
data class ItemPathParameters(
    val id: String,
)
