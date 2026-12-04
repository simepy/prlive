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
import fr.prlive.shared.model.City
import fr.prlive.ui.list.ParkListScreen
import fr.prlive.ui.list.ParkListViewModel
import fr.prlive.ui.platform.PlatformServices
import fr.prlive.ui.settings.CityPickerScreen
import fr.prlive.ui.settings.SettingsScreen
import fr.prlive.ui.theme.PRLiveTheme

private enum class Screen { CityPicker, List, Settings }

@Composable
fun App(services: PlatformServices) {
    PRLiveTheme {
        val viewModel = viewModel { ParkListViewModel(services) }
        val city by services.localStore.city.collectAsStateWithLifecycle()
        var showSettings by rememberSaveable { mutableStateOf(false) }
        val selectCity = { selected: City ->
            if (selected != services.localStore.city.value) {
                services.localStore.selectCity(selected)
                services.onDataChanged()
            }
        }
        val screen = when {
            city == null -> Screen.CityPicker
            showSettings -> Screen.Settings
            else -> Screen.List
        }
        AnimatedContent(
            targetState = screen,
            transitionSpec = {
                val forward = targetState == Screen.Settings || initialState == Screen.CityPicker
                val direction = if (forward) 1 else -1
                slideInHorizontally { direction * it } togetherWith slideOutHorizontally { -direction * it / 3 }
            },
        ) { target ->
            when (target) {
                Screen.CityPicker -> CityPickerScreen(onSelect = selectCity)
                Screen.Settings -> city?.let { current ->
                    SettingsScreen(current, onSelectCity = selectCity, onBack = { showSettings = false })
                }
                Screen.List -> ParkListScreen(viewModel, services.maps, onOpenSettings = { showSettings = true })
            }
        }
    }
}
