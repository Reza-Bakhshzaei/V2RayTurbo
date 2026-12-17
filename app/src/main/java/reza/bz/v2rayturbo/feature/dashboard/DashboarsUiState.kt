package reza.bz.v2rayturbo.feature.dashboard

import reza.bz.v2rayturbo.domain.model.EngineState
import reza.bz.v2rayturbo.domain.model.ServerProfile
data class DashboarsUiState(
    val downloadSpeed: Long = 0L,
    val uploadSpeed: Long = 0L,
    val selectedServer: ServerProfile? = null,
    val latency: Long? = null,
    val isCheckingPing: Boolean = false,
    val pingError: String? = null,
    val connectionDuration: String = "00:00:00",
    val error: String? = null,
    val engineState: EngineState = EngineState.Stopped
){
    val isConnected : Boolean
        get() = engineState == EngineState.Running
    val isConnecting : Boolean
        get() = engineState == EngineState.Starting || engineState == EngineState.Stopping
    val connectionError : String?
        get() = (engineState as? EngineState.Failed)?.message
}