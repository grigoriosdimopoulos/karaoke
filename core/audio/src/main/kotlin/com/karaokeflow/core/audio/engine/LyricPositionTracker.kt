package com.karaokeflow.core.audio.engine

import android.os.Handler
import android.os.HandlerThread
import androidx.media3.common.Player
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Polls ExoPlayer.currentPosition every [intervalMs] ms on a dedicated HandlerThread.
 *
 * Rationale for HandlerThread over coroutine delay():
 * Coroutine delays are subject to thread scheduler variance under CPU load, causing
 * lyric highlighting jitter on low-end devices. HandlerThread.postDelayed() runs at
 * higher priority and is immune to coroutine dispatcher saturation.
 */
class LyricPositionTracker(private val intervalMs: Long = 50L) {

    private val handlerThread = HandlerThread("lyric-position-tracker")
    private val handler: Handler by lazy {
        handlerThread.start()
        Handler(handlerThread.looper)
    }

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs

    private var player: Player? = null
    private var isTracking = false

    private val pollRunnable = object : Runnable {
        override fun run() {
            val currentPlayer = player ?: return
            _positionMs.tryEmit(currentPlayer.currentPosition)
            if (isTracking) {
                handler.postDelayed(this, intervalMs)
            }
        }
    }

    fun attach(player: Player) {
        this.player = player
    }

    fun start() {
        if (isTracking) return
        isTracking = true
        handler.post(pollRunnable)
    }

    fun stop() {
        isTracking = false
        handler.removeCallbacks(pollRunnable)
    }

    fun seekTo(positionMs: Long) {
        _positionMs.tryEmit(positionMs)
    }

    fun release() {
        stop()
        player = null
        handlerThread.quitSafely()
    }
}
