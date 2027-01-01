package io.github.io95.automationcentre.ui

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.io95.automationcentre.AppDesign
import io.github.io95.automationcentre.R

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: SettingsViewModel = viewModel { SettingsViewModel(this[APPLICATION_KEY]!!) },
) {
    val context = LocalContext.current
    AppScaffold(
        title = stringResource(R.string.settings_title),
        navigationIcon = { AppIconButton(R.drawable.ic_back, stringResource(R.string.back), onBack) },
    ) { padding ->
        Column(Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
            LocationSetting()
            ZoneChangeSetting(viewModel)
            SettingsDivider()
            SettingsHeading(stringResource(R.string.appearance))
            AppDesignSetting(viewModel)
            SettingsDivider()
            SettingsHeading(stringResource(R.string.wallpaper))
            SettingsRow(
                icon = R.drawable.ic_phone,
                title = stringResource(R.string.live_wallpaper),
                text = stringResource(rememberWallpaperStatus().label),
                onClick = { openWallpaperPreview(context) },
            )
            SettingsDivider()
            SettingsHeading(stringResource(R.string.about))
            SettingsRow(
                icon = R.drawable.ic_info,
                title = stringResource(R.string.about_title),
                text = stringResource(R.string.about_summary, appVersion(context)),
                onClick = onOpenAbout,
            )
        }
    }
}

@Composable
private fun ZoneChangeSetting(viewModel: SettingsViewModel) {
    val ask by viewModel.askOnZoneChange.collectAsStateWithLifecycle(initialValue = null)
    val checked = ask ?: return
    val requestNotifications = rememberNotificationRequest()
    SwitchColorsAtOnce {
        ListItem(
            modifier = Modifier.toggleable(checked, role = Role.Switch, onValueChange = {
                viewModel.setAskOnZoneChange(it)
                if (it) requestNotifications()
            }),
            supportingContent = { Text(stringResource(R.string.ask_on_zone_change_text)) },
            leadingContent = { Icon(painterResource(R.drawable.ic_globe), contentDescription = null) },
            trailingContent = { Switch(checked, onCheckedChange = null) },
        ) {
            Text(stringResource(R.string.ask_on_zone_change))
        }
    }
}

@Composable
private fun AppDesignSetting(viewModel: SettingsViewModel) {
    val design by viewModel.appDesign.collectAsStateWithLifecycle(initialValue = null)
    var choosing by rememberSaveable { mutableStateOf(false) }
    val current = design ?: return
    SettingsRow(
        icon = R.drawable.ic_palette,
        title = stringResource(R.string.app_design),
        text = stringResource(current.label),
        onClick = { choosing = true },
    )
    if (choosing) {
        AppDesignDialog(
            current = current,
            onDismiss = { choosing = false },
            onChoose = {
                choosing = false
                viewModel.setAppDesign(it)
            },
        )
    }
}

@Composable
private fun AppDesignDialog(current: AppDesign, onDismiss: () -> Unit, onChoose: (AppDesign) -> Unit) {
    var selected by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(R.drawable.ic_palette), contentDescription = null) },
        title = { Text(stringResource(R.string.app_design)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.app_design_text))
                Column(Modifier.selectableGroup()) {
                    for (design in AppDesign.entries) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(design == selected, role = Role.RadioButton) { selected = design },
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(design == selected, onClick = null)
                            Text(
                                stringResource(design.label),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton({ onChoose(selected) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun SettingsHeading(text: String) {
    Text(
        text,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp).semantics { heading() },
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.labelLarge,
    )
}

/** A row that leads somewhere. */
@Composable
fun SettingsRow(@DrawableRes icon: Int, title: String, text: String, enabled: Boolean = true, onClick: () -> Unit) {
    SwitchColorsAtOnce {
        ListItem(
            onClick = onClick,
            enabled = enabled,
            supportingContent = { Text(text) },
            leadingContent = { Icon(painterResource(icon), contentDescription = null) },
            trailingContent = { Icon(painterResource(R.drawable.ic_chevron), null, Modifier.size(20.dp)) },
        ) {
            Text(title)
        }
    }
}

@Composable
private fun SettingsDivider() = HorizontalDivider(Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

fun appVersion(context: Context): String =
    context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()

@get:StringRes
private val AppDesign.label get() = when (this) {
    AppDesign.SYSTEM -> R.string.like_system
    AppDesign.LIGHT -> R.string.light
    AppDesign.DARK -> R.string.dark
}

@get:StringRes
private val WallpaperStatus.label get() = when (this) {
    WallpaperStatus.BOTH -> R.string.wallpaper_both
    WallpaperStatus.HOME -> R.string.wallpaper_home
    WallpaperStatus.LOCK -> R.string.wallpaper_lock
    WallpaperStatus.NOT_SET -> R.string.wallpaper_none
}
