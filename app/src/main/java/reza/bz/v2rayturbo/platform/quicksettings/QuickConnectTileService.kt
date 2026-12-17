package reza.bz.v2rayturbo.platform.quicksettings

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import java.lang.ref.WeakReference
import reza.bz.v2rayturbo.platform.vpn.V2RayVpnService

@RequiresApi(Build.VERSION_CODES.N)
class QuickConnectTileService : TileService() {

    companion object {
        @Volatile
        private var activeInstance: WeakReference<QuickConnectTileService>? =
            null

        private val mainHandler = Handler(Looper.getMainLooper())

        fun refreshVisibleTile() {
            mainHandler.post {
                activeInstance?.get()?.updateTileState()
            }
        }
    }

    override fun onStartListening() {
        super.onStartListening()

        activeInstance = WeakReference(this)
        updateTileState()
    }

    override fun onStopListening() {
        if (activeInstance?.get() === this) {
            activeInstance = null
        }

        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()

        if (QuickConnectPreferences.isActive(this)) {
            V2RayVpnService.stop(this)
            return
        }

        val config = QuickConnectPreferences.getConfig(this)

        if (config.isNullOrBlank()) {
            openPermissionActivity()
            return
        }

        val permissionIntent = VpnService.prepare(this)

        if (permissionIntent == null) {
            V2RayVpnService.start(
                context = this,
                configJson = config,
                profileName = QuickConnectPreferences.getProfileName(this)
            )
        } else {
            openPermissionActivity()
        }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openPermissionActivity() {
        val intent = Intent(
            this,
            QuickConnectPermissionActivity::class.java
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                2001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
            )

            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun updateTileState() {
        val tile = qsTile ?: return

        val active = QuickConnectPreferences.isActive(this)

        tile.state = if (active) {
            Tile.STATE_ACTIVE
        } else {
            Tile.STATE_INACTIVE
        }

        tile.label = if (active) {
            "Disconnect VPN"
        } else {
            "Connect VPN"
        }

        tile.contentDescription = if (active) {
            "VPN is connected. Tap to disconnect."
        } else {
            "VPN is disconnected. Tap to connect."
        }

        tile.updateTile()
    }
}