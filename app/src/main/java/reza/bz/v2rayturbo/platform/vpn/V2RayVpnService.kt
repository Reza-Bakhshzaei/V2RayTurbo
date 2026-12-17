package reza.bz.v2rayturbo.platform.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.TrafficStats
import android.net.VpnService
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import libXray.DialerController
import libXray.LibXray
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import reza.bz.v2rayturbo.R
import reza.bz.v2rayturbo.domain.model.EngineState
import reza.bz.v2rayturbo.platform.goengine.LibXrayEngine
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import reza.bz.v2rayturbo.MainActivity
import reza.bz.v2rayturbo.platform.quicksettings.QuickConnectPreferences

data class NetworkSpeed(
    val downloadSpeed: Long = 0L,
    val uploadSpeed: Long = 0L
)

class V2RayVpnService : VpnService(), DialerController {

    companion object {
        const val ACTION_START = "reza.bz.v2rayturbo.vpn.START"
        const val ACTION_STOP = "reza.bz.v2rayturbo.vpn.STOP"

        private const val CHANNEL_ID = "v2ray_vpn_channel"
        private const val NOTIFICATION_ID = 1001
        private var vpnNotification: Notification? = null
        private var notificationRemoteViews: RemoteViews? = null

        private const val EXTRA_CONFIG_JSON = "extra_config_json"
        private const val EXTRA_PROFILE_NAME = "extra_profile_name"

        fun start(
            context: Context,
            configJson: String,
            profileName: String
        ) {
            val intent = Intent(
                context,
                V2RayVpnService::class.java
            ).apply {
                action = ACTION_START
                putExtra(EXTRA_CONFIG_JSON, configJson)
                putExtra(EXTRA_PROFILE_NAME, profileName)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(
                context,
                V2RayVpnService::class.java
            ).apply {
                action = ACTION_STOP
            }

            context.startService(intent)
        }
    }

    inner class LocalBinder : Binder() {

        fun getService(): V2RayVpnService = this@V2RayVpnService

        fun getEngineState(): StateFlow<EngineState> {
            return xrayEngine.state
        }

        fun getNetworkSpeed(): StateFlow<NetworkSpeed> {
            return networkSpeed
        }
        fun getConnectionDuration(): StateFlow<String>{
            return connectionDuration
        }
    }

    private val binder = LocalBinder()

    private var vpnInterface: android.os.ParcelFileDescriptor? = null

    private val serviceScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val xrayEngine = LibXrayEngine()

    private val _networkSpeed = MutableStateFlow(NetworkSpeed())
    private val networkSpeed = _networkSpeed.asStateFlow()

    private var speedMonitorJob: Job? = null
    private var profileName: String = "Unknown Server"

    private var connectionTimerJob: Job? = null
    private var connectionStartTime: Long = 0L

    private val _connectionDuration =
        MutableStateFlow("00:00:00")

    val connectionDuration: StateFlow<String> =
        _connectionDuration.asStateFlow()

    private fun startConnectionTimer() {
        stopConnectionTimer()

        connectionStartTime = SystemClock.elapsedRealtime()

        connectionTimerJob = serviceScope.launch {
            while (true) {
                val elapsedSeconds =
                    (SystemClock.elapsedRealtime() - connectionStartTime) / 1000L

                val hours = elapsedSeconds / 3600
                val minutes = (elapsedSeconds % 3600) / 60
                val seconds = elapsedSeconds % 60

                _connectionDuration.value =
                    String.format(
                        java.util.Locale.US,
                        "%02d:%02d:%02d",
                        hours,
                        minutes,
                        seconds
                    )

                delay(1000)
            }
        }
    }

    private fun stopConnectionTimer() {
        connectionTimerJob?.cancel()
        connectionTimerJob = null
        connectionStartTime = 0L
        _connectionDuration.value = "00:00:00"
    }


    override fun onCreate() {
        super.onCreate()

        createNotificationChannel()
        LibXray.registerDialerController(this)
        serviceScope.launch {
            xrayEngine.state.collect { engineState ->
                when (engineState){
                    EngineState.Running -> {
                        QuickConnectPreferences.setActive(this@V2RayVpnService, true)
                    }

                    EngineState.Stopped, is EngineState.Failed -> {
                        QuickConnectPreferences.setActive(this@V2RayVpnService, false)
                    }
                    EngineState.Starting, EngineState.Stopping -> {
                        // Nothing
                    }
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        return if (intent?.action == SERVICE_INTERFACE) {
            super.onBind(intent)
        } else {
            binder
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            ACTION_STOP -> {
                stopVpn()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                val configJson =
                    intent.getStringExtra(EXTRA_CONFIG_JSON)
                profileName =
                    intent.getStringExtra(EXTRA_PROFILE_NAME)
                        ?: "Unknown Server"

                if (configJson.isNullOrBlank()) {
                    stopSelf()
                    return START_NOT_STICKY
                }

                _networkSpeed.value = NetworkSpeed()

                vpnNotification = createNotification(
                    speed = _networkSpeed.value,
                    status = "CONNECTING"
                )

                startForeground(
                    NOTIFICATION_ID,
                    vpnNotification!!
                )

                try {
                    establishTun()
                } catch (exception: Exception) {
                    closeTun()
                    stopForeground(true)
                    stopSelf()
                    return START_NOT_STICKY
                }

                serviceScope.launch {
                    val result = xrayEngine.startWithTun(
                        configJson = configJson,
                        tunFd = getTunFd()
                    )

                    if (result.isSuccess) {
                        updateNotificationStatus("CONNECTED")
                        startSpeedMonitor()
                        startConnectionTimer()
                    } else {
                        stopSpeedMonitor()
                        stopConnectionTimer()
                        closeTun()
                        stopForeground(true)
                        stopSelf()
                    }
                }
            }
        }

        return START_NOT_STICKY
    }

    private fun stopVpn() {
        serviceScope.launch {
            val result = xrayEngine.stop()

            if (result.isSuccess) {
                stopSpeedMonitor()
                stopConnectionTimer()
                closeTun()

                _networkSpeed.value = NetworkSpeed()

                stopForeground(true)
                vpnNotification = null
                notificationRemoteViews = null
                stopSelf()
            }
        }
    }

    private fun startSpeedMonitor() {
        stopSpeedMonitor()

        speedMonitorJob = serviceScope.launch {
            var previousRx = TrafficStats.getTotalRxBytes()
            var previousTx = TrafficStats.getTotalTxBytes()
            var previousTime = SystemClock.elapsedRealtime()

            while (true) {
                delay(1000)

                val currentRx = TrafficStats.getTotalRxBytes()
                val currentTx = TrafficStats.getTotalTxBytes()

                val currentTime = SystemClock.elapsedRealtime()
                val elapsed = (currentTime - previousTime).coerceAtLeast(1L)

                val download = if (
                    previousRx >= 0L &&
                    currentRx >= previousRx
                ) {
                    (currentRx - previousRx) * 1000L / elapsed
                } else {
                    0L
                }

                val upload = if (
                    previousTx >= 0L &&
                    currentTx >= previousTx
                ) {
                    (currentTx - previousTx) * 1000L / elapsed
                } else {
                    0L
                }

                val speed = NetworkSpeed(
                    downloadSpeed = download / 1024L,
                    uploadSpeed = upload / 1024L
                )

                _networkSpeed.value = speed

                updateNotification(speed)

                previousRx = currentRx
                previousTx = currentTx
                previousTime = currentTime
            }
        }
    }

    private fun stopSpeedMonitor() {
        speedMonitorJob?.cancel()
        speedMonitorJob = null
        _networkSpeed.value = NetworkSpeed()
    }

    private fun establishTun() {
        if (vpnInterface != null) return

        val builder = Builder()
            .setSession("V2Ray Turbo")
            .setMtu(1500)
            .addAddress("10.10.0.1", 32)
            .addAddress("fd00:1:fd00:1::1", 126)
            .addRoute("0.0.0.0", 0)
            .addRoute("::", 0)
            .addDnsServer("1.1.1.1")
            .addDnsServer("2606:4700:4700::1111")

        vpnInterface = builder.establish()
            ?: throw IllegalStateException(
                "Could not establish VPN interface"
            )
    }
    fun getTunFd(): Int {
        return vpnInterface?.fd
            ?: throw IllegalStateException(
                "VPN interface is not established"
            )
    }

    fun isTunEstablished(): Boolean {
        return vpnInterface != null
    }

    private fun closeTun() {
        try {
            vpnInterface?.close()
        } finally {
            vpnInterface = null
        }
    }

    override fun protectFd(fd: Long): Boolean {
        return protect(fd.toInt())
    }

    override fun onRevoke() {
        serviceScope.launch {
            val result = xrayEngine.stop()

            if (result.isSuccess) {
                stopSpeedMonitor()
                closeTun()
                stopForeground(true)
                stopSelf()
            }
        }

        super.onRevoke()
    }

    override fun onDestroy() {
        stopSpeedMonitor()
        closeTun()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createInitialNotification(): Notification {
        val openIntent = Intent(
            this,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val openPendingIntent = PendingIntent.getActivity(
            this,
            1002,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O){
            Notification.Builder(this, CHANNEL_ID)
        }else{
            Notification.Builder(this)
        }

        return builder
            .setContentTitle("V2Ray Turbo")
            .setContentText("Connecting...")
            .setSmallIcon(R.drawable.ic_stat_v2ray)
            .setContentIntent(openPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "V2Ray Turbo VPN",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "VPN connection status"
                setShowBadge(false)
            }

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun createStopPendingIntent(): PendingIntent {
        val intent = Intent(
            this,
            V2RayVpnService::class.java
        ).apply {
            action = ACTION_STOP
        }

        return PendingIntent.getService(
            this,
            1002,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun formatSpeed(speed: Long): String {
        return if (speed >= 1024L) {
            String.format(
                java.util.Locale.US,
                "%.2f MB/s",
                speed / 1024.0
            )
        } else {
            "$speed KB/s"
        }
    }

    private fun createNotification(
        speed: NetworkSpeed = NetworkSpeed(),
        status: String = "CONNECTED"
    ): Notification {

        val remoteViews = RemoteViews(
            packageName,
            R.layout.notif_vpn
        ).apply {

            setTextViewText(
                R.id.tv_notification_profile,
                profileName
            )

            setTextViewText(
                R.id.tv_notification_download,
                formatSpeed(speed.downloadSpeed)
            )

            setTextViewText(
                R.id.tv_notification_upload,
                formatSpeed(speed.uploadSpeed)
            )

            setTextViewText(
                R.id.tv_notification_status,
                status
            )

            setOnClickPendingIntent(
                R.id.btn_notification_disconnect,
                createStopPendingIntent()
            )
        }

        notificationRemoteViews = remoteViews

        val openAppIntent = Intent(
            this,
            MainActivity::class.java
        ).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val openAppPendingIntent = PendingIntent.getActivity(
            this,
            1002,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        builder
            .setContentTitle("V2Ray Turbo")
            .setContentText(profileName)
            .setSmallIcon(R.drawable.ic_stat_v2ray)
            .setContentIntent(openAppPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            builder
                .setCustomContentView(remoteViews)
                .setCustomBigContentView(remoteViews)
        }

        return builder.build().also {
            vpnNotification = it
        }
    }

    private fun updateNotification(speed: NetworkSpeed) {

        val notification = vpnNotification ?: return
        val remoteViews = notificationRemoteViews ?: return

        remoteViews.setTextViewText(
            R.id.tv_notification_download,
            formatSpeed(speed.downloadSpeed)
        )

        remoteViews.setTextViewText(
            R.id.tv_notification_upload,
            formatSpeed(speed.uploadSpeed)
        )

        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE)
                    as NotificationManager

        notificationManager.notify(
            NOTIFICATION_ID,
            notification
        )
    }

    private fun updateNotificationStatus(status: String) {
        val remoteViews = notificationRemoteViews ?: return
        val notification = vpnNotification ?: return

        remoteViews.setTextViewText(
            R.id.tv_notification_status,
            status
        )

        val manager =
            getSystemService(Context.NOTIFICATION_SERVICE)
                    as NotificationManager

        manager.notify(NOTIFICATION_ID, notification)
    }
}