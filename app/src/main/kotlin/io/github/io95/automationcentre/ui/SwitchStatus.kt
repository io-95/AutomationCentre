package io.github.io95.automationcentre.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.io95.automationcentre.AppLocation
import io.github.io95.automationcentre.R
import io.github.io95.automationcentre.SunEvent
import io.github.io95.automationcentre.SunTimeCalculator
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** Card on top of the landing screen: when the images change next, or that the location is missing. */
@Composable
fun SwitchStatus(
    activeTitle: String?,
    showNextSwitch: Boolean = true,
    viewModel: LocationViewModel = locationViewModel(),
) {
    val requestLocation = rememberLocationRequest(viewModel)
    // Wrapped, because "no location" and "not read yet" are both null otherwise
    val stored by produceState<Result<AppLocation?>?>(null, viewModel) {
        viewModel.location.map { Result.success(it) }.collect { value = it }
    }
    val location = (stored ?: return).getOrNull()
    when {
        location == null -> LocationMissing(viewModel.locating, viewModel::chooseCity, requestLocation)
        showNextSwitch -> NextSwitch(location, activeTitle)
    }
}

@Composable
private fun NextSwitch(location: AppLocation, activeTitle: String?) {
    val now by everyMinute.collectAsStateWithLifecycle(initialValue = Instant.now())
    val zone = ZoneId.systemDefault()
    val event = SunTimeCalculator.nextEvent(now, zone, location.latitude, location.longitude)

    StatusCard(border = MaterialTheme.colorScheme.surfaceVariant) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(if (event?.isSunrise == true) R.drawable.ic_sun else R.drawable.ic_moon),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(nextSwitchText(event, now.atZone(zone)), style = MaterialTheme.typography.labelLarge)
                Text(
                    if (activeTitle == null) {
                        stringResource(R.string.no_active_pair, location.name)
                    } else {
                        stringResource(R.string.active_pair, location.name, activeTitle)
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun nextSwitchText(event: SunEvent?, now: ZonedDateTime): String {
    if (event == null) return stringResource(R.string.no_next_switch)
    val time = event.time.atZone(now.zone)
    // During a polar day or night the next event can be weeks away
    val format = if (time < now.plusDays(1)) TimeFormat else DateTimeFormat
    return stringResource(if (event.isSunrise) R.string.next_sunrise else R.string.next_sunset, format.format(time))
}

@Composable
private fun LocationMissing(locating: Boolean, onChooseCity: () -> Unit, onAllow: () -> Unit) {
    HintCard(
        icon = R.drawable.ic_location,
        title = stringResource(R.string.location_missing_title),
        text = stringResource(R.string.location_missing_text),
    ) {
        TextButton(onChooseCity) { Text(stringResource(R.string.choose_city_title)) }
        Button(onAllow, enabled = !locating) {
            Text(stringResource(if (locating) R.string.location_locating else R.string.allow_location))
        }
    }
}

/** Something only the user can fix, with the [buttons] to do so. */
@Composable
fun HintCard(@DrawableRes icon: Int, title: String, text: String, buttons: @Composable RowScope.() -> Unit) {
    StatusCard(border = MaterialTheme.colorScheme.primary) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        title,
                        modifier = Modifier.semantics { heading() },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Row(
                Modifier.align(Alignment.End),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                content = buttons,
            )
        }
    }
}

@Composable
private fun StatusCard(border: Color, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, border),
        content = content,
    )
}

private val everyMinute = flow {
    while (true) {
        emit(Instant.now())
        delay(60_000)
    }
}

val TimeFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val DateTimeFormat = DateTimeFormatter.ofPattern("dd.MM., HH:mm")
