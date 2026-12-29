package io.github.io95.automationcentre.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.io95.automationcentre.R
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Tapping the row asks for the location, a refusal leads to the city list. */
@Composable
fun LocationSetting(viewModel: LocationViewModel = locationViewModel()) {
    val location by viewModel.location.collectAsStateWithLifecycle(initialValue = null)
    val requestLocation = rememberLocationRequest(viewModel)

    Column {
        Text(
            stringResource(R.string.location),
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp).semantics { heading() },
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge,
        )
        ListItem(
            onClick = requestLocation,
            enabled = !viewModel.locating,
            supportingContent = {
                val known = location
                Text(
                    when {
                        viewModel.locating -> stringResource(R.string.location_locating)
                        known == null -> stringResource(R.string.location_missing)
                        else -> stringResource(
                            R.string.location_updated,
                            known.name,
                            DateFormat.format(known.updatedAt.atZone(ZoneId.systemDefault())),
                        )
                    },
                )
            },
            leadingContent = { Icon(painterResource(R.drawable.ic_location), contentDescription = null) },
            trailingContent = { Icon(painterResource(R.drawable.ic_chevron), null, Modifier.size(20.dp)) },
        ) {
            Text(stringResource(R.string.location))
        }
        TextButton(onClick = viewModel::chooseCity, modifier = Modifier.padding(start = 44.dp)) {
            Text(stringResource(R.string.choose_city_yourself))
        }
    }
}

/** Returns what to call for asking once for the location. Shows the city dialog whenever [viewModel] asks for it. */
@Composable
fun rememberLocationRequest(viewModel: LocationViewModel): () -> Unit {
    val permission = rememberLauncherForActivityResult(RequestPermission(), viewModel::onPermissionResult)
    viewModel.cityDialogText?.let { text ->
        CityDialog(
            text = stringResource(text),
            search = viewModel::search,
            onDismiss = viewModel::closeCityDialog,
            onChoose = viewModel::onCityChosen,
        )
    }
    return { permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
}

@Composable
fun locationViewModel(): LocationViewModel = viewModel { LocationViewModel(this[APPLICATION_KEY]!!) }

private val DateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")
