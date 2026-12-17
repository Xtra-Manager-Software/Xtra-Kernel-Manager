package id.xms.xtrakernelmanager.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.xms.xtrakernelmanager.ui.theme.rememberReducedMotion

/**
 * Material 3 Expressive loading indicator modeled on Auriya's Puffy shape spinner.
 * Respects platform reduced-motion settings.
 */
@Composable
fun XkmLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    indicatorColor: Color = MaterialTheme.colorScheme.primary,
    elevation: Dp = 4.dp,
    isDynamicRotation: Boolean = true,
    manualRotationProvider: (() -> Float)? = null,
    accessibilityLabel: String = "Loading",
) {
    val reducedMotion = rememberReducedMotion()
    val indicatorSize = size * 0.6f

    val dynamicRotationState: State<Float>?
    val dynamicScaleState: State<Float>?
    if (isDynamicRotation && !reducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "xkmLoadingRotation")
        dynamicRotationState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(3000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "rotation",
        )
        dynamicScaleState = infiniteTransition.animateFloat(
            initialValue = 0.92f,
            targetValue = 1.08f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "scale",
        )
    } else {
        dynamicRotationState = null
        dynamicScaleState = null
    }

    Surface(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = accessibilityLabel },
        shape = CircleShape,
        color = containerColor,
        shadowElevation = elevation,
        tonalElevation = 4.dp,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(indicatorSize)
                    .graphicsLayer {
                        rotationZ = when {
                            isDynamicRotation -> dynamicRotationState?.value ?: 0f
                            else -> manualRotationProvider?.invoke() ?: 0f
                        }
                        val s = if (isDynamicRotation) (dynamicScaleState?.value ?: 1f) else 1f
                        scaleX = s
                        scaleY = s
                        clip = true
                        shape = XkmMaterialShapes.Puffy
                    }
                    .background(indicatorColor),
            )
        }
    }
}

@Composable
fun BoxScope.XkmPullToRefreshIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    indicatorColor: Color = MaterialTheme.colorScheme.primary,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var hasHapticFired by remember { mutableStateOf(false) }

    val isThresholdReached by remember(state) {
        derivedStateOf { state.distanceFraction >= 1f }
    }
    val isVisible by remember(state, isRefreshing) {
        derivedStateOf { isRefreshing || state.distanceFraction > 0.05f }
    }

    LaunchedEffect(isThresholdReached, isRefreshing) {
        when {
            isThresholdReached && !hasHapticFired && !isRefreshing -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                hasHapticFired = true
            }
            !isThresholdReached -> {
                hasHapticFired = false
            }
        }
    }

    if (!isVisible) return

    val activeTopPx = with(density) { 16.dp.toPx() }
    val minTopPx = with(density) { 12.dp.toPx() }
    val maxTopPx = with(density) { 28.dp.toPx() }
    val pullTopRangePx = with(density) { 16.dp.toPx() }
    val holdTopPx = remember { Animatable(minTopPx) }

    LaunchedEffect(isRefreshing, activeTopPx, minTopPx) {
        holdTopPx.animateTo(
            targetValue = if (isRefreshing) activeTopPx else minTopPx,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        )
    }

    Box(
        modifier = modifier
            .align(Alignment.TopCenter)
            .graphicsLayer {
                val rawProgress = state.distanceFraction
                translationY = if (isRefreshing) {
                    holdTopPx.value
                } else {
                    (minTopPx + pullTopRangePx * rawProgress).coerceIn(minTopPx, maxTopPx)
                }
                val scale = if (isRefreshing) 1f else (rawProgress / 0.85f).coerceIn(0.2f, 1f)
                scaleX = scale
                scaleY = scale
                alpha = if (isRefreshing) 1f else (rawProgress / 0.35f).coerceIn(0f, 1f)
            },
    ) {
        XkmLoadingIndicator(
            size = 44.dp,
            containerColor = containerColor,
            indicatorColor = indicatorColor,
            elevation = 6.dp,
            isDynamicRotation = isRefreshing,
            manualRotationProvider = { state.distanceFraction * 270f },
            accessibilityLabel = if (isRefreshing) "Refreshing data" else "Pull to refresh",
        )
    }
}
