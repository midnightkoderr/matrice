package com.matrice.ui.settings

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.matrice.R

/** Each entry has an activity-alias in the manifest, named `.icon.<alias>`. */
internal enum class LauncherIcon(private val alias: String, @DrawableRes val image: Int, @StringRes val label: Int) {
    CLASSIC("Classic", R.mipmap.ic_launcher, R.string.icon_classic),
    ROUNDED("Rounded", R.mipmap.ic_launcher_rounded, R.string.icon_rounded),
    DOTS("Dots", R.mipmap.ic_launcher_dots, R.string.icon_dots),
    LIQUID("Liquid", R.mipmap.ic_launcher_liquid, R.string.icon_liquid),
    CREATE("Create", R.mipmap.ic_launcher_create, R.string.icon_create),
    HEX("Hex", R.mipmap.ic_launcher_hex, R.string.icon_hex),
    LIGHT("Light", R.mipmap.ic_launcher_light, R.string.icon_light),
    TEAL("Teal", R.mipmap.ic_launcher_teal, R.string.icon_teal),
    SUNSET("Sunset", R.mipmap.ic_launcher_sunset, R.string.icon_sunset),
    ;

    fun component(context: Context) = ComponentName(context.packageName, "com.matrice.icon.$alias")
}

/** Android remembers which alias is enabled, so the choice is not stored a second time. */
internal fun Context.launcherIcon(): LauncherIcon = LauncherIcon.entries.find {
    packageManager.getComponentEnabledSetting(it.component(this)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
} ?: LauncherIcon.CLASSIC

/** All aliases change in one step, so there is never a moment with no launcher entry or with two. */
internal fun Context.setLauncherIcon(icon: LauncherIcon) {
    packageManager.setComponentEnabledSettings(
        LauncherIcon.entries.map {
            val state = if (it == icon) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            PackageManager.ComponentEnabledSetting(it.component(this), state, PackageManager.DONT_KILL_APP)
        },
    )
}
