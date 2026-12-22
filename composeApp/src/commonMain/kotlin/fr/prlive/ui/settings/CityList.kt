package fr.prlive.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import fr.prlive.shared.model.City
import fr.prlive.shared.util.matchesSearch
import fr.prlive.shared.util.searchKey
import fr.prlive.ui.NoMatchText
import fr.prlive.ui.SearchField
import fr.prlive.ui.resources.Res
import fr.prlive.ui.resources.missing_city_body
import fr.prlive.ui.resources.missing_city_email
import fr.prlive.ui.resources.missing_city_issue
import fr.prlive.ui.resources.missing_city_title
import fr.prlive.ui.resources.no_city_found
import fr.prlive.ui.resources.search_city
import fr.prlive.ui.theme.AppIcons
import org.jetbrains.compose.resources.stringResource

/** Address of the project's issue tracker; the GitHub button is hidden while empty. */
private const val ISSUES_URL = ""

private const val CONTACT_EMAIL = "prlive@nextmiracle.eu"

/** An available city with its name and its country's name in the current language. */
class CityChoice(val city: City, val name: String, val country: String)

/** Cities available with the server at [serverUrl], with their names in the current language. */
@Composable
fun cityChoices(serverUrl: String): List<CityChoice> = City.available(serverUrl).map { city ->
    CityChoice(city, stringResource(city.nameRes), stringResource(city.country.nameRes))
}

/**
 * A search field, the [choices] whose city or country name matches [query] grouped by country,
 * then a note on how to ask for a missing city. With [selected] each row shows a radio button, otherwise a chevron.
 */
fun LazyListScope.cityItems(
    choices: List<CityChoice>,
    query: String,
    onQueryChange: (String) -> Unit,
    selected: City?,
    onSelect: (City) -> Unit,
) {
    item(key = "city_search") {
        SearchField(
            query = query,
            onQueryChange = onQueryChange,
            placeholder = stringResource(Res.string.search_city),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        )
    }
    val matches = choices.filter { matchesSearch(query, it.name, it.country) }
    if (matches.isEmpty()) {
        item(key = "no_city") { NoMatchText(stringResource(Res.string.no_city_found, query.trim())) }
    }
    matches.groupBy { it.city.country }.entries.sortedBy { it.key.ordinal }.forEach { (country, cities) ->
        item(key = "country_${country.name}") {
            Text(
                text = cities.first().country,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
            )
        }
        items(cities.sortedBy { searchKey(it.name) }, key = { it.city.id }) { choice ->
            CityRow(choice, selected, onSelect)
        }
    }
    item(key = "missing_city") { MissingCityNote() }
}

@Composable
private fun MissingCityNote() {
    val uriHandler = LocalUriHandler.current
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp)) {
            Text(stringResource(Res.string.missing_city_title), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(Res.string.missing_city_body, CONTACT_EMAIL),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, end = 8.dp),
            )
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (ISSUES_URL.isNotEmpty()) {
                    TextButton(onClick = { uriHandler.openUri(ISSUES_URL) }) { Text(stringResource(Res.string.missing_city_issue)) }
                }
                TextButton(onClick = { uriHandler.openUri("mailto:$CONTACT_EMAIL?subject=P%2BR%20Live") }) {
                    Text(stringResource(Res.string.missing_city_email))
                }
            }
        }
    }
}

@Composable
private fun CityRow(choice: CityChoice, selected: City?, onSelect: (City) -> Unit) {
    val city = choice.city
    val isSelected = city == selected
    val modifier = if (selected != null) {
        Modifier.selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(city) })
    } else {
        Modifier.clickable { onSelect(city) }
    }
    ListItem(
        modifier = modifier,
        headlineContent = { Text(choice.name) },
        supportingContent = {
            Text(city.dataSource, style = MaterialTheme.typography.bodySmall)
        },
        trailingContent = {
            if (selected != null) {
                RadioButton(selected = isSelected, onClick = null)
            } else {
                Icon(AppIcons.ChevronRight, contentDescription = null)
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}
