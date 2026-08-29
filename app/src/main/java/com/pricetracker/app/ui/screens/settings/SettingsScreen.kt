package com.pricetracker.app.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.pricetracker.app.BuildConfig
import com.pricetracker.app.R

@Composable
fun SettingsScreen(viewModel: SettingsViewModel) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)

        SettingRow(
            title = stringResource(R.string.settings_auto_check),
            description = stringResource(R.string.settings_auto_check_desc),
            checked = uiState.autoCheckEnabled,
            onCheckedChange = viewModel::setAutoCheckEnabled
        )

        HorizontalDivider()

        SettingRow(
            title = stringResource(R.string.settings_notifications),
            description = stringResource(R.string.settings_notifications_desc),
            checked = uiState.notificationsEnabled,
            onCheckedChange = viewModel::setNotificationsEnabled
        )

        HorizontalDivider()

        Column {
            Text(text = stringResource(R.string.settings_theme), style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeOption(
                    label = stringResource(R.string.settings_theme_system),
                    selected = uiState.darkMode == "system",
                    onClick = { viewModel.setDarkMode("system") }
                )
                ThemeOption(
                    label = stringResource(R.string.settings_theme_light),
                    selected = uiState.darkMode == "light",
                    onClick = { viewModel.setDarkMode("light") }
                )
                ThemeOption(
                    label = stringResource(R.string.settings_theme_dark),
                    selected = uiState.darkMode == "dark",
                    onClick = { viewModel.setDarkMode("dark") }
                )
            }
        }

        HorizontalDivider()

        Text(text = stringResource(R.string.settings_about), style = MaterialTheme.typography.titleMedium)
        Text(
            text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ThemeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun SettingRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
