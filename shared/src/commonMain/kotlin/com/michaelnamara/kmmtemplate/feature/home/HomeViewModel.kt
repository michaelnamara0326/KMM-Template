package com.michaelnamara.kmmtemplate.feature.home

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

class HomeViewModel(
    private val itemRepository: ItemRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        loadItems()
    }

    fun onAction(action: HomeAction) {
        when (action) {
            HomeAction.Refresh -> loadItems()
        }
    }

    private fun loadItems() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            itemRepository.getItems()
                .onSuccess { items -> _state.update { it.copy(isLoading = false, items = items) } }
                .onFailure { error -> _state.update { it.copy(isLoading = false, error = error) } }
        }
    }
}
