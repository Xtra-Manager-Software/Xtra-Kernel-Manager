package id.xms.xtrakernelmanager.ui.screens.tuning

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.xms.xtrakernelmanager.domain.native.CpuClusterData
import id.xms.xtrakernelmanager.domain.native.KernelCrashData
import id.xms.xtrakernelmanager.domain.native.TuningSnapshot
import id.xms.xtrakernelmanager.ui.components.ExpressiveList
import id.xms.xtrakernelmanager.ui.components.LocalShellBottomPadding
import id.xms.xtrakernelmanager.ui.components.XkmClickableSettingItem
import id.xms.xtrakernelmanager.ui.components.XkmLoadingIndicator
import id.xms.xtrakernelmanager.ui.components.XkmPullToRefreshIndicator
import id.xms.xtrakernelmanager.ui.components.XkmSectionHeading
import id.xms.xtrakernelmanager.ui.components.XkmSliderSettingItem
import id.xms.xtrakernelmanager.ui.components.XkmSwitchSettingItem
import id.xms.xtrakernelmanager.ui.components.StatusBadge
import id.xms.xtrakernelmanager.ui.components.StatusTone
import id.xms.xtrakernelmanager.ui.components.WavyCircularProgressIndicator
import id.xms.xtrakernelmanager.ui.components.WavyLinearProgressIndicator
import id.xms.xtrakernelmanager.ui.components.itemShapeFor
import id.xms.xtrakernelmanager.ui.screens.info.components.GpuDomainCard
import id.xms.xtrakernelmanager.ui.theme.GoogleSansRounded
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun TuningScreen(
    route: String = "tuning",
    onNavigate: (String) -> Unit = {},
    onNavigateBack: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: TuningViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val pullState = rememberPullToRefreshState()
    var showCrashSheet by remember { mutableStateOf(false) }
    val pageTitle = when {
        route.startsWith("cpu-cluster-") -> "CPU Cluster ${route.removePrefix("cpu-cluster-")}"
        route == "cpu" -> "CPU"
        route == "gpu" -> "GPU Monitor"
        route == "memory" -> "Memory & Storage"
        route == "display-tuning" -> "Display & Touch"
        route == "power" -> "Power & Maintenance"
        else -> "Kernel Tuning"
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        // Pinned top header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (route != "tuning") {
                FilledIconButton(
                    onClick = onNavigateBack,
                    shape = CircleShape,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back")
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pageTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = GoogleSansRounded,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = if (route == "gpu") {
                        "Read-only GPU hardware details"
                    } else if (uiState.snapshot.hasRootAccess) {
                        "Direct sysfs & Binder controls"
                    } else {
                        "Read-only mode (root required for writes)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FilledIconButton(
                onClick = { viewModel.refresh(initial = false) },
                enabled = !uiState.isRefreshing,
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh tuning state",
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Foreground sheet
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    uiState.isInitialLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                XkmLoadingIndicator(accessibilityLabel = "Loading kernel controls")
                                Text(
                                    text = "Reading kernel parameters...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    uiState.errorMessage != null -> {
                        TuningErrorState(
                            message = uiState.errorMessage ?: "Unable to read kernel state",
                            onRetry = { viewModel.refresh(initial = true) },
                        )
                    }

                    else -> {
                        PullToRefreshBox(
                            isRefreshing = uiState.isRefreshing,
                            onRefresh = { viewModel.refresh(initial = false) },
                            state = pullState,
                            indicator = {
                                XkmPullToRefreshIndicator(
                                    state = pullState,
                                    isRefreshing = uiState.isRefreshing,
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            TuningContent(
                                uiState = uiState,
                                route = route,
                                onNavigate = onNavigate,
                                onEditCluster = { onNavigate("cpu-cluster-${it.clusterNumber}") },
                                onSelectGovernor = { cluster, governor -> viewModel.setGovernor(cluster, governor) },
                                onLockCeiling = { cluster, frequency -> viewModel.lockClusterMaxFreq(cluster, frequency) },
                                onUnlockCeiling = viewModel::unlockClusterFreq,
                                onSwappinessDraftChange = viewModel::updateSwappinessDraft,
                                onSwappinessCommit = viewModel::commitSwappiness,
                                onSelectRefreshRate = viewModel::applyRefreshRate,
                                onToggleHighTouchPolling = viewModel::setHighTouchPolling,
                                onTogglePowerSave = viewModel::setPowerSaveMode,
                                onToggleWifiLowLatency = viewModel::setWifiLowLatency,
                                onToggleCharging = viewModel::setChargingEnabled,
                                onRunFstrim = viewModel::runFstrim,
                                onKillBackground = viewModel::killBackgroundProcesses,
                                onOpenCrashSheet = { showCrashSheet = true },
                            )
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = LocalShellBottomPadding.current + 12.dp,
                        )
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
        }
    }

    if (showCrashSheet) {
        KernelCrashListSheet(
            crashes = uiState.snapshot.recentCrashes,
            onDismiss = { showCrashSheet = false },
        )
    }
}

@Composable
private fun TuningContent(
    uiState: TuningUiState,
    route: String,
    onNavigate: (String) -> Unit,
    onEditCluster: (CpuClusterData) -> Unit,
    onSelectGovernor: (Int, String) -> Unit,
    onLockCeiling: (Int, Long) -> Unit,
    onUnlockCeiling: (Int) -> Unit,
    onSwappinessDraftChange: (Float) -> Unit,
    onSwappinessCommit: () -> Unit,
    onSelectRefreshRate: (Int) -> Unit,
    onToggleHighTouchPolling: (Boolean) -> Unit,
    onTogglePowerSave: (Boolean) -> Unit,
    onToggleWifiLowLatency: (Boolean) -> Unit,
    onToggleCharging: (Boolean) -> Unit,
    onRunFstrim: () -> Unit,
    onKillBackground: () -> Unit,
    onOpenCrashSheet: () -> Unit,
) {
    val snap = uiState.snapshot
    val canWrite = snap.isNativeLoaded && snap.hasRootAccess && !uiState.isApplying
    val bottomPadding = LocalShellBottomPadding.current + 24.dp

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = bottomPadding),
    ) {
        if (!snap.isNativeLoaded || !snap.hasRootAccess) {
            item(key = "capability_banner") { CapabilityWarningCard(snap = snap) }
        }

        when {
            route == "tuning" -> {
                item(key = "telemetry") { LiveTuningMetricsRow(snap = snap) }
                item(key = "domains") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        XkmSectionHeading(title = "Controls", subtitle = "Choose a system area to manage.")
                        ExpressiveList(count = 5) { index ->
                            val title: String
                            val subtitle: String
                            val icon: androidx.compose.ui.graphics.vector.ImageVector?
                            val destination: String
                            when (index) {
                                0 -> {
                                    title = "CPU"
                                    subtitle = "${snap.telemetry.clusters.size} frequency clusters"
                                    icon = Icons.Rounded.DeveloperBoard
                                    destination = "cpu"
                                }
                                1 -> {
                                    title = "GPU Monitor"
                                    subtitle = "Load, clock and temperature"
                                    icon = Icons.Rounded.Speed
                                    destination = "gpu"
                                }
                                2 -> {
                                    title = "Memory & Storage"
                                    subtitle = "Swappiness, zRAM and flash maintenance"
                                    icon = Icons.Rounded.Memory
                                    destination = "memory"
                                }
                                3 -> {
                                    title = "Display & Touch"
                                    subtitle = "Refresh rate and touch polling"
                                    icon = Icons.Rounded.DisplaySettings
                                    destination = "display-tuning"
                                }
                                else -> {
                                    title = "Power & Maintenance"
                                    subtitle = "Power modes and system maintenance"
                                    icon = null
                                    destination = "power"
                                }
                            }
                            XkmClickableSettingItem(
                                title = title,
                                subtitle = subtitle,
                                showChevron = true,
                                icon = icon,
                                shape = itemShapeFor(index, 5),
                                onClick = { onNavigate(destination) },
                            )
                        }
                    }
                }
            }
            route == "cpu" -> item(key = "cpu") {
                CpuClusterSection(snap.telemetry.clusters, canWrite, onEditCluster)
            }
            route == "gpu" -> item(key = "gpu") {
                GpuTelemetrySection(snap)
            }
            route.startsWith("cpu-cluster-") -> {
                val clusterNumber = route.removePrefix("cpu-cluster-").toIntOrNull()
                val cluster = snap.telemetry.clusters.firstOrNull { it.clusterNumber == clusterNumber }
                item(key = "cpu-cluster") {
                    if (cluster == null) {
                        Text("CPU cluster unavailable", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        ClusterControlScreen(
                            cluster = cluster,
                            canWrite = canWrite,
                            onSelectGovernor = { onSelectGovernor(cluster.clusterNumber, it) },
                            onLockCeiling = { onLockCeiling(cluster.clusterNumber, it) },
                            onUnlockCeiling = { onUnlockCeiling(cluster.clusterNumber) },
                        )
                    }
                }
            }
            route == "memory" -> item(key = "memory") {
                MemoryStorageSection(snap, uiState.swappinessDraft, canWrite, onSwappinessDraftChange, onSwappinessCommit, onRunFstrim)
            }
            route == "display-tuning" -> item(key = "display") {
                DisplayTouchSection(snap, snap.isNativeLoaded && !uiState.isApplying, onSelectRefreshRate, onToggleHighTouchPolling)
            }
            route == "power" -> item(key = "power") {
                PowerMaintenanceSection(
                    snap = snap,
                    canWrite = snap.isNativeLoaded && !uiState.isApplying,
                    onTogglePowerSave = onTogglePowerSave,
                    onToggleWifiLowLatency = onToggleWifiLowLatency,
                    onToggleCharging = onToggleCharging,
                    onKillBackground = onKillBackground,
                    onOpenCrashSheet = onOpenCrashSheet,
                )
            }
        }
    }
}

@Composable
private fun CapabilityWarningCard(snap: TuningSnapshot) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (!snap.isNativeLoaded) {
                        "Native Engine Unavailable"
                    } else {
                        "Root Access Required"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
                Text(
                    text = if (!snap.isNativeLoaded) {
                        "libxkm_native.so could not be loaded on this ABI. Controls are disabled."
                    } else {
                        "Sysfs governor and frequency writes are locked without superuser privilege."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

@Composable
private fun LiveTuningMetricsRow(snap: TuningSnapshot) {
    val telemetry = snap.telemetry
    val telemetryAvailable = telemetry.rawJson != "{}"
    val headroom = snap.thermalHeadroom.takeIf { it.isFinite() && it >= 0f }
    val tone = when (snap.thermalStatusCode) {
        0, 1 -> StatusTone.SUCCESS
        2 -> StatusTone.WARNING
        in 3..6 -> StatusTone.ERROR
        else -> StatusTone.OUTLINE
    }
    val thermalColor = when (tone) {
        StatusTone.WARNING -> MaterialTheme.colorScheme.tertiary
        StatusTone.ERROR -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeviceThermostat,
                        contentDescription = null,
                        tint = thermalColor,
                    )
                    Text(
                        text = "Thermal Insight",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    StatusBadge(label = snap.thermalStatusLabel, tone = tone)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .semantics {
                                if (headroom != null) {
                                    progressBarRangeInfo = ProgressBarRangeInfo(
                                        headroom.coerceIn(0f, 1f),
                                        0f..1f,
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        WavyCircularProgressIndicator(
                            progress = headroom ?: 0f,
                            size = 124.dp,
                            strokeWidth = 11.dp,
                            indicatorColor = thermalColor,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = headroom?.let { "${(it * 100).roundToInt()}%" } ?: "--",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = thermalColor,
                            )
                            Text("Headroom", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TuningStatRow(
                            "CPU",
                            temperatureText(telemetry.cpuTempC),
                            Icons.Rounded.DeveloperBoard,
                        )
                        TuningStatRow(
                            "GPU",
                            temperatureText(telemetry.gpuTempC),
                            Icons.Rounded.Speed,
                        )
                        TuningStatRow(
                            "Display",
                            snap.activeRefreshRateHz.takeIf { it > 0 }?.let { "$it Hz" } ?: "Unavailable",
                            Icons.Rounded.DisplaySettings,
                        )
                    }
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Text(
                    text = "Resource Usage",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                UsageMeterRow(
                    label = "CPU load",
                    value = if (telemetryAvailable && telemetry.coreCount > 0) {
                        "${"%.1f".format(Locale.ROOT, telemetry.cpuLoadPct)}%"
                    } else "Unavailable",
                    progress = if (telemetryAvailable && telemetry.coreCount > 0) {
                        telemetry.cpuLoadPct / 100f
                    } else null,
                    icon = Icons.Rounded.DeveloperBoard,
                )
                UsageMeterRow(
                    label = "GPU load",
                    value = if (telemetryAvailable && telemetry.gpuModel.isNotBlank()) {
                        "${telemetry.gpuLoadPct}%"
                    } else "Unavailable",
                    progress = if (telemetryAvailable && telemetry.gpuModel.isNotBlank()) {
                        telemetry.gpuLoadPct / 100f
                    } else null,
                    icon = Icons.Rounded.Speed,
                )
                UsageMeterRow(
                    label = "Memory",
                    value = if (telemetryAvailable && telemetry.memTotalMb > 0) {
                        "${formatGigabytes(telemetry.memUsedMb)} / ${formatGigabytes(telemetry.memTotalMb)} GB"
                    } else "Unavailable",
                    progress = if (telemetry.memTotalMb > 0) {
                        telemetry.memUsedMb.toFloat() / telemetry.memTotalMb
                    } else null,
                    icon = Icons.Rounded.Memory,
                )
                if (telemetry.zramTotalMb > 0) {
                    UsageMeterRow(
                        label = "zRAM",
                        value = "${telemetry.zramUsedMb} / ${telemetry.zramTotalMb} MB",
                        progress = telemetry.zramUsedMb.toFloat() / telemetry.zramTotalMb,
                        icon = Icons.Rounded.Storage,
                    )
                }
            }
        }
    }
}

@Composable
private fun GpuTelemetrySection(snap: TuningSnapshot) {
    val telemetry = snap.telemetry
    val available = telemetry.rawJson != "{}"

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GpuInsightCard(snap)
        GpuDomainCard(data = snap.gpu)
    }
}

@Composable
private fun GpuInsightCard(snap: TuningSnapshot) {
    val telemetry = snap.telemetry
    val hasGpu = telemetry.rawJson != "{}" && telemetry.gpuModel.isNotBlank()
    val progress = telemetry.gpuLoadPct.coerceIn(0, 100) / 100f

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            XkmSectionHeading(title = "GPU Status", subtitle = "Live load and hardware telemetry.")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .semantics {
                            if (hasGpu) progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    WavyCircularProgressIndicator(
                        progress = if (hasGpu) progress else 0f,
                        size = 112.dp,
                        strokeWidth = 10.dp,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (hasGpu) "${telemetry.gpuLoadPct.coerceIn(0, 100)}%" else "--",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                        )
                        Text("GPU Load", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TuningStatRow("GPU", telemetry.gpuModel.ifBlank { "Unavailable" }, Icons.Rounded.Speed)
                    TuningStatRow("Vendor", telemetry.gpuVendor.ifBlank { "Unavailable" }, Icons.Rounded.DeveloperBoard)
                    TuningStatRow(
                        "Clock",
                        telemetry.gpuFreqMhz.takeIf { it > 0 }?.let { "$it MHz" } ?: "Unavailable",
                        Icons.Rounded.Tune,
                    )
                    TuningStatRow("Temperature", temperatureText(telemetry.gpuTempC), Icons.Rounded.DeviceThermostat)
                }
            }
        }
    }
}

@Composable
private fun TuningStatRow(label: String, value: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun UsageMeterRow(
    label: String,
    value: String,
    progress: Float?,
    icon: ImageVector,
) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                modifier = Modifier.weight(1f).padding(start = 9.dp),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (progress != null) {
            WavyLinearProgressIndicator(
                progress = progress.coerceIn(0f, 1f),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
                    },
                strokeWidth = 7.dp,
                amplitude = 2.dp,
                indicatorColor = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            )
        } else {
            Text("Usage unavailable", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun temperatureText(value: Float): String =
    value.takeIf { it.isFinite() && it > 0f }?.let { "${"%.1f".format(Locale.ROOT, it)} °C" } ?: "Unavailable"

private fun formatGigabytes(valueMb: Long): String =
    "%.1f".format(Locale.ROOT, valueMb / 1024f)

@Composable
private fun CpuClusterSection(
    clusters: List<CpuClusterData>,
    canWrite: Boolean,
    onEditCluster: (CpuClusterData) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        XkmSectionHeading(
            title = "CPU Clusters",
            subtitle = "Governor policy and scaling frequency ceilings.",
        )

        if (clusters.isEmpty()) {
            XkmClickableSettingItem(
                title = "CPU Clusters Unavailable",
                subtitle = "No cpufreq policies exposed by the current environment.",
                onClick = {},
                enabled = false,
                icon = Icons.Rounded.DeveloperBoard,
            )
        } else {
            ExpressiveList(count = clusters.size) { index ->
                val cluster = clusters[index]
                val coreRange = if (cluster.cores.isEmpty()) {
                    "Policy ${cluster.clusterNumber}"
                } else {
                    "CPU ${cluster.cores.first()}-${cluster.cores.last()}"
                }
                val freqWindow = "${cluster.curMinFreqKhz / 1000} - ${cluster.curMaxFreqKhz / 1000} MHz"
                XkmClickableSettingItem(
                    title = "Cluster ${cluster.clusterNumber} ($coreRange)",
                    subtitle = freqWindow,
                    valueBadge = cluster.governor.ifBlank { "unknown" },
                    showChevron = true,
                    icon = Icons.Rounded.DeveloperBoard,
                    shape = itemShapeFor(index, clusters.size),
                    onClick = { onEditCluster(cluster) },
                )
            }
        }
    }
}

@Composable
private fun MemoryStorageSection(
    snap: TuningSnapshot,
    swappinessDraft: Float,
    canWrite: Boolean,
    onSwappinessDraftChange: (Float) -> Unit,
    onSwappinessCommit: () -> Unit,
    onRunFstrim: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        XkmSectionHeading(
            title = "Memory & Storage",
            subtitle = "Virtual memory swap pressure and flash maintenance.",
        )

        val mem = snap.telemetry
        val ramSummary = if (mem.memTotalMb > 0) {
            "${mem.memUsedMb} / ${mem.memTotalMb} MB used · zRAM ${mem.zramUsedMb} / ${mem.zramTotalMb} MB"
        } else {
            "VM page reclaim aggressiveness (0 to 200)"
        }
        val hasStorageHealth = snap.storageHealth.isSupported
        val totalItems = if (hasStorageHealth) 3 else 2

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            XkmSliderSettingItem(
                title = "VM Swappiness",
                description = ramSummary,
                icon = Icons.Rounded.Memory,
                value = swappinessDraft,
                valueDisplay = "${swappinessDraft.roundToInt()}",
                valueRange = 0f..200f,
                startLabel = "0 (Prefer RAM)",
                endLabel = "200 (Aggressive zRAM)",
                enabled = canWrite,
                shape = itemShapeFor(0, totalItems),
                onValueChange = onSwappinessDraftChange,
                onValueChangeFinished = onSwappinessCommit,
            )

            XkmClickableSettingItem(
                title = "Trim Filesystems (FSTRIM)",
                subtitle = "Discard unused flash blocks via vold Binder",
                icon = Icons.Rounded.CleaningServices,
                valueBadge = "Run",
                enabled = snap.isNativeLoaded,
                shape = itemShapeFor(1, totalItems),
                onClick = onRunFstrim,
            )

            if (hasStorageHealth) {
                val health = snap.storageHealth
                XkmClickableSettingItem(
                    title = "Flash Health",
                    subtitle = "Type A wear ${health.lifetimeTypeAPct}% · Type B wear ${health.lifetimeTypeBPct}%",
                    icon = Icons.Rounded.Storage,
                    valueBadge = health.eolStatus.ifBlank { "Normal" },
                    enabled = false,
                    shape = itemShapeFor(2, totalItems),
                    onClick = {},
                )
            }
        }
    }
}

@Composable
private fun DisplayTouchSection(
    snap: TuningSnapshot,
    canWrite: Boolean,
    onSelectRefreshRate: (Int) -> Unit,
    onToggleHighTouchPolling: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        XkmSectionHeading(
            title = "Display & Touch",
            subtitle = "Panel refresh rate and digitizer polling.",
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (snap.supportedRefreshRatesHz.size >= 2) {
                Surface(
                    shape = itemShapeFor(0, 2),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DisplaySettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Refresh Rate",
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = GoogleSansRounded,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            snap.supportedRefreshRatesHz.forEachIndexed { idx, rate ->
                                val selected = snap.activeRefreshRateHz == rate
                                SegmentedButton(
                                    selected = selected,
                                    onClick = { onSelectRefreshRate(rate) },
                                    enabled = canWrite,
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = idx,
                                        count = snap.supportedRefreshRatesHz.size,
                                    ),
                                    label = {
                                        Text(
                                            text = "$rate Hz",
                                            maxLines = 1,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            } else {
                XkmClickableSettingItem(
                    title = "Display Refresh Rate",
                    subtitle = if (snap.activeRefreshRateHz > 0) {
                        "Fixed panel rate (${snap.activeRefreshRateHz} Hz)"
                    } else {
                        "Display refresh rate unavailable"
                    },
                    icon = Icons.Rounded.DisplaySettings,
                    enabled = false,
                    shape = itemShapeFor(0, 2),
                    onClick = {},
                )
            }

            XkmSwitchSettingItem(
                title = "High Touch Polling Rate",
                subtitle = if (snap.highTouchPollingSupported) {
                    "Boosts digitizer scan rate for touch responsiveness"
                } else {
                    "Not exposed by this device's touch HAL"
                },
                checked = snap.highTouchPollingEnabled,
                enabled = canWrite && snap.highTouchPollingSupported,
                icon = Icons.Rounded.TouchApp,
                shape = itemShapeFor(1, 2),
                onCheckedChange = onToggleHighTouchPolling,
            )
        }
    }
}

@Composable
private fun PowerMaintenanceSection(
    snap: TuningSnapshot,
    canWrite: Boolean,
    onTogglePowerSave: (Boolean) -> Unit,
    onToggleWifiLowLatency: (Boolean) -> Unit,
    onToggleCharging: (Boolean) -> Unit,
    onKillBackground: () -> Unit,
    onOpenCrashSheet: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        XkmSectionHeading(
            title = "Power & Maintenance",
            subtitle = "Binder power states, Wi-Fi latency, and diagnostics.",
        )

        val itemCount = 4 + if (snap.chargingControlSupported) 1 else 0
        var slot = 0

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            XkmSwitchSettingItem(
                title = "System Power Save",
                subtitle = "Binder IPowerManager battery saver state",
                checked = snap.powerSaveMode,
                enabled = canWrite,
                icon = Icons.Rounded.PowerSettingsNew,
                shape = itemShapeFor(slot++, itemCount),
                onCheckedChange = onTogglePowerSave,
            )

            XkmSwitchSettingItem(
                title = "Wi-Fi Low-Latency Lock",
                subtitle = "Request Wi-Fi HAL low-latency mode",
                checked = snap.wifiLowLatencyActive,
                enabled = canWrite,
                icon = Icons.Rounded.Wifi,
                shape = itemShapeFor(slot++, itemCount),
                onCheckedChange = onToggleWifiLowLatency,
            )

            if (snap.chargingControlSupported) {
                XkmSwitchSettingItem(
                    title = "Charging Enabled",
                    subtitle = "Toggle battery charging input via Power HAL",
                    checked = snap.chargingEnabled,
                    enabled = canWrite,
                    icon = Icons.Rounded.BatteryChargingFull,
                    shape = itemShapeFor(slot++, itemCount),
                    onCheckedChange = onToggleCharging,
                )
            }

            XkmClickableSettingItem(
                title = "Trim Background Processes",
                subtitle = "Release cached background apps via ActivityManager",
                icon = Icons.Rounded.Speed,
                valueBadge = "Clean",
                enabled = canWrite,
                shape = itemShapeFor(slot++, itemCount),
                onClick = onKillBackground,
            )

            val crashCount = snap.recentCrashes.size
            XkmClickableSettingItem(
                title = "Kernel Crash History",
                subtitle = if (crashCount > 0) {
                    "$crashCount pstore/dropbox panic entries detected"
                } else {
                    "No recent kernel panic or watchdog resets"
                },
                icon = Icons.Rounded.Tune,
                valueBadge = if (crashCount > 0) "$crashCount" else "Clean",
                showChevron = crashCount > 0,
                enabled = crashCount > 0,
                shape = itemShapeFor(slot, itemCount),
                onClick = onOpenCrashSheet,
            )
        }
    }
}

@Composable
private fun ClusterControlScreen(
    cluster: CpuClusterData,
    canWrite: Boolean,
    onSelectGovernor: (String) -> Unit,
    onLockCeiling: (Long) -> Unit,
    onUnlockCeiling: () -> Unit,
) {
    val freqStepsKhz = remember(cluster) {
        if (cluster.maxFreqKhz <= cluster.minFreqKhz || cluster.maxFreqKhz <= 0) {
            emptyList()
        } else {
            val mid = (cluster.minFreqKhz + cluster.maxFreqKhz) / 2
            val threeQuarter = (mid + cluster.maxFreqKhz) / 2
            listOf(cluster.minFreqKhz, mid, threeQuarter, cluster.maxFreqKhz).distinct()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
            Text(
                text = "Cluster ${cluster.clusterNumber} Controls",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = GoogleSansRounded,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "Current range: ${cluster.curMinFreqKhz / 1000} - ${cluster.curMaxFreqKhz / 1000} MHz",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            XkmSectionHeading(title = "Governor")
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                cluster.availableGovernors.forEach { gov ->
                    val active = gov == cluster.governor
                    if (active) {
                        Button(
                            onClick = { onSelectGovernor(gov) },
                            enabled = canWrite,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text("$gov (Active)")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onSelectGovernor(gov) },
                            enabled = canWrite,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text(gov)
                        }
                    }
                }
            }

            if (freqStepsKhz.isNotEmpty()) {
                XkmSectionHeading(title = "Max Frequency Ceiling")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    freqStepsKhz.forEach { khz ->
                        OutlinedButton(
                            onClick = { onLockCeiling(khz.toLong()) },
                            enabled = canWrite,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                        ) {
                            Text(
                                text = "${khz / 1000}",
                                maxLines = 1,
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = onUnlockCeiling,
                    enabled = canWrite,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Unlock Frequency Ceiling")
                }
            }
    }
}

@Composable
private fun KernelCrashListSheet(
    crashes: List<KernelCrashData>,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            item {
                Text(
                    text = "Recent Kernel Crashes",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = GoogleSansRounded,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() },
                )
            }
            items(crashes.size) { index ->
                val crash = crashes[index]
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${crash.tag} (${crash.source})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = crash.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TuningErrorState(
    message: String,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Could not load kernel tuning",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Retry")
            }
        }
    }
}
