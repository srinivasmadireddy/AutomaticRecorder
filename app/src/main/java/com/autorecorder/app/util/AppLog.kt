package com.autorecorder.app.util

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight in-memory + logcat logger that also exposes an observable buffer
 * so the debug/log screen can render recent events and export them.
 *
 * This is intentionally simple and dependency-free so it can be called from
 * anywhere (services, receivers, view models) without injection.
 */
object AppLog {

    enum class Level { DEBUG, INFO, WARN, ERROR }

    data class Entry(
        val timeMillis: Long,
        val level: Level,
        val tag: String,
        val message: String
    ) {
        fun formatted(): String {
            val ts = TIME_FORMAT.format(Date(timeMillis))
            return "$ts  ${level.name.padEnd(5)}  [$tag]  $message"
        }
    }

    private const val MAX_ENTRIES = 1000
    private val TIME_FORMAT = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries: StateFlow<List<Entry>> = _entries

    fun d(tag: String, message: String) = log(Level.DEBUG, tag, message)
    fun i(tag: String, message: String) = log(Level.INFO, tag, message)
    fun w(tag: String, message: String) = log(Level.WARN, tag, message)
    fun w(tag: String, message: String, throwable: Throwable?) {
        val full = if (throwable != null) "$message :: ${throwable.stackTraceToString()}" else message
        log(Level.WARN, tag, full)
    }
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        val full = if (throwable != null) "$message :: ${throwable.stackTraceToString()}" else message
        log(Level.ERROR, tag, full)
    }

    private fun log(level: Level, tag: String, message: String) {
        when (level) {
            Level.DEBUG -> Log.d(TAG_PREFIX + tag, message)
            Level.INFO -> Log.i(TAG_PREFIX + tag, message)
            Level.WARN -> Log.w(TAG_PREFIX + tag, message)
            Level.ERROR -> Log.e(TAG_PREFIX + tag, message)
        }
        val entry = Entry(System.currentTimeMillis(), level, tag, message)
        _entries.update { current ->
            val next = current + entry
            if (next.size > MAX_ENTRIES) next.takeLast(MAX_ENTRIES) else next
        }
    }

    fun exportText(): String = _entries.value.joinToString("\n") { it.formatted() }

    fun clear() = _entries.update { emptyList() }

    private const val TAG_PREFIX = "AutoRec/"
}
