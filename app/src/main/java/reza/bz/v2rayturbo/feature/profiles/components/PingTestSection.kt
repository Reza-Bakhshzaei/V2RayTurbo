package reza.bz.v2rayturbo.feature.profiles.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.R
import reza.bz.v2rayturbo.domain.model.ServerProfile
import reza.bz.v2rayturbo.feature.profiles.PingTestViewModel

@Composable
fun PingTestSection(
    profiles: List<ServerProfile>,
    viewModel: PingTestViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            Text(
                text = "Ping Test",
                style = MaterialTheme.typography.titleLarge
            )

            Text(
                text = if (state.isRunning) {
                    "Testing ${state.completed} of ${state.total} Configs"
                } else {
                    "${profiles.size} Configs"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (state.isCancelled) {
                Text(
                    text = "Ping test cancelled",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            LinearProgressIndicator(
                progress = { state.progress },
                modifier = Modifier.fillMaxWidth()
            )

            if (state.isRunning) {

                Button(
                    onClick = viewModel::cancelTest,
                    enabled = !state.isCancelling,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    if (state.isCancelling) {

                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onError
                        )

                        Spacer(Modifier.width(8.dp))

                        Text("Cancelling...")

                    } else {

                        Icon(
                            painter = painterResource(
                                R.drawable.lucide_ic_x
                            ),
                            contentDescription = "Cancel ping test"
                        )

                        Spacer(Modifier.width(8.dp))

                        Text("Cancel")
                    }
                }

            } else {

                Button(
                    onClick = {
                        viewModel.startTest(profiles)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ping All")
                }
            }

            state.error?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (!state.isRunning && state.completed > 0) {
                OutlinedButton(
                    onClick = viewModel::clearResults,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear Ping")
                }
            }
        }
    }
}