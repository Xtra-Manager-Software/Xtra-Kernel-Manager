package id.xms.xtrakernelmanager.ui.screens.home.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import id.xms.xtrakernelmanager.ui.components.DeviceSilhouette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

internal enum class MascotPhase {
    Gaming,
    Flying,
    Greeting,
    Falling,
    Impact,
    Rebound,
    Landed,
    Returning,
}

private enum class MascotPose {
    Mini,
    Hello,
    Fly,
    Fall,
    Land,
}

internal class DisplayMascotState {
    var phase by mutableStateOf(MascotPhase.Gaming)
    var messageIndex by mutableIntStateOf(0)
}

@Composable
internal fun rememberDisplayMascotState(): DisplayMascotState {
    val state = remember { DisplayMascotState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(state, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                state.phase = MascotPhase.Gaming
                delay(GAMING_MS)
                state.phase = MascotPhase.Flying
                delay(FLYING_MS)
                state.phase = MascotPhase.Greeting
                delay(HOVERING_MS)
                state.phase = MascotPhase.Falling
                delay(FALLING_MS)
                state.phase = MascotPhase.Impact
                delay(IMPACT_MS)
                state.phase = MascotPhase.Rebound
                delay(REBOUND_MS)
                state.phase = MascotPhase.Landed
                delay(LANDED_MS)
                state.phase = MascotPhase.Returning
                delay(RETURNING_MS)
                state.messageIndex = (state.messageIndex + 1) % MASCOT_MESSAGES.size
            }
        }
    }

    return state
}

/**
 * A small living scene for the display mockup. The mascot plays a game inside
 * the phone, flies above its top edge, then lands with a small impact before
 * dropping back into the game.
 */
@Composable
internal fun AnimatedDisplayMockup(
    modifier: Modifier = Modifier,
    state: DisplayMascotState = rememberDisplayMascotState(),
) {
    val phase = state.phase

    val transition = updateTransition(targetState = phase, label = "display mascot")

    val mascotX by transition.animateDp(
        transitionSpec = {
            spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "mascot x",
    ) { current ->
        when (current) {
            MascotPhase.Gaming -> 13.dp
            MascotPhase.Flying -> 13.dp
            MascotPhase.Greeting -> 13.dp
            MascotPhase.Falling -> 13.dp
            MascotPhase.Impact -> 13.dp
            MascotPhase.Rebound -> 13.dp
            MascotPhase.Landed -> 13.dp
            MascotPhase.Returning -> 13.dp
        }
    }
    val mascotY by transition.animateDp(
        transitionSpec = {
            when (targetState) {
                MascotPhase.Flying -> tween(
                    durationMillis = FLYING_MS.toInt(),
                    easing = FastOutSlowInEasing,
                )

                MascotPhase.Falling -> tween(
                    durationMillis = FALLING_MS.toInt(),
                    easing = FastOutLinearInEasing,
                )

                MascotPhase.Impact -> tween(
                    durationMillis = IMPACT_MS.toInt(),
                    easing = FastOutSlowInEasing,
                )

                MascotPhase.Rebound -> tween(
                    durationMillis = REBOUND_MS.toInt(),
                    easing = FastOutSlowInEasing,
                )

                MascotPhase.Landed -> spring(
                    dampingRatio = 0.8f,
                    stiffness = Spring.StiffnessMedium,
                )

                MascotPhase.Returning -> tween(
                    durationMillis = RETURNING_MS.toInt(),
                    easing = FastOutSlowInEasing,
                )

                else -> tween(
                    durationMillis = 220,
                    easing = FastOutSlowInEasing,
                )
            }
        },
        label = "mascot y",
    ) { current ->
        when (current) {
            MascotPhase.Gaming -> 78.dp
            MascotPhase.Flying -> (-18).dp
            MascotPhase.Greeting -> (-18).dp
            MascotPhase.Falling -> 88.dp
            MascotPhase.Impact -> 84.dp
            MascotPhase.Rebound -> 76.dp
            MascotPhase.Landed -> 88.dp
            MascotPhase.Returning -> 78.dp
        }
    }
    val mascotAlpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = 220) },
        label = "mascot alpha",
    ) { current ->
        if (current == MascotPhase.Gaming) 0f else 1f
    }
    val mascotScale by transition.animateFloat(
        transitionSpec = {
            spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "mascot scale",
    ) { current ->
        when (current) {
            MascotPhase.Gaming -> 0.8f
            MascotPhase.Flying -> 0.96f
            MascotPhase.Greeting -> 1f
            MascotPhase.Falling -> 0.9f
            MascotPhase.Impact -> 0.76f
            MascotPhase.Rebound -> 0.92f
            MascotPhase.Landed -> 0.84f
            MascotPhase.Returning -> 0.8f
        }
    }
    val mascotRotation by transition.animateFloat(
        transitionSpec = {
            spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "mascot rotation",
    ) { current ->
        when (current) {
            MascotPhase.Gaming -> 0f
            MascotPhase.Flying -> -12f
            MascotPhase.Greeting -> 0f
            MascotPhase.Falling -> 20f
            MascotPhase.Impact -> 0f
            MascotPhase.Rebound -> -7f
            MascotPhase.Landed -> 0f
            MascotPhase.Returning -> 0f
        }
    }
    val gameAlpha by animateFloatAsState(
        targetValue = if (phase == MascotPhase.Gaming || phase == MascotPhase.Returning) 1f else 0f,
        animationSpec = tween(durationMillis = RETURNING_MS.toInt()),
        label = "game screen alpha",
    )

    val pose = when (phase) {
        MascotPhase.Greeting -> MascotPose.Hello
        MascotPhase.Flying -> MascotPose.Fly
        MascotPhase.Falling -> MascotPose.Fall
        MascotPhase.Impact,
        MascotPhase.Rebound,
        MascotPhase.Landed,
        -> MascotPose.Land

        else -> MascotPose.Mini
    }
    val impact by rememberDisplayImpact(state)
    val landingShadowAlpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = 120) },
        label = "mascot landing shadow",
    ) { current ->
        when (current) {
            MascotPhase.Impact -> 0.9f
            MascotPhase.Rebound -> 0.55f
            MascotPhase.Landed -> 0.75f
            else -> 0f
        }
    }
    val messageAlpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = 260) },
        label = "mascot message",
    ) { current ->
        when (current) {
            MascotPhase.Greeting,
            MascotPhase.Falling,
            -> 1f

            else -> 0f
        }
    }

    Box(
        modifier = modifier.requiredSize(width = 66.dp, height = 128.dp),
    ) {
        DeviceSilhouette(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .graphicsLayer {
                    translationX = (-impact * 1.4f).dp.toPx()
                    translationY = (impact * 1.1f).dp.toPx()
                    rotationZ = -impact * 1.5f
                    transformOrigin = TransformOrigin(0.5f, 0.9f)
                },
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
            screenColor = Color(0xFF152238),
            showWallpaper = true,
            fullBody = true,
            phoneWidth = 66.dp,
            phoneHeight = 128.dp,
            cornerRadius = 14.dp,
        ) {
            DisplayMockupScreen(
                message = MASCOT_MESSAGES[state.messageIndex],
                messageAlpha = messageAlpha,
                gameAlpha = gameAlpha,
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .width(66.dp)
                .height(128.dp)
                .zIndex(4f),
        ) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = (-2).dp)
                    .size(width = 28.dp, height = 6.dp)
                    .graphicsLayer {
                        alpha = landingShadowAlpha
                        scaleX = 0.75f + landingShadowAlpha * 0.35f
                    }
                    .zIndex(3f),
            ) {
                drawOval(
                    color = Color(0xB0000000),
                    size = Size(size.width, size.height),
                )
            }

            if (mascotAlpha > 0.01f) {
                AndroidMascot(
                    pose = pose,
                    modifier = Modifier
                        .offset(x = mascotX, y = mascotY)
                        .size(40.dp)
                        .graphicsLayer {
                            alpha = mascotAlpha
                            scaleX = mascotScale
                            scaleY = mascotScale
                            rotationZ = mascotRotation
                        },
                )
            }
        }

    }
}

@Composable
internal fun rememberDisplayImpact(state: DisplayMascotState) = animateFloatAsState(
    targetValue = when (state.phase) {
        MascotPhase.Impact -> 1f
        MascotPhase.Rebound -> -0.4f
        else -> 0f
    },
    animationSpec = tween(
        durationMillis = when (state.phase) {
            MascotPhase.Impact -> 80
            MascotPhase.Rebound -> 90
            MascotPhase.Landed -> 170
            else -> 140
        },
    ),
    label = "device landing impact",
)

@Composable
private fun DisplayMockupScreen(
    message: String,
    messageAlpha: Float,
    gameAlpha: Float,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        HomeScreenScene(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 1f - gameAlpha },
        )

        if (gameAlpha > 0.01f) {
            GameScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = gameAlpha * GAME_SCENE_OPACITY },
            )
        }

        if (messageAlpha > 0.01f) {
            PhoneMessageBubble(
                text = message,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 34.dp)
                    .graphicsLayer { alpha = messageAlpha }
                    .zIndex(2f),
            )
        }
    }
}

@Composable
private fun PhoneMessageBubble(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.width(58.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.96f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(9.dp),
        shadowElevation = 2.dp,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
            fontSize = 5.5.sp,
            lineHeight = 6.5.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 3,
        )
    }
}

@Composable
private fun GameScreen(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(
            Brush.verticalGradient(
                colors = listOf(Color(0xFF0E1726), Color(0xFF16263C)),
            ),
        ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val accent = Color(0xFF77D7C8)
            val warm = Color(0xFFFFB45D)
            val enemy = Color(0xFFF05B68)
            val ground = Color(0xFF234A3D)
            val platform = Color(0xFF2B5A4A)

            listOf(
                Offset(0.16f, 0.2f),
                Offset(0.34f, 0.12f),
                Offset(0.58f, 0.18f),
                Offset(0.78f, 0.1f),
                Offset(0.88f, 0.28f),
                Offset(0.24f, 0.34f),
                Offset(0.48f, 0.28f),
            ).forEach { star ->
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f),
                    radius = 0.6.dp.toPx(),
                    center = Offset(size.width * star.x, size.height * star.y),
                )
            }

            drawCircle(
                color = Color(0xFF1B3346),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.1f, size.height * 0.86f),
            )
            drawCircle(
                color = Color(0xFF203B4C),
                radius = size.width * 0.45f,
                center = Offset(size.width * 0.92f, size.height * 0.82f),
            )

            drawRoundRect(
                color = ground,
                topLeft = Offset(0f, size.height * 0.82f),
                size = Size(size.width, size.height * 0.18f),
                cornerRadius = CornerRadius(size.width * 0.04f),
            )
            drawLine(
                color = accent.copy(alpha = 0.8f),
                start = Offset(0f, size.height * 0.82f),
                end = Offset(size.width, size.height * 0.82f),
                strokeWidth = 1.dp.toPx(),
            )

            drawRoundRect(
                color = platform,
                topLeft = Offset(size.width * 0.1f, size.height * 0.63f),
                size = Size(size.width * 0.3f, size.height * 0.045f),
                cornerRadius = CornerRadius(size.width * 0.02f),
            )
            drawRoundRect(
                color = platform,
                topLeft = Offset(size.width * 0.6f, size.height * 0.5f),
                size = Size(size.width * 0.26f, size.height * 0.045f),
                cornerRadius = CornerRadius(size.width * 0.02f),
            )

            drawCircle(
                color = Color(0xFFFFD166),
                radius = size.width * 0.07f,
                center = Offset(size.width * 0.82f, size.height * 0.37f),
            )
            drawCircle(
                color = Color(0xFFE0A93B),
                radius = size.width * 0.032f,
                center = Offset(size.width * 0.82f, size.height * 0.37f),
            )
            drawCircle(
                color = Color(0xFFFFD166),
                radius = size.width * 0.05f,
                center = Offset(size.width * 0.25f, size.height * 0.59f),
            )

            drawCircle(
                color = enemy,
                radius = size.width * 0.065f,
                center = Offset(size.width * 0.68f, size.height * 0.46f),
            )
            drawCircle(
                color = Color.White,
                radius = size.width * 0.012f,
                center = Offset(size.width * 0.66f, size.height * 0.45f),
            )
            drawCircle(
                color = Color.White,
                radius = size.width * 0.012f,
                center = Offset(size.width * 0.7f, size.height * 0.45f),
            )
            drawCircle(
                color = Color(0xFF172018),
                radius = size.width * 0.006f,
                center = Offset(size.width * 0.66f, size.height * 0.45f),
            )
            drawCircle(
                color = Color(0xFF172018),
                radius = size.width * 0.006f,
                center = Offset(size.width * 0.7f, size.height * 0.45f),
            )

            listOf(0.18f, 0.42f, 0.74f, 0.9f).forEach { x ->
                drawLine(
                    color = accent.copy(alpha = 0.5f),
                    start = Offset(size.width * x, size.height * 0.82f),
                    end = Offset(size.width * (x - 0.02f), size.height * 0.78f),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            drawLine(
                color = warm.copy(alpha = 0.45f),
                start = Offset(size.width * 0.62f, size.height * 0.44f),
                end = Offset(size.width * 0.74f, size.height * 0.44f),
                strokeWidth = 0.8.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        Text(
            text = "SCORE 0123",
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 4.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.3.sp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 6.dp, top = 14.dp),
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 20.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .size(width = 18.dp, height = 4.dp),
            ) {
                drawOval(
                    color = Color.Black.copy(alpha = 0.28f),
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width, size.height),
                )
            }

            AndroidMascot(
                pose = MascotPose.Mini,
                modifier = Modifier.size(20.dp),
            )

            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
                    .size(width = 10.dp, height = 4.dp),
            ) {
                drawRoundRect(
                    color = Color(0xFF1B2430),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )
                drawCircle(
                    color = Color(0xFF77D7C8),
                    radius = 0.8.dp.toPx(),
                    center = Offset(size.width * 0.25f, size.height * 0.5f),
                )
                drawCircle(
                    color = Color(0xFFFFB45D),
                    radius = 0.8.dp.toPx(),
                    center = Offset(size.width * 0.75f, size.height * 0.5f),
                )
            }
        }
    }
}

@Composable
private fun HomeScreenScene(
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.18f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.3f),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 14.dp)
                .width(44.dp)
                .background(Color.Black.copy(alpha = 0.22f), RoundedCornerShape(7.dp))
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "12:30",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 11.sp,
            )
            Text(
                text = "MON 29",
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 4.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            repeat(2) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { column ->
                        AppIcon(color = HOME_ICON_COLORS[row * 3 + column])
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 22.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            repeat(3) { index ->
                Box(
                    modifier = Modifier
                        .size(if (index == 0) 3.dp else 2.dp)
                        .background(
                            color = Color.White.copy(alpha = if (index == 0) 0.9f else 0.4f),
                            shape = CircleShape,
                        ),
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .width(46.dp)
                .height(13.dp)
                .background(Color.Black.copy(alpha = 0.28f), RoundedCornerShape(7.dp))
                .padding(horizontal = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HOME_DOCK_COLORS.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(color, RoundedCornerShape(1.5.dp)),
                )
            }
        }
    }
}

@Composable
private fun AppIcon(
    color: Color,
) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .background(Color.White.copy(alpha = 0.84f), RoundedCornerShape(3.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(4.dp)
                .background(color, RoundedCornerShape(1.5.dp)),
        )
    }
}

@Composable
private fun AndroidMascot(
    pose: MascotPose,
    modifier: Modifier = Modifier,
) {
    val wave = if (pose == MascotPose.Hello) {
        val wavingTransition = rememberInfiniteTransition(label = "android hello")
        val value by wavingTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(480),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "android hand wave",
        )
        value
    } else {
        0f
    }

    Canvas(modifier = modifier) {
        drawAndroidMascot(pose = pose, wave = wave)
    }
}

private fun DrawScope.drawAndroidMascot(
    pose: MascotPose,
    wave: Float,
) {
    val green = Color(0xFFA4C639)
    val darkGreen = Color(0xFF708E28)
    val cape = Color(0xFFF05B68)
    val blue = Color(0xFF3D5A9A)
    val yellow = Color(0xFFFFD166)
    val black = Color(0xFF172018)
    val w = size.width
    val h = size.height
    val stroke = (w * 0.085f).coerceAtLeast(1.5f)

    if (pose == MascotPose.Fly || pose == MascotPose.Fall || pose == MascotPose.Land) {
        val capePath = Path().apply {
            moveTo(w * 0.28f, h * 0.34f)
            lineTo(w * 0.03f, h * 0.91f)
            lineTo(w * 0.48f, h * 0.76f)
            close()
        }
        drawPath(capePath, color = cape)
    }

    val leftHand = when (pose) {
        MascotPose.Fly -> Offset(w * 0.02f, h * 0.28f)
        MascotPose.Fall -> Offset(w * 0.02f, h * 0.2f)
        MascotPose.Land -> Offset(w * 0.08f, h * 0.66f)
        MascotPose.Hello,
        MascotPose.Mini,
        -> Offset(w * 0.06f, h * 0.67f)
    }
    val rightHand = Offset(
        x = when (pose) {
            MascotPose.Fly,
            MascotPose.Fall,
            -> w * 0.98f

            MascotPose.Land -> w * 0.92f
            MascotPose.Hello,
            MascotPose.Mini,
            -> w * 0.86f
        },
        y = when (pose) {
            MascotPose.Fly -> h * 0.28f
            MascotPose.Fall -> h * 0.2f
            MascotPose.Land -> h * 0.66f
            MascotPose.Hello -> h * (0.22f + wave * 0.07f)
            MascotPose.Mini -> h * 0.67f
        },
    )
    val armStartY = if (pose == MascotPose.Fly || pose == MascotPose.Fall) h * 0.44f else h * 0.48f

    drawLine(
        color = green,
        start = Offset(w * 0.25f, armStartY),
        end = leftHand,
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = green,
        start = Offset(w * 0.75f, armStartY),
        end = rightHand,
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
    drawCircle(green, radius = stroke * 0.6f, center = leftHand)
    drawCircle(green, radius = stroke * 0.6f, center = rightHand)

    drawRoundRect(
        color = blue,
        topLeft = Offset(w * 0.28f, h * 0.38f),
        size = Size(w * 0.44f, h * 0.38f),
        cornerRadius = CornerRadius(w * 0.1f),
    )
    drawRoundRect(
        color = green,
        topLeft = Offset(w * 0.24f, h * 0.11f),
        size = Size(w * 0.52f, h * 0.34f),
        cornerRadius = CornerRadius(w * 0.16f),
    )

    drawLine(
        color = green,
        start = Offset(w * 0.37f, h * 0.12f),
        end = Offset(w * 0.26f, h * 0.01f),
        strokeWidth = stroke * 0.55f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = green,
        start = Offset(w * 0.63f, h * 0.12f),
        end = Offset(w * 0.74f, h * 0.01f),
        strokeWidth = stroke * 0.55f,
        cap = StrokeCap.Round,
    )
    drawCircle(green, radius = stroke * 0.35f, center = Offset(w * 0.26f, h * 0.01f))
    drawCircle(green, radius = stroke * 0.35f, center = Offset(w * 0.74f, h * 0.01f))
    drawCircle(black, radius = stroke * 0.38f, center = Offset(w * 0.4f, h * 0.25f))
    drawCircle(black, radius = stroke * 0.38f, center = Offset(w * 0.6f, h * 0.25f))

    if (pose == MascotPose.Fly || pose == MascotPose.Land) {
        val emblem = Path().apply {
            moveTo(w * 0.5f, h * 0.45f)
            lineTo(w * 0.62f, h * 0.52f)
            lineTo(w * 0.5f, h * 0.63f)
            lineTo(w * 0.38f, h * 0.52f)
            close()
        }
        drawPath(emblem, color = yellow)
        drawLine(
            color = darkGreen,
            start = Offset(w * 0.45f, h * 0.52f),
            end = Offset(w * 0.55f, h * 0.57f),
            strokeWidth = stroke * 0.35f,
            cap = StrokeCap.Round,
        )
    }

    drawLine(
        color = green,
        start = Offset(w * 0.39f, h * 0.74f),
        end = Offset(w * 0.34f, h * 0.96f),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = green,
        start = Offset(w * 0.61f, h * 0.74f),
        end = Offset(w * 0.66f, h * 0.96f),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
}

private val HOME_ICON_COLORS = listOf(
    Color(0xFF77D7C8),
    Color(0xFFFFB45D),
    Color(0xFF9B8CFF),
    Color(0xFFF05B68),
    Color(0xFF6FC3FF),
    Color(0xFFB8E986),
)

private val HOME_DOCK_COLORS = listOf(
    Color(0xFF77D7C8),
    Color(0xFFFFB45D),
    Color(0xFF9B8CFF),
)

private val MASCOT_MESSAGES = listOf(
    "What are we tuning today?",
    "Ready for a kernel boost?",
    "Hello from your display!",
    "Want to optimize performance?",
)

private const val GAMING_MS = 8_000L
private const val FLYING_MS = 850L
private const val HOVERING_MS = 2_200L
private const val FALLING_MS = 950L
private const val IMPACT_MS = 110L
private const val REBOUND_MS = 180L
private const val LANDED_MS = 900L
private const val RETURNING_MS = 520L
private const val GAME_SCENE_OPACITY = 0.84f
