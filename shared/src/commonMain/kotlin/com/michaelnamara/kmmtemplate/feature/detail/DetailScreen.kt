package com.michaelnamara.kmmtemplate.feature.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.michaelnamara.kmmtemplate.core.designsystem.component.AppTopBar
import com.michaelnamara.kmmtemplate.core.designsystem.theme.AppTheme
import com.michaelnamara.kmmtemplate.core.designsystem.theme.Spacing
import com.michaelnamara.kmmtemplate.core.model.Item
import com.michaelnamara.kmmtemplate.core.ui.ErrorContent
import com.michaelnamara.kmmtemplate.core.ui.LoadingContent
import com.michaelnamara.kmmtemplate.core.ui.toMessage
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
internal fun DetailRoute(
    itemId: String,
    onBack: () -> Unit,
    viewModel: DetailViewModel = koinViewModel { parametersOf(itemId) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DetailScreen(
        state = state,
        onAction = viewModel::onAction,
        onBack = onBack,
    )
}

@Composable
internal fun DetailScreen(
    state: DetailUiState,
    onAction: (DetailAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { AppTopBar(title = state.item?.title ?: "Detail", onBack = onBack) },
    ) { padding ->
        val contentModifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.isLoading -> LoadingContent(contentModifier)
            state.error != null -> ErrorContent(
                message = state.error.toMessage(),
                onRetry = { onAction(DetailAction.Retry) },
                modifier = contentModifier,
            )
            state.item != null -> Column(
                modifier = contentModifier.padding(Spacing.md),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(state.item.title, style = MaterialTheme.typography.headlineMedium)
                Text(state.item.description, style = MaterialTheme.typography.bodyLarge)
                Text(
                    "id: ${state.item.id}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Preview
@Composable
private fun DetailScreenPreview() {
    AppTheme {
        DetailScreen(
            state = DetailUiState(isLoading = false, item = Item("1", "Item 1", "Description")),
            onAction = {},
            onBack = {},
        )
    }
}
