package com.devekene.neonsnake.domain.model

import androidx.compose.ui.graphics.Color

enum class Direction {
    UP, DOWN, LEFT, RIGHT;

    fun isOpposite(other: Direction): Boolean = when (this) {
        UP -> other == DOWN
        DOWN -> other == UP
        LEFT -> other == RIGHT
        RIGHT -> other == LEFT
    }
}

data class GridPoint(val x: Int, val y: Int)

enum class GameMode(
    val title: String,
    val subtitle: String,
    val isCompetitive: Boolean,
    val baseTickMs: Long,
    val minTickMs: Long
) {
    CLASSIC(
        title = "Classic",
        subtitle = "Retro walls & rising speed",
        isCompetitive = true,
        baseTickMs = 155L,
        minTickMs = 72L
    ),
    BLITZ(
        title = "Blitz Rush",
        subtitle = "High-speed combo multiplier",
        isCompetitive = true,
        baseTickMs = 112L,
        minTickMs = 58L
    ),
    MAZE(
        title = "Cyber Maze",
        subtitle = "Navigate fixed neon barriers",
        isCompetitive = true,
        baseTickMs = 160L,
        minTickMs = 80L
    ),
    PRACTICE(
        title = "Practice",
        subtitle = "Wrap-around walls & custom pace",
        isCompetitive = false,
        baseTickMs = 175L,
        minTickMs = 95L
    )
}

enum class PracticeSpeed(val label: String, val tickMs: Long) {
    CHILL("Chill", 210L),
    NORMAL("Steady", 155L),
    TURBO("Turbo", 105L)
}

enum class ControlScheme(val label: String, val description: String) {
    HYBRID("Hybrid", "Swipe board + compact D-Pad"),
    SWIPE("Swipe Only", "Full-arena gesture steering"),
    DPAD("Arcade D-Pad", "Tactile directional buttons")
}

enum class GridSizeOption(val label: String, val size: Int) {
    COMPACT("16x16 Classic", 16),
    STANDARD("20x20 Arena", 20)
}

enum class SkinPattern {
    SOLID_GLOW,
    STRIPED,
    CIRCUIT,
    PRISM
}

data class SnakeSkin(
    val id: String,
    val name: String,
    val tagline: String,
    val headColor: Color,
    val bodyPrimary: Color,
    val bodySecondary: Color,
    val glowColor: Color,
    val pattern: SkinPattern,
    val unlockScore: Int
)

object SnakeSkins {
    val ALL: List<SnakeSkin> = listOf(
        SnakeSkin(
            id = "neon_viper",
            name = "Emerald Viper",
            tagline = "Classic arcade green strike",
            headColor = Color(0xFF15803D),
            bodyPrimary = Color(0xFF16A34A),
            bodySecondary = Color(0xFF22C55E),
            glowColor = Color(0x4D16A34A),
            pattern = SkinPattern.SOLID_GLOW,
            unlockScore = 0
        ),
        SnakeSkin(
            id = "cyber_pulse",
            name = "Cyber Pulse",
            tagline = "Electric teal circuit trail",
            headColor = Color(0xFF0F766E),
            bodyPrimary = Color(0xFF0D9488),
            bodySecondary = Color(0xFF0284C7),
            glowColor = Color(0x4D0D9488),
            pattern = SkinPattern.CIRCUIT,
            unlockScore = 0
        ),
        SnakeSkin(
            id = "amber_crt",
            name = "Amber Crest",
            tagline = "Warm arcade amber stripe",
            headColor = Color(0xFFB45309),
            bodyPrimary = Color(0xFFD97706),
            bodySecondary = Color(0xFFF59E0B),
            glowColor = Color(0x4DD97706),
            pattern = SkinPattern.STRIPED,
            unlockScore = 0
        ),
        SnakeSkin(
            id = "crimson_fang",
            name = "Crimson Fang",
            tagline = "Laser crimson & violet",
            headColor = Color(0xFFBE123C),
            bodyPrimary = Color(0xFFE11D48),
            bodySecondary = Color(0xFF7C3AED),
            glowColor = Color(0x4DE11D48),
            pattern = SkinPattern.STRIPED,
            unlockScore = 150
        ),
        SnakeSkin(
            id = "solar_gold",
            name = "Solar Gold",
            tagline = "Arcade champion bullion",
            headColor = Color(0xFF92400E),
            bodyPrimary = Color(0xFFEAB308),
            bodySecondary = Color(0xFFCA8A04),
            glowColor = Color(0x4DEAB308),
            pattern = SkinPattern.CIRCUIT,
            unlockScore = 350
        ),
        SnakeSkin(
            id = "prism_byte",
            name = "Prism Byte",
            tagline = "Chromatic 8-bit spectrum",
            headColor = Color(0xFF0F172A),
            bodyPrimary = Color(0xFF16A34A),
            bodySecondary = Color(0xFFE11D48),
            glowColor = Color(0x4D0284C7),
            pattern = SkinPattern.PRISM,
            unlockScore = 600
        )
    )

    fun findById(id: String): SnakeSkin = ALL.firstOrNull { it.id == id } ?: ALL.first()
}

enum class PelletType {
    NORMAL,
    GOLDEN_BONUS
}

data class BonusPellet(
    val position: GridPoint,
    val ticksRemaining: Int,
    val maxTicks: Int = 42
)

enum class GameStatus {
    READY,
    RUNNING,
    PAUSED,
    GAME_OVER
}

data class GameState(
    val mode: GameMode = GameMode.CLASSIC,
    val gridSize: Int = 18,
    val snake: List<GridPoint> = emptyList(),
    val previousSnake: List<GridPoint> = emptyList(),
    val direction: Direction = Direction.RIGHT,
    val queuedDirections: List<Direction> = emptyList(),
    val food: GridPoint = GridPoint(12, 9),
    val bonusPellet: BonusPellet? = null,
    val obstacles: Set<GridPoint> = emptySet(),
    val score: Int = 0,
    val pelletsEaten: Int = 0,
    val comboMultiplier: Int = 1,
    val comboTicksLeft: Int = 0,
    val tickCount: Int = 0,
    val elapsedSeconds: Int = 0,
    val currentTickMs: Long = 155L,
    val status: GameStatus = GameStatus.READY,
    val wrapEdges: Boolean = false,
    val selfCollisionEnabled: Boolean = true,
    val isNewPersonalBest: Boolean = false
)

data class LeaderboardEntry(
    val id: Long,
    val playerAlias: String,
    val mode: GameMode,
    val score: Int,
    val snakeLength: Int,
    val durationSeconds: Int,
    val skinId: String,
    val timestampMs: Long,
    val isHouseRival: Boolean,
    val isIntegrityVerified: Boolean
)

data class PlayerSettings(
    val playerAlias: String = "ACE",
    val selectedSkinId: String = "neon_viper",
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val controlScheme: ControlScheme = ControlScheme.HYBRID,
    val crtScanlinesEnabled: Boolean = true,
    val highContrastEnabled: Boolean = false,
    val reducedMotionEnabled: Boolean = false,
    val largeControlsEnabled: Boolean = false,
    val colorblindPatternsEnabled: Boolean = false,
    val gridSizeOption: GridSizeOption = GridSizeOption.STANDARD,
    val practiceSpeed: PracticeSpeed = PracticeSpeed.NORMAL,
    val practiceNoSelfCrash: Boolean = false
)
