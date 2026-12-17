package reza.bz.v2rayturbo.feature.speedtest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SpeedTestViewModel(
    private val engine: SpeedTestEngine = SpeedTestEngine()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SpeedTestUiState())
    val uiState: StateFlow<SpeedTestUiState> =
        _uiState.asStateFlow()

    private var testJob: Job? = null

    fun setVpnConnected(connected: Boolean) {
        _uiState.update {
            it.copy(isVpnConnected = connected)
        }

        if (!connected && testJob?.isActive == true) {
            stopTest()
        }
    }

    fun startTest() {
        if (testJob?.isActive == true) return

        if (!_uiState.value.isVpnConnected) {
            _uiState.update {
                it.copy(error = "Connect VPN before starting the test.")
            }
            return
        }

        _uiState.value = SpeedTestUiState(
            isRunning = true,
            isVpnConnected = true,
            currentStage = "Measuring ping"
        )

        testJob = viewModelScope.launch {
            try {
                // Ping
                val (ping, jitter) = engine.measurePing()

                _uiState.update {
                    it.copy(
                        ping = ping,
                        jitter = jitter,
                        currentStage = "Testing download",
                        progress = 0f
                    )
                }

                // Download
                val download = engine.measureDownload { speed ->
                    _uiState.update {
                        it.copy(
                            downloadSamples =
                                (it.downloadSamples + speed.toFloat()).takeLast(30)
                        )
                    }
                }

                _uiState.update {
                    it.copy(
                        downloadSpeed = download,
                        currentStage = "Testing upload",
                        progress = 0.5f
                    )
                }

                // Upload
                val upload = engine.measureUpload { speed ->
                    _uiState.update {
                        it.copy(
                            uploadSamples =
                                (it.uploadSamples + speed.toFloat()).take(30)
                        )
                    }
                }

                _uiState.update {
                    it.copy(
                        uploadSpeed = upload,
                        progress = 1f,
                        currentStage = "Completed",
                        isRunning = false,
                        isCancelling = false,
                        lastTestTime = SimpleDateFormat(
                            "yyyy-MM-dd HH:mm",
                            Locale.getDefault()
                        ).format(Date())
                    )
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isRunning = false,
                        isCancelling = false,
                        currentStage = "Test failed",
                        error = exception.message
                            ?: "Speed test failed."
                    )
                }

            } finally {
                testJob = null
            }
        }
    }

    fun stopTest() {
        val job = testJob ?: return

        if (!job.isActive) return
        _uiState.update {
            it.copy(
                isCancelling = true,
                currentStage = "Cancelling test"
            )
        }

        job.cancel()

        // Reset visible test state.
        _uiState.update {
            it.copy(
                isRunning = false,
                isCancelling = false,
                currentStage = "Ready to test",
                progress = 0f
            )
        }

        testJob = null
    }

    fun resetTest() {
        if (testJob?.isActive == true) return

        _uiState.update {
            SpeedTestUiState(
                isVpnConnected = it.isVpnConnected
            )
        }
    }

    override fun onCleared() {
        testJob?.cancel()
        testJob = null
        super.onCleared()
    }
}