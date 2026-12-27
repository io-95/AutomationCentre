package io.github.io95.automationcentre.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.io95.automationcentre.R

@Composable
fun DetailScreen(onBack: () -> Unit) {
    AppScaffold(
        title = stringResource(R.string.detail_title),
        navigationIcon = { AppIconButton(R.drawable.ic_back, stringResource(R.string.back), onBack) },
    ) { padding ->
        Text(stringResource(R.string.placeholder, 12), Modifier.padding(padding).padding(16.dp))
    }
}
