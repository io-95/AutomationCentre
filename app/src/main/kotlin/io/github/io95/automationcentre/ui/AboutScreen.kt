package io.github.io95.automationcentre.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.io95.automationcentre.R

/** Also the place for the credits that the licenses of data and libraries ask for. */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    AppScaffold(
        title = stringResource(R.string.about_title),
        navigationIcon = { AppIconButton(R.drawable.ic_back, stringResource(R.string.back), onBack) },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            SettingsHeading(stringResource(R.string.app_name))
            Paragraph(stringResource(R.string.version, appVersion(LocalContext.current)))
            Paragraph(stringResource(R.string.about_text))
            Paragraph(stringResource(R.string.license_app))

            SettingsHeading(stringResource(R.string.privacy))
            Paragraph(stringResource(R.string.privacy_text))

            SettingsHeading(stringResource(R.string.licenses))
            Paragraph(stringResource(R.string.license_geonames))
            Link(R.string.open_geonames, "https://www.geonames.org/")
            Link(R.string.open_cc_by, "https://creativecommons.org/licenses/by/4.0/deed.de")
            Paragraph(stringResource(R.string.license_natural_earth))
            Link(R.string.open_natural_earth, "https://www.naturalearthdata.com/")
            Paragraph(stringResource(R.string.license_libraries))
            Link(R.string.open_apache, "https://www.apache.org/licenses/LICENSE-2.0")
        }
    }
}

@Composable
private fun Paragraph(text: String) =
    Text(text, Modifier.padding(horizontal = 16.dp, vertical = 4.dp), style = MaterialTheme.typography.bodyMedium)

@Composable
private fun Link(@StringRes label: Int, url: String) {
    val browser = LocalUriHandler.current
    TextButton(onClick = { browser.openUri(url) }, modifier = Modifier.padding(start = 4.dp)) {
        Text(stringResource(label))
    }
}
