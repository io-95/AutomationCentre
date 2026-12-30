package io.github.io95.automationcentre.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.io95.automationcentre.R

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    AppScaffold(
        title = stringResource(R.string.settings_title),
        navigationIcon = { AppIconButton(R.drawable.ic_back, stringResource(R.string.back), onBack) },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            LocationSetting()
            Text(stringResource(R.string.placeholder, 13), Modifier.padding(16.dp))
        }
    }
}
