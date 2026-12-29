package io.github.io95.automationcentre.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.io95.automationcentre.City
import io.github.io95.automationcentre.R

@Composable
fun CityDialog(
    text: String,
    search: suspend (String) -> List<City>,
    onDismiss: () -> Unit,
    onChoose: (City) -> Unit,
) {
    val query = rememberTextFieldState()
    val input = query.text.toString()
    // Null until the first search is done, so that "not found" does not flash
    val cities by produceState<List<City>?>(null, input) { value = if (input.isBlank()) null else search(input) }
    var selected by remember { mutableStateOf<City?>(null) }
    val choice = selected?.takeIf { it in cities.orEmpty() }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(R.drawable.ic_location), contentDescription = null) },
        title = { Text(stringResource(R.string.choose_city_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(text)
                TextField(
                    state = query,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.search_city)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_search), null, Modifier.size(20.dp)) },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                )
                if (cities?.isEmpty() == true) Text(stringResource(R.string.no_city_found))
                LazyColumn(Modifier.heightIn(max = 240.dp)) {
                    items(cities.orEmpty()) { city ->
                        CityRow(city, selected = city == choice, onSelect = { selected = city })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { choice?.let(onChoose) }, enabled = choice != null) {
                Text(stringResource(R.string.apply))
            }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun CityRow(city: City, selected: Boolean, onSelect: () -> Unit) {
    Column(Modifier.selectable(selected, role = Role.RadioButton, onClick = onSelect)) {
        Column(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalArrangement = Arrangement.Center) {
            Text(
                city.name,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                if (city.near.isEmpty()) {
                    city.country
                } else {
                    stringResource(R.string.country_near_city, city.country, city.near)
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
        HorizontalDivider()
    }
}
