package com.michaelnamara.kmmtemplate.feature.detail

import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.repository.item.response.ItemResponse

data class DetailUiState(
    val isLoading: Boolean = true,
    val item: ItemResponse? = null,
    val error: DataError? = null,
)

sealed interface DetailAction {
    data object Retry : DetailAction
}
