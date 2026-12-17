package reza.bz.v2rayturbo.domain.model

sealed interface EngineState {

    data object Stopped : EngineState

    data object Starting : EngineState

    data object Running : EngineState

    data object Stopping : EngineState

    data class Failed(
        val message: String
    ) : EngineState
}