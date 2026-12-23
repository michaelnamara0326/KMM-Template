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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.michaelnamara.kmmtemplate.core.common.AppBuildConfig
import com.michaelnamara.kmmtemplate.core.common.getPlatform
import com.michaelnamara.kmmtemplate.core.designsystem.component.AppTopBar
import com.michaelnamara.kmmtemplate.core.designsystem.theme.AppTheme
import com.michaelnamara.kmmtemplate.core.resources.Res
import com.michaelnamara.kmmtemplate.core.resources.settings_about
import com.michaelnamara.kmmtemplate.core.resources.settings_base_url
import com.michaelnamara.kmmtemplate.core.resources.settings_environment
import com.michaelnamara.kmmtemplate.core.resources.settings_platform
import com.michaelnamara.kmmtemplate.core.resources.settings_title
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SettingsScreen(
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { AppTopBar(title = stringResource(Res.string.settings_title)) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            InfoRow(label = stringResource(Res.string.settings_environment), value = AppBuildConfig.ENVIRONMENT)
            InfoRow(label = stringResource(Res.string.settings_base_url), value = AppBuildConfig.BASE_URL)
            InfoRow(label = stringResource(Res.string.settings_platform), value = getPlatform().name)
            ListItem(
                modifier = Modifier.clickable(onClick = onOpenAbout),
                trailingContent = {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                },
            ) {
                Text(stringResource(Res.string.settings_about))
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
        SettingsScreen(onOpenAbout = {})
    }
}
