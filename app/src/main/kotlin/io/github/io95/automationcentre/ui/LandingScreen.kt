package io.github.io95.automationcentre.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.io95.automationcentre.R
import io.github.io95.automationcentre.WallpaperPair

/** Keeps the last card clear of the floating button. */
private val ListPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp)

@Composable
fun LandingScreen(
    onOpenSettings: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    onCreatePair: () -> Unit,
    viewModel: LandingViewModel = viewModel { LandingViewModel(this[APPLICATION_KEY]!!) },
) {
    // Null until the database has answered, so that the empty state does not flash
    val pairs by viewModel.pairs.collectAsStateWithLifecycle(initialValue = null)
    var deletingId by rememberSaveable { mutableStateOf<Long?>(null) }

    AppScaffold(
        title = stringResource(R.string.landing_title),
        actions = { AppIconButton(R.drawable.ic_settings, stringResource(R.string.settings_title), onOpenSettings) },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreatePair) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.add_pair))
            }
        },
    ) { padding ->
        val all = pairs ?: return@AppScaffold
        if (all.isEmpty()) {
            Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(ListPadding)) {
                SwitchStatus(activeTitle = null, showNextSwitch = false)
                EmptyState(onCreatePair, Modifier.weight(1f))
            }
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = ListPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SwitchStatus(activeTitle = all.firstOrNull { it.active }?.title)
                        WallpaperHint()
                    }
                }
                items(all, key = { it.id }) { pair ->
                    PairCard(
                        pair = pair,
                        onOpen = { onOpenDetail(pair.id) },
                        onActiveChange = { viewModel.setActive(pair, it) },
                        onDelete = { deletingId = pair.id },
                    )
                }
            }
        }
    }

    pairs?.find { it.id == deletingId }?.let { pair ->
        DeleteDialog(
            title = pair.title,
            onDismiss = { deletingId = null },
            onDelete = {
                deletingId = null
                viewModel.delete(pair)
            },
        )
    }
}

@Composable
private fun PairCard(
    pair: WallpaperPair,
    onOpen: () -> Unit,
    onActiveChange: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        onClick = onOpen,
        colors = CardDefaults.cardColors(contentColor = MaterialTheme.colorScheme.onSurface),
    ) {
        Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 12.dp, bottom = 4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(Modifier.weight(1f).padding(end = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(pair.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    if (pair.description.isNotEmpty()) {
                        Text(
                            pair.description,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                val thumbnail = Modifier.size(46.dp, 82.dp).clip(RoundedCornerShape(8.dp))
                StoredImage(pair.lightImagePath, stringResource(R.string.light_image_of, pair.title), thumbnail)
                StoredImage(pair.darkImagePath, stringResource(R.string.dark_image_of, pair.title), thumbnail)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .toggleable(pair.active, role = Role.Switch, onValueChange = onActiveChange)
                        .semantics { contentDescription = pair.title },
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Switch(checked = pair.active, onCheckedChange = null)
                    Text(
                        stringResource(if (pair.active) R.string.active else R.string.inactive),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Spacer(Modifier.weight(1f))
                AppIconButton(R.drawable.ic_delete, stringResource(R.string.delete_pair, pair.title), onDelete)
            }
        }
    }
}

@Composable
fun SunAndMoon(circle: Dp, sun: Dp, moon: Dp) {
    Row(
        modifier = Modifier.size(circle).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val colors = MaterialTheme.colorScheme
        Icon(painterResource(R.drawable.ic_sun), null, Modifier.size(sun), tint = colors.primary)
        Icon(painterResource(R.drawable.ic_moon), null, Modifier.size(moon), tint = colors.onSurfaceVariant)
    }
}

@Composable
private fun EmptyState(onCreatePair: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        SunAndMoon(circle = 120.dp, sun = 40.dp, moon = 34.dp)
        Text(
            stringResource(R.string.empty_title),
            modifier = Modifier.padding(top = 8.dp),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            stringResource(R.string.empty_text),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = onCreatePair, modifier = Modifier.padding(top = 8.dp).heightIn(min = 48.dp)) {
            Icon(painterResource(R.drawable.ic_add), null, Modifier.size(18.dp))
            Text(stringResource(R.string.create_first_pair), Modifier.padding(start = 8.dp))
        }
    }
}

/** Deleting cannot be undone, so every way to it asks first. */
@Composable
fun DeleteDialog(title: String, onDismiss: () -> Unit, onDelete: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(R.drawable.ic_delete), contentDescription = null) },
        title = { Text(stringResource(R.string.delete_title)) },
        text = { Text(stringResource(R.string.delete_text, title)) },
        confirmButton = { TextButton(onDelete) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
