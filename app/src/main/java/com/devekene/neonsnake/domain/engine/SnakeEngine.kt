package com.devekene.neonsnake.domain.engine

import com.devekene.neonsnake.domain.model.BonusPellet
import com.devekene.neonsnake.domain.model.Direction
import com.devekene.neonsnake.domain.model.GameMode
import com.devekene.neonsnake.domain.model.GameState
import com.devekene.neonsnake.domain.model.GameStatus
import com.devekene.neonsnake.domain.model.GridPoint
import com.devekene.neonsnake.domain.model.PracticeSpeed
import kotlin.math.max
import kotlin.random.Random

data class GameTickResult(
    val state: GameState,
    val ateNormal: Boolean = false,
    val ateBonus: Boolean = false,
    val crashed: Boolean = false
)

class SnakeEngine(
    private val random: Random = Random.Default
) {
    fun createInitialState(
        mode: GameMode,
        gridSize: Int,
        practiceSpeed: PracticeSpeed = PracticeSpeed.NORMAL,
        practiceNoSelfCrash: Boolean = false
    ): GameState {
        val midY = gridSize / 2
        val startX = (gridSize / 3).coerceAtLeast(3)
        val initialSnake = listOf(
            GridPoint(startX, midY),
            GridPoint(startX - 1, midY),
            GridPoint(startX - 2, midY),
            GridPoint(startX - 3, midY)
        )
        val obstacles = if (mode == GameMode.MAZE) buildMazeObstacles(gridSize, initialSnake) else emptySet()
        val food = spawnPellet(gridSize, initialSnake, obstacles, null)
        val baseTick = if (mode == GameMode.PRACTICE) practiceSpeed.tickMs else mode.baseTickMs

        return GameState(
            mode = mode,
            gridSize = gridSize,
            snake = initialSnake,
            previousSnake = initialSnake,
            direction = Direction.RIGHT,
            queuedDirections = emptyList(),
            food = food,
            bonusPellet = null,
            obstacles = obstacles,
            score = 0,
            pelletsEaten = 0,
            comboMultiplier = 1,
            comboTicksLeft = 0,
            tickCount = 0,
            elapsedSeconds = 0,
            currentTickMs = baseTick,
            status = GameStatus.READY,
            wrapEdges = mode == GameMode.PRACTICE,
            selfCollisionEnabled = !(mode == GameMode.PRACTICE && practiceNoSelfCrash),
            isNewPersonalBest = false
        )
    }

    fun start(state: GameState): GameState {
        if (state.status != GameStatus.READY) return state
        return state.copy(status = GameStatus.RUNNING)
    }

    fun enqueueDirection(state: GameState, requested: Direction): GameState {
        if (state.status == GameStatus.GAME_OVER || state.status == GameStatus.PAUSED) {
            return state
        }
        val lastEffective = state.queuedDirections.lastOrNull() ?: state.direction
        if (state.status == GameStatus.READY) {
            if (requested == state.direction) {
                return state.copy(status = GameStatus.RUNNING)
            }
            if (requested.isOpposite(state.direction)) {
                return state
            }
            return state.copy(
                queuedDirections = listOf(requested),
                status = GameStatus.RUNNING
            )
        }
        if (requested == lastEffective || requested.isOpposite(lastEffective)) {
            return state
        }
        if (state.queuedDirections.size >= 2) {
            return state
        }
        return state.copy(
            queuedDirections = state.queuedDirections + requested
        )
    }

    fun step(
        state: GameState,
        practiceSpeed: PracticeSpeed = PracticeSpeed.NORMAL
    ): GameTickResult {
        if (state.status != GameStatus.RUNNING) {
            return GameTickResult(state)
        }

        val activeDirection = state.queuedDirections.firstOrNull() ?: state.direction
        val remainingQueue = if (state.queuedDirections.isNotEmpty()) {
            state.queuedDirections.drop(1)
        } else {
            emptyList()
        }

        val currentHead = state.snake.first()
        var nextX = currentHead.x
        var nextY = currentHead.y
        when (activeDirection) {
            Direction.UP -> nextY -= 1
            Direction.DOWN -> nextY += 1
            Direction.LEFT -> nextX -= 1
            Direction.RIGHT -> nextX += 1
        }

        if (state.wrapEdges) {
            nextX = ((nextX % state.gridSize) + state.gridSize) % state.gridSize
            nextY = ((nextY % state.gridSize) + state.gridSize) % state.gridSize
        } else {
            if (nextX < 0 || nextX >= state.gridSize || nextY < 0 || nextY >= state.gridSize) {
                return GameTickResult(
                    state = state.copy(
                        direction = activeDirection,
                        queuedDirections = remainingQueue,
                        status = GameStatus.GAME_OVER
                    ),
                    crashed = true
                )
            }
        }

        val nextHead = GridPoint(nextX, nextY)

        if (nextHead in state.obstacles) {
            return GameTickResult(
                state = state.copy(
                    direction = activeDirection,
                    queuedDirections = remainingQueue,
                    status = GameStatus.GAME_OVER
                ),
                crashed = true
            )
        }

        val ateNormal = nextHead == state.food
        val ateBonus = state.bonusPellet?.position == nextHead
        val grew = ateNormal || ateBonus

        val bodyToCheck = if (grew) state.snake else state.snake.dropLast(1)
        if (state.selfCollisionEnabled && nextHead in bodyToCheck) {
            return GameTickResult(
                state = state.copy(
                    direction = activeDirection,
                    queuedDirections = remainingQueue,
                    status = GameStatus.GAME_OVER
                ),
                crashed = true
            )
        }

        val updatedSnake = buildList {
            add(nextHead)
            addAll(if (grew) state.snake else state.snake.dropLast(1))
        }

        var updatedComboTicks = max(0, state.comboTicksLeft - 1)
        var updatedMultiplier = if (updatedComboTicks == 0) 1 else state.comboMultiplier
        var pointsEarned = 0

        if (ateNormal) {
            val basePoints = if (state.mode == GameMode.BLITZ) 15 else 10
            if (state.comboTicksLeft > 0) {
                updatedMultiplier = (state.comboMultiplier + 1).coerceAtMost(4)
            } else {
                updatedMultiplier = 1
            }
            updatedComboTicks = if (state.mode == GameMode.BLITZ) 24 else 18
            pointsEarned += basePoints * updatedMultiplier
        }

        if (ateBonus) {
            val bonusBase = if (state.mode == GameMode.BLITZ) 60 else 45
            pointsEarned += bonusBase * updatedMultiplier
            updatedComboTicks = 24
        }

        val newPelletsEaten = state.pelletsEaten + (if (ateNormal) 1 else 0) + (if (ateBonus) 1 else 0)
        val newScore = state.score + pointsEarned
        val newTickCount = state.tickCount + 1

        val nextBonus = when {
            ateBonus -> null
            state.bonusPellet != null -> {
                val left = state.bonusPellet.ticksRemaining - 1
                if (left <= 0) null else state.bonusPellet.copy(ticksRemaining = left)
            }
            ateNormal && newPelletsEaten > 0 && newPelletsEaten % 5 == 0 -> {
                val bonusPos = spawnPellet(state.gridSize, updatedSnake, state.obstacles, state.food)
                BonusPellet(position = bonusPos, ticksRemaining = 42, maxTicks = 42)
            }
            else -> null
        }

        val nextFood = if (ateNormal) {
            spawnPellet(state.gridSize, updatedSnake, state.obstacles, nextBonus?.position)
        } else {
            state.food
        }

        val nextTickMs = computeTickSpeed(state.mode, newPelletsEaten, practiceSpeed)

        return GameTickResult(
            state = state.copy(
                snake = updatedSnake,
                previousSnake = state.snake,
                direction = activeDirection,
                queuedDirections = remainingQueue,
                food = nextFood,
                bonusPellet = nextBonus,
                score = newScore,
                pelletsEaten = newPelletsEaten,
                comboMultiplier = updatedMultiplier,
                comboTicksLeft = updatedComboTicks,
                tickCount = newTickCount,
                currentTickMs = nextTickMs
            ),
            ateNormal = ateNormal,
            ateBonus = ateBonus,
            crashed = false
        )
    }

    private fun computeTickSpeed(
        mode: GameMode,
        pelletsEaten: Int,
        practiceSpeed: PracticeSpeed
    ): Long {
        if (mode == GameMode.PRACTICE) {
            return practiceSpeed.tickMs
        }
        val speedStep = when (mode) {
            GameMode.BLITZ -> pelletsEaten * 3L
            GameMode.CLASSIC -> pelletsEaten * 2L
            GameMode.MAZE -> (pelletsEaten * 1.5).toLong()
            GameMode.PRACTICE -> 0L
        }
        return (mode.baseTickMs - speedStep).coerceAtLeast(mode.minTickMs)
    }

    private fun buildMazeObstacles(gridSize: Int, safeSnake: List<GridPoint>): Set<GridPoint> {
        val obstacles = mutableSetOf<GridPoint>()
        val midY = gridSize / 2
        val inset = 3
        val far = gridSize - 1 - inset

        // Four symmetric L-shaped retro neon barriers near the corners
        for (offset in 0..2) {
            obstacles += GridPoint(inset + offset, inset)
            obstacles += GridPoint(inset, inset + offset)

            obstacles += GridPoint(far - offset, inset)
            obstacles += GridPoint(far, inset + offset)

            obstacles += GridPoint(inset + offset, far)
            obstacles += GridPoint(inset, far - offset)

            obstacles += GridPoint(far - offset, far)
            obstacles += GridPoint(far, far - offset)
        }

        // Two vertical pillars flanking center
        val midX = gridSize / 2
        for (dy in -2..2) {
            if (dy != 0) {
                obstacles += GridPoint(midX, midY + dy)
            }
        }

        // Keep starting lane completely clear
        val safeZone = buildSet {
            addAll(safeSnake)
            for (x in 0 until gridSize) {
                add(GridPoint(x, midY))
            }
        }
        obstacles.removeAll(safeZone)
        return obstacles
    }

    private fun spawnPellet(
        gridSize: Int,
        snake: List<GridPoint>,
        obstacles: Set<GridPoint>,
        otherPellet: GridPoint?
    ): GridPoint {
        val occupied = HashSet<GridPoint>(snake.size + obstacles.size + 1)
        occupied.addAll(snake)
        occupied.addAll(obstacles)
        if (otherPellet != null) {
            occupied.add(otherPellet)
        }
        val candidates = ArrayList<GridPoint>(gridSize * gridSize)
        for (y in 0 until gridSize) {
            for (x in 0 until gridSize) {
                val p = GridPoint(x, y)
                if (p !in occupied) {
                    candidates.add(p)
                }
            }
        }
        if (candidates.isEmpty()) {
            return GridPoint(0, 0)
        }
        return candidates[random.nextInt(candidates.size)]
    }
}
