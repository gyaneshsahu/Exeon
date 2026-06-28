package com.exeon.factcheck.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.exeon.factcheck.R
import com.exeon.factcheck.ui.theme.ExeonTheme

@Composable
fun HomeScreen(
    isVerificationModeActive: Boolean,
    permissionMessage: String?,
    onStartVerificationMode: () -> Unit,
    onStopVerificationMode: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onClearPermissionMessage: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.exeon_logo_placeholder),
                        contentDescription = "Exeon placeholder logo",
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Exeon",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.height(30.dp))

                Text(
                    text = "Check claims while watching.",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Turn on Verification Mode to show a small fact-check bubble over YouTube and X.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(28.dp))

                Button(
                    onClick = onStartVerificationMode,
                    enabled = !isVerificationModeActive,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(
                        text = if (isVerificationModeActive) {
                            "Verification Mode Active"
                        } else {
                            "Start Verification Mode"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (isVerificationModeActive) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onStopVerificationMode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(text = "Stop Verification Mode")
                    }
                }

                permissionMessage?.let { message ->
                    Spacer(modifier = Modifier.height(18.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = onClearPermissionMessage) {
                                Text(text = "Dismiss")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                StatusPanel(isVerificationModeActive = isVerificationModeActive)
            }

            Column {
                Text(
                    text = "Exeon only checks content when you tap the bubble. Screen frames are processed transiently and screenshots are not stored.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                TextButton(onClick = onOpenOverlaySettings) {
                    Text(text = "Overlay settings")
                }
            }
        }
    }
}

@Composable
private fun StatusPanel(isVerificationModeActive: Boolean) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatusRow(
                label = "Bubble status",
                value = if (isVerificationModeActive) "Active" else "Off"
            )
            StatusRow(
                label = "Screen capture",
                value = if (isVerificationModeActive) "On tap only" else "Not active"
            )
            StatusRow(
                label = "Audio capture",
                value = "Not available"
            )
        }
    }
}

@Composable
private fun StatusRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Preview
@Composable
private fun HomeScreenPreview() {
    ExeonTheme {
        HomeScreen(
            isVerificationModeActive = false,
            permissionMessage = null,
            onStartVerificationMode = {},
            onStopVerificationMode = {},
            onOpenOverlaySettings = {},
            onClearPermissionMessage = {}
        )
    }
}
