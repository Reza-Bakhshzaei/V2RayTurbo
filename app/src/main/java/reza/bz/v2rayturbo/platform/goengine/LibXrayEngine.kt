package reza.bz.v2rayturbo.platform.goengine

import libXray.LibXray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONArray
import reza.bz.v2rayturbo.domain.engine.XrayEngine
import reza.bz.v2rayturbo.domain.model.EngineState

class LibXrayEngine : XrayEngine {

    private val _state = MutableStateFlow<EngineState>(EngineState.Stopped)
    override val state: StateFlow<EngineState> = _state.asStateFlow()

    private val mutex = Mutex()

    companion object {
        private const val API_VERSION = 3
    }

    private fun invoke(
        method: String,
        payload: JSONObject? = null
    ): JSONObject {
        val request = JSONObject()
            .put("apiVersion", API_VERSION)
            .put("method", method)

        payload?.let {
            request.put("payload", it)
        }

        val rawResponse = LibXray.invoke(request.toString())

        val response = JSONObject(rawResponse)

        if (!response.optBoolean("success", false)) {
            val error = response.optString(
                "error",
                "Unknown libXray error"
            )
            throw IllegalStateException(error)
        }

        return response
    }

    override suspend fun start(configJson: String): Result<Unit> =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                try {
                    _state.value = EngineState.Starting

                    // Start Xray.
                    invoke(
                        method = "runXray",
                        payload = JSONObject()
                            .put("xrayJson", configJson)
                    )

                    _state.value = EngineState.Running
                    Result.success(Unit)

                } catch (exception: Exception) {
                    _state.value = EngineState.Failed(
                        exception.message ?: "Failed to start Xray"
                    )
                    Result.failure(exception)
                }
            }
        }

    suspend fun startWithTun(
        configJson: String,
        tunFd: Int
    ): Result<Unit> {
        return try {
            require(tunFd >= 0) {
                "Invalid TUN file descriptor"
            }

            val config = JSONObject(configJson)

            val env = config.optJSONObject("env")
                ?: JSONObject().also {
                    config.put("env", it)
                }

            env.put("xray.tun.fd", tunFd.toString())

            val inbounds = config.optJSONArray("inbounds")
                ?: JSONArray().also {
                    config.put("inbounds", it)
                }

            val hasTunInbound = (0 until inbounds.length()).any { index ->
                inbounds.optJSONObject(index)
                    ?.optString("protocol") == "tun"
            }

            if (!hasTunInbound) {
                inbounds.put(
                    JSONObject()
                        .put("tag", "tun-in")
                        .put("protocol", "tun")
                        .put(
                            "settings",
                            JSONObject().put("name", "v2ray-turbo").put("mtu", 1500)
                        )
                )
            }

            start(config.toString())
        } catch (exception: Exception) {
            _state.value = EngineState.Failed(
                exception.message ?: "Failed to prepare TUN configuration"
            )
            Result.failure(exception)
        }
    }

    suspend fun validate(configJson: String) : Result<Unit> = mutex.withLock {
        withContext(Dispatchers.IO){
            try {
                invoke(
                    method = "testXray",
                    payload = JSONObject().put("xrayJson", configJson)
                )
                Result.success(Unit)
            } catch (exception: Exception){
                Result.failure(exception)
            }
        }
    }
    override suspend fun stop(): Result<Unit> =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                try {
                    _state.value = EngineState.Stopping

                    invoke(method = "stopXray")

                    _state.value = EngineState.Stopped
                    Result.success(Unit)

                } catch (exception: Exception) {
                    _state.value = EngineState.Failed(
                        exception.message ?: "Failed to stop Xray"
                    )
                    Result.failure(exception)
                }
            }
        }

    suspend fun refreshState(): Result<Boolean> =
        withContext(Dispatchers.IO) {
            try {
                val response = invoke(method = "getXrayState")
                val running = response
                    .optJSONObject("data")
                    ?.optBoolean("running", false)
                    ?: false

                _state.value = if (running) {
                    EngineState.Running
                } else {
                    EngineState.Stopped
                }

                Result.success(running)

            } catch (exception: Exception) {
                Result.failure(exception)
            }
        }
    suspend fun getVersion(): Result<String> =
            withContext(Dispatchers.IO) {
                try {
                    val response = invoke(method = "xrayVersion")
                    val version = response
                        .optJSONObject("data")
                        ?.optString("version")
                        .orEmpty()

                    if (version.isBlank()) {
                        error("Xray version is empty")
                    }

                    Result.success(version)

                } catch (exception: Exception) {
                    Result.failure(exception)
                }
            }
}