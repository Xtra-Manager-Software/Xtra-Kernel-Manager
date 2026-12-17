package id.xms.xtrakernelmanager.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import id.xms.xtrakernelmanager.ui.components.LocalShellBottomPadding
import id.xms.xtrakernelmanager.ui.components.XkmShortNavigationBar
import id.xms.xtrakernelmanager.ui.components.XkmWideNavigationRail
import id.xms.xtrakernelmanager.ui.screens.about.AboutScreen
import id.xms.xtrakernelmanager.ui.screens.display.DisplayScreen
import id.xms.xtrakernelmanager.ui.screens.home.HomeScreen
import id.xms.xtrakernelmanager.ui.screens.info.InfoScreen
import id.xms.xtrakernelmanager.ui.screens.processor.ProcessorScreen
import id.xms.xtrakernelmanager.ui.screens.settings.SettingsScreen
import id.xms.xtrakernelmanager.ui.screens.setup.SetupScreen
import id.xms.xtrakernelmanager.ui.screens.tuning.TuningScreen
import id.xms.xtrakernelmanager.ui.theme.XkmSettingsStore
import id.xms.xtrakernelmanager.ui.theme.XkmTokens
import id.xms.xtrakernelmanager.ui.theme.XtraKernelManagerTheme
import id.xms.xtrakernelmanager.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch

/**
 * Main application UI host for XKM.
 * Adapts primary navigation between M3 Expressive ShortNavigationBar on compact
 * screens and WideNavigationRail on medium/expanded widths.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun XkmApp() {
    val context = LocalContext.current
    val settings = remember { XkmSettingsStore.fromContext(context) }
    var currentScreen by rememberSaveable {
        mutableStateOf(if (settings.setupCompleted) "home" else "setup")
    }

    var playHomeIntro by rememberSaveable { mutableStateOf(false) }
    var homeIntroDone by rememberSaveable { mutableStateOf(true) }
    var previousScreen by rememberSaveable { mutableStateOf("home") }

    val mainTabs = remember { listOf("home", "tuning", "info", "about") }
    val showNavChrome = currentScreen in mainTabs
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val railState = rememberWideNavigationRailState()

      BackHandler(enabled = currentScreen != "home") {
          currentScreen = when {
              currentScreen in mainTabs -> "home"
              currentScreen.startsWith("cpu-cluster-") -> "cpu"
               currentScreen in setOf("cpu", "gpu", "memory", "display-tuning", "power") -> "tuning"
              else -> previousScreen
          }
    }

    XtraKernelManagerTheme(themeMode = settings.themeMode) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 600.dp

                val screenHost: @Composable () -> Unit = {
                    SharedTransitionLayout {
                        CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                            AnimatedContent(
                                targetState = currentScreen,
                                transitionSpec = {
                                    fadeIn(
                                        XkmTokens.motion.defaultEffectsSpec(reducedMotion),
                                    ) togetherWith fadeOut(
                                        XkmTokens.motion.fastEffectsSpec(reducedMotion),
                                    )
                                },
                                label = "ScreenTransition",
                            ) { screen ->
                                CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
                                    when (screen) {
                                        "setup" -> SetupScreen(
                                            themeMode = settings.themeMode,
                                            onThemeModeChanged = { settings.updateThemeMode(it) },
                                            onFinished = {
                                                settings.markSetupCompleted()
                                                playHomeIntro = true
                                                homeIntroDone = false
                                                currentScreen = "home"
                                            },
                                        )
                                        "settings" -> SettingsScreen(
                                            settings = settings,
                                            onNavigateBack = { currentScreen = previousScreen },
                                        )
                                        "processor" -> ProcessorScreen(
                                            onNavigateBack = { currentScreen = previousScreen },
                                        )
                                        "display" -> DisplayScreen(
                                            onNavigateBack = { currentScreen = previousScreen },
                                        )
                                        "tuning", "cpu", "gpu", "memory", "display-tuning", "power" -> TuningScreen(
                                            route = screen,
                                            onNavigate = { currentScreen = it },
                                            onNavigateBack = {
                                                currentScreen = if (currentScreen == "tuning") "home" else "tuning"
                                            },
                                        )
                                        "info" -> InfoScreen(
                                            onNavigateToProcessor = {
                                                previousScreen = "info"
                                                currentScreen = "processor"
                                            },
                                        )
                                        "about" -> AboutScreen()
                                        else -> if (screen.startsWith("cpu-cluster-")) {
                                            TuningScreen(
                                                route = screen,
                                                onNavigate = { currentScreen = it },
                                                onNavigateBack = { currentScreen = "cpu" },
                                            )
                                        } else HomeScreen(
                                            themeMode = settings.themeMode,
                                            onThemeModeChanged = { settings.updateThemeMode(it) },
                                            isVisible = currentScreen == "home",
                                            playIntro = playHomeIntro,
                                            onIntroFinished = {
                                                playHomeIntro = false
                                                homeIntroDone = true
                                            },
                                            onNavigateToSetup = {
                                                previousScreen = "home"
                                                currentScreen = "setup"
                                            },
                                            onNavigateToSettings = {
                                                previousScreen = "home"
                                                currentScreen = "settings"
                                            },
                                            onNavigateToProcessor = {
                                                previousScreen = "home"
                                                currentScreen = "processor"
                                            },
                                            onNavigateToDisplay = {
                                                previousScreen = "home"
                                                currentScreen = "display"
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (useNavigationRail) {
                    val navInsetsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (showNavChrome) {
                            XkmWideNavigationRail(
                                currentRoute = currentScreen,
                                onSelectRoute = { route -> currentScreen = route },
                                railState = railState,
                                onToggleExpand = { scope.launch { railState.toggle() } },
                                modifier = Modifier.fillMaxHeight(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        ) {
                            CompositionLocalProvider(LocalShellBottomPadding provides navInsetsBottom) {
                                screenHost()
                            }
                        }
                    }
                } else {
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (showNavChrome) {
                                AnimatedVisibility(
                                    visible = !playHomeIntro || homeIntroDone,
                                    enter = fadeIn(XkmTokens.motion.defaultEffectsSpec(reducedMotion)) +
                                        slideInVertically(
                                            animationSpec = XkmTokens.motion.defaultSpatialSpec(reducedMotion),
                                        ) { it / 2 },
                                    exit = fadeOut(XkmTokens.motion.fastEffectsSpec(reducedMotion)) +
                                        slideOutVertically(
                                            animationSpec = XkmTokens.motion.fastSpatialSpec(reducedMotion),
                                        ) { it / 2 },
                                ) {
                                    XkmShortNavigationBar(
                                        currentRoute = currentScreen,
                                        onSelectRoute = { route -> currentScreen = route },
                                    )
                                }
                            }
                        },
                    ) { innerPadding ->
                        CompositionLocalProvider(
                            LocalShellBottomPadding provides innerPadding.calculateBottomPadding(),
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                screenHost()
                            }
                        }
                    }
                }
            }
        }
    }
}
