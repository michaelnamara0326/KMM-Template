package com.michaelnamara.kmmtemplate.core.repository.item.request

import kotlinx.serialization.Serializable

@Serializable
data class CreateItemRequest(
    val title: String,
    val description: String,
)
