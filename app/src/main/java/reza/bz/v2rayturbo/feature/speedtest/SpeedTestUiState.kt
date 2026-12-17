package reza.bz.v2rayturbo.feature.speedtest

data class SpeedTestUiState(
    val isRunning: Boolean = false,
    val isCancelling: Boolean = false,
    val isVpnConnected: Boolean = false,

    val currentStage: String = "Ready to test",

    val ping: Long? = null,
    val jitter: Long? = null,

    val downloadSpeed: Double = 0.0,
    val uploadSpeed: Double = 0.0,

    val progress: Float = 0f,

    val error: String? = null,

    val downloadSamples: List<Float> = emptyList(),
    val uploadSamples: List<Float> = emptyList(),

    val lastTestTime: String? = null
)