package reza.bz.v2rayturbo.feature.profiles

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

import reza.bz.v2rayturbo.V2RayTurboApp
import reza.bz.v2rayturbo.domain.model.ServerProfile
import reza.bz.v2rayturbo.feature.profiles.components.PingTestSection
import reza.bz.v2rayturbo.feature.profiles.components.SubscriptionSection
import reza.bz.v2rayturbo.ui.theme.BackgroundDark
import reza.bz.v2rayturbo.ui.theme.NeonPurple
import reza.bz.v2rayturbo.ui.theme.SuccessGreen
import reza.bz.v2rayturbo.ui.theme.SurfaceDark
import reza.bz.v2rayturbo.ui.theme.SurfaceElevated
import reza.bz.v2rayturbo.ui.theme.TextPrimary
import reza.bz.v2rayturbo.ui.theme.TextSecondary
import reza.bz.v2rayturbo.ui.theme.WarningOrange

@Composable
fun ProfilesScreen() {

    val context = LocalContext.current
    val app = context.applicationContext as V2RayTurboApp

    // Single Profiles ViewModel
    val viewModel: ProfilesViewModel = viewModel(
        factory = ProfileViewModelFactory(app.profileRepository)
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Subscription ViewModel
    val subscriptionViewModel: SubscriptionViewModel = viewModel(
        factory = SubscriptionViewModelFactory(
            subscriptionRepository = app.subscriptionRepository,
            profileRepository = app.profileRepository
        )
    )

    // Ping Test ViewModel
    val pingTestViewModel: PingTestViewModel = viewModel(
        factory = PingTestViewModelFactory(
            application = app,
            profileRepository = app.profileRepository
        )
    )

    var showDialog by remember { mutableStateOf(false) }
    var configLink by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                colors = listOf(
                    SurfaceElevated,
                    BackgroundDark,
                    SurfaceDark
                )
            )
        ),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 20.dp,
            bottom = 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {


        // Subscription
        item(key = "subscription_section") {
            SubscriptionSection(
                viewModel = subscriptionViewModel
            )
        }

        // Ping Testing
        item(key = "ping_test_section") {
            PingTestSection(
                profiles = state.profiles,
                viewModel = pingTestViewModel
            )
        }

        // Header
        item(key = "profiles_header") {
            Text(
                text = "Server Profiles",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }

        // Add Configuration
        item(key = "add_configuration") {
            Button(
                onClick = {
                    showDialog = true
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Add Configuration")
            }
        }

        // Profile count
        item(key = "profile_count") {
            Text(
                text = "${state.profiles.size} Servers",
                style = MaterialTheme.typography.titleMedium,
                color = TextSecondary
            )
        }

        // Empty state
        if (state.profiles.isEmpty()) {
            item(key = "empty_profiles") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No server profiles added yet", color = TextPrimary)
                    Spacer(
                        modifier = Modifier.height(100.dp)
                    )
                }
            }
        } else {

            // Profiles
            items(
                items = state.profiles,
                key = { it.id }
            ) { profile -> ProfileCard(
                profile = profile,
                isSelected = profile.id == state.selectedProfileId,
                onSelect = {
                    viewModel.selectProfile(profile.id)
                },
                onDelete = {
                    viewModel.deleteProfile(profile.id)
                }
            )
            }
            item {
                Spacer(
                    modifier = Modifier.height(100.dp)
                )
            }
        }
    }

    // Add Configuration Dialog
    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                showDialog = false
                configLink = ""
                viewModel.clearError()
            },
            title = {
                Text("Add Server")
            },
            text = {
                Column {
                    OutlinedTextField(
                        value = configLink,
                        onValueChange = {
                            configLink = it
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = {
                            Text("Configuration Link")
                        },
                        placeholder = {
                            Text("vless://... or vmess://...")
                        },
                        minLines = 3,
                        maxLines = 5
                    )

                    state.error?.let { error ->
                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addProfile(configLink)

                        if (viewModel.uiState.value.error == null) {
                            configLink = ""
                            showDialog = false
                        }
                    }
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDialog = false
                        configLink = ""
                        viewModel.clearError()
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProfileCard(
    profile: ServerProfile,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {

    val lastPingText = remember(profile.lastPingAt) {
        profile.lastPingAt?.let { timestamp ->
            java.text.SimpleDateFormat(
                "HH:mm",
                java.util.Locale.getDefault()
            ).format(java.util.Date(timestamp))
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                SurfaceElevated
            } else {
                SurfaceDark
            }
        ),
        border = BorderStroke(
            3.dp,
            NeonPurple.copy(alpha = 0.5f)
        ),
        onClick = onSelect
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = profile.name,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(2f),
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )

                Text(
                    text = profile.pingMs?.let {
                        "$it ms"
                    } ?: "No Tested",
                    color = when {
                        profile.pingMs == null ->
                            MaterialTheme.colorScheme.onSurfaceVariant
                        profile.pingMs < 1000 -> SuccessGreen

                        profile.pingMs < 2500 -> WarningOrange

                        else -> MaterialTheme.colorScheme.error
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    textAlign = TextAlign.End
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${profile.protocol} • ${profile.serverAddress}:${profile.port}",
                    modifier = Modifier.weight(2f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                lastPingText?.let { time ->
                    Text(
                        text = "Last Test: $time",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.End,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(
                    onClick = onDelete
                ) {
                    Text("Delete")
                }
            }
        }
    }
}