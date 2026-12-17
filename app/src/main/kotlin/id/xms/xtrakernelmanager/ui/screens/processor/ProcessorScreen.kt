package id.xms.xtrakernelmanager.ui.screens.processor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.xms.xtrakernelmanager.domain.device.ProcessorDetailSpec
import id.xms.xtrakernelmanager.domain.native.LiveSpecMappers
import id.xms.xtrakernelmanager.domain.native.TelemetryDomainData
import id.xms.xtrakernelmanager.ui.components.XkmLoadingIndicator
import id.xms.xtrakernelmanager.ui.components.XkmSectionHeading
import id.xms.xtrakernelmanager.ui.screens.processor.components.ClusterDomainCard
import id.xms.xtrakernelmanager.ui.screens.processor.components.CompactCpuCoreCard
import id.xms.xtrakernelmanager.ui.screens.processor.components.HeroSocCard
import id.xms.xtrakernelmanager.ui.screens.processor.components.PrimeCpuCoreCard
import id.xms.xtrakernelmanager.ui.screens.processor.components.resolveClusterDomainList
import id.xms.xtrakernelmanager.ui.theme.GoogleSansRounded
import kotlinx.coroutines.launch

@Composable
fun ProcessorScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialSpec: ProcessorDetailSpec? = null,
) {
    var spec by remember { mutableStateOf(initialSpec) }
    var telemetry by remember { mutableStateOf(TelemetryDomainData()) }
    var isLoading by remember { mutableStateOf(initialSpec == null) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        scope.launch {
            if (spec == null) isLoading = true
            val (loadedSpec, loadedTelemetry) = LiveSpecMappers.loadProcessorDetail()
            spec = loadedSpec
            telemetry = loadedTelemetry
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        if (initialSpec == null) refresh()
    }

    BackHandler(enabled = true) {
        onNavigateBack()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledIconButton(
                onClick = onNavigateBack,
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    modifier = Modifier.size(22.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Processor",
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = GoogleSansRounded,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = "Live SoC & Cluster Telemetry",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            FilledIconButton(
                onClick = { refresh() },
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh processor telemetry",
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            val currentSpec = spec
            if (isLoading || currentSpec == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    XkmLoadingIndicator(accessibilityLabel = "Loading processor telemetry")
                }
            } else {
                val clusterDomains = remember(currentSpec, telemetry) {
                    resolveClusterDomainList(currentSpec, telemetry)
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = WindowInsets.navigationBars.asPaddingValues().let { navInsets ->
                        PaddingValues(
                            top = 16.dp,
                            bottom = 32.dp + navInsets.calculateBottomPadding(),
                        )
                    },
                ) {
                    item(key = "hero_soc_card") {
                        HeroSocCard(
                            spec = currentSpec,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    val littleCluster = currentSpec.clusters.getOrNull(2)
                    val bigCluster = currentSpec.clusters.getOrNull(1)
                    if (littleCluster != null || bigCluster != null) {
                        item(key = "little_and_big_cores_row") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (littleCluster != null) {
                                    CompactCpuCoreCard(
                                        cluster = littleCluster,
                                        pillText = "LITTLE",
                                        accentColor = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (bigCluster != null) {
                                    CompactCpuCoreCard(
                                        cluster = bigCluster,
                                        pillText = "BIG",
                                        accentColor = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    currentSpec.clusters.firstOrNull()?.let { primeCluster ->
                        item(key = "prime_core_card") {
                            PrimeCpuCoreCard(
                                cluster = primeCluster,
                                accentColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    if (clusterDomains.isNotEmpty()) {
                        item(key = "cluster_dynamics_section_header") {
                            XkmSectionHeading(
                                title = "Cluster Dynamics",
                                subtitle = "Governor curve, scaling utilization, and thermal envelope per domain.",
                            )
                        }

                        itemsIndexed(
                            items = clusterDomains,
                            key = { _, domain -> domain.id },
                        ) { idx, domain ->
                            val accent = when (idx) {
                                0 -> MaterialTheme.colorScheme.primary
                                1 -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.tertiary
                            }
                            ClusterDomainCard(
                                domain = domain,
                                accentColor = accent,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}
