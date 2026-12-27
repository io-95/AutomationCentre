package io.github.io95.automationcentre.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.io95.automationcentre.R

@Composable
fun LandingScreen(onOpenSettings: () -> Unit, onOpenDetail: () -> Unit, onCreatePair: () -> Unit) {
    AppScaffold(
        title = stringResource(R.string.landing_title),
        actions = { AppIconButton(R.drawable.ic_settings, stringResource(R.string.settings_title), onOpenSettings) },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreatePair) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.add_pair))
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).padding(16.dp)) {
            Text(stringResource(R.string.placeholder, 10))
            Button(onClick = onOpenDetail) { Text(stringResource(R.string.placeholder_open_detail)) }
        }
    }
}
