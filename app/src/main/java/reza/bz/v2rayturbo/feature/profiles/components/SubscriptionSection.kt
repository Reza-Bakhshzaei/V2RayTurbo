package reza.bz.v2rayturbo.feature.profiles.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import reza.bz.v2rayturbo.domain.model.Subscription
import reza.bz.v2rayturbo.feature.profiles.SubscriptionViewModel
import reza.bz.v2rayturbo.ui.theme.TextPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SubscriptionSection(
    viewModel: SubscriptionViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle(
        initialValue = emptyList()
    )


    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(
            modifier = Modifier
                .windowInsetsTopHeight(WindowInsets.statusBars)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Subscriptions",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )

            Button(
                onClick = { showAddDialog = true },
                enabled = !uiState.isLoading
            ) {
                Text("Add")
            }
        }

        if (uiState.isLoading) {
            Text(
                text = "Downloading configurations...",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        uiState.message?.let { message ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(message)
                    TextButton(onClick = viewModel::clearMessage) {
                        Text("Dismiss")
                    }
                }
            }
        }

        uiState.error?.let { error ->
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    TextButton(onClick = viewModel::clearMessage) {
                        Text("Dismiss")
                    }
                }
            }
        }

        if (
            uiState.importedCount > 0 ||
            uiState.duplicateCount > 0 ||
            uiState.invalidCount > 0
        ) {
            Text(
                text = "New: ${uiState.importedCount}  |  " +
                        "Duplicates: ${uiState.duplicateCount}  |  " +
                        "Invalid: ${uiState.invalidCount}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (subscriptions.isEmpty()) {
            Text(
                text = "No subscriptions added yet.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            subscriptions.forEach { subscription ->
                SubscriptionItem(
                    subscription = subscription,
                    isLoading = uiState.isLoading,
                    onRefresh = {
                        viewModel.refreshSubscription(subscription)
                    },
                    onDelete = {
                        viewModel.deleteSubscription(subscription)
                    }
                )
            }
        }
    }

    if (showAddDialog) {
        AddSubscriptionDialog(
            isLoading = uiState.isLoading,
            onDismiss = { showAddDialog = false },
            onAdd = { name, url ->
                viewModel.addSubscription(name, url)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun SubscriptionItem(
    subscription: Subscription,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = subscription.name,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = subscription.url,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = subscription.lastUpdatedAt?.let {
                    "Last updated: ${formatTimestamp(it)}"
                } ?: "Not updated yet",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Refresh")
                }

                OutlinedButton(
                    onClick = onDelete,
                    enabled = !isLoading,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun AddSubscriptionDialog(
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = {
            if (!isLoading) onDismiss()
        },
        title = {
            Text("Add subscription")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Subscription name") },
                    singleLine = true,
                    enabled = !isLoading
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Subscription URL") },
                    placeholder = {
                        Text("https://example.com/subscription")
                    },
                    singleLine = true,
                    enabled = !isLoading
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(name.trim(), url.trim())
                },
                enabled = !isLoading &&
                        name.isNotBlank() &&
                        url.isNotBlank()
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isLoading
            ) {
                Text("Cancel")
            }
        }
    )
}

private fun formatTimestamp(timestamp: Long): String {
    return SimpleDateFormat(
        "yyyy-MM-dd HH:mm",
        Locale.getDefault()
    ).format(Date(timestamp))
}