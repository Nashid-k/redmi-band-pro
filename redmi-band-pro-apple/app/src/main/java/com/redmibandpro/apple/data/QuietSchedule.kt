package com.redmibandpro.apple.data

import android.content.Context
import club.touchtech.openmemeband.protocol.rules.QuietHours
import java.time.LocalDateTime

/** Bedtime / quiet-hours automation stored on the phone. Window is minute-of-day and may wrap midnight. */
data class QuietConfig(
    val enabled: Boolean = false,
    val startMinute: Int = 22 * 60,
    val endMinute: Int = 7 * 60,
    val allowCalls: Boolean = true,
)

object QuietSchedule {
    private const val PREFS = "band_features"
    private const val KEY_ENABLED = "quiet_enabled"
    private const val KEY_START = "quiet_start"
    private const val KEY_END = "quiet_end"
    private const val KEY_CALLS = "quiet_allow_calls"

    fun load(context: Context): QuietConfig {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return QuietConfig(
            enabled = p.getBoolean(KEY_ENABLED, false),
            startMinute = p.getInt(KEY_START, 22 * 60).coerceIn(0, 1439),
            endMinute = p.getInt(KEY_END, 7 * 60).coerceIn(0, 1439),
            allowCalls = p.getBoolean(KEY_CALLS, true),
        )
    }

    fun save(context: Context, config: QuietConfig) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putInt(KEY_START, config.startMinute.coerceIn(0, 1439))
            .putInt(KEY_END, config.endMinute.coerceIn(0, 1439))
            .putBoolean(KEY_CALLS, config.allowCalls)
            .apply()
    }

    fun isQuiet(config: QuietConfig, minuteOfDay: Int): Boolean =
        QuietHours(config.enabled, config.startMinute, config.endMinute).contains(minuteOfDay)

    fun isQuietNow(context: Context): Boolean = isQuietNow(context, LocalDateTime.now())

    fun isQuietNow(context: Context, now: LocalDateTime): Boolean {
        val config = load(context)
        return config.enabled && isQuiet(config, now.hour * 60 + now.minute)
    }
}
