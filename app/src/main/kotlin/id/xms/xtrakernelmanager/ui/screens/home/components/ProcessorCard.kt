package id.xms.xtrakernelmanager.ui.screens.home.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.xms.xtrakernelmanager.R
import id.xms.xtrakernelmanager.domain.home.HomeProcessorInfo
import id.xms.xtrakernelmanager.ui.components.ExpressiveCard
import id.xms.xtrakernelmanager.ui.components.ExpressiveCardHeader
import java.util.Locale

@Composable
fun ProcessorCard(
    modifier: Modifier = Modifier,
    info: HomeProcessorInfo,
    onClick: () -> Unit = {},
) {
    ExpressiveCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 76.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                ExpressiveCardHeader(
                    category = "PROCESSOR",
                    tag = info.coreCount?.takeIf { it > 0 }?.let { "$it cores" },
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = info.model.ifBlank { "Processor unavailable" },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = info.manufacturer.displayName(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Right: Clean Logo without circle background, vertically centered to card height
            Box(
                modifier = Modifier.align(Alignment.CenterEnd),
                contentAlignment = Alignment.Center,
            ) {
                val logoRes = info.logoResource()
                if (logoRes == R.drawable.ic_exynos || logoRes == R.drawable.ic_kirin) {
                    Image(
                        painter = painterResource(logoRes),
                        contentDescription = "${info.manufacturer.displayName()} processor logo",
                        modifier = Modifier.size(56.dp),
                    )
                } else {
                    Icon(
                        painter = painterResource(logoRes),
                        contentDescription = "${info.manufacturer.displayName()} processor logo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp),
                    )
                }
            }
        }
    }
}

@DrawableRes
private fun HomeProcessorInfo.logoResource(): Int {
    val identity = "$manufacturer $model $gpuModel".lowercase(Locale.ROOT)
    return when {
        listOf("qualcomm", "qti", "snapdragon", "adreno").any { identity.contains(it) } ->
            R.drawable.ic_snapdragon
        listOf("exynos", "samsung").any { identity.contains(it) } -> R.drawable.ic_exynos
        listOf("kirin", "hisilicon", "huawei").any { identity.contains(it) } -> R.drawable.ic_kirin
        listOf("mediatek", "mtk", "dimensity", "helio").any { identity.contains(it) } ->
            R.drawable.ic_mediatek
        listOf("tensor", "google").any { identity.contains(it) } -> R.drawable.ic_tensor
        else -> R.drawable.ic_tech_android
    }
}

private fun String.displayName(): String = when {
    isBlank() -> "System CPU"
    equals("qti", ignoreCase = true) -> "Qualcomm"
    else -> this
}
