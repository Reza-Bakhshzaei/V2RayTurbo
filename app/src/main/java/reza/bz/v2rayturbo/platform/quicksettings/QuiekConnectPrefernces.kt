package reza.bz.v2rayturbo.platform.quicksettings

import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.quicksettings.TileService

object QuickConnectPreferences {

    private const val PREFS_NAME = "quick_connect_preferences"
    private const val KEY_CONFIG = "selected_config"
    private const val KEY_PROFILE_NAME = "selected_profile_name"
    private const val KEY_ACTIVE = "vpn_active"

    private fun prefs(context: Context) =
        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    fun saveProfile(
        context: Context,
        configJson: String,
        profileName: String
    ) {
        prefs(context).edit()
            .putString(KEY_CONFIG, configJson)
            .putString(KEY_PROFILE_NAME, profileName)
            .apply()
    }

    fun getConfig(context: Context): String? {
        return prefs(context).getString(KEY_CONFIG, null)
    }

    fun getProfileName(context: Context): String {
        return prefs(context).getString(
            KEY_PROFILE_NAME,
            "Unknown Server"
        ) ?: "Unknown Server"
    }

    fun isActive(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_ACTIVE, false)
    }

    fun setActive(
        context: Context,
        active: Boolean
    ) {
        if (isActive(context) == active) return

        prefs(context).edit()
            .putBoolean(KEY_ACTIVE, active)
            .apply()

        refreshTile(context)
    }

    fun refreshTile(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {

            // Update the currently visible tile directly.
            QuickConnectTileService.refreshVisibleTile()

            // Also ask Android to refresh the tile service.
            TileService.requestListeningState(
                context.applicationContext,
                ComponentName(
                    context,
                    QuickConnectTileService::class.java
                )
            )
        }
    }
}