package com.michaelnamara.kmmtemplate.feature.detail

import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.model.Item

data class DetailUiState(
    val isLoading: Boolean = true,
    val item: Item? = null,
    val error: DataError? = null,
)

sealed interface DetailAction {
    data object Retry : DetailAction
}
