package fr.prlive.shared.util

import kotlinx.coroutines.CancellationException

/** Runs [block], returning its value or its failure while still propagating cancellation. */
suspend fun <T> resultNonCancellation(block: suspend () -> T): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}

/** Runs [block], returning null on failure while still propagating cancellation. */
suspend fun <T> catchingNonCancellation(block: suspend () -> T): T? = resultNonCancellation(block).getOrNull()
