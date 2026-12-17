package id.xms.xtrakernelmanager.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarArrangement
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.xms.xtrakernelmanager.ui.theme.GoogleSansRounded

data class XkmNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

val DefaultXkmNavItems = listOf(
    XkmNavItem(route = "home", label = "Home", icon = Icons.Rounded.Home),
    XkmNavItem(route = "tuning", label = "Tuning", icon = Icons.Rounded.Tune),
    XkmNavItem(route = "info", label = "Info", icon = Icons.Rounded.Memory),
    XkmNavItem(route = "about", label = "About", icon = Icons.Rounded.Info),
)

/**
 * Bottom padding provided by the adaptive shell (accounts for ShortNavigationBar
 * on compact widths or system navigation bar insets on rail layouts).
 */
val LocalShellBottomPadding = staticCompositionLocalOf<Dp> { 0.dp }

@Composable
fun XkmShortNavigationBar(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    modifier: Modifier = Modifier,
    isMediumWidth: Boolean = false,
    items: List<XkmNavItem> = DefaultXkmNavItems,
) {
    ShortNavigationBar(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        arrangement = if (isMediumWidth) {
            ShortNavigationBarArrangement.Centered
        } else {
            ShortNavigationBarArrangement.EqualWeight
        },
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route
            ShortNavigationBarItem(
                selected = selected,
                onClick = { onSelectRoute(item.route) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontFamily = GoogleSansRounded,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
fun XkmWideNavigationRail(
    currentRoute: String,
    onSelectRoute: (String) -> Unit,
    railState: WideNavigationRailState,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
    items: List<XkmNavItem> = DefaultXkmNavItems,
) {
    val isExpanded = railState.targetValue == WideNavigationRailValue.Expanded

    WideNavigationRail(
        modifier = modifier,
        state = railState,
        colors = WideNavigationRailDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        header = {
            IconButton(
                onClick = onToggleExpand,
                modifier = Modifier
                    .padding(start = 16.dp, top = 8.dp, bottom = 8.dp)
                    .semantics {
                        stateDescription = if (isExpanded) "Expanded" else "Collapsed"
                    },
            ) {
                Icon(
                    imageVector = if (isExpanded) {
                        Icons.AutoMirrored.Rounded.MenuOpen
                    } else {
                        Icons.Rounded.Menu
                    },
                    contentDescription = if (isExpanded) {
                        "Collapse navigation rail"
                    } else {
                        "Expand navigation rail"
                    },
                )
            }
        },
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route
            WideNavigationRailItem(
                selected = selected,
                onClick = { onSelectRoute(item.route) },
                railExpanded = isExpanded,
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontFamily = GoogleSansRounded,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}
