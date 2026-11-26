package com.devekene.neonsnake.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.devekene.neonsnake.R
import com.devekene.neonsnake.domain.model.Direction
import com.devekene.neonsnake.domain.model.GameState
import com.devekene.neonsnake.domain.model.GridPoint
import com.devekene.neonsnake.domain.model.SkinPattern
import com.devekene.neonsnake.domain.model.SnakeSkin
import kotlin.math.abs

@Composable
fun ArcadeStatusPill(
    label: String,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint
            )
        }
    }
}

@Composable
fun CrtScanlinesOverlay(
    enabled: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    if (!enabled || reducedMotion) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val step = 4.dp.toPx()
        var y = 0f
        while (y < size.height) {
            drawLine(
                color = Color(0xFF16A34A).copy(alpha = 0.05f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.2f
            )
            y += step
        }
    }
}

@Composable
fun SnakeBoardCanvas(
    gameState: GameState,
    tickProgress: Float,
    skin: SnakeSkin,
    crtScanlinesEnabled: Boolean,
    reducedMotionEnabled: Boolean,
    colorblindPatternsEnabled: Boolean,
    highContrastEnabled: Boolean,
    swipeEnabled: Boolean,
    onSwipeDirection: (Direction) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = if (reducedMotionEnabled) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "pellet_pulse")
        val anim by transition.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(650),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pellet_scale"
        )
        anim
    }

    val density = LocalDensity.current
    val dragThresholdPx = with(density) { 18.dp.toPx() }
    var dragAccumX by remember { mutableFloatStateOf(0f) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    val boardBg = if (highContrastEnabled) Color(0xFFFFFFFF) else Color(0xFFF6FBF7)
    val gridLineColor = if (highContrastEnabled) {
        Color.Black.copy(alpha = 0.14f)
    } else {
        Color(0xFFCDE3D2)
    }
    val borderColor = if (highContrastEnabled) {
        Color.Black
    } else {
        MaterialTheme.colorScheme.primary
    }
    val foodColor = if (highContrastEnabled) Color(0xFFB91C1C) else Color(0xFFE11D48)
    val bonusColor = Color(0xFFD97706)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(boardBg)
            .border(2.dp, borderColor, RoundedCornerShape(14.dp))
            .then(
                if (swipeEnabled) {
                    Modifier.pointerInput(dragThresholdPx) {
                        detectDragGestures(
                            onDragStart = {
                                dragAccumX = 0f
                                dragAccumY = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragAccumX += dragAmount.x
                                dragAccumY += dragAmount.y
                                val absX = abs(dragAccumX)
                                val absY = abs(dragAccumY)
                                if (absX > dragThresholdPx || absY > dragThresholdPx) {
                                    val dir = if (absX > absY) {
                                        if (dragAccumX > 0f) Direction.RIGHT else Direction.LEFT
                                    } else {
                                        if (dragAccumY > 0f) Direction.DOWN else Direction.UP
                                    }
                                    onSwipeDirection(dir)
                                    dragAccumX = 0f
                                    dragAccumY = 0f
                                }
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
            .semantics {
                contentDescription = "Slither arcade board, score ${gameState.score}, snake length ${gameState.snake.size}"
            }
            .testTag("game_board_canvas")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val grid = gameState.gridSize.coerceAtLeast(8)
            val cellSize = size.width / grid.toFloat()

            // Crisp soft white-to-mint center glow
            if (!highContrastEnabled) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFFFF), boardBg),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.width * 0.72f
                    )
                )
            }

            // Grid lines
            for (i in 1 until grid) {
                val pos = i * cellSize
                drawLine(
                    color = gridLineColor,
                    start = Offset(pos, 0f),
                    end = Offset(pos, size.height),
                    strokeWidth = 1f
                )
                drawLine(
                    color = gridLineColor,
                    start = Offset(0f, pos),
                    end = Offset(size.width, pos),
                    strokeWidth = 1f
                )
            }

            // Maze Obstacles
            val wallColor = if (highContrastEnabled) Color.Black else Color(0xFF0F766E)
            for (obs in gameState.obstacles) {
                val left = obs.x * cellSize + cellSize * 0.08f
                val top = obs.y * cellSize + cellSize * 0.08f
                val side = cellSize * 0.84f
                drawRoundRect(
                    color = wallColor.copy(alpha = 0.25f),
                    topLeft = Offset(left, top),
                    size = Size(side, side),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawRoundRect(
                    color = wallColor,
                    topLeft = Offset(left, top),
                    size = Size(side, side),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 2.2f)
                )
            }

            // Normal Food Pellet
            drawPellet(
                point = gameState.food,
                cellSize = cellSize,
                color = foodColor,
                pulse = pulse,
                isBonus = false,
                colorblindPattern = colorblindPatternsEnabled
            )

            // Golden Bonus Pellet
            gameState.bonusPellet?.let { bonus ->
                drawPellet(
                    point = bonus.position,
                    cellSize = cellSize,
                    color = bonusColor,
                    pulse = pulse,
                    isBonus = true,
                    colorblindPattern = colorblindPatternsEnabled
                )
            }

            // Smoothly interpolated Snake
            val snake = gameState.snake
            val prevSnake = gameState.previousSnake
            val interp = if (reducedMotionEnabled) 1f else tickProgress

            for (i in snake.indices.reversed()) {
                val curr = snake[i]
                val prev = prevSnake.getOrElse(i) { curr }
                val wrapped = abs(curr.x - prev.x) > 1 || abs(curr.y - prev.y) > 1
                val drawX = if (wrapped) curr.x.toFloat() else prev.x + (curr.x - prev.x) * interp
                val drawY = if (wrapped) curr.y.toFloat() else prev.y + (curr.y - prev.y) * interp

                val segmentColor = resolveSegmentColor(skin, i, snake.size)
                val insetRatio = if (i == 0) 0.06f else if (i == snake.lastIndex) 0.16f else 0.10f
                val left = drawX * cellSize + cellSize * insetRatio
                val top = drawY * cellSize + cellSize * insetRatio
                val segSize = cellSize * (1f - insetRatio * 2f)
                val corner = CornerRadius(segSize * 0.28f, segSize * 0.28f)

                // Soft glow under segment
                if (!highContrastEnabled) {
                    drawRoundRect(
                        color = skin.glowColor.copy(alpha = if (i == 0) 0.35f else 0.16f),
                        topLeft = Offset(left - 2f, top - 2f),
                        size = Size(segSize + 4f, segSize + 4f),
                        cornerRadius = corner
                    )
                }

                drawRoundRect(
                    color = segmentColor,
                    topLeft = Offset(left, top),
                    size = Size(segSize, segSize),
                    cornerRadius = corner
                )

                // Circuit inner pixel accent
                if (skin.pattern == SkinPattern.CIRCUIT && i > 0 && i % 2 == 0) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.32f),
                        topLeft = Offset(left + segSize * 0.3f, top + segSize * 0.3f),
                        size = Size(segSize * 0.4f, segSize * 0.4f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }

                // Snake head eyes and pixel tongue
                if (i == 0) {
                    drawSnakeHeadDetails(
                        left = left,
                        top = top,
                        segSize = segSize,
                        direction = gameState.direction
                    )
                }
            }
        }

        CrtScanlinesOverlay(
            enabled = crtScanlinesEnabled && !highContrastEnabled,
            reducedMotion = reducedMotionEnabled
        )
    }
}

private fun DrawScope.drawPellet(
    point: GridPoint,
    cellSize: Float,
    color: Color,
    pulse: Float,
    isBonus: Boolean,
    colorblindPattern: Boolean
) {
    val cx = (point.x + 0.5f) * cellSize
    val cy = (point.y + 0.5f) * cellSize
    val baseRadius = cellSize * (if (isBonus) 0.36f else 0.30f) * pulse

    // Outer glow
    drawCircle(
        color = color.copy(alpha = 0.25f),
        radius = baseRadius * 1.45f,
        center = Offset(cx, cy)
    )

    if (colorblindPattern) {
        if (isBonus) {
            // Distinct 4-point star / diamond for bonus pellet
            val path = Path().apply {
                moveTo(cx, cy - baseRadius * 1.15f)
                lineTo(cx + baseRadius * 0.45f, cy - baseRadius * 0.45f)
                lineTo(cx + baseRadius * 1.15f, cy)
                lineTo(cx + baseRadius * 0.45f, cy + baseRadius * 0.45f)
                lineTo(cx, cy + baseRadius * 1.15f)
                lineTo(cx - baseRadius * 0.45f, cy + baseRadius * 0.45f)
                lineTo(cx - baseRadius * 1.15f, cy)
                lineTo(cx - baseRadius * 0.45f, cy - baseRadius * 0.45f)
                close()
            }
            drawPath(path, color = color)
        } else {
            // Distinct rotated square + white inner cross for standard food
            val half = baseRadius * 0.9f
            drawRect(
                color = color,
                topLeft = Offset(cx - half, cy - half),
                size = Size(half * 2f, half * 2f)
            )
            drawLine(
                color = Color.White,
                start = Offset(cx - half * 0.55f, cy),
                end = Offset(cx + half * 0.55f, cy),
                strokeWidth = 2.2f
            )
            drawLine(
                color = Color.White,
                start = Offset(cx, cy - half * 0.55f),
                end = Offset(cx, cy + half * 0.55f),
                strokeWidth = 2.2f
            )
        }
    } else {
        drawCircle(
            color = color,
            radius = baseRadius,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.65f),
            radius = baseRadius * 0.34f,
            center = Offset(cx - baseRadius * 0.25f, cy - baseRadius * 0.25f)
        )
    }
}

private fun DrawScope.drawSnakeHeadDetails(
    left: Float,
    top: Float,
    segSize: Float,
    direction: Direction
) {
    val eyeRadius = (segSize * 0.13f).coerceAtLeast(2.2f)
    val pupilRadius = eyeRadius * 0.55f
    val (eye1, eye2) = when (direction) {
        Direction.RIGHT -> Offset(left + segSize * 0.72f, top + segSize * 0.28f) to
            Offset(left + segSize * 0.72f, top + segSize * 0.72f)
        Direction.LEFT -> Offset(left + segSize * 0.28f, top + segSize * 0.28f) to
            Offset(left + segSize * 0.28f, top + segSize * 0.72f)
        Direction.UP -> Offset(left + segSize * 0.28f, top + segSize * 0.28f) to
            Offset(left + segSize * 0.72f, top + segSize * 0.28f)
        Direction.DOWN -> Offset(left + segSize * 0.28f, top + segSize * 0.72f) to
            Offset(left + segSize * 0.72f, top + segSize * 0.72f)
    }

    drawCircle(color = Color.White, radius = eyeRadius, center = eye1)
    drawCircle(color = Color.White, radius = eyeRadius, center = eye2)
    drawCircle(color = Color(0xFF070B10), radius = pupilRadius, center = eye1)
    drawCircle(color = Color(0xFF070B10), radius = pupilRadius, center = eye2)
}

private val PrismColors = listOf(
    Color(0xFF16A34A),
    Color(0xFF0284C7),
    Color(0xFFD97706),
    Color(0xFFE11D48),
    Color(0xFF7C3AED)
)

fun resolveSegmentColor(skin: SnakeSkin, index: Int, totalSize: Int): Color {
    if (index == 0) return skin.headColor
    return when (skin.pattern) {
        SkinPattern.SOLID_GLOW -> {
            val t = (index.toFloat() / totalSize.coerceAtLeast(2).toFloat()).coerceIn(0f, 1f)
            androidx.compose.ui.graphics.lerp(skin.bodyPrimary, skin.bodySecondary, t)
        }
        SkinPattern.STRIPED -> if (index % 2 == 0) skin.bodyPrimary else skin.bodySecondary
        SkinPattern.CIRCUIT -> if (index % 3 == 0) skin.bodySecondary else skin.bodyPrimary
        SkinPattern.PRISM -> PrismColors[index % PrismColors.size]
    }
}

@Composable
fun RetroDPad(
    largeControls: Boolean,
    onDirection: (Direction) -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonSize: Dp = if (largeControls) 64.dp else 52.dp
    val spacing: Dp = if (largeControls) 10.dp else 6.dp

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        DPadButton(
            icon = Icons.Filled.KeyboardArrowUp,
            contentDescription = stringResource(R.string.cd_dpad_up),
            size = buttonSize,
            testTag = "dpad_up",
            onClick = { onDirection(Direction.UP) }
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(buttonSize + spacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DPadButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.cd_dpad_left),
                size = buttonSize,
                testTag = "dpad_left",
                onClick = { onDirection(Direction.LEFT) }
            )
            DPadButton(
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cd_dpad_right),
                size = buttonSize,
                testTag = "dpad_right",
                onClick = { onDirection(Direction.RIGHT) }
            )
        }
        DPadButton(
            icon = Icons.Filled.KeyboardArrowDown,
            contentDescription = stringResource(R.string.cd_dpad_down),
            size = buttonSize,
            testTag = "dpad_down",
            onClick = { onDirection(Direction.DOWN) }
        )
    }
}

@Composable
private fun DPadButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp,
    testTag: String,
    onClick: () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .border(
                width = 1.5.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(12.dp)
            )
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(size * 0.58f)
        )
    }
}
