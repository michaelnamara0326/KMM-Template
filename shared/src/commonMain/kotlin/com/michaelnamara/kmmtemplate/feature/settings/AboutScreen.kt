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
import com.michaelnamara.kmmtemplate.core.resources.Res
import com.michaelnamara.kmmtemplate.core.resources.common_app_name
import com.michaelnamara.kmmtemplate.core.resources.settings_about
import com.michaelnamara.kmmtemplate.core.resources.settings_about_hidden_tab_bar
import org.jetbrains.compose.resources.stringResource

/** 範例：標記了 HideTabBar 的頁面，進入時底部 tab 列會隱藏。 */
@Composable
internal fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { AppTopBar(title = stringResource(Res.string.settings_about), onBack = onBack) },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(stringResource(Res.string.common_app_name), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(Res.string.settings_about_hidden_tab_bar),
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
