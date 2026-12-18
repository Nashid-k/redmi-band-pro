package com.redmibandpro.apple.data

import android.content.Context
import java.time.LocalDate

data class HealthProfile(val birthYear: Int = 1990, val sex: Int = 1, val heightCm: Int = 170) {
    val ageYears: Int get() = (LocalDate.now().year - birthYear).coerceIn(1, 120)
}

/** Local-only profile and cycle log, kept on the phone (not from the band). */
class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("band_profile", Context.MODE_PRIVATE)

    fun profile(): HealthProfile = HealthProfile(
        birthYear = prefs.getInt("birth_year", 1990),
        sex = prefs.getInt("sex", 1),
        heightCm = prefs.getInt("height_cm", 170),
    )

    fun saveProfile(profile: HealthProfile) {
        prefs.edit()
            .putInt("birth_year", profile.birthYear)
            .putInt("sex", profile.sex)
            .putInt("height_cm", profile.heightCm)
            .apply()
    }

    fun cycleStarts(): List<LocalDate> =
        prefs.getStringSet("cycle_starts", emptySet()).orEmpty()
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .sorted()

    fun addCycleStart(date: LocalDate) {
        val set = prefs.getStringSet("cycle_starts", emptySet()).orEmpty().toMutableSet()
        set += date.toString()
        prefs.edit().putStringSet("cycle_starts", set).apply()
    }

    fun removeCycleStart(date: LocalDate) {
        val set = prefs.getStringSet("cycle_starts", emptySet()).orEmpty().toMutableSet()
        set -= date.toString()
        prefs.edit().putStringSet("cycle_starts", set).apply()
    }
}
