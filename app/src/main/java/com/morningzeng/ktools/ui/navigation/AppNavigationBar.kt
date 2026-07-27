package com.morningzeng.ktools.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.morningzeng.ktools.ui.theme.LocalGlassEffect
import com.morningzeng.ktools.ui.theme.navigationBarGlass

/**
 * 底部导航栏
 *
 * @author Morning Zeng
 * @since 2026-06-05
 */
data class BottomNavItem(
    val route: Route,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

@Composable
fun AppNavigationBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    val items = listOf(
        BottomNavItem(Route.Holiday, Icons.Outlined.DateRange, Icons.Filled.DateRange),
        BottomNavItem(Route.AppShare, Icons.AutoMirrored.Outlined.Send, Icons.AutoMirrored.Filled.Send),
        BottomNavItem(Route.Checkin, Icons.Outlined.Edit, Icons.Filled.Edit),
        BottomNavItem(Route.Watchlist, Icons.Outlined.Movie, Icons.Outlined.Movie),
        BottomNavItem(Route.JustMySocks, Icons.Outlined.Info, Icons.Filled.Info),
    )

    val useGlass = LocalGlassEffect.current

    NavigationBar(
        modifier = if (useGlass) {
            Modifier.navigationBarGlass(backgroundColor = MaterialTheme.colorScheme.surface)
        } else {
            Modifier
        },
        containerColor = if (useGlass) Color.Transparent else MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        items.forEach { item ->
            val selected = currentRoute == item.route.pattern
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(item.route.pattern) },
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.icon,
                        contentDescription = stringResource(item.route.titleRes)
                    )
                },
                label = {
                    Text(
                        text = stringResource(item.route.titleRes),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}
