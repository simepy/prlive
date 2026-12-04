package fr.prlive.shared.storage

import platform.Foundation.NSBundle
import platform.Foundation.NSUserDefaults

/** App Group shared by the iOS app and its widget, read from the "PRLiveAppGroup" Info.plist key. */
val appGroupId: String
    get() = NSBundle.mainBundle.objectForInfoDictionaryKey("PRLiveAppGroup") as? String ?: "group.fr.prlive.app"

/** [KeyValueStore] backed by the App Group's NSUserDefaults, readable by the widget. */
class UserDefaultsStore(suiteName: String = appGroupId) : KeyValueStore {
    private val defaults = NSUserDefaults(suiteName = suiteName)

    override fun getString(key: String): String? = defaults.stringForKey(key)

    override fun putString(key: String, value: String?) {
        if (value == null) defaults.removeObjectForKey(key) else defaults.setObject(value, forKey = key)
    }
}
