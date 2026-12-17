package reza.bz.v2rayturbo.domain.engine

import kotlinx.coroutines.flow.StateFlow
import reza.bz.v2rayturbo.domain.model.EngineState

interface XrayEngine {

    val state: StateFlow<EngineState>

    suspend fun start(configJson: String): Result<Unit>

    suspend fun stop(): Result<Unit>
}