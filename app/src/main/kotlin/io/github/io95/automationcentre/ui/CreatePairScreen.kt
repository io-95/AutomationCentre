package io.github.io95.automationcentre.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.io95.automationcentre.R

@Composable
fun CreatePairScreen(onCancel: () -> Unit) {
    AppScaffold(
        title = stringResource(R.string.create_title),
        navigationIcon = { AppIconButton(R.drawable.ic_close, stringResource(R.string.cancel), onCancel) },
    ) { padding ->
        Text(stringResource(R.string.placeholder, 8), Modifier.padding(padding).padding(16.dp))
    }
}
