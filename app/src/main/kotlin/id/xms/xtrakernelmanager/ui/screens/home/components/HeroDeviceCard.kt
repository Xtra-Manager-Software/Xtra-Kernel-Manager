package id.xms.xtrakernelmanager.ui.screens.home.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.xms.xtrakernelmanager.domain.home.HomeDeviceInfo
import id.xms.xtrakernelmanager.ui.components.DeviceSilhouette
import id.xms.xtrakernelmanager.ui.components.ExpressiveCard
import id.xms.xtrakernelmanager.ui.components.ExpressiveCardHeader
import id.xms.xtrakernelmanager.ui.components.ExpressivePill

@Composable
fun HeroDeviceCard(
    modifier: Modifier = Modifier,
    info: HomeDeviceInfo,
    onClick: () -> Unit = {},
) {
    ExpressiveCard(
        modifier = modifier,
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentPadding = 0.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp)
                    .offset(y = 6.dp),
            ) {
                DeviceSilhouette(
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.22f),
                    showWallpaper = true,
                    phoneWidth = 72.dp,
                    phoneHeight = 92.dp,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                ExpressiveCardHeader(
                    category = info.manufacturer.ifBlank { "DEVICE" },
                    tag = info.board.takeIf { it.isNotBlank() },
                    categoryColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    tagContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = info.deviceName.ifBlank { info.model }.ifBlank { "Device" },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                val identity = listOf(
                    info.model.takeUnless { it.isBlank() || it == info.deviceName },
                    info.codename.takeIf { it.isNotBlank() },
                ).filterNotNull().joinToString(" · ")
                if (identity.isNotBlank()) {
                    Text(
                        text = identity,
                        modifier = Modifier.padding(end = 84.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (info.kernelVersion.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    ExpressivePill(
                        text = info.kernelVersion,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        isMonospace = true,
                        horizontalPadding = 12.dp,
                        verticalPadding = 6.dp,
                    )
                }
            }
        }
    }
}
