package fr.prlive.shared.storage

/** Minimal persistent string storage, implemented per platform. */
interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String?)
}
