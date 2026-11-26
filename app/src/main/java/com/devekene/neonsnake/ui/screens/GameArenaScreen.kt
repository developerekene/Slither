package com.devekene.neonsnake.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.devekene.neonsnake.R
import com.devekene.neonsnake.domain.model.ControlScheme
import com.devekene.neonsnake.domain.model.Direction
import com.devekene.neonsnake.domain.model.GameMode
import com.devekene.neonsnake.domain.model.GameState
import com.devekene.neonsnake.domain.model.GameStatus
import com.devekene.neonsnake.domain.model.PlayerSettings
import com.devekene.neonsnake.domain.model.PracticeSpeed
import com.devekene.neonsnake.domain.model.SnakeSkins
import com.devekene.neonsnake.ui.components.ArcadeStatusPill
import com.devekene.neonsnake.ui.components.RetroDPad
import com.devekene.neonsnake.ui.components.SnakeBoardCanvas

@Composable
fun GameArenaScreen(
    gameState: GameState,
    tickProgress: Float,
    settings: PlayerSettings,
    bestScore: Int,
    onStartGame: () -> Unit,
    onDirectionInput: (Direction) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToHub: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onChangePracticeSpeed: (PracticeSpeed) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (gameState.status == GameStatus.RUNNING) {
            onPause()
        } else {
            onExitToHub()
        }
    }

    val skin = SnakeSkins.findById(settings.selectedSkinId)
    val swipeEnabled = settings.controlScheme != ControlScheme.DPAD
    val showDPad = settings.controlScheme != ControlScheme.SWIPE

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    BoardWithOverlays(
                        gameState = gameState,
                        tickProgress = tickProgress,
                        skin = skin,
                        settings = settings,
                        swipeEnabled = swipeEnabled,
                        onStartGame = onStartGame,
                        onDirectionInput = onDirectionInput,
                        onResume = onResume,
                        onRestart = onRestart,
                        onExitToHub = onExitToHub,
                        onOpenLeaderboard = onOpenLeaderboard
                    )
                }

                Column(
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ArenaHudPanel(
                        gameState = gameState,
                        bestScore = bestScore,
                        onPause = onPause,
                        onResume = onResume,
                        onExitToHub = onExitToHub,
                        compact = true
                    )

                    if (gameState.mode == GameMode.PRACTICE) {
                        PracticePaceBar(
                            currentSpeed = settings.practiceSpeed,
                            onSelectSpeed = onChangePracticeSpeed
                        )
                    }

                    if (showDPad) {
                        RetroDPad(
                            largeControls = settings.largeControlsEnabled,
                            onDirection = onDirectionInput
                        )
                    } else {
                        SwipeHintCard()
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ArenaHudPanel(
                    gameState = gameState,
                    bestScore = bestScore,
                    onPause = onPause,
                    onResume = onResume,
                    onExitToHub = onExitToHub,
                    compact = false
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BoardWithOverlays(
                        gameState = gameState,
                        tickProgress = tickProgress,
                        skin = skin,
                        settings = settings,
                        swipeEnabled = swipeEnabled,
                        onStartGame = onStartGame,
                        onDirectionInput = onDirectionInput,
                        onResume = onResume,
                        onRestart = onRestart,
                        onExitToHub = onExitToHub,
                        onOpenLeaderboard = onOpenLeaderboard
                    )
                }

                if (gameState.mode == GameMode.PRACTICE) {
                    PracticePaceBar(
                        currentSpeed = settings.practiceSpeed,
                        onSelectSpeed = onChangePracticeSpeed
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                if (showDPad) {
                    RetroDPad(
                        largeControls = settings.largeControlsEnabled,
                        onDirection = onDirectionInput,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                } else {
                    SwipeHintCard(modifier = Modifier.padding(bottom = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun BoardWithOverlays(
    gameState: GameState,
    tickProgress: Float,
    skin: com.devekene.neonsnake.domain.model.SnakeSkin,
    settings: PlayerSettings,
    swipeEnabled: Boolean,
    onStartGame: () -> Unit,
    onDirectionInput: (Direction) -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToHub: () -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    Box(contentAlignment = Alignment.Center) {
        SnakeBoardCanvas(
            gameState = gameState,
            tickProgress = tickProgress,
            skin = skin,
            crtScanlinesEnabled = settings.crtScanlinesEnabled,
            reducedMotionEnabled = settings.reducedMotionEnabled,
            colorblindPatternsEnabled = settings.colorblindPatternsEnabled,
            highContrastEnabled = settings.highContrastEnabled,
            swipeEnabled = swipeEnabled,
            onSwipeDirection = onDirectionInput
        )

        // Bonus countdown indicator
        gameState.bonusPellet?.let { bonus ->
            if (gameState.status == GameStatus.RUNNING) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary)
                ) {
                    Column(
                        modifier = Modifier
                            .width(150.dp)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "GOLDEN BONUS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        LinearProgressIndicator(
                            progress = { bonus.ticksRemaining.toFloat() / bonus.maxTicks.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 3.dp),
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
        }

        // READY Launch Prompt
        AnimatedVisibility(
            visible = gameState.status == GameStatus.READY,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = gameState.mode.title.uppercase(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Swipe anywhere or tap a direction to launch",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onStartGame,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("launch_game_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("START RUN", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // PAUSED Overlay
        AnimatedVisibility(
            visible = gameState.status == GameStatus.PAUSED,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            OverlayCard(
                title = "PAUSED",
                accent = MaterialTheme.colorScheme.secondary
            ) {
                Button(
                    onClick = onResume,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("resume_game_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("RESUME", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_restart_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("RESTART", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onExitToHub,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_exit_button")
                ) {
                    Text("EXIT TO HUB", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // GAME OVER Overlay
        AnimatedVisibility(
            visible = gameState.status == GameStatus.GAME_OVER,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            OverlayCard(
                title = if (gameState.isNewPersonalBest) "NEW RECORD!" else "GAME OVER",
                accent = if (gameState.isNewPersonalBest) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.error
                }
            ) {
                Text(
                    text = "${gameState.score} PTS",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Length ${gameState.snake.size} • ${gameState.elapsedSeconds}s",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (gameState.mode.isCompetitive && gameState.score > 0) {
                    ArcadeStatusPill(
                        label = "SCORE SAVED",
                        icon = Icons.Filled.EmojiEvents,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Button(
                    onClick = onRestart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("play_again_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("PLAY AGAIN", style = MaterialTheme.typography.labelLarge)
                }
                if (gameState.mode.isCompetitive) {
                    OutlinedButton(
                        onClick = onOpenLeaderboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("gameover_ranks_button")
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("VIEW RANKS", style = MaterialTheme.typography.labelLarge)
                    }
                }
                OutlinedButton(
                    onClick = onExitToHub,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("gameover_exit_button")
                ) {
                    Text("ARCADE HUB", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun OverlayCard(
    title: String,
    accent: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(2.dp, accent),
        modifier = Modifier
            .width(260.dp)
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = accent,
                textAlign = TextAlign.Center
            )
            content()
        }
    }
}

@Composable
private fun ArenaHudPanel(
    gameState: GameState,
    bestScore: Int,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onExitToHub: () -> Unit,
    compact: Boolean
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FilledTonalIconButton(
                onClick = onExitToHub,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("arena_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_navigate_back)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = gameState.score.toString().padStart(4, '0'),
                    style = if (compact) {
                        MaterialTheme.typography.headlineLarge
                    } else {
                        MaterialTheme.typography.displayMedium
                    },
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LEN ${gameState.snake.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (gameState.comboMultiplier > 1) {
                        ArcadeStatusPill(
                            label = "x${gameState.comboMultiplier}",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    } else if (gameState.mode.isCompetitive) {
                        Text(
                            text = "BEST $bestScore",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            FilledTonalIconButton(
                onClick = {
                    if (gameState.status == GameStatus.PAUSED) onResume() else onPause()
                },
                enabled = gameState.status == GameStatus.RUNNING || gameState.status == GameStatus.PAUSED,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("arena_pause_button")
            ) {
                Icon(
                    imageVector = if (gameState.status == GameStatus.PAUSED) {
                        Icons.Filled.PlayArrow
                    } else {
                        Icons.Filled.Pause
                    },
                    contentDescription = stringResource(
                        if (gameState.status == GameStatus.PAUSED) {
                            R.string.cd_resume_game
                        } else {
                            R.string.cd_pause_game
                        }
                    )
                )
            }
        }
    }
}

@Composable
private fun PracticePaceBar(
    currentSpeed: PracticeSpeed,
    onSelectSpeed: (PracticeSpeed) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PracticeSpeed.entries.forEach { speed ->
            FilterChip(
                selected = speed == currentSpeed,
                onClick = { onSelectSpeed(speed) },
                label = {
                    Text(
                        text = speed.label,
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                modifier = Modifier.testTag("practice_speed_${speed.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun SwipeHintCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = "SWIPE ANYWHERE ON BOARD TO STEER",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}
