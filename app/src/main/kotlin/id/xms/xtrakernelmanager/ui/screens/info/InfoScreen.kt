package id.xms.xtrakernelmanager.ui.screens.info

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.xms.xtrakernelmanager.domain.native.AllNativeDomainsSnapshot
import id.xms.xtrakernelmanager.domain.native.NativeInfoRepository
import id.xms.xtrakernelmanager.ui.components.LocalShellBottomPadding
import id.xms.xtrakernelmanager.ui.components.XkmLoadingIndicator
import id.xms.xtrakernelmanager.ui.components.XkmPullToRefreshIndicator
import id.xms.xtrakernelmanager.ui.screens.info.components.DrmSecurityDomainCard
import id.xms.xtrakernelmanager.ui.screens.info.components.FpsDomainCard
import id.xms.xtrakernelmanager.ui.screens.info.components.GpuDomainCard
import id.xms.xtrakernelmanager.ui.screens.info.components.MediaDomainCard
import id.xms.xtrakernelmanager.ui.screens.info.components.ModulesDomainCard
import id.xms.xtrakernelmanager.ui.screens.info.components.NetworkDomainCard
import id.xms.xtrakernelmanager.ui.screens.info.components.NpuDomainCard
import id.xms.xtrakernelmanager.ui.screens.info.components.SensorsDomainCard
import id.xms.xtrakernelmanager.ui.screens.info.components.SystemDomainCard
import id.xms.xtrakernelmanager.ui.screens.info.components.TelemetryDomainCard
import id.xms.xtrakernelmanager.ui.theme.GoogleSansRounded
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private enum class InfoDomainTab(val label: String) {
    ALL("All"),
    TELEMETRY("Telemetry"),
    SYSTEM("System"),
    GPU("GPU"),
    DRM("DRM"),
    SENSORS("Sensors"),
    NPU("NPU"),
    MEDIA("Media"),
    NETWORK("Network"),
    MODULES("Modules"),
    FPS("FPS"),
}

@Composable
fun InfoScreen(
    onNavigateToProcessor: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current.applicationContext
    var snapshot by remember { mutableStateOf(AllNativeDomainsSnapshot()) }
    var isInitialLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var selectedTab by rememberSaveable { mutableStateOf(InfoDomainTab.ALL) }
    val scope = rememberCoroutineScope()
    val pullState = rememberPullToRefreshState()

    fun reload(initial: Boolean) {
        scope.launch {
            if (initial) isInitialLoading = true else isRefreshing = true
            errorMessage = null
            try {
                snapshot = NativeInfoRepository.loadAllDomains(context)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (err: Exception) {
                errorMessage = err.message ?: "Unable to read JNI diagnostics"
            } finally {
                isInitialLoading = false
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        reload(initial = true)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "System Subsystems",
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = GoogleSansRounded,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = "Live JNI & Kernel Diagnostics",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FilledIconButton(
                onClick = { reload(initial = false) },
                enabled = !isRefreshing && !isInitialLoading,
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh subsystems",
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        // Domain Filter Chips (accessible M3 FilterChip with >= 48dp height)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InfoDomainTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedTab = tab },
                    label = {
                        Text(
                            text = tab.label,
                            fontFamily = GoogleSansRounded,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Foreground Sheet
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            when {
                isInitialLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            XkmLoadingIndicator(accessibilityLabel = "Loading subsystem telemetry")
                            Text(
                                text = "Scanning kernel & hardware subsystems...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                errorMessage != null -> {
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
                                text = "Diagnostics unavailable",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = { reload(initial = true) },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }

                else -> {
                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = { reload(initial = false) },
                        state = pullState,
                        indicator = {
                            XkmPullToRefreshIndicator(
                                state = pullState,
                                isRefreshing = isRefreshing,
                            )
                        },
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        val bottomPadding = LocalShellBottomPadding.current + 24.dp

                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val columns = if (maxWidth >= 680.dp && selectedTab == InfoDomainTab.ALL) 2 else 1

                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columns),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                contentPadding = PaddingValues(top = 16.dp, bottom = bottomPadding),
                            ) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "engine_banner") {
                                    NativeEngineStatusBanner(isLoaded = snapshot.isNativeLoaded)
                                }

                                if (selectedTab == InfoDomainTab.ALL || selectedTab == InfoDomainTab.TELEMETRY) {
                                    item(key = "telemetry") {
                                        TelemetryDomainCard(data = snapshot.telemetry)
                                    }
                                }
                                if (selectedTab == InfoDomainTab.ALL || selectedTab == InfoDomainTab.SYSTEM) {
                                    item(key = "system") {
                                        SystemDomainCard(data = snapshot.system)
                                    }
                                }
                                if (selectedTab == InfoDomainTab.ALL || selectedTab == InfoDomainTab.GPU) {
                                    item(key = "gpu") {
                                        GpuDomainCard(data = snapshot.gpu)
                                    }
                                }
                                if (selectedTab == InfoDomainTab.ALL || selectedTab == InfoDomainTab.DRM) {
                                    item(key = "drm") {
                                        DrmSecurityDomainCard(data = snapshot.drm)
                                    }
                                }
                                if (selectedTab == InfoDomainTab.ALL || selectedTab == InfoDomainTab.SENSORS) {
                                    item(key = "sensors") {
                                        SensorsDomainCard(data = snapshot.sensors)
                                    }
                                }
                                if (selectedTab == InfoDomainTab.ALL || selectedTab == InfoDomainTab.NPU) {
                                    item(key = "npu") {
                                        NpuDomainCard(data = snapshot.npu)
                                    }
                                }
                                if (selectedTab == InfoDomainTab.ALL || selectedTab == InfoDomainTab.MEDIA) {
                                    item(key = "media") {
                                        MediaDomainCard(data = snapshot.media)
                                    }
                                }
                                if (selectedTab == InfoDomainTab.ALL || selectedTab == InfoDomainTab.NETWORK) {
                                    item(key = "network") {
                                        NetworkDomainCard(data = snapshot.network)
                                    }
                                }
                                if (selectedTab == InfoDomainTab.ALL || selectedTab == InfoDomainTab.MODULES) {
                                    item(key = "modules") {
                                        ModulesDomainCard(data = snapshot.modules)
                                    }
                                }
                                if (selectedTab == InfoDomainTab.ALL || selectedTab == InfoDomainTab.FPS) {
                                    item(key = "fps") {
                                        FpsDomainCard(data = snapshot.fps)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NativeEngineStatusBanner(isLoaded: Boolean) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = if (isLoaded) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.errorContainer
        },
    ) {
        val contentColor = if (isLoaded) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onErrorContainer
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = if (isLoaded) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isLoaded) {
                        "Native Engine Connected (libxkm_native.so)"
                    } else {
                        "Native Engine Standby (Fallback mode)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    fontFamily = GoogleSansRounded,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                )
                Text(
                    text = if (isLoaded) {
                        "Direct kernel & hardware subsystem polling active."
                    } else {
                        "Native binary unavailable; displaying Android system fallbacks only."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.85f),
                )
            }
        }
    }
}
