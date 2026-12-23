package com.michaelnamara.kmmtemplate.feature.home

import com.michaelnamara.kmmtemplate.core.common.DataError
import com.michaelnamara.kmmtemplate.core.repository.item.response.ItemResponse

data class HomeUiState(
    val isLoading: Boolean = false,
    val items: List<ItemResponse> = emptyList(),
    val error: DataError? = null,
)

/** 畫面能觸發的所有操作。導航類操作直接走 Route 的 callback，不必經過 ViewModel。 */
sealed interface HomeAction {
    data object Refresh : HomeAction
}
