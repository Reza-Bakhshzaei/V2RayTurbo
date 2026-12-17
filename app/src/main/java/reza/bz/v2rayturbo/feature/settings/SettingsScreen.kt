package reza.bz.v2rayturbo.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import reza.bz.v2rayturbo.ui.theme.BackgroundDark
import reza.bz.v2rayturbo.ui.theme.NeonCyan
import reza.bz.v2rayturbo.ui.theme.NeonPurple
import reza.bz.v2rayturbo.ui.theme.SurfaceDark
import reza.bz.v2rayturbo.ui.theme.SurfaceElevated
import reza.bz.v2rayturbo.ui.theme.TextDisabled

@Composable
fun SettingsScreen() {
    Box(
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(top = 22.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Spacer(
                modifier = Modifier
                    .windowInsetsTopHeight(WindowInsets.statusBars)
            )

            // Header
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Settings",
                    color = Color.White,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Application information and credits",
                    color = TextDisabled,
                    fontSize = 13.sp
                )
            }

            // Xray Core
            SettingsSection(
                title = "XRAY CORE",
                subtitle = "Connection engine information"
            ) {
                SettingsRow(
                    title = "Core Engine",
                    description = "Powered by Xray",
                    value = "Xray",
                    icon = "◈"
                )

                SettingsDivider()

                SettingsRow(
                    title = "Engine",
                    description = "Native Android integration",
                    value = "libXray",
                    icon = "⚡"
                )

                SettingsDivider()

                SettingsRow(
                    title = "Core Status",
                    description = "Xray engine integration",
                    value = "Integrated",
                    icon = "●"
                )
            }

            // Developer
            SettingsSection(
                title = "DEVELOPER",
                subtitle = "Application information"
            ) {
                SettingsRow(
                    title = "Developer",
                    description = "Application creator",
                    value = "Reza Bakhsh zaei",
                    icon = "✦"
                )

                SettingsDivider()

                SettingsRow(
                    title = "Application",
                    description = "Fast • Smart • Reliable",
                    value = "V2Ray Turbo",
                    icon = "◈"
                )

                SettingsDivider()

                SettingsRow(
                    title = "Version",
                    description = "Current application version",
                    value = "1.0.0",
                    icon = "ⓘ"
                )
            }
            // Footer
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "V2Ray Turbo",
                    color = NeonCyan,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Made with passion",
                    color = TextDisabled,
                    fontSize = 11.sp
                )
            }
            Spacer(
                modifier = Modifier.height(100.dp)
            )
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                color = NeonCyan,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Text(
                text = subtitle,
                color = TextDisabled,
                fontSize = 12.sp
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(SurfaceDark)
                .padding(horizontal = 15.dp, vertical = 5.dp),
            content = content
        )
    }
}

@Composable
private fun SettingsRow(
    title: String,
    description: String,
    icon: String,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SettingsIcon(icon)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = description,
                color = TextDisabled,
                fontSize = 11.sp
            )
        }

        Text(
            text = value,
            color = NeonCyan,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun SettingsIcon(icon: String) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        NeonCyan.copy(alpha = 0.18f),
                        NeonPurple.copy(alpha = 0.18f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = icon,
            color = NeonCyan,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = Color.White.copy(alpha = 0.06f),
        thickness = 1.dp
    )
}