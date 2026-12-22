package fr.prlive.shared.data

import fr.prlive.shared.ServerConfig

/** Server address set when the app was built; empty when the build has none. */
val defaultServerUrl: String get() = ServerConfig.URL

private val SERVER_URL = Regex("""https://[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)*(:[0-9]{1,5})?(/[^\s?#"\\]*)?""")

/** [input] without surrounding spaces and trailing slashes, or null unless it is an https:// address. */
fun normalizeServerUrl(input: String): String? = input.trim().trimEnd('/').takeIf { SERVER_URL.matches(it) }
