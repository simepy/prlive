package fr.prlive.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import fr.prlive.shared.model.City
import fr.prlive.ui.resources.Res
import fr.prlive.ui.resources.settings_city
import fr.prlive.ui.resources.settings_city_hint
import org.jetbrains.compose.resources.stringResource

/** Settings page to pick the city among those available with the server at [serverUrl]. */
@Composable
fun CitySettingsScreen(
    city: City,
    serverUrl: String,
    onSelectCity: (City) -> Unit,
    onBack: () -> Unit,
) {
    val choices = cityChoices(serverUrl)
    var query by rememberSaveable { mutableStateOf("") }
    SettingsScaffold(title = stringResource(Res.string.settings_city), onBack = onBack) {
        item(key = "city_hint") { Hint(stringResource(Res.string.settings_city_hint)) }
        cityItems(choices, query, onQueryChange = { query = it }, selected = city, onSelect = onSelectCity)
    }
}
