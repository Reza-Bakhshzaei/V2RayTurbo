package reza.bz.v2rayturbo.feature.speedtest

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import reza.bz.v2rayturbo.feature.speedtest.components.SpeedChart
import java.util.Locale
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import kotlinx.coroutines.flow.StateFlow
import reza.bz.v2rayturbo.domain.model.EngineState
import reza.bz.v2rayturbo.platform.vpn.V2RayVpnService
import reza.bz.v2rayturbo.ui.theme.BackgroundDark
import reza.bz.v2rayturbo.ui.theme.BorderDark
import reza.bz.v2rayturbo.ui.theme.SurfaceDark
import reza.bz.v2rayturbo.ui.theme.SurfaceElevated
import reza.bz.v2rayturbo.ui.theme.TextPrimary

@Composable
fun SpeedTestScreen(
    viewModel: SpeedTestViewModel = viewModel()
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var engineStateFlow by remember {
        mutableStateOf<StateFlow<EngineState>?>(null)
    }

    var isBound by remember {
        mutableStateOf(false)
    }

    // Bind to the existing VPN service.
    val serviceConnection = remember(context) {
        object : ServiceConnection {

            override fun onServiceConnected(
                name: ComponentName?,
                binder: IBinder?
            ) {
                val localBinder =
                    binder as? V2RayVpnService.LocalBinder

                engineStateFlow =
                    localBinder?.getEngineState()
            }

            override fun onServiceDisconnected(
                name: ComponentName?
            ) {
                engineStateFlow = null
            }
        }
    }

    DisposableEffect(context, viewModel) {

        val intent = Intent(
            context,
            V2RayVpnService::class.java
        )

        isBound = context.bindService(
            intent,
            serviceConnection,
            Context.BIND_AUTO_CREATE
        )

        onDispose {
            // Stop the test when leaving this screen.
            viewModel.stopTest()

            engineStateFlow = null

            if (isBound) {
                context.unbindService(serviceConnection)
                isBound = false
            }
        }
    }

    // Observe the actual Xray engine state.
    LaunchedEffect(engineStateFlow) {

        val flow = engineStateFlow

        if (flow == null) {
            viewModel.setVpnConnected(false)
            return@LaunchedEffect
        }

        flow.collect { engineState ->
            viewModel.setVpnConnected(
                engineState == EngineState.Running
            )
        }
    }

    val isVpnActive = state.isVpnConnected

    val currentSpeed = when (state.currentStage) {
        "Testing download" ->
            state.downloadSamples.lastOrNull()?.toDouble() ?: 0.0

        "Testing upload" ->
            state.uploadSamples.lastOrNull()?.toDouble() ?: 0.0

        else -> 0.0
    }

    // Keep the rest of your existing SpeedTestScreen UI here.

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SurfaceElevated,
                        BackgroundDark,
                        SurfaceDark
                    )
                )
            ).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(
            modifier = Modifier
                .windowInsetsTopHeight(WindowInsets.statusBars)
        )

        // Header
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Speed Test",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Text(
                text = "Measure your current VPN connection speed",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // VPN Status
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (isVpnActive)
                    MaterialTheme.colorScheme.primaryContainer
                else
                    MaterialTheme.colorScheme.errorContainer
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "VPN Status",
                        style = MaterialTheme.typography.labelLarge
                    )

                    Text(
                        text = if (isVpnActive) "Connected" else "Disconnected",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = if (isVpnActive) "VPN ACTIVE" else "VPN REQUIRED",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Main speed display
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = SurfaceDark
            ),
            border = BorderStroke(
                4.dp,
                BorderDark.copy(alpha = 0.6f)
            )
        ) {
            val currentSpeed = when (state.currentStage){
                "Testing download" -> state.downloadSamples.lastOrNull()?.toDouble() ?: 0.0
                "Testing upload" -> state.uploadSamples.lastOrNull()?.toDouble() ?: 0.0
                else -> 0.0
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = state.currentStage,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatSpeed(currentSpeed),
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Mbps",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (state.isRunning) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    )
                }
            }
        }

        // Metrics
        Text(
            text = "Test Results",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SpeedMetricCard(
                title = "PING",
                value = state.ping?.let { "$it ms" } ?: "--",
                modifier = Modifier.weight(1f)
            )

            SpeedMetricCard(
                title = "JITTER",
                value = state.jitter?.let { "$it ms" } ?: "--",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SpeedMetricCard(
                title = "DOWNLOAD",
                value = if (state.downloadSpeed > 0)
                    "${formatSpeed(state.downloadSpeed)} Mbps"
                else "--",
                modifier = Modifier.weight(1f)
            )

            SpeedMetricCard(
                title = "UPLOAD",
                value = if (state.uploadSpeed > 0)
                    "${formatSpeed(state.uploadSpeed)} Mbps"
                else "--",
                modifier = Modifier.weight(1f)
            )
        }

        // Chart

        SpeedChart(
            downloadSamples = state.downloadSamples,
            uploadSamples = state.uploadSamples
        )

        // Error message
        state.error?.let { error ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Text(
                    text = error,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        // Controls
        if (state.isRunning) {
            Button(
                onClick = { viewModel.stopTest() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("STOP TEST")
            }
        } else {
            Button(
                onClick = { viewModel.startTest() },
                enabled = isVpnActive,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    if (state.currentStage == "Completed")
                        "TEST AGAIN"
                    else
                        "START SPEED TEST"
                )
            }
        }

        if (!isVpnActive) {
            Text(
                text = "Connect to VPN before starting a speed test.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(
            modifier = Modifier.height(100.dp)
        )
    }
}

@Composable
private fun SpeedMetricCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = SurfaceDark
        ),
        border = BorderStroke(
            4.dp,
            BorderDark.copy(alpha = 0.6f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

private fun formatSpeed(speed: Double): String {
    return String.format(Locale.US, "%.2f", speed)
}