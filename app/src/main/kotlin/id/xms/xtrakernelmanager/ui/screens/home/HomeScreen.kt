package id.xms.xtrakernelmanager.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import id.xms.xtrakernelmanager.ui.components.IntroAppear
import id.xms.xtrakernelmanager.ui.components.LocalShellBottomPadding
import id.xms.xtrakernelmanager.ui.screens.home.components.AndroidVersionCard
import id.xms.xtrakernelmanager.ui.screens.home.components.BatteryCard
import id.xms.xtrakernelmanager.ui.screens.home.components.DisplayCard
import id.xms.xtrakernelmanager.ui.screens.home.components.HeroDeviceCard
import id.xms.xtrakernelmanager.ui.screens.home.components.ProcessorCard
import id.xms.xtrakernelmanager.ui.theme.GoogleSansRounded
import id.xms.xtrakernelmanager.ui.theme.ThemeMode
import kotlinx.coroutines.delay

private const val LAST_INTRO_INDEX = 6
private const val HOME_REFRESH_INTERVAL_MS = 5_000L

@Composable
fun HomeScreen(
    themeMode: ThemeMode,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onNavigateToSetup: () -> Unit,
    onNavigateToSettings: () -> Unit = onNavigateToSetup,
    onNavigateToProcessor: () -> Unit = {},
    onNavigateToDisplay: () -> Unit = {},
    playIntro: Boolean = false,
    onIntroFinished: () -> Unit = {},
    isVisible: Boolean = true,
) {
    val homeViewModel: HomeViewModel = viewModel()
    val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(isVisible, lifecycleOwner) {
        if (isVisible) {
            lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                homeViewModel.refresh()
                while (true) {
                    delay(HOME_REFRESH_INTERVAL_MS)
                    homeViewModel.refresh()
                }
            }
        }
    }

    LaunchedEffect(playIntro) {
        if (playIntro) {
            delay(LAST_INTRO_INDEX * 110L + 700L)
            onIntroFinished()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IntroAppear(index = 0, enabled = playIntro) {
                Text(
                    text = "Xtra Kernel Manager",
                    style = MaterialTheme.typography.headlineMedium,
                    fontFamily = GoogleSansRounded,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
            }

            IntroAppear(index = 1, enabled = playIntro) {
                FilledIconButton(
                    onClick = onNavigateToSettings,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        modifier = Modifier.size(22.dp),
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
            val bottomPadding = LocalShellBottomPadding.current + 24.dp

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 680.dp

                LazyVerticalGrid(
                    columns = if (isWide) GridCells.Fixed(2) else GridCells.Fixed(1),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = bottomPadding),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "hero_device") {
                        IntroAppear(index = 2, enabled = playIntro) {
                            HeroDeviceCard(info = homeUiState.snapshot.device)
                        }
                    }

                    item(key = "processor_card") {
                        IntroAppear(index = 3, enabled = playIntro) {
                            ProcessorCard(
                                info = homeUiState.snapshot.processor,
                                onClick = onNavigateToProcessor,
                            )
                        }
                    }

                    item(key = "display_card") {
                        IntroAppear(index = 4, enabled = playIntro) {
                            DisplayCard(
                                info = homeUiState.snapshot.display,
                                onClick = onNavigateToDisplay,
                            )
                        }
                    }

                    item(key = "os_card") {
                        IntroAppear(index = 5, enabled = playIntro) {
                            AndroidVersionCard(info = homeUiState.snapshot.operatingSystem)
                        }
                    }

                    item(key = "battery_card") {
                        IntroAppear(index = 6, enabled = playIntro) {
                            BatteryCard(info = homeUiState.snapshot.battery)
                        }
                    }
                }
            }
        }
    }
}
