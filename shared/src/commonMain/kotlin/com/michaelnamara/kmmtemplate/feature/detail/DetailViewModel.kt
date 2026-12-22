package com.michaelnamara.kmmtemplate.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.michaelnamara.kmmtemplate.core.common.onFailure
import com.michaelnamara.kmmtemplate.core.common.onSuccess
import com.michaelnamara.kmmtemplate.core.repository.item.ItemRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 導航參數（[itemId]）由 NavKey 經 Koin parametersOf 傳入建構子。
 * ViewModel 的生命週期綁定在這個 back stack entry 上，離開頁面就會被清除。
 */
class DetailViewModel(
    private val itemId: String,
    private val itemRepository: ItemRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun onAction(action: DetailAction) {
        when (action) {
            DetailAction.Retry -> load()
        }
    }

    private fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            itemRepository.getItem(itemId)
                .onSuccess { item -> _state.update { it.copy(isLoading = false, item = item) } }
                .onFailure { error -> _state.update { it.copy(isLoading = false, error = error) } }
        }
    }
}
