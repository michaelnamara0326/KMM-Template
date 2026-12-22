package com.michaelnamara.kmmtemplate.core.network.api.item.request

import kotlinx.serialization.Serializable

@Serializable
data class CreateItemRequest(
    val title: String,
    val description: String,
)
