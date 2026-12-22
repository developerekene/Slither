package com.devekene.neonsnake

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.devekene.neonsnake.ads.BannerAdBar
import com.devekene.neonsnake.domain.model.GameMode
import com.devekene.neonsnake.domain.model.GameStatus
import com.devekene.neonsnake.ui.SlitherViewModel
import com.devekene.neonsnake.ui.screens.GameArenaScreen
import com.devekene.neonsnake.ui.screens.HomeScreen
import com.devekene.neonsnake.ui.screens.LeaderboardScreen
import com.devekene.neonsnake.ui.screens.SettingsScreen
import com.devekene.neonsnake.ui.screens.SkinsScreen
import com.devekene.neonsnake.ui.theme.SlitherTheme

object SlitherRoutes {
    const val HOME = "home"
    const val LEADERBOARD = "leaderboard"
    const val SKINS = "skins"
    const val SETTINGS = "settings"
    const val ARENA_PATTERN = "arena/{mode}"

    fun arenaRoute(mode: GameMode): String = "arena/${mode.name}"
}

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopNavItems = listOf(
    TopNavItem(
        route = SlitherRoutes.HOME,
        label = "Hub",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopNavItem(
        route = SlitherRoutes.LEADERBOARD,
        label = "Ranks",
        selectedIcon = Icons.Filled.EmojiEvents,
        unselectedIcon = Icons.Outlined.EmojiEvents,
        testTag = "nav_leaderboard"
    ),
    TopNavItem(
        route = SlitherRoutes.SKINS,
        label = "Skins",
        selectedIcon = Icons.Filled.Palette,
        unselectedIcon = Icons.Outlined.Palette,
        testTag = "nav_skins"
    ),
    TopNavItem(
        route = SlitherRoutes.SETTINGS,
        label = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        setContent {
            val viewModel: SlitherViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_PAUSE) {
                        viewModel.pauseGame()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            SlitherTheme(highContrast = settings.highContrastEnabled) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SlitherAppShell(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun SlitherAppShell(viewModel: SlitherViewModel) {
    val context = LocalContext.current
    val activity = context as? Activity
    val interstitialAdManager = (context.applicationContext as? SlitherApplication)?.interstitialAdManager

    val navController = rememberNavController()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val bestScore by viewModel.bestCompetitiveScore.collectAsStateWithLifecycle()
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val tickProgress by viewModel.tickProgress.collectAsStateWithLifecycle()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val isInArena = currentDestination?.route?.startsWith("arena/") == true

    var showingAdBreakNotice by remember { mutableStateOf(false) }

    LaunchedEffect(showingAdBreakNotice) {
        if (showingAdBreakNotice) {
            delay(1_100L)
            showingAdBreakNotice = false
            if (interstitialAdManager != null) {
                interstitialAdManager.showLoadedAd(activity) {
                    viewModel.restartCurrentSession()
                }
            } else {
                viewModel.restartCurrentSession()
            }
        }
    }

    val onReplayFromArena: () -> Unit = {
        if (
            gameState.status == GameStatus.GAME_OVER &&
            interstitialAdManager != null &&
            interstitialAdManager.recordRunAndCheckEligibility(activity)
        ) {
            showingAdBreakNotice = true
        } else {
            viewModel.restartCurrentSession()
        }
    }

    val navigateToTopTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val launchGameMode: (GameMode) -> Unit = { mode ->
        viewModel.startNewSession(mode)
        navController.navigate(SlitherRoutes.arenaRoute(mode))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp && !isInArena

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isInArena && !useRail) {
                    Column {
                        BannerAdBar()
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background
                        ) {
                            TopNavItems.forEach { item ->
                                val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTopTab(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        TopNavItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = SlitherRoutes.HOME,
                        modifier = Modifier.weight(1f)
                    ) {
                        composable(SlitherRoutes.HOME) {
                            HomeScreen(
                                settings = settings,
                                bestScore = bestScore,
                                isKeystoreSecured = viewModel.isKeystoreSecured,
                                onLaunchMode = launchGameMode,
                                onOpenSkins = { navigateToTopTab(SlitherRoutes.SKINS) },
                                onOpenLeaderboard = { navigateToTopTab(SlitherRoutes.LEADERBOARD) }
                            )
                        }

                        composable(
                            route = SlitherRoutes.ARENA_PATTERN,
                            arguments = listOf(navArgument("mode") { type = NavType.StringType })
                        ) {
                            GameArenaScreen(
                                gameState = gameState,
                                tickProgress = tickProgress,
                                settings = settings,
                                bestScore = bestScore,
                                onStartGame = viewModel::startGame,
                                onDirectionInput = viewModel::onDirectionInput,
                                onPause = viewModel::pauseGame,
                                onResume = viewModel::resumeGame,
                                onRestart = onReplayFromArena,
                                onExitToHub = {
                                    viewModel.stopGameLoop()
                                    navController.popBackStack()
                                },
                                onOpenLeaderboard = {
                                    viewModel.stopGameLoop()
                                    navController.popBackStack()
                                    navigateToTopTab(SlitherRoutes.LEADERBOARD)
                                },
                                onChangePracticeSpeed = viewModel::setPracticeSpeed
                            )
                        }

                        composable(SlitherRoutes.LEADERBOARD) {
                            LeaderboardScreen(entries = leaderboard)
                        }

                        composable(SlitherRoutes.SKINS) {
                            SkinsScreen(
                                settings = settings,
                                bestScore = bestScore,
                                onSelectSkin = viewModel::selectSkin
                            )
                        }

                        composable(SlitherRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                isKeystoreSecured = viewModel.isKeystoreSecured,
                                isOfflineOnlyEnforced = viewModel.isOfflineOnlyEnforced,
                                onUpdateAlias = viewModel::updatePlayerAlias,
                                onSetHaptics = viewModel::setHapticsEnabled,
                                onSetSound = viewModel::setSoundEnabled,
                                onSetControlScheme = viewModel::setControlScheme,
                                onSetGridSize = viewModel::setGridSize,
                                onSetPracticeNoSelfCrash = viewModel::setPracticeNoSelfCrash,
                                onSetCrtScanlines = viewModel::setCrtScanlinesEnabled,
                                onSetHighContrast = viewModel::setHighContrastEnabled,
                                onSetReducedMotion = viewModel::setReducedMotionEnabled,
                                onSetLargeControls = viewModel::setLargeControlsEnabled,
                                onSetColorblindPatterns = viewModel::setColorblindPatternsEnabled,
                                onClearVault = viewModel::clearPersonalVault
                            )
                        }
                    }

                    if (useRail && !isInArena) {
                        BannerAdBar()
                    }
                }
            }
        }

        if (showingAdBreakNotice) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD90F172A))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("ad_break_notice_overlay"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF8FAFC),
                    border = BorderStroke(2.dp, Color(0xFF64748B)),
                    modifier = Modifier
                        .padding(24.dp)
                        .widthIn(max = 320.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFFB45309)
                        ) {
                            Text(
                                text = stringResource(R.string.ad_section_header),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.ad_break_notice),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF1E293B),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
