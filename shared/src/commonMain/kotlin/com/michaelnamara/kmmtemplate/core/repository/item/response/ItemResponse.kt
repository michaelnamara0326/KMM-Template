package com.michaelnamara.kmmtemplate.core.repository.item.response

import kotlinx.serialization.Serializable

/** 欄位跟著後端走，畫面直接使用；後端可能不給的欄位用 nullable。 */
@Serializable
data class ItemResponse(
    val id: String,
    val title: String,
    val description: String? = null,
)
