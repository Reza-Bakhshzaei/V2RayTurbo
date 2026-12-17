
package reza.bz.v2rayturbo.core.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.zIndex
import com.composables.icons.lucide.R
import reza.bz.v2rayturbo.feature.dashboard.DashboardScreen
import reza.bz.v2rayturbo.feature.profiles.ProfilesScreen
import reza.bz.v2rayturbo.feature.speedtest.SpeedTestScreen
import reza.bz.v2rayturbo.feature.settings.SettingsScreen
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.abs


private object Routes {
    const val DASHBOARD = "dashboard"
    const val PROFILES = "profiles"
    const val SPEED_TEST = "speed_test"
    const val SETTINGS = "settings"
}

private data class BottomItem(
    val route: String,
    val label: String,
    val icon: Int,
    val color: Color
)

@Composable
fun AppNavigation() {

    val navController = rememberNavController()

    val items = listOf(
        BottomItem(
            Routes.DASHBOARD,
            "Home",
            R.drawable.lucide_ic_house,
            Color(0xFF42A5F5)
        ),
        BottomItem(
            Routes.PROFILES,
            "Profiles",
            R.drawable.lucide_ic_server,
            Color(0xFFB388FF)
        ),
        BottomItem(
            Routes.SPEED_TEST,
            "Speed Test",
            R.drawable.lucide_ic_gauge,
            Color(0xFF00E5C3)
        ),
        BottomItem(
            Routes.SETTINGS,
            "Settings",
            R.drawable.lucide_ic_settings,
            Color(0xFFFF80AB)
        )
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF080D1C))
    ) {

        val routes = listOf(
            Routes.DASHBOARD,
            Routes.PROFILES,
            Routes.SPEED_TEST,
            Routes.SETTINGS
        )

        val currentRouteState = rememberUpdatedState(currentRoute)

        val swipeThreshold = with(LocalDensity.current) {
            80.dp.toPx()
        }

        val swipeModifier = Modifier.pointerInput(navController) {
            var totalDrag = 0f

            detectHorizontalDragGestures(
                onHorizontalDrag = { _, dragAmount ->
                    totalDrag += dragAmount
                },
                onDragEnd = {
                    val currentIndex = routes.indexOf(currentRouteState.value)

                    if (currentIndex != -1 && abs(totalDrag) > swipeThreshold) {

                        val nextIndex = if (totalDrag < 0) {
                            currentIndex + 1
                        } else {
                            currentIndex - 1
                        }

                        if (nextIndex in routes.indices) {
                            navController.navigate(routes[nextIndex]) {
                                launchSingleTop = true
                                restoreState = true
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                            }
                        }
                    }

                    totalDrag = 0f
                },
                onDragCancel = {
                    totalDrag = 0f
                }
            )
        }

        // Main pages occupy the entire screen.
        NavHost(
            navController = navController,
            startDestination = Routes.DASHBOARD,
            modifier = Modifier.fillMaxSize().then(swipeModifier)
        ) {

            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    onNavigateToProfile = {
                        navController.navigate(Routes.PROFILES) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.PROFILES) {
                ProfilesScreen()
            }

            composable(Routes.SPEED_TEST) {
                SpeedTestScreen()
            }

            composable(Routes.SETTINGS) {
                SettingsScreen()
            }
        }

        // Floating navigation overlay.
        FloatingBottomNavigation(
            items = items,
            currentRoute = currentRoute,
            onItemClick = { route ->

                if (currentRoute != route) {
                    navController.navigate(route) {
                        popUpTo(
                            navController.graph.findStartDestination().id
                        ) {
                            saveState = true
                        }

                        launchSingleTop = true
                        restoreState = true
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(1f)
        )
    }
}

@Composable
private fun FloatingBottomNavigation(
    items: List<BottomItem>,
    currentRoute: String?,
    onItemClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = 20.dp,
                end = 20.dp,
                bottom = 15.dp
            ),
        contentAlignment = Alignment.Center
    ) {

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(70.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = Color(0xFF536DFF).copy(alpha = 0.18f),
                    spotColor = Color(0xFF536DFF).copy(alpha = 0.22f)
                )
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xEE19243D),
                            Color(0xEE10182D),
                            Color(0xEE1A1935)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.20f),
                            Color(0xFF7C8DFF).copy(alpha = 0.20f),
                            Color.White.copy(alpha = 0.06f)
                        )
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
                .padding(
                    horizontal = 7.dp,
                    vertical = 7.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {

            items.forEach { item ->

                val selected = currentRoute == item.route

                FloatingNavigationItem(
                    item = item,
                    selected = selected,
                    onClick = {
                        onItemClick(item.route)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FloatingNavigationItem(
    item: BottomItem,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {

    val iconColor by animateColorAsState(
        targetValue = if (selected) {
            item.color
        } else {
            Color(0xFF8993AD)
        },
        animationSpec = tween(250),
        label = "navigationIconColor"
    )

    val backgroundColor by animateColorAsState(
        targetValue = if (selected) {
            item.color.copy(alpha = 0.15f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(250),
        label = "navigationBackground"
    )

    val iconSize by animateDpAsState(
        targetValue = if (selected) 24.dp else 23.dp,
        animationSpec = tween(250),
        label = "navigationIconSize"
    )

    Row(
        modifier = modifier
            .fillMaxHeight()
            .padding(horizontal = 3.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .animateContentSize(
                animationSpec = tween(250)
            )
            .padding(horizontal = 5.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {

        Icon(
            painter = painterResource(item.icon),
            contentDescription = item.label,
            tint = iconColor,
            modifier = Modifier.size(iconSize)
        )

        AnimatedVisibility(
            visible = selected
        ) {

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {

                Spacer(modifier = Modifier.width(7.dp))

                Text(
                    text = item.label,
                    color = item.color,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
