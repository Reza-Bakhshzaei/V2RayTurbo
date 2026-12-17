package reza.bz.v2rayturbo.feature.speedtest.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max
import reza.bz.v2rayturbo.ui.theme.*
import kotlin.math.pow

@Composable
fun SpeedChart(
    downloadSamples: List<Float>,
    uploadSamples: List<Float>,
    modifier: Modifier = Modifier
) {
    val latestDownload = downloadSamples.lastOrNull() ?: 0f
    val latestUpload = uploadSamples.lastOrNull() ?: 0f

    val maxSample = max(
        downloadSamples.maxOrNull() ?: 0f,
        uploadSamples.maxOrNull() ?: 0f
    ).coerceAtLeast(0f)

    // Adaptive chart scale
    val targetMax = when {
        maxSample <= 0.001f -> 0.1f
        else -> {
            val rawMax = maxSample * 1.25f
            val magnitude = 10.0.pow(
                kotlin.math.floor(
                    kotlin.math.log10(rawMax.toDouble())
                )
            ).toFloat()

            ceil(rawMax / magnitude) * magnitude
        }
    }

    val animatedMax by animateFloatAsState(
        targetValue = targetMax,
        animationSpec = tween(durationMillis = 350),
        label = "ChartScale"
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SurfaceDark,
        border = BorderStroke(
            4.dp,
            BorderDark.copy(alpha = 0.6f)
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                text = "Speed History",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
                )
            }


            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                ChartLegend(
                    color = NeonCyan,
                    title = "Download",
                    value = latestDownload,
                    modifier = Modifier.weight(1f)
                )

                ChartLegend(
                    color = NeonPink,
                    title = "Upload",
                    value = latestUpload,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                // Dynamic Y-axis labels
                Column(
                    modifier = Modifier
                        .width(42.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    repeat(5) { index ->
                        val value =
                            animatedMax * (4 - index) / 4f
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.2f",
                                value
                            ),
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    val horizontalPadding = 4.dp.toPx()
                    val verticalPadding = 4.dp.toPx()

                    val width =
                        size.width - horizontalPadding * 2

                    val height =
                        size.height - verticalPadding * 2

                    val chartMax = animatedMax.coerceAtLeast(0.001f)

                    // Grid lines
                    repeat(5) { index ->
                        val y = verticalPadding +
                                height * index / 4f

                        drawLine(
                            color = androidx.compose.ui.graphics.Color.White.copy(
                                alpha = if (index == 4) 0.30f else 0.10f
                            ),
                            start = Offset(horizontalPadding, y),
                            end = Offset(
                                size.width - horizontalPadding,
                                y
                            ),
                            strokeWidth = if (index == 4) {
                                1.5.dp.toPx()
                            } else {
                                1.dp.toPx()
                            }
                        )
                    }

                    fun createPath(
                        samples: List<Float>
                    ): Path {
                        val path = Path()
                        val visibleSamples = samples.takeLast(30)

                        if (visibleSamples.isEmpty()) return path

                        val points = visibleSamples.mapIndexed {
                                index, value ->

                            val x = horizontalPadding +
                                    if (visibleSamples.size == 1) {
                                        width / 2f
                                    } else {
                                        width * index /
                                                (visibleSamples.size - 1)
                                    }

                            val normalized = (
                                    value.coerceAtLeast(0f) / chartMax
                                    ).coerceIn(0f, 1f)

                            val y = verticalPadding +
                                    height * (1f - normalized)

                            Offset(x, y)
                        }

                        path.moveTo(
                            points.first().x,
                            points.first().y
                        )

                        points.drop(1).forEach {
                            path.lineTo(it.x, it.y)
                        }

                        return path
                    }

                    // Download
                    if (downloadSamples.isNotEmpty()) {
                        drawPath(
                            path = createPath(downloadSamples),
                            color = NeonCyan,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )
                    }
                    // Upload
                    if (uploadSamples.isNotEmpty()) {
                        drawPath(
                            path = createPath(uploadSamples),
                            color = NeonPink,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )
                    }
                }
            }

            Text(
                text = "Speed in Mbps",
                modifier = Modifier.align(Alignment.CenterHorizontally),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ChartLegend(
    color: androidx.compose.ui.graphics.Color,
    title: String,
    value: Float,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier.size(9.dp),
            shape = RoundedCornerShape(50),
            color = color
        ) {}

        Column {
            Text(
                text = title,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = String.format(
                    Locale.US,
                    "%.2f Mbps",
                    value
                ),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}