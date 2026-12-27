package com.arprojects.tether.feature.settings

import androidx.annotation.StringRes

/** Merek yang menambahkan pembatasan sendiri di atas optimasi baterai Android. */
enum class PhoneBrand(
    @get:StringRes val nameRes: Int,
    val steps: List<Int>,
    private val manufacturers: Set<String>,
) {
    Xiaomi(
        nameRes = R.string.battery_xiaomi,
        steps = listOf(R.string.battery_xiaomi_autostart, R.string.battery_xiaomi_saver, R.string.battery_lock_recents),
        manufacturers = setOf("xiaomi", "redmi", "poco"),
    ),
    Oppo(
        nameRes = R.string.battery_oppo,
        steps = listOf(R.string.battery_oppo_autostart, R.string.battery_oppo_background, R.string.battery_lock_recents),
        manufacturers = setOf("oppo", "realme"),
    ),
    Vivo(
        nameRes = R.string.battery_vivo,
        steps = listOf(R.string.battery_vivo_autostart, R.string.battery_vivo_background, R.string.battery_lock_recents),
        manufacturers = setOf("vivo", "iqoo"),
    ),
    Samsung(
        nameRes = R.string.battery_samsung,
        steps = listOf(R.string.battery_samsung_unrestricted, R.string.battery_samsung_sleep),
        manufacturers = setOf("samsung"),
    ),
    ;

    companion object {
        fun of(manufacturer: String): PhoneBrand? =
            entries.firstOrNull { manufacturer.trim().lowercase() in it.manufacturers }
    }
}
