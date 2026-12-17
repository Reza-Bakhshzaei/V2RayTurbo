package reza.bz.v2rayturbo.platform.ping

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import libXray.LibXray
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

class PingTestService : Service() {

    companion object {
        const val ACTION_START =
            "reza.bz.v2rayturbo.ping.START"

        const val ACTION_CANCEL =
            "reza.bz.v2rayturbo.ping.CANCEL"

        const val ACTION_PROGRESS =
            "reza.bz.v2rayturbo.ping.PROGRESS"

        const val ACTION_FINISHED =
            "reza.bz.v2rayturbo.ping.FINISHED"

        const val ACTION_CANCELLED =
            "reza.bz.v2rayturbo.ping.CANCELLED"

        const val EXTRA_CONFIGS = "configs"
        const val EXTRA_CONFIGS_FILE = "extra_configs_file"

        const val EXTRA_RESULTS = "results"
        const val EXTRA_COMPLETED = "completed"
        const val EXTRA_TOTAL = "total"

        const val EXTRA_PROFILE_ID = "profileId"
        const val EXTRA_XRAY_JSON = "xrayJson"
        const val EXTRA_OUTBOUND_TAG = "outboundTag"

        private const val API_VERSION = 3
        private const val BATCH_SIZE = 5
        private const val TIMEOUT_SECONDS = 4

        private const val TEST_URL =
            "https://www.gstatic.com/generate_204"

        private const val NOTIFICATION_ID = 7102
        private const val CHANNEL_ID = "ping_test_channel"
    }

    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var running = false

    @Volatile
    private var cancelRequested = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

// Handle cancellation request
        if (intent?.action == ACTION_CANCEL) {
            if (running) {
                cancelRequested = true

                android.util.Log.i(
                    "PingTestService",
                    "Ping cancellation requested"
                )
            }

            return START_NOT_STICKY
        }

        if (intent?.action != ACTION_START) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        if (running) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val configPath =
            intent.getStringExtra(EXTRA_CONFIGS_FILE)

        if (configPath.isNullOrBlank()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val configFile = File(configPath)

        if (!configFile.exists()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        val configs = try {
            val configsJson = configFile.readText()
            JSONArray(configsJson)
        } catch (e: Exception) {
            android.util.Log.e(
                "PingTestService",
                "Failed to read ping configs",
                e
            )
            stopSelf(startId)
            return START_NOT_STICKY
        } finally {
            configFile.delete()
        }

        if (configs.length() == 0) {
            stopSelf(startId)
            return START_NOT_STICKY
        }

        cancelRequested = false
        running = true

        startForeground(
            NOTIFICATION_ID,
            createNotification()
        )

        executor.execute {
            try {
                runTests(configs)
            } catch (e: Exception) {
                android.util.Log.e(
                    "PingTestService",
                    "Ping test failed",
                    e
                )
            } finally {
                running = false
                cancelRequested = false

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }

                stopSelf(startId)
            }
        }

        return START_NOT_STICKY
    }

    private fun runTests(configs: JSONArray) {
        val total = configs.length()
        var completed = 0

        var offset = 0

        while (offset < total) {

// Stop before starting the next batch
            if (cancelRequested) {
                android.util.Log.i(
                    "PingTestService",
                    "Cancellation detected at offset: $`offset"
                )
                break
            }

            val batch = JSONArray()
            val batchIds = mutableListOf<String>()

            val end = minOf(offset + BATCH_SIZE, total)

            for (index in offset until end) {
                val config = configs.getJSONObject(index)

                batch.put(
                    JSONObject()
                        .put(
                            "xrayJson",
                            config.getString(EXTRA_XRAY_JSON)
                        )
                        .put(
                            "outboundTag",
                            config.optString(
                                EXTRA_OUTBOUND_TAG,
                                "proxy"
                            )
                        )
                )

                batchIds.add(
                    config.getString(EXTRA_PROFILE_ID)
                )
            }

// Current batch is allowed to finish
            val results = executeBatch(batch)

// Preserve all results from the completed batch
            val batchResults = JSONArray()

            for (index in batchIds.indices) {
                val result = results.optJSONObject(index)
                    ?: JSONObject()
                        .put("success", false)
                        .put("delay", -1)
                        .put("error", "Missing result")

                batchResults.put(
                    JSONObject()
                        .put("profileId", batchIds[index])
                        .put(
                            "success",
                            result.optBoolean("success", false)
                        )
                        .put(
                            "delay",
                            result.optLong("delay", -1)
                        )
                        .put(
                            "error",
                            result.optString("error", "")
                        )
                )
            }

            completed += batchIds.size

            sendProgress(
                batchResults,
                completed,
                total
            )

            offset = end
        }

// Send the correct final state
        val wasCancelled = cancelRequested

        val finalAction = if (wasCancelled) {
            ACTION_CANCELLED
        } else {
            ACTION_FINISHED
        }

        android.util.Log.i(
            "PingTestService",
            if (wasCancelled) {
                "Ping test cancelled. Completed: $completed/$total"
            } else {
                "Ping test finished. Completed: `$completed/$total"
            }
        )

        val finished = Intent(finalAction)
            .setPackage(packageName)
            .putExtra(EXTRA_COMPLETED, completed)
            .putExtra(EXTRA_TOTAL, total)

        sendBroadcast(finished)
    }

    private fun executeBatch(
        configs: JSONArray
    ): JSONArray {

        val payload = JSONObject()
            .put("configs", configs)
            .put("timeout", TIMEOUT_SECONDS)
            .put("url", TEST_URL)
            .put("warm", false)

        val request = JSONObject()
            .put("apiVersion", API_VERSION)
            .put("method", "pingBatch")
            .put("payload", payload)

        return try {
            val rawResponse =
                LibXray.invoke(request.toString())

            val response = JSONObject(rawResponse)

            if (!response.optBoolean("success", false)) {
                throw IllegalStateException(
                    response.optString(
                        "error",
                        "Ping batch failed"
                    )
                )
            }

            response.optJSONObject("data")
                ?.optJSONArray("results")
                ?: JSONArray()

        } catch (e: Exception) {
            JSONArray().apply {
                for (i in 0 until configs.length()) {
                    put(
                        JSONObject()
                            .put("success", false)
                            .put("delay", -1)
                            .put(
                                "error",
                                e.message ?: "Ping failed"
                            )
                    )
                }
            }
        }
    }

    private fun sendProgress(
        results: JSONArray,
        completed: Int,
        total: Int
    ) {
        val intent = Intent(ACTION_PROGRESS)
            .setPackage(packageName)
            .putExtra(EXTRA_RESULTS, results.toString())
            .putExtra(EXTRA_COMPLETED, completed)
            .putExtra(EXTRA_TOTAL, total)

        sendBroadcast(intent)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Ping testing",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val builder =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }

        return builder
            .setContentTitle("V2Ray Turbo")
            .setContentText("Testing server configurations...")
            .setSmallIcon(
                applicationInfo.icon
                    .takeIf { it != 0 }
                    ?: android.R.drawable.stat_notify_sync
            )
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        cancelRequested = true
        executor.shutdown()
        super.onDestroy()
    }
}