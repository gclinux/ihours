package top.godapp.mytime.ui.nav

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import top.godapp.mytime.ui.home.HomeScreen
import top.godapp.mytime.ui.settings.CoinSettingsScreen
import top.godapp.mytime.ui.settings.SettingsScreen
import top.godapp.mytime.ui.skills.SkillsScreen
import top.godapp.mytime.ui.skilldetail.SkillDetailScreen
import top.godapp.mytime.ui.stats.StatsScreen
import top.godapp.mytime.ui.timer.TimerScreen

sealed class Screen(val route: String, val label: String) {
    data object Home : Screen("home", "🏠 首页")
    data object Skills : Screen("skills", "🎨 技能")
    data object Stats : Screen("stats", "📊 统计")
    data object Settings : Screen("settings", "⚙️ 设置")
    data object CoinSettings : Screen("coin_settings", "💰 金币奖励设置")
    data object SkillDetail : Screen("skill/{skillId}", "详情")
    data object Timer : Screen("timer/{skillId}", "计时")
}

private val bottomTabs = listOf(Screen.Home, Screen.Skills, Screen.Stats, Screen.Settings)

@Composable
fun AppNav() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBottom = bottomTabs.any { route == it.route }

    Scaffold(
        bottomBar = {
            if (showBottom) {
                NavigationBar {
                    val items = bottomTabs
                    val current = backStack?.destination
                    items.forEach { screen ->
                        NavigationBarItem(
                            selected = current?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                nav.navigate(screen.route) {
                                    popUpTo(nav.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                val icon = when (screen) {
                                    Screen.Home -> Icons.Default.Home
                                    Screen.Skills -> Icons.Default.Apps
                                    Screen.Stats -> Icons.Default.BarChart
                                    Screen.Settings -> Icons.Default.Settings
                                    else -> Icons.Default.Home
                                }
                                Icon(icon, contentDescription = screen.label)
                            },
                            label = { Text(screen.label) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Screen.Home.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            composable(Screen.Home.route) { HomeScreen(nav) }
            composable(Screen.Skills.route) { SkillsScreen(nav) }
            composable(Screen.Stats.route) { StatsScreen(nav) }
            composable(Screen.Settings.route) { SettingsScreen(nav) }
            composable(Screen.CoinSettings.route) { CoinSettingsScreen(nav) }
            composable(
                route = Screen.SkillDetail.route,
                arguments = listOf(navArgument("skillId") { type = NavType.LongType })
            ) {
                SkillDetailScreen(nav, it.arguments!!.getLong("skillId"))
            }
            composable(
                route = Screen.Timer.route,
                arguments = listOf(navArgument("skillId") { type = NavType.LongType })
            ) {
                TimerScreen(nav, it.arguments!!.getLong("skillId"))
            }
        }
    }
}
