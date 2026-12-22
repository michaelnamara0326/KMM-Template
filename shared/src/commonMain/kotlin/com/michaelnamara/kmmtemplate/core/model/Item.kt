package com.michaelnamara.kmmtemplate.core.model

import kotlinx.serialization.Serializable

/**
 * 範例 domain model。跨 feature 共用的 model 放在 core.model，
 * 只有單一 feature 用到的 model 留在該 feature 內即可。
 */
@Serializable
data class Item(
    val id: String,
    val title: String,
    val description: String,
)
