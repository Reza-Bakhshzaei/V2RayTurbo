package reza.bz.v2rayturbo.platform.goengine

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import libXray.LibXray
import org.json.JSONObject
import reza.bz.v2rayturbo.domain.engine.XrayEngine
import reza.bz.v2rayturbo.domain.model.EngineState

class GoXrayEngine : XrayEngine {

    private val _state = MutableStateFlow<EngineState>(
        EngineState.Stopped
    )

    override val state: StateFlow<EngineState> = _state

    private val mutex = Mutex()

    companion object {
        private const val API_VERSION = 3
    }

    override suspend fun start(configJson: String): Result<Unit> =
        mutex.withLock {
            _state.value = EngineState.Starting

            try {
                withContext(Dispatchers.IO) {
                    val payload = JSONObject()
                        .put("xrayJson", configJson)

                    val response = invoke(
                        method = "runXray",
                        payload = payload
                    )

                    checkSuccess(response)

                    val stateResponse = invoke("getXrayState")
                    checkSuccess(stateResponse)

                    val running = stateResponse
                        .optJSONObject("data")
                        ?.optBoolean("running", false) ?: false

                    check(running) {
                        "Xray started but running state is false"
                    }
                }

                _state.value = EngineState.Running
                Result.success(Unit)

            } catch (e: CancellationException) {
                _state.value = EngineState.Stopped
                throw e

            } catch (e: Exception) {
                _state.value = EngineState.Failed(
                    e.message ?: "Failed to start Xray"
                )
                Result.failure(e)
            }
        }

    override suspend fun stop(): Result<Unit> =
        mutex.withLock {
            _state.value = EngineState.Stopping

            try {
                withContext(Dispatchers.IO) {
                    val response = invoke("stopXray")
                    checkSuccess(response)
                }

                _state.value = EngineState.Stopped
                Result.success(Unit)

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {
                _state.value = EngineState.Failed(
                    e.message ?: "Failed to stop Xray"
                )
                Result.failure(e)
            }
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

        val responseJson = LibXray.invoke(request.toString())

        return JSONObject(responseJson)
    }

    private fun checkSuccess(response: JSONObject) {
        if (!response.optBoolean("success", false)) {
            val error = response.optString(
                "error",
                "Unknown libXray error"
            )

            throw IllegalStateException(
                error.ifBlank { "Unknown libXray error" }
            )
        }
    }
}