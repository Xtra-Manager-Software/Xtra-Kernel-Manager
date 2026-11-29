package id.xms.xtrakernelmanager.ui.screens.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.xms.xtrakernelmanager.domain.home.HomeDisplayInfo
import id.xms.xtrakernelmanager.ui.SHARED_KEY_DISPLAY_HERO
import id.xms.xtrakernelmanager.ui.components.ExpressiveCard
import id.xms.xtrakernelmanager.ui.components.ExpressiveCardHeader
import id.xms.xtrakernelmanager.ui.components.ExpressivePill
import id.xms.xtrakernelmanager.ui.oneUiSharedBounds
import java.util.Locale

@Composable
fun DisplayCard(
    modifier: Modifier = Modifier,
    info: HomeDisplayInfo,
    onClick: () -> Unit = {},
) {
    val mascotState = rememberDisplayMascotState()
    val landingImpact by rememberDisplayImpact(mascotState)

    ExpressiveCard(
        modifier = modifier.oneUiSharedBounds(SHARED_KEY_DISPLAY_HERO),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedDisplayMockup(state = mascotState)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        translationX = (landingImpact * 1.2f).dp.toPx()
                        translationY = (-landingImpact * 0.8f).dp.toPx()
                        rotationZ = landingImpact * 0.35f
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    },
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ExpressiveCardHeader(
                    category = "DISPLAY",
                    tag = info.gpuModel.takeIf { it.isNotBlank() },
                )

                Text(
                    text = info.refreshRateHz?.let { "${it.formatNumber()} Hz" }
                        ?: "Refresh rate unavailable",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                val density = info.pixelDensityPpi?.let { "$it ppi Density" }
                if (density != null) {
                    Text(
                        text = density,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val resolution = if (info.widthPixels != null && info.heightPixels != null) {
                    "${info.widthPixels} × ${info.heightPixels}"
                } else {
                    info.physicalDiagonalMm?.let { "$it mm diagonal" }
                }
                if (resolution != null) {
                    ExpressivePill(
                        text = resolution,
                        isMonospace = true,
                        horizontalPadding = 11.dp,
                        verticalPadding = 5.dp,
                    )
                }
            }
        }
    }
}

private fun Float.formatNumber(): String =
    if (this % 1f == 0f) toInt().toString() else String.format(Locale.ROOT, "%.1f", this)
