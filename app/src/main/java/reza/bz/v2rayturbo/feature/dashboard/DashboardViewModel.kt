package reza.bz.v2rayturbo.feature.dashboard

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import reza.bz.v2rayturbo.domain.model.EngineState
import reza.bz.v2rayturbo.domain.repository.ProfileRepository
import reza.bz.v2rayturbo.platform.vpn.NetworkSpeed
import java.net.HttpURLConnection
import java.net.URL

data class DashboardLiveStats(
    val downloadSpeed: Long = 0L,
    val uploadSpeed: Long = 0L,
    val connectionDuration: String = "00:00:00"
)

class DashboardViewModel(
    private val repository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboarsUiState())
    val uiState = _uiState.asStateFlow()

    private val _liveStats = MutableStateFlow(DashboardLiveStats())
    val liveStats = _liveStats.asStateFlow()

    private var engineStateJob: Job? = null
    private var networkSpeedJob: Job? = null
    private var durationJob: Job? = null
    private var pingJob: Job? = null

    init {
        observeSelectedServer()
    }

    private fun observeSelectedServer() {
        viewModelScope.launch {
            combine(
                repository.getProfiles(),
                repository.getSelectedProfileId()
            ) { profiles, selectedId ->
                profiles.firstOrNull { it.id == selectedId }
            }
                .distinctUntilChanged()
                .collect { selectedProfile ->
                    _uiState.update {
                        it.copy(selectedServer = selectedProfile)
                    }
                }
        }
    }

    fun observeEngineState(source: StateFlow<EngineState>) {
        engineStateJob?.cancel()

        engineStateJob = viewModelScope.launch {
            source.collect { engineState ->

                _uiState.update {
                    it.copy(engineState = engineState)
                }

                if (engineState != EngineState.Running) {
                    pingJob?.cancel()
                    pingJob = null

                    _uiState.update {
                        it.copy(
                            isCheckingPing = false,
                            latency = null
                        )
                    }
                }
            }
        }
    }

    fun observeConnectionDuration(durationFlow: StateFlow<String>) {
        durationJob?.cancel()

        durationJob = viewModelScope.launch {
            durationFlow.collect { duration ->
                _liveStats.update {
                    it.copy(connectionDuration = duration)
                }
            }
        }
    }

    fun observeNetworkSpeed(source: StateFlow<NetworkSpeed>) {
        networkSpeedJob?.cancel()

        networkSpeedJob = viewModelScope.launch {
            source.collect { speed ->
                _liveStats.update {
                    it.copy(
                        downloadSpeed = speed.downloadSpeed,
                        uploadSpeed = speed.uploadSpeed
                    )
                }
            }
        }
    }

    fun stopObservingService() {
        engineStateJob?.cancel()
        engineStateJob = null

        networkSpeedJob?.cancel()
        networkSpeedJob = null

        durationJob?.cancel()
        durationJob = null
    }

    fun checkPing() {
        if (_uiState.value.isCheckingPing) return

        if (_uiState.value.engineState != EngineState.Running) {
            _uiState.update {
                it.copy(
                    latency = null,
                    pingError = "Please First Click On Connect"
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                isCheckingPing = true,
                latency = null,
                pingError = null
            )
        }

        pingJob = viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                measurePing()
            }

            _uiState.update {
                it.copy(
                    isCheckingPing = false,
                    latency = result.getOrNull(),
                    pingError = if (result.isFailure) {
                        "Error Ping"
                    } else {
                        null
                    }
                )
            }

            pingJob = null
        }
    }

    private fun measurePing(): Result<Long> {
        var connection: HttpURLConnection? = null

        return try {
            val startTime = SystemClock.elapsedRealtime()

            connection = URL(
                "https://www.gstatic.com/generate_204"
            ).openConnection() as HttpURLConnection

            connection.requestMethod = "HEAD"
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.useCaches = false

            val responseCode = connection.responseCode

            val elapsedTime =
                SystemClock.elapsedRealtime() - startTime

            if (responseCode in 200..399) {
                Result.success(elapsedTime)
            } else {
                Result.failure(
                    Exception("HTTP error: $responseCode")
                )
            }
        } catch (exception: Exception) {
            Result.failure(exception)
        } finally {
            connection?.disconnect()
        }
    }

    fun onEngineServiceDisconnected() {
        stopObservingService()

        pingJob?.cancel()
        pingJob = null

        _uiState.update {
            it.copy(
                engineState = EngineState.Stopped,
                isCheckingPing = false,
                latency = null
            )
        }

        _liveStats.value = DashboardLiveStats()
    }

    override fun onCleared() {
        stopObservingService()

        pingJob?.cancel()
        pingJob = null

        super.onCleared()
    }
}