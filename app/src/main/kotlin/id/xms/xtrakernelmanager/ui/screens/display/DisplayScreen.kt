package id.xms.xtrakernelmanager.ui.screens.display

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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import id.xms.xtrakernelmanager.domain.device.DisplayDetailSpec
import id.xms.xtrakernelmanager.domain.native.LiveSpecMappers
import id.xms.xtrakernelmanager.ui.components.ExpressiveInfoCard
import id.xms.xtrakernelmanager.ui.components.ExpressiveSectionHeader
import id.xms.xtrakernelmanager.ui.components.XkmLoadingIndicator
import id.xms.xtrakernelmanager.ui.screens.display.components.DisplayMetricTile
import id.xms.xtrakernelmanager.ui.screens.display.components.DisplayModesDialog
import id.xms.xtrakernelmanager.ui.screens.display.components.HeroPanelCard
import id.xms.xtrakernelmanager.ui.theme.GoogleSansRounded

@Composable
fun DisplayScreen(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialSpec: DisplayDetailSpec? = null,
) {
    BackHandler(enabled = true) {
        onNavigateBack()
    }

    val context = LocalContext.current.applicationContext
    var spec by remember { mutableStateOf(initialSpec) }
    var showModesDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (initialSpec == null) {
            spec = LiveSpecMappers.loadDisplayDetail(context)
        }
    }

    val listState = rememberLazyListState()
    val headerCollapseProgress by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                1f
            } else {
                (listState.firstVisibleItemScrollOffset / 140f).coerceIn(0f, 1f)
            }
        }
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
                .padding(
                    start = 16.dp,
                    end = 20.dp,
                    top = lerp(14.dp, 6.dp, headerCollapseProgress),
                    bottom = lerp(14.dp, 6.dp, headerCollapseProgress),
                ),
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

            Column {
                Text(
                    text = "Display",
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = GoogleSansRounded,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .semantics { heading() }
                        .graphicsLayer {
                            scaleX = 1f - 0.12f * headerCollapseProgress
                            scaleY = 1f - 0.12f * headerCollapseProgress
                            transformOrigin = TransformOrigin(pivotFractionX = 0f, pivotFractionY = 0.5f)
                        },
                )
                Box(
                    modifier = Modifier
                        .height(lerp(20.dp, 0.dp, headerCollapseProgress))
                        .clipToBounds(),
                ) {
                    Text(
                        text = "Panel & Graphics",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer {
                            alpha = 1f - headerCollapseProgress
                        },
                    )
                }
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
            if (currentSpec == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    XkmLoadingIndicator(accessibilityLabel = "Loading display panel capabilities")
                }
            } else {
                LazyColumn(
                    state = listState,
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
                    item(key = "hero_panel_card") {
                        HeroPanelCard(
                            spec = currentSpec,
                            collapseProgress = headerCollapseProgress,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    item(key = "metric_tiles_row_one") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DisplayMetricTile(
                                label = "Refresh Rate",
                                value = currentSpec.activeRefreshRateText,
                                subtext = if (currentSpec.modes.isNotEmpty()) {
                                    "Tap for ${currentSpec.modes.size} modes"
                                } else {
                                    "Active panel rate"
                                },
                                accentColor = MaterialTheme.colorScheme.primary,
                                onClick = if (currentSpec.modes.isNotEmpty()) {
                                    { showModesDialog = true }
                                } else {
                                    null
                                },
                                modifier = Modifier.weight(1f),
                            )
                            DisplayMetricTile(
                                label = "Pixel Density",
                                value = currentSpec.ppiText,
                                subtext = currentSpec.densityDpiText,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item(key = "metric_tiles_row_two") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DisplayMetricTile(
                                label = "GPU",
                                value = currentSpec.gpuModelText,
                                subtext = "Graphics processor",
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f),
                            )
                            DisplayMetricTile(
                                label = "NPU",
                                value = currentSpec.npuModelText,
                                subtext = "AI accelerator",
                                accentColor = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item(key = "color_section_header") {
                        ExpressiveSectionHeader(
                            title = "Color & HDR",
                            subtitle = "Colorimetry and dynamic range capabilities.",
                        )
                    }

                    item(key = "color_rows") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ExpressiveInfoCard(
                                title = "HDR Capabilities",
                                subtitle = currentSpec.hdrTypes.joinToString(", "),
                                icon = Icons.Rounded.HdrOn,
                            )
                            ExpressiveInfoCard(
                                title = "Wide Color Gamut",
                                value = currentSpec.wideColorGamutText,
                                icon = Icons.Rounded.Palette,
                            )
                            ExpressiveInfoCard(
                                title = "Color Depth",
                                value = currentSpec.colorDepthText,
                                icon = Icons.Rounded.Contrast,
                            )
                        }
                    }

                    item(key = "panel_section_header") {
                        ExpressiveSectionHeader(
                            title = "Panel & Link",
                            subtitle = "Physical panel identity and display pipeline state.",
                        )
                    }

                    item(key = "panel_rows") {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ExpressiveInfoCard(
                                title = "Panel Class",
                                value = currentSpec.panelTechnology,
                                icon = Icons.Rounded.Smartphone,
                            )
                            ExpressiveInfoCard(
                                title = "Display Connector",
                                subtitle = currentSpec.connectorText,
                                value = currentSpec.connectionStatus,
                                icon = Icons.Rounded.Cable,
                            )
                            ExpressiveInfoCard(
                                title = "Screen Size",
                                subtitle = currentSpec.physicalSizeText,
                                icon = Icons.Rounded.Straighten,
                            )
                        }
                    }
                }
            }
        }
    }

    val currentSpec = spec
    if (showModesDialog && currentSpec != null) {
        DisplayModesDialog(
            modes = currentSpec.modes,
            onDismiss = { showModesDialog = false },
        )
    }
}
