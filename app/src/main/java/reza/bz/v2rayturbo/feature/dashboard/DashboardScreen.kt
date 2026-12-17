package reza.bz.v2rayturbo.feature.dashboard

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.VpnService
import android.os.IBinder

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext


import androidx.compose.ui.res.painterResource


import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.composables.icons.lucide.R

import reza.bz.v2rayturbo.V2RayTurboApp
import reza.bz.v2rayturbo.data.mapper.XrayConfigGenerator
import reza.bz.v2rayturbo.domain.model.EngineState
import reza.bz.v2rayturbo.platform.quicksettings.QuickConnectPreferences
import reza.bz.v2rayturbo.platform.vpn.V2RayVpnService
import reza.bz.v2rayturbo.ui.theme.*
import java.util.Locale

@Composable
fun DashboardScreen(
    onNavigateToProfile : () -> Unit
) {

    val context = LocalContext.current
    val app = context.applicationContext as V2RayTurboApp

    val viewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModelFactory(
            app.profileRepository
        )
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.selectedServer) {
        state.selectedServer?.let { profile ->
            val configJson =
                XrayConfigGenerator.generate(profile).toString()

            QuickConnectPreferences.saveProfile(
                context = context,
                configJson = configJson,
                profileName = profile.name
            )
        }
    }

    val serviceConnection = remember(context, viewModel) {

        object : ServiceConnection {

            override fun onServiceConnected(
                name: ComponentName?,
                service: IBinder?
            ) {
                val binder =
                    service as? V2RayVpnService.LocalBinder

                binder?.let {
                    viewModel.observeEngineState(
                        it.getEngineState()
                    )
                    viewModel.observeNetworkSpeed(
                        it.getNetworkSpeed()
                    )
                    viewModel.observeConnectionDuration(
                        it.getConnectionDuration()
                    )
                }
            }

            override fun onServiceDisconnected(
                name: ComponentName?
            ) {
                viewModel.onEngineServiceDisconnected()
            }
        }
    }

    DisposableEffect(context, serviceConnection) {

        val intent = Intent(
            context,
            V2RayVpnService::class.java
        )

        val bound = context.bindService(
            intent,
            serviceConnection,
            Context.BIND_AUTO_CREATE
        )

        onDispose {
            viewModel.stopObservingService()
            if (bound) {
                context.unbindService(serviceConnection)
            }
        }
    }

    fun startVpn() {
        val profile = state.selectedServer ?: return

        val configJson =
            XrayConfigGenerator.generate(profile).toString()

        QuickConnectPreferences.saveProfile(
            context = context,
            configJson = configJson,
            profileName = profile.name
        )

        V2RayVpnService.start(
            context = context,
            configJson = configJson,
            profileName = profile.name
        )
    }

    val vpnPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.StartActivityForResult()
        ) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                startVpn()
            }
        }

    fun handleConnectionClick() {
        when (state.engineState) {

            EngineState.Running,
            EngineState.Starting -> {
                V2RayVpnService.stop(context)
            }

            EngineState.Stopping -> Unit

            EngineState.Stopped,
            is EngineState.Failed -> {

                val permissionIntent =
                    VpnService.prepare(context)

                if (permissionIntent == null) {
                    startVpn()
                } else {
                    vpnPermissionLauncher.launch(
                        permissionIntent
                    )
                }
            }
        }
    }

    val isConnected = state.isConnected
    val isConnecting = state.isConnecting

    val statusText = when (state.engineState) {
        EngineState.Starting -> "CONNECTING"
        EngineState.Running -> "CONNECTED"
        EngineState.Stopping -> "DISCONNECTING"
        EngineState.Stopped -> "DISCONNECTED"
        is EngineState.Failed -> "CONNECTION FAILED"
    }

    val statusColor = when {
        isConnected -> SuccessGreen
        isConnecting -> ElectricBlue
        state.engineState is EngineState.Failed -> Color(0xFFFF647C)
        else -> TextSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
            Brush.verticalGradient(
                colors = listOf(
                    SurfaceElevated,
                    BackgroundDark,
                    SurfaceDark
                )
            )
        )
    ) {

        Spacer(
            modifier = Modifier
                .windowInsetsTopHeight(WindowInsets.statusBars)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(
                    horizontal = 20.dp,
                    vertical = 20.dp
                ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

// Header

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(
                                12.dp,
                                RoundedCornerShape(16.dp),
                                ambientColor = ElectricBlue
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        ElectricBlue,
                                        NeonPurple,
                                        NeonPink
                                    )
                                ),
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.lucide_ic_shield),
                            contentDescription = "Security",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "V2Ray Turbo",
                            color = TextPrimary,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = "SECURE NETWORK",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            letterSpacing = 2.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(BackgroundDark)
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.06f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.lucide_ic_shield),
                        contentDescription = "Security",
                        tint = ElectricBlue,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

// Main Connection Card

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.linearGradient(
                            colors = if (state.isConnected) {
                                listOf(
                                    SuccessGreen.copy(
                                        alpha = 0.65f
                                    ),
                                    BorderDark,
                                    SuccessGreen.copy(
                                        alpha = 0.45f
                                    )
                                )
                            } else {
                                listOf(
                                    NeonPurple.copy(alpha = 0.45f),
                                    SurfaceDark,
                                    NeonPurple.copy(alpha = 0.65f)
                                )
                            }
                        )
                    )
                    .border(
                        1.dp,
                        Color.White.copy(alpha = 0.10f),
                        RoundedCornerShape(30.dp)
                    )
                    .padding(20.dp)
            ) {

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Surface(
                            color = statusColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    horizontal = 12.dp,
                                    vertical = 7.dp
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(
                                            statusColor,
                                            CircleShape
                                        )
                                )

                                Text(
                                    text = statusText,
                                    color = statusColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                        }

                        Icon(
                            painter = painterResource(id = R.drawable.lucide_ic_bolt),
                            contentDescription = "speed",
                            tint = Color(0xFFB5C8FF),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    ConnectionCore(
                        isConnected = isConnected,
                        isConnecting = isConnecting,
                        enabled = !isConnecting &&
                                state.engineState != EngineState.Stopping,
                        onClick = {
                            handleConnectionClick()
                        }
                    )

                    Spacer(modifier = Modifier.height(17.dp))

                    Text(
                        text = when (state.engineState) {
                            EngineState.Starting -> "Establishing connection..."
                            EngineState.Running -> "Your connection is protected"
                            EngineState.Stopping -> "Closing secure connection..."
                            EngineState.Stopped -> "Tap to connect securely"
                            is EngineState.Failed -> "Connection needs attention"
                        },
                        color = Color(0xFFD1D9F5),
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

// Selected Server

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.09f))
                            .padding(15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Color.White.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.lucide_ic_server),
                                contentDescription = "dns",
                                tint = Color.White,
                                modifier = Modifier.size(23.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {

                            Text(
                                text = "ACTIVE SERVER",
                                color = Color(0xFFB7C2E8),
                                fontSize = 9.sp,
                                letterSpacing = 1.5.sp
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = state.selectedServer?.name
                                    ?: "No Server Selected",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Clip
                            )
                        }

                        IconButton(
                            onClick = onNavigateToProfile

                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.lucide_ic_chevron_right),
                                contentDescription = "chevron_right",
                                tint = Color(0xFFD3D9F4),
                            )
                        }


                    }
                }
            }

// Network Statistics

            NetworkStatisticsSection(viewModel = viewModel, latency = state.latency)

// Ping Test

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = SurfaceElevated
                ),
                border = androidx.compose.foundation.BorderStroke(
                    4.dp,
                    BorderDark.copy(alpha = 0.85f)
                )
            ) {

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(17.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Box(
                        modifier = Modifier
                            .size(45.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(SuccessGreen.copy(alpha = 0.13f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.lucide_ic_activity),
                            contentDescription = "ping",
                            tint = SuccessGreen,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Connection Test",
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )

                        Text(
                            text = state.pingError
                                ?: "Check your server latency",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.checkPing()
                        },
                        enabled = !state.isCheckingPing,
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonPurple,
                            contentColor = Color.White,
                            disabledContainerColor =
                                NeonPurple.copy(alpha = 0.4f)
                        ),
                        contentPadding = PaddingValues(
                            horizontal = 17.dp,
                            vertical = 11.dp
                        )
                    ) {

                        if (state.isCheckingPing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(17.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = "TEST",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

// Connection Error

            state.connectionError?.let { message ->

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF3B1C35)
                    )
                ) {

                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {

                        Icon(
                            painter = painterResource(id = R.drawable.lucide_ic_circle_alert),
                            contentDescription = "error",
                            tint = ErrorRed
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = message,
                            color = ErrorRed,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(
                modifier = Modifier.height(100.dp)
            )
        }
    }
}


private fun formatNetworkSpeed(speed: Long): Pair<String, String>{
    return if (speed >= 1024L){
        String.format(
            Locale.US,
            "%2f",
            speed / 1024.0
        ) to "MB/s"
    } else {
        "$speed" to "KB/s"
    }
}

@Composable
private fun NetworkStatisticsSection(
    viewModel: DashboardViewModel,
    latency: Long?
) {
    val liveStats by viewModel.liveStats.collectAsStateWithLifecycle()

    val (downloadValue, downloadUnit) = formatNetworkSpeed(liveStats.downloadSpeed)
    val (uploadValue, uploadUnit) = formatNetworkSpeed(liveStats.uploadSpeed)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader(
            title = "NETWORK ACTIVITY",
            subtitle = "Live connection statistics"
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatisticCard(
                title = "DOWNLOAD",
                value = downloadValue,
                unit = downloadUnit,
                icon = painterResource(R.drawable.lucide_ic_download),
                accent = ElectricBlue,
                modifier = Modifier.weight(1f)
            )

            StatisticCard(
                title = "UPLOAD",
                value = uploadValue,
                unit = uploadUnit,
                icon = painterResource(R.drawable.lucide_ic_upload),
                accent = NeonPurple,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatisticCard(
                title = "PING",
                value = latency?.toString() ?: "--",
                unit = if (latency != null) "ms" else "No result",
                icon = painterResource(R.drawable.lucide_ic_square_activity),
                accent = SuccessGreen,
                modifier = Modifier.weight(1f)
            )

            StatisticCard(
                title = "DURATION",
                value = liveStats.connectionDuration,
                unit = "HH:MM:SS",
                icon = painterResource(R.drawable.lucide_ic_timer),
                accent = NeonPink,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ConnectionCore(
    isConnected: Boolean,
    isConnecting: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val coreColor = when {
        isConnected -> SuccessGreen
        isConnecting -> ElectricBlue
        else -> NeonPurple
    }

    Box(
        modifier = Modifier
            .size(190.dp)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        coreColor.copy(alpha = 0.30f),
                        ElectricBlue.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                ),
                CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(170.dp)
                .border(
                    1.dp,
                    Color.White.copy(alpha = 0.13f),
                    CircleShape
                )
                .padding(10.dp)
                .border(
                    1.dp,
                    coreColor.copy(alpha = 0.45f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .shadow(
                        elevation = 25.dp,
                        shape = CircleShape,
                        ambientColor = coreColor
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                coreColor.copy(alpha = 0.85f),
                                NeonPurple.copy(alpha = 0.75f),
                                Color(0xFF171C49)
                            )
                        )
                    )
                    .border(
                        2.dp,
                        Color.White.copy(alpha = 0.35f),
                        CircleShape
                    )
                    .clickable(
                        enabled = enabled,
                        onClick = onClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = if (isConnected) {
                            painterResource(R.drawable.lucide_ic_shield)
                        } else {
                            painterResource(R.drawable.lucide_ic_power)
                        },
                        contentDescription = "VPN Connection",
                        tint = Color.White,
                        modifier = Modifier.size(43.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = when {
                            isConnecting -> "CONNECTING"
                            isConnected -> "DISCONNECT"
                            else -> "CONNECT"
                        },
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            if (isConnecting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(178.dp),
                    color = ElectricBlue,
                    strokeWidth = 2.dp,
                    trackColor = Color.Transparent
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String
) {

    Column {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.5.sp
        )

        Spacer(modifier = Modifier.height(3.dp))

        Text(
            text = subtitle,
            color = TextSecondary,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun StatisticCard(
    title: String,
    value: String,
    unit: String,
    icon: Painter,
    accent: Color,
    modifier: Modifier = Modifier
) {

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(21.dp),
        colors = CardDefaults.cardColors(
            containerColor = SurfaceElevated
        ),
        border = androidx.compose.foundation.BorderStroke(
            3.dp,
            BorderDark.copy(alpha = 0.85f)
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    color = TextSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }


            Spacer(modifier = Modifier.height(15.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = value,
                    color = TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = unit,
                    color = TextSecondary,
                    fontSize = 10.sp
                )
            }

        }
    }
}