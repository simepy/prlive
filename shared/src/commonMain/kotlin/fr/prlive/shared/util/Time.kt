package fr.prlive.shared.util

import kotlin.time.Clock

/** Current time in milliseconds since 1970. */
internal fun nowMs(): Long = Clock.System.now().toEpochMilliseconds()
