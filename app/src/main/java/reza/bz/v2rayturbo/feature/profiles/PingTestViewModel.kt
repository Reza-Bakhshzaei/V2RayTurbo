package reza.bz.v2rayturbo.feature.profiles

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import reza.bz.v2rayturbo.domain.model.ServerProfile
import reza.bz.v2rayturbo.domain.repository.ProfileRepository
import reza.bz.v2rayturbo.platform.ping.PingTestController
import reza.bz.v2rayturbo.platform.ping.PingTestProgress
import reza.bz.v2rayturbo.platform.ping.PingTestResult

data class PingTestUiState(
    val isRunning: Boolean = false,
    val completed: Int = 0,
    val total: Int = 0,
    val results: Map<String, PingTestResult> = emptyMap(),
    val error: String? = null,
    val isCancelling: Boolean = false,
    val isCancelled: Boolean = false
) {
    val progress: Float
        get() = if (total == 0) 0f else completed.toFloat() / total
}

class PingTestViewModel(
    application: Application,
    private val profileRepository: ProfileRepository
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(PingTestUiState())
    val uiState = _uiState.asStateFlow()

    private val controller = PingTestController(
        context = application,
        onProgress = ::handleProgress,
        onFinished = ::handleFinished
    )

    private fun handleCancelled(){
        _uiState.update {
            it.copy(
                isRunning = false,
                isCancelling = false,
                isCancelled = true
            )
        }
    }

    init {
        controller.onCancelled = ::handleCancelled
        controller.register()

    }

    fun cancelTest() {
        val current = _uiState.value

        if (!current.isRunning || current.isCancelling) return

        _uiState.update {
            it.copy(isCancelling = true)
        }

        controller.cancel()
    }

    fun startTest(profiles: List<ServerProfile>) {
        if (_uiState.value.isRunning || profiles.isEmpty()) return

        _uiState.value = PingTestUiState(
            isRunning = true,
            total = profiles.size,
            isCancelled = false,
            isCancelling = false
        )

        try {
            controller.start(profiles)
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isRunning = false,
                error = e.message ?: "Error Testing",
            )
        }
    }

    private fun handleProgress(progress: PingTestProgress) {
        val current = _uiState.value
        val updatedResults = current.results.toMutableMap()

        progress.results.forEach { result ->
            updatedResults[result.profileId] = result

            if (result.success && result.delay >= 0) {
                viewModelScope.launch {
                    profileRepository.updatePing(
                        id = result.profileId,
                        pingMs = result.delay,
                        timestamp = System.currentTimeMillis()
                    )
                }
            }
        }

        _uiState.value = current.copy(
            completed = progress.completed,
            total = progress.total,
            results = updatedResults
        )
    }

    private fun handleFinished(completed: Int, total: Int) {
        val results = _uiState.value.results.values

        val failedIds = results
            .filter { !it.success || it.delay < 0 }
            .map { it.profileId }

        _uiState.value = _uiState.value.copy(
            isRunning = false,
            completed = completed,
            total = total,
            isCancelling = false,
            isCancelled = false
        )

        viewModelScope.launch {
            profileRepository.deleteProfiles(failedIds)
        }
    }

    fun clearResults() {
        _uiState.value = PingTestUiState()
    }

    override fun onCleared() {
        controller.unregister()
        super.onCleared()
    }
}