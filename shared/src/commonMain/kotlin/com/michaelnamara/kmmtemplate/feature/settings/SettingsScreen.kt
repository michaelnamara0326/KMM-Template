package com.michaelnamara.kmmtemplate.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.michaelnamara.kmmtemplate.core.common.AppBuildConfig
import com.michaelnamara.kmmtemplate.core.common.getPlatform
import com.michaelnamara.kmmtemplate.core.designsystem.component.AppTopBar
import com.michaelnamara.kmmtemplate.core.designsystem.theme.AppTheme
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SettingsRoute(
    onOpenAbout: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    SettingsScreen(onOpenAbout = onOpenAbout, onLogout = viewModel::logout)
}

@Composable
internal fun SettingsScreen(
    onOpenAbout: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { AppTopBar(title = "Settings") },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            InfoRow(label = "Environment", value = AppBuildConfig.ENVIRONMENT)
            InfoRow(label = "Base URL", value = AppBuildConfig.BASE_URL)
            InfoRow(label = "Platform", value = getPlatform().name)
            ListItem(
                modifier = Modifier.clickable(onClick = onOpenAbout),
                trailingContent = {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                },
            ) {
                Text("About")
            }
            HorizontalDivider()
            ListItem(modifier = Modifier.clickable(onClick = onLogout)) {
                Text("Sign out", color = MaterialTheme.colorScheme.error)
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    ListItem(supportingContent = { Text(value) }) {
        Text(label)
    }
    HorizontalDivider()
}

@Preview
@Composable
private fun SettingsScreenPreview() {
    AppTheme {
        SettingsScreen(onOpenAbout = {}, onLogout = {})
    }
}
