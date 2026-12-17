package reza.bz.v2rayturbo.platform.quicksettings

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import reza.bz.v2rayturbo.platform.vpn.V2RayVpnService

class QuickConnectPermissionActivity : Activity() {

    companion object {
        private const val REQUEST_VPN_PERMISSION = 3001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val config = QuickConnectPreferences.getConfig(this)

        if (config.isNullOrBlank()) {
            finish()
            return
        }

        val permissionIntent = VpnService.prepare(this)

        if (permissionIntent == null) {
            startVpn(config)
        } else {
            @Suppress("DEPRECATION")
            startActivityForResult(
                permissionIntent,
                REQUEST_VPN_PERMISSION
            )
        }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == REQUEST_VPN_PERMISSION) {
            if (resultCode == RESULT_OK) {
                val config = QuickConnectPreferences.getConfig(this)

                if (!config.isNullOrBlank()) {
                    startVpn(config)
                }
            }

            finish()
        }
    }

    private fun startVpn(config: String) {
        V2RayVpnService.start(
            context = this,
            configJson = config,
            profileName = QuickConnectPreferences.getProfileName(this)
        )

        finish()
    }
}