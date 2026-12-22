package fr.prlive.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.prlive.shared.data.defaultServerUrl
import fr.prlive.shared.model.City
import fr.prlive.ui.list.ParkListScreen
import fr.prlive.ui.list.ParkListViewModel
import fr.prlive.ui.platform.PlatformServices
import fr.prlive.ui.settings.CityPickerScreen
import fr.prlive.ui.settings.CitySettingsScreen
import fr.prlive.ui.settings.ServerSettingsScreen
import fr.prlive.ui.settings.SettingsScreen
import fr.prlive.ui.theme.PRLiveTheme

/** Screens in navigation order: moving to a later one slides forward. */
private enum class Screen { CityPicker, List, Settings, CitySettings, ServerSettings }

@Composable
fun App(services: PlatformServices) {
    PRLiveTheme {
        val viewModel = viewModel { ParkListViewModel(services) }
        val city by services.localStore.city.collectAsStateWithLifecycle()
        val customServerUrl by services.localStore.customServerUrl.collectAsStateWithLifecycle()
        val serverUrl = customServerUrl ?: defaultServerUrl
        var showSettings by rememberSaveable { mutableStateOf(false) }
        var showCitySettings by rememberSaveable { mutableStateOf(false) }
        var showServerSettings by rememberSaveable { mutableStateOf(false) }
        val selectCity = { selected: City ->
            if (selected != services.localStore.city.value) {
                services.localStore.selectCity(selected)
                services.onDataChanged()
            }
        }
        val screen = when {
            city == null -> Screen.CityPicker
            showSettings && showCitySettings -> Screen.CitySettings
            showSettings && showServerSettings -> Screen.ServerSettings
            showSettings -> Screen.Settings
            else -> Screen.List
        }
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                slideInHorizontally { direction * it } togetherWith slideOutHorizontally { -direction * it / 3 }
            },
        ) { target ->
            when (target) {
                Screen.CityPicker -> CityPickerScreen(serverUrl, onSelect = selectCity)
                Screen.Settings -> city?.let { current ->
                    SettingsScreen(
                        city = current,
                        isCustomServer = customServerUrl != null,
                        onOpenCity = { showCitySettings = true },
                        onOpenServer = { showServerSettings = true },
                        onBack = { showSettings = false },
                    )
                }
                Screen.CitySettings -> city?.let { current ->
                    CitySettingsScreen(
                        city = current,
                        serverUrl = serverUrl,
                        onSelectCity = selectCity,
                        onBack = { showCitySettings = false },
                    )
                }
                Screen.ServerSettings -> ServerSettingsScreen(
                    serverUrl = serverUrl,
                    isCustomServer = customServerUrl != null,
                    onServerChange = services.localStore::setCustomServerUrl,
                    onBack = { showServerSettings = false },
                )
                Screen.List -> ParkListScreen(viewModel, services.maps, onOpenSettings = { showSettings = true })
            }
        }
    }
}
