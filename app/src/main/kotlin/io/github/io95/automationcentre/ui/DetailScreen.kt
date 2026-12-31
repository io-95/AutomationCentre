package io.github.io95.automationcentre.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.io95.automationcentre.AppLocation
import io.github.io95.automationcentre.R
import io.github.io95.automationcentre.SunTimeCalculator
import io.github.io95.automationcentre.WallpaperPair
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@Composable
fun DetailScreen(onBack: () -> Unit, onEdit: (Long) -> Unit, viewModel: DetailViewModel = viewModel()) {
    val details by viewModel.details.collectAsStateWithLifecycle(initialValue = null)
    var dark by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }

    AppScaffold(
        title = details?.pair?.title.orEmpty(),
        navigationIcon = { AppIconButton(R.drawable.ic_back, stringResource(R.string.back), onBack) },
    ) { padding ->
        val (pair, location) = details ?: return@AppScaffold
        Column(
            modifier = Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            LightDarkSwitch(dark, onChange = { dark = it })
            ScreenPreviews(if (dark) pair.darkImagePath else pair.lightImagePath, dark)
            Facts(pair, location)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { deleting = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    val color = MaterialTheme.colorScheme.onSurface
                    Icon(painterResource(R.drawable.ic_delete), null, Modifier.size(18.dp), tint = color)
                    Text(stringResource(R.string.delete), Modifier.padding(start = 8.dp), color = color)
                }
                Button(onClick = { onEdit(pair.id) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(painterResource(R.drawable.ic_edit), null, Modifier.size(18.dp))
                    Text(stringResource(R.string.edit), Modifier.padding(start = 8.dp))
                }
            }
        }
        if (deleting) {
            DeleteDialog(
                title = pair.title,
                onDismiss = { deleting = false },
                onDelete = {
                    deleting = false
                    viewModel.delete(pair)
                    onBack()
                },
            )
        }
    }
}

@Composable
private fun LightDarkSwitch(dark: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        for ((index, value) in listOf(false, true).withIndex()) {
            SegmentedButton(
                selected = dark == value,
                onClick = { onChange(value) },
                shape = SegmentedButtonDefaults.itemShape(index, count = 2),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = colors.primary,
                    activeContentColor = colors.onPrimary,
                    activeBorderColor = colors.outline,
                    inactiveBorderColor = colors.outline,
                ),
                icon = {
                    Icon(painterResource(if (value) R.drawable.ic_moon else R.drawable.ic_sun), null, Modifier.size(18.dp))
                },
                label = { Text(stringResource(if (value) R.string.dark else R.string.light)) },
            )
        }
    }
}

@Composable
private fun Facts(pair: WallpaperPair, location: AppLocation?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(contentColor = MaterialTheme.colorScheme.onSurface),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Fact(stringResource(R.string.pair_title), pair.title, MaterialTheme.typography.bodyLarge)
            if (pair.description.isNotEmpty()) {
                Fact(stringResource(R.string.description), pair.description, MaterialTheme.typography.bodyMedium)
            }
            SunTimesToday(location)
        }
    }
}

@Composable
private fun Fact(label: String, value: String, style: TextStyle) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        Text(value, style = style)
    }
}

@Composable
private fun SunTimesToday(location: AppLocation?) {
    if (location == null) {
        SunLine(R.drawable.ic_location, stringResource(R.string.light_without_location))
        return
    }
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val times = SunTimeCalculator.sunTimes(today, zone, location.latitude, location.longitude)
    if (times != null) {
        fun format(time: Instant) = TimeFormat.format(time.atZone(zone))
        SunLine(R.drawable.ic_sun, stringResource(R.string.light_from, format(times.sunrise)))
        SunLine(R.drawable.ic_moon, stringResource(R.string.dark_from, format(times.sunset)))
    } else {
        val noon = today.atTime(LocalTime.NOON).atZone(zone).toInstant()
        if (SunTimeCalculator.isDay(noon, location.latitude, location.longitude)) {
            SunLine(R.drawable.ic_sun, stringResource(R.string.light_all_day))
        } else {
            SunLine(R.drawable.ic_moon, stringResource(R.string.dark_all_day))
        }
    }
}

@Composable
private fun SunLine(@DrawableRes icon: Int, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
