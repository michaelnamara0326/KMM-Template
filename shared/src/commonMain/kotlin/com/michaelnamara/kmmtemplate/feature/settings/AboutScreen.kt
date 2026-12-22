package com.michaelnamara.kmmtemplate.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.michaelnamara.kmmtemplate.core.designsystem.component.AppTopBar
import com.michaelnamara.kmmtemplate.core.designsystem.theme.AppTheme
import com.michaelnamara.kmmtemplate.core.designsystem.theme.Spacing

/** 範例：標記了 HideTabBar 的頁面，進入時底部 tab 列會隱藏。 */
@Composable
internal fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { AppTopBar(title = "About", onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text("KMMTemplate", style = MaterialTheme.typography.headlineMedium)
            Text(
                "這個頁面在 SettingsNavigation 裡標記了 HideTabBar，所以進入時底部 tab 列會隱藏。",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Preview
@Composable
private fun AboutScreenPreview() {
    AppTheme {
        AboutScreen(onBack = {})
    }
}
