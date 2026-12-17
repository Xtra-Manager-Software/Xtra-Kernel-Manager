package id.xms.xtrakernelmanager.ui.screens.processor.components

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.xms.xtrakernelmanager.domain.device.ProcessorDetailSpec
import id.xms.xtrakernelmanager.domain.native.LiveSpecMappers
import id.xms.xtrakernelmanager.domain.native.TelemetryDomainData
import id.xms.xtrakernelmanager.ui.components.ExpressiveCard
import id.xms.xtrakernelmanager.ui.components.ExpressiveCardHeader
import java.util.Locale

data class ClusterDomainData(
    val id: String,
    val category: String,
    val tag: String,
    val title: String,
    val subtitle: String,
    val usage: String,
    val usageSub: String,
    val thermal: String,
    val thermalSub: String,
    val avgClock: String,
    val avgClockSub: String,
    val avgTemp: String,
    val avgTempSub: String,
    val easing: CubicBezierEasing,
    val peakRatio: Float,
)

fun resolveClusterDomainList(
    spec: ProcessorDetailSpec,
    telemetry: TelemetryDomainData = TelemetryDomainData(),
): List<ClusterDomainData> {
    val sorted = telemetry.clusters.sortedByDescending { it.maxFreqKhz }
    if (sorted.isEmpty()) {
        return spec.clusters.mapIndexed { idx, cluster ->
            ClusterDomainData(
                id = "cluster_$idx",
                category = cluster.clusterName.uppercase(Locale.ROOT),
                tag = spec.activeGovernor.uppercase(Locale.ROOT),
                title = cluster.architecture,
                subtitle = "${cluster.coreCount}x Cores · ${cluster.minFrequency} - ${cluster.maxFrequency}",
                usage = "—",
                usageSub = "Live data pending",
                thermal = "—",
                thermalSub = "Thermal unavailable",
                avgClock = cluster.maxFrequency,
                avgClockSub = "Max ceiling",
                avgTemp = "—",
                avgTempSub = "No sensor",
                easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f),
                peakRatio = (1.0f - idx * 0.15f).coerceIn(0.4f, 1f),
            )
        }
    }

    val coreMap = telemetry.cores.associateBy { it.coreNumber }
    val cpuTempText = if (telemetry.cpuTempC > 0f) {
        "${"%.1f".format(Locale.ROOT, telemetry.cpuTempC)}°C"
    } else {
        "N/A"
    }

    return sorted.mapIndexed { idx, cluster ->
        val clusterCores = cluster.cores.mapNotNull { coreMap[it] }
        val onlineCores = clusterCores.count { it.online }.takeIf { clusterCores.isNotEmpty() } ?: cluster.cores.size
        val avgFreqKhz = clusterCores
            .filter { it.online && it.currentFreqKhz > 0 }
            .map { it.currentFreqKhz }
            .average()
            .takeIf { !it.isNaN() }
            ?.toInt() ?: cluster.curMaxFreqKhz
        val ratio = if (cluster.maxFreqKhz > 0) {
            (avgFreqKhz.toFloat() / cluster.maxFreqKhz.toFloat()).coerceIn(0.15f, 1f)
        } else {
            0.5f
        }
        val label = when {
            sorted.size >= 3 && idx == 0 -> "PRIME CLUSTER"
            sorted.size >= 2 && idx == sorted.lastIndex -> "LITTLE CLUSTER"
            idx == 0 -> "PERFORMANCE CLUSTER"
            else -> "BIG CLUSTER"
        }
        val minText = LiveSpecMappers.formatFreqKhz(cluster.minFreqKhz)
        val maxText = LiveSpecMappers.formatFreqKhz(cluster.maxFreqKhz)

        ClusterDomainData(
            id = "policy_${cluster.clusterNumber}",
            category = label,
            tag = cluster.governor.ifBlank { "unknown" }.uppercase(Locale.ROOT),
            title = "Policy ${cluster.clusterNumber} (${cluster.cores.size} cores)",
            subtitle = "$minText - $maxText",
            usage = "${(ratio * 100).toInt()}%",
            usageSub = "$onlineCores/${cluster.cores.size} cores online",
            thermal = cpuTempText,
            thermalSub = if (telemetry.cpuTempC > 0f) "SoC thermal" else "Unavailable",
            avgClock = LiveSpecMappers.formatFreqKhz(avgFreqKhz),
            avgClockSub = "Current average",
            avgTemp = cpuTempText,
            avgTempSub = "${telemetry.thermalZonesCount} zones",
            easing = when (idx) {
                0 -> CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
                1 -> CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
                else -> CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f)
            },
            peakRatio = ratio,
        )
    }
}

@Composable
fun ClusterDomainCard(
    domain: ClusterDomainData,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    ExpressiveCard(
        modifier = modifier,
        contentPadding = 18.dp,
        shape = MaterialTheme.shapes.large,
    ) {
        ExpressiveCardHeader(
            category = domain.category,
            tag = domain.tag,
            tagContainerColor = accentColor.copy(alpha = 0.18f),
            tagContentColor = accentColor,
            categoryColor = onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = domain.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Text(
            text = domain.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = onSurfaceVariant.copy(alpha = 0.85f),
        )

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ClusterMetricTile(
                label = "SCALING",
                value = domain.usage,
                subtext = domain.usageSub,
                accentColor = accentColor,
                modifier = Modifier.weight(1f),
            )

            ClusterMetricTile(
                label = "THERMAL",
                value = domain.thermal,
                subtext = domain.thermalSub,
                accentColor = accentColor,
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ClusterCurveCanvas(
                    easing = domain.easing,
                    peakRatio = domain.peakRatio,
                    accentColor = accentColor,
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight(),
                )

                Column(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ClusterMetricTile(
                        label = "AVG CLOCK",
                        value = domain.avgClock,
                        subtext = domain.avgClockSub,
                        accentColor = accentColor,
                        isCompact = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )

                    ClusterMetricTile(
                        label = "AVG TEMP",
                        value = domain.avgTemp,
                        subtext = domain.avgTempSub,
                        accentColor = accentColor,
                        isCompact = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
    }
}
