package com.michaelnamara.kmmtemplate.feature.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.michaelnamara.kmmtemplate.core.designsystem.component.AppTopBar
import com.michaelnamara.kmmtemplate.core.designsystem.theme.AppTheme
import com.michaelnamara.kmmtemplate.core.repository.item.response.ItemResponse
import com.michaelnamara.kmmtemplate.core.resources.Res
import com.michaelnamara.kmmtemplate.core.resources.home_title
import com.michaelnamara.kmmtemplate.core.ui.ErrorContent
import com.michaelnamara.kmmtemplate.core.ui.LoadingContent
import com.michaelnamara.kmmtemplate.core.ui.toMessage
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** Route：取得 ViewModel、轉接 callback。只有這一層知道 DI。 */
@Composable
internal fun HomeRoute(
    onOpenDetail: (itemId: String) -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onAction = viewModel::onAction,
        onItemClick = { onOpenDetail(it.id) },
    )
}

/** Screen：純 UI，只吃 state 與 callback，方便 Preview 與 UI 測試。 */
@Composable
internal fun HomeScreen(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
    onItemClick: (ItemResponse) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { AppTopBar(title = stringResource(Res.string.home_title)) },
    ) { padding ->
        val contentModifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.isLoading && state.items.isEmpty() -> LoadingContent(contentModifier)
            state.error != null && state.items.isEmpty() -> ErrorContent(
                message = state.error.toMessage(),
                onRetry = { onAction(HomeAction.Refresh) },
                modifier = contentModifier,
            )
            else -> LazyColumn(contentModifier) {
                items(state.items, key = { it.id }) { item ->
                    ListItem(
                        modifier = Modifier.clickable { onItemClick(item) },
                        supportingContent = item.description?.let { description ->
                            { Text(description, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        },
                    ) {
                        Text(item.title)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Preview
@Composable
private fun HomeScreenPreview() {
    AppTheme {
        HomeScreen(
            state = HomeUiState(
                items = List(3) { ItemResponse("$it", "Item $it", "Description $it") },
            ),
            onAction = {},
            onItemClick = {},
        )
    }
}
