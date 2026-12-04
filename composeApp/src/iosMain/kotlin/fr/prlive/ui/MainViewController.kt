package fr.prlive.ui

import androidx.compose.ui.window.ComposeUIViewController
import fr.prlive.shared.data.ParkRelayRepository
import fr.prlive.shared.storage.LocalStore
import fr.prlive.shared.storage.UserDefaultsStore
import fr.prlive.ui.platform.IosLocationProvider
import fr.prlive.ui.platform.IosMapsLauncher
import fr.prlive.ui.platform.PlatformServices
import platform.UIKit.UIViewController

/** Entry point for the iOS app. [onDataChanged] should reload WidgetKit timelines. */
fun MainViewController(onDataChanged: () -> Unit): UIViewController {
    val localStore = LocalStore(UserDefaultsStore())
    val services = PlatformServices(
        localStore = localStore,
        repository = ParkRelayRepository(local = localStore),
        location = IosLocationProvider(),
        maps = IosMapsLauncher(),
        onDataChanged = onDataChanged,
    )
    return ComposeUIViewController { App(services) }
}
