package fr.prlive.android

import android.app.Application
import android.content.Context
import fr.prlive.android.widget.PRWidgetUpdater
import fr.prlive.shared.data.ParkRelayRepository
import fr.prlive.shared.storage.LocalStore
import fr.prlive.shared.storage.SharedPreferencesStore
import fr.prlive.ui.platform.AndroidLocationProvider
import fr.prlive.ui.platform.AndroidMapsLauncher
import fr.prlive.ui.platform.PlatformServices

class PRLiveApplication : Application() {

    val localStore by lazy { LocalStore(SharedPreferencesStore(this)) }
    val repository by lazy { ParkRelayRepository(local = localStore) }
    val locationProvider by lazy { AndroidLocationProvider(this) }

    val services by lazy {
        PlatformServices(
            localStore = localStore,
            repository = repository,
            location = locationProvider,
            maps = AndroidMapsLauncher(this),
            onDataChanged = { PRWidgetUpdater.updateAll(this) },
        )
    }

    override fun onCreate() {
        super.onCreate()
        PRWidgetUpdater.publishPreviews(this)
    }
}

val Context.prLiveApp: PRLiveApplication get() = applicationContext as PRLiveApplication
