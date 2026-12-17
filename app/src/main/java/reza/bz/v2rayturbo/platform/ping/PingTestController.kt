package reza.bz.v2rayturbo.platform.ping

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import java.io.File
import androidx.core.content.ContextCompat
import reza.bz.v2rayturbo.data.mapper.XrayConfigGenerator
import reza.bz.v2rayturbo.domain.model.ServerProfile
import org.json.JSONArray
import org.json.JSONObject

data class PingTestResult(
    val profileId: String,
    val success: Boolean,
    val delay: Long,
    val error: String
)

data class PingTestProgress(
    val results: List<PingTestResult>,
    val completed: Int,
    val total: Int
)

class PingTestController(
    context: Context,
    private val onProgress: (PingTestProgress) -> Unit,
    private val onFinished: (completed: Int, total: Int) -> Unit,
    var onCancelled: (() -> Unit)? = null
) {

    private val appContext = context.applicationContext

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                PingTestService.ACTION_PROGRESS -> {
                    val raw = intent.getStringExtra(
                        PingTestService.EXTRA_RESULTS
                    ) ?: return

                    val array = JSONArray(raw)

                    val results = List(array.length()) { index ->
                        val item = array.getJSONObject(index)

                        PingTestResult(
                            profileId = item.optString("profileId"),
                            success = item.optBoolean("success"),
                            delay = item.optLong("delay", -1),
                            error = item.optString("error")
                        )
                    }

                    onProgress(
                        PingTestProgress(
                            results = results,
                            completed = intent.getIntExtra(
                                PingTestService.EXTRA_COMPLETED, 0
                            ),
                            total = intent.getIntExtra(
                                PingTestService.EXTRA_TOTAL, 0
                            )
                        )
                    )
                }

                PingTestService.ACTION_FINISHED -> {
                    onFinished(
                        intent.getIntExtra(
                            PingTestService.EXTRA_COMPLETED, 0
                        ),
                        intent.getIntExtra(
                            PingTestService.EXTRA_TOTAL, 0
                        )
                    )
                }

                PingTestService.ACTION_CANCELLED -> {
                    onCancelled?.invoke()
                }
            }
        }
    }

    private var registered = false

    fun register() {
        if (registered) return

        val filter = IntentFilter().apply {
            addAction(PingTestService.ACTION_PROGRESS)
            addAction(PingTestService.ACTION_FINISHED)
            addAction(PingTestService.ACTION_CANCELLED)
        }

        ContextCompat.registerReceiver(
            appContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        registered = true
    }

    fun start(profiles: List<ServerProfile>) {
        if (profiles.isEmpty()) return

        val configs = JSONArray()

        profiles.forEach { profile ->
            try {
                val configJson =
                    XrayConfigGenerator.generate(profile).toString()

                configs.put(
                    JSONObject()
                        .put(PingTestService.EXTRA_PROFILE_ID, profile.id)
                        .put(PingTestService.EXTRA_XRAY_JSON, configJson)
                        .put(PingTestService.EXTRA_OUTBOUND_TAG, "proxy")
                )
            } catch (e: Exception) {
                android.util.Log.w(
                    "PingTestController",
                    "Skipping invalid profile: ${profile.name}",
                    e
                )
            }
        }

        if (configs.length() == 0) return

        try {
            val configFile = File(
                appContext.cacheDir,
                "ping_configs_${System.currentTimeMillis()}.json"
            )

            configFile.writeText(configs.toString())

            val intent = Intent(
                appContext,
                PingTestService::class.java
            ).apply {
                action = PingTestService.ACTION_START
                putExtra(
                    PingTestService.EXTRA_CONFIGS_FILE,
                    configFile.absolutePath
                )
            }

            ContextCompat.startForegroundService(appContext, intent)

        } catch (e: Exception) {
            android.util.Log.e(
                "PingTestController",
                "Failed to prepare ping configs",
                e
            )
        }
    }

    fun cancel() {
        android.util.Log.i(
            "PingTestController",
            "Sending cancel request to PingTestService"
        )

        val intent = Intent(
            appContext,
            PingTestService::class.java
        ).apply {
            action = PingTestService.ACTION_CANCEL
        }

        try {
            appContext.startService(intent)
        } catch (e: Exception) {
            android.util.Log.e(
                "PingTestController",
                "Failed to send cancel request",
                e
            )
        }
    }

    fun unregister() {
        if (!registered) return

        try {
            appContext.unregisterReceiver(receiver)
        } finally {
            registered = false
        }
    }
}