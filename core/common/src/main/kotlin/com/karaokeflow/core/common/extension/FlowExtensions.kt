package com.karaokeflow.core.common.extension

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.transform

fun <T> Flow<T>.throttleLatest(periodMs: Long): Flow<T> = conflate().transform { value ->
    emit(value)
    delay(periodMs)
}

fun <T> Flow<T>.retryWithBackoff(
    maxAttempts: Int = 3,
    initialDelayMs: Long = 1_000L,
    maxDelayMs: Long = 30_000L,
    factor: Double = 2.0,
): Flow<T> = retryWhen { _, attempt ->
    if (attempt >= maxAttempts) return@retryWhen false
    val delayMs = minOf(initialDelayMs * factor.pow(attempt.toInt()), maxDelayMs.toDouble()).toLong()
    delay(delayMs)
    true
}

private fun Double.pow(exp: Int): Double {
    var result = 1.0
    repeat(exp) { result *= this }
    return result
}
