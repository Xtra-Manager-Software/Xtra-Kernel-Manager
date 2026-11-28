package id.xms.xtrakernelmanager.ui.screens.home.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import id.xms.xtrakernelmanager.ui.components.DeviceSilhouette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.sin

private enum class MascotPhase {
    Gaming,
    Launching,
    Greeting,
    Flexing,
    Returning,
}

private enum class MascotPose {
    Mini,
    Hello,
    Superman,
}

/**
 * A small living scene for the display mockup. The mascot starts inside a game,
 * jumps out of the phone, greets the user, flexes, and returns to the screen.
 */
@Composable
fun AnimatedDisplayMockup(
    modifier: Modifier = Modifier,
) {
    var phase by remember { mutableStateOf(MascotPhase.Gaming) }
    var messageIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (isActive) {
            phase = MascotPhase.Gaming
            delay(2_600L)
            phase = MascotPhase.Launching
            delay(800L)
            phase = MascotPhase.Greeting
            messageIndex = (messageIndex + 1) % MASCOT_MESSAGES.size
            delay(1_500L)
            phase = MascotPhase.Flexing
            delay(1_700L)
            phase = MascotPhase.Returning
            delay(800L)
        }
    }

    val transition = updateTransition(phase, label = "display mascot")
    val mascotX by transition.animateDp(label = "mascot x") { state ->
        when (state) {
            MascotPhase.Gaming -> 34.dp
            MascotPhase.Launching -> 74.dp
            MascotPhase.Greeting,
            MascotPhase.Flexing,
            -> 118.dp

            MascotPhase.Returning -> 74.dp
        }
    }
    val mascotY by transition.animateDp(label = "mascot y") { state ->
        when (state) {
            MascotPhase.Gaming -> 52.dp
            MascotPhase.Launching -> 18.dp
            MascotPhase.Greeting -> 10.dp
            MascotPhase.Flexing -> 14.dp
            MascotPhase.Returning -> 18.dp
        }
    }
    val mascotAlpha by transition.animateFloat(label = "mascot alpha") { state ->
        if (state == MascotPhase.Gaming) 0f else 1f
    }
    val mascotScale by transition.animateFloat(label = "mascot scale") { state ->
        when (state) {
            MascotPhase.Gaming -> 0.7f
            MascotPhase.Launching,
            MascotPhase.Returning,
            -> 0.82f

            MascotPhase.Greeting -> 0.9f
            MascotPhase.Flexing -> 1f
        }
    }
    val mascotRotation by transition.animateFloat(label = "mascot rotation") { state ->
        when (state) {
            MascotPhase.Gaming -> 0f
            MascotPhase.Launching -> -18f
            MascotPhase.Greeting -> 0f
            MascotPhase.Flexing -> -4f
            MascotPhase.Returning -> 14f
        }
    }
    val bubbleAlpha by transition.animateFloat(label = "speech bubble alpha") { state ->
        if (state == MascotPhase.Greeting || state == MascotPhase.Flexing) 1f else 0f
    }

    Box(
        modifier = modifier
            .requiredSize(width = 66.dp, height = 128.dp),
    ) {
        DeviceSilhouette(
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
            screenColor = Color(0xFF152238),
            showWallpaper = false,
            fullBody = true,
            phoneWidth = 66.dp,
            phoneHeight = 128.dp,
            cornerRadius = 14.dp,
            content = {
                DisplayMockupScreen(phase = phase)
            },
        )

        if (bubbleAlpha > 0.01f) {
            SpeechBubble(
                text = MASCOT_MESSAGES[messageIndex],
                modifier = Modifier
                    .requiredWidth(136.dp)
                    .offset(x = 68.dp, y = (-8).dp)
                    .graphicsLayer { alpha = bubbleAlpha }
                    .zIndex(3f),
            )
        }

        AndroidMascot(
            pose = if (phase == MascotPhase.Flexing) MascotPose.Superman else MascotPose.Hello,
            modifier = Modifier
                .offset(x = mascotX, y = mascotY)
                .size(52.dp)
                .graphicsLayer {
                    alpha = mascotAlpha
                    scaleX = mascotScale
                    scaleY = mascotScale
                    rotationZ = mascotRotation
                }
                .zIndex(4f),
        )
    }
}

@Composable
private fun DisplayMockupScreen(
    phase: MascotPhase,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101A2A)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val accent = Color(0xFF77D7C8)
            val warm = Color(0xFFFFB45D)
            drawRoundRect(
                color = Color(0xFF1D3046),
                topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.12f, size.height * 0.25f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.76f, size.height * 0.32f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.08f),
            )
            drawCircle(
                color = accent.copy(alpha = 0.8f),
                radius = size.width * 0.12f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.25f, size.height * 0.42f),
            )
            drawRoundRect(
                color = warm,
                topLeft = androidx.compose.ui.geometry.Offset(size.width * 0.54f, size.height * 0.37f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.18f, size.height * 0.1f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.03f),
            )
            drawLine(
                color = accent.copy(alpha = 0.65f),
                start = androidx.compose.ui.geometry.Offset(size.width * 0.18f, size.height * 0.7f),
                end = androidx.compose.ui.geometry.Offset(size.width * 0.82f, size.height * 0.7f),
                strokeWidth = size.width * 0.035f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color.White.copy(alpha = 0.18f),
                start = androidx.compose.ui.geometry.Offset(size.width * 0.18f, size.height * 0.78f),
                end = androidx.compose.ui.geometry.Offset(size.width * 0.58f, size.height * 0.78f),
                strokeWidth = size.width * 0.035f,
                cap = StrokeCap.Round,
            )
        }

        Text(
            text = if (phase == MascotPhase.Gaming) "PLAY" else "HOME",
            color = Color.White.copy(alpha = 0.86f),
            fontSize = 6.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp),
        )

        AndroidMascot(
            pose = MascotPose.Mini,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 9.dp)
                .size(20.dp),
        )
    }
}

@Composable
private fun SpeechBubble(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(14.dp),
            shadowElevation = 3.dp,
        ) {
            Text(
                text = text,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                fontSize = 9.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun AndroidMascot(
    pose: MascotPose,
    modifier: Modifier = Modifier,
) {
    val wavingTransition = rememberInfiniteTransition(label = "android hello")
    val wave by wavingTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(480),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "android hand wave",
    )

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
    val cape = Color(0xFFE45D68)
    val blue = Color(0xFF3D5A9A)
    val yellow = Color(0xFFFFD166)
    val black = Color(0xFF172018)
    val w = size.width
    val h = size.height
    val stroke = (w * 0.085f).coerceAtLeast(1.5f)

    if (pose == MascotPose.Superman) {
        val capePath = Path().apply {
            moveTo(w * 0.28f, h * 0.34f)
            lineTo(w * 0.03f, h * 0.91f)
            lineTo(w * 0.48f, h * 0.76f)
            close()
        }
        drawPath(capePath, color = cape)
    }

    val armY = if (pose == MascotPose.Superman) h * 0.43f else h * 0.48f
    drawLine(
        color = green,
        start = androidx.compose.ui.geometry.Offset(w * 0.25f, armY),
        end = androidx.compose.ui.geometry.Offset(
            if (pose == MascotPose.Superman) w * 0.03f else w * 0.06f,
            if (pose == MascotPose.Superman) h * 0.28f else h * 0.67f,
        ),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = green,
        start = androidx.compose.ui.geometry.Offset(w * 0.75f, armY),
        end = androidx.compose.ui.geometry.Offset(
            if (pose == MascotPose.Superman) w * 0.97f else w * 0.86f,
            when (pose) {
                MascotPose.Superman -> h * 0.28f
                MascotPose.Hello -> h * (0.22f + wave * 0.07f)
                MascotPose.Mini -> h * 0.67f
            },
        ),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )

    if (pose == MascotPose.Superman) {
        drawCircle(green, radius = stroke * 0.8f, center = androidx.compose.ui.geometry.Offset(w * 0.03f, h * 0.28f))
        drawCircle(green, radius = stroke * 0.8f, center = androidx.compose.ui.geometry.Offset(w * 0.97f, h * 0.28f))
    }

    drawRoundRect(
        color = blue,
        topLeft = androidx.compose.ui.geometry.Offset(w * 0.28f, h * 0.38f),
        size = androidx.compose.ui.geometry.Size(w * 0.44f, h * 0.38f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.1f),
    )
    drawRoundRect(
        color = green,
        topLeft = androidx.compose.ui.geometry.Offset(w * 0.24f, h * 0.11f),
        size = androidx.compose.ui.geometry.Size(w * 0.52f, h * 0.34f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.16f),
    )

    drawLine(
        color = green,
        start = androidx.compose.ui.geometry.Offset(w * 0.37f, h * 0.12f),
        end = androidx.compose.ui.geometry.Offset(w * 0.26f, h * 0.01f),
        strokeWidth = stroke * 0.55f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = green,
        start = androidx.compose.ui.geometry.Offset(w * 0.63f, h * 0.12f),
        end = androidx.compose.ui.geometry.Offset(w * 0.74f, h * 0.01f),
        strokeWidth = stroke * 0.55f,
        cap = StrokeCap.Round,
    )
    drawCircle(green, radius = stroke * 0.35f, center = androidx.compose.ui.geometry.Offset(w * 0.26f, h * 0.01f))
    drawCircle(green, radius = stroke * 0.35f, center = androidx.compose.ui.geometry.Offset(w * 0.74f, h * 0.01f))
    drawCircle(black, radius = stroke * 0.38f, center = androidx.compose.ui.geometry.Offset(w * 0.4f, h * 0.25f))
    drawCircle(black, radius = stroke * 0.38f, center = androidx.compose.ui.geometry.Offset(w * 0.6f, h * 0.25f))

    if (pose == MascotPose.Superman) {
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
            start = androidx.compose.ui.geometry.Offset(w * 0.45f, h * 0.52f),
            end = androidx.compose.ui.geometry.Offset(w * 0.55f, h * 0.57f),
            strokeWidth = stroke * 0.35f,
            cap = StrokeCap.Round,
        )
    }

    drawLine(
        color = green,
        start = androidx.compose.ui.geometry.Offset(w * 0.39f, h * 0.74f),
        end = androidx.compose.ui.geometry.Offset(w * 0.34f, h * 0.96f),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = green,
        start = androidx.compose.ui.geometry.Offset(w * 0.61f, h * 0.74f),
        end = androidx.compose.ui.geometry.Offset(w * 0.66f, h * 0.96f),
        strokeWidth = stroke,
        cap = StrokeCap.Round,
    )
}

private val MASCOT_MESSAGES = listOf(
    "What are we tuning today?",
    "Ready for a kernel boost?",
    "Hello from your display!",
    "Want to optimize performance?",
)
