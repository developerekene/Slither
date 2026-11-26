package com.devekene.neonsnake.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.devekene.neonsnake.data.local.SlitherDatabase
import com.devekene.neonsnake.data.repository.OfflineSlitherRepository
import com.devekene.neonsnake.data.repository.SlitherRepository
import com.devekene.neonsnake.domain.engine.SnakeEngine
import com.devekene.neonsnake.domain.model.ControlScheme
import com.devekene.neonsnake.domain.model.Direction
import com.devekene.neonsnake.domain.model.GameMode
import com.devekene.neonsnake.domain.model.GameState
import com.devekene.neonsnake.domain.model.GameStatus
import com.devekene.neonsnake.domain.model.GridSizeOption
import com.devekene.neonsnake.domain.model.LeaderboardEntry
import com.devekene.neonsnake.domain.model.PlayerSettings
import com.devekene.neonsnake.domain.model.PracticeSpeed
import com.devekene.neonsnake.domain.model.SnakeSkins
import com.devekene.neonsnake.feedback.HapticAndAudioManager
import com.devekene.neonsnake.security.LocalCryptoManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class SlitherViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SlitherDatabase.getInstance(application)
    private val cryptoManager = LocalCryptoManager()
    private val repository: SlitherRepository = OfflineSlitherRepository(
        dao = database.slitherDao(),
        crypto = cryptoManager
    )
    private val engine = SnakeEngine()
    private val feedback = HapticAndAudioManager(application)

    val settings: StateFlow<PlayerSettings> = repository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerSettings())

    val leaderboard: StateFlow<List<LeaderboardEntry>> = repository.observeLeaderboard()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bestCompetitiveScore: StateFlow<Int> = repository.observeBestCompetitiveScore()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _gameState = MutableStateFlow(
        engine.createInitialState(GameMode.CLASSIC, GridSizeOption.STANDARD.size)
    )
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _tickProgress = MutableStateFlow(1f)
    val tickProgress: StateFlow<Float> = _tickProgress.asStateFlow()

    val isKeystoreSecured: Boolean = repository.isKeystoreEncryptionActive()
    val isOfflineOnlyEnforced: Boolean = repository.syncAdapter.isOfflineEnforced

    private var gameLoopJob: Job? = null
    private var activeBestForMode: Int = 0
    private var scoreRecordedForCurrentRun: Boolean = false

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun startNewSession(mode: GameMode) {
        val currentSettings = settings.value
        activeBestForMode = leaderboard.value
            .filter { !it.isHouseRival && it.mode == mode }
            .maxOfOrNull { it.score } ?: 0
        scoreRecordedForCurrentRun = false
        _tickProgress.value = 1f
        _gameState.value = engine.createInitialState(
            mode = mode,
            gridSize = currentSettings.gridSizeOption.size,
            practiceSpeed = currentSettings.practiceSpeed,
            practiceNoSelfCrash = currentSettings.practiceNoSelfCrash
        )
        ensureLoopRunning()
    }

    fun startGame() {
        val current = _gameState.value
        val started = engine.start(current)
        if (started != current) {
            _gameState.value = started
            feedback.onButtonTap(settings.value.hapticsEnabled)
            ensureLoopRunning()
        }
    }

    fun onDirectionInput(direction: Direction) {
        val current = _gameState.value
        val updated = engine.enqueueDirection(current, direction)
        if (updated != current) {
            _gameState.value = updated
            feedback.onTurn(settings.value.hapticsEnabled)
            if (updated.status == GameStatus.RUNNING) {
                ensureLoopRunning()
            }
        }
    }

    fun pauseGame() {
        val current = _gameState.value
        if (current.status == GameStatus.RUNNING) {
            _gameState.value = current.copy(status = GameStatus.PAUSED)
            feedback.onButtonTap(settings.value.hapticsEnabled)
        }
    }

    fun resumeGame() {
        val current = _gameState.value
        if (current.status == GameStatus.PAUSED) {
            _gameState.value = current.copy(status = GameStatus.RUNNING)
            feedback.onButtonTap(settings.value.hapticsEnabled)
            ensureLoopRunning()
        }
    }

    fun restartCurrentSession() {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        startNewSession(_gameState.value.mode)
    }

    fun stopGameLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = null
    }

    private fun ensureLoopRunning() {
        if (gameLoopJob?.isActive == true) return
        gameLoopJob = viewModelScope.launch {
            var lastNanos = System.nanoTime()
            var tickAccumulatorMs = 0.0
            var secondsAccumulatorMs = 0.0

            while (isActive) {
                delay(16L)
                val nowNanos = System.nanoTime()
                val deltaMs = ((nowNanos - lastNanos) / 1_000_000.0).coerceIn(0.0, 100.0)
                lastNanos = nowNanos

                val state = _gameState.value
                val currentSettings = settings.value

                if (state.status != GameStatus.RUNNING) {
                    _tickProgress.value = 1f
                    continue
                }

                tickAccumulatorMs += deltaMs
                secondsAccumulatorMs += deltaMs

                val stepDurationMs = state.currentTickMs.toDouble().coerceAtLeast(45.0)
                if (tickAccumulatorMs >= stepDurationMs) {
                    tickAccumulatorMs -= stepDurationMs
                    if (tickAccumulatorMs > stepDurationMs) {
                        tickAccumulatorMs = 0.0
                    }

                    val nextSeconds = if (secondsAccumulatorMs >= 1000.0) {
                        secondsAccumulatorMs -= 1000.0
                        state.elapsedSeconds + 1
                    } else {
                        state.elapsedSeconds
                    }

                    val outcome = engine.step(
                        state = state.copy(elapsedSeconds = nextSeconds),
                        practiceSpeed = currentSettings.practiceSpeed
                    )

                    val isNewBest = outcome.state.mode.isCompetitive &&
                        outcome.state.score > activeBestForMode &&
                        outcome.state.score > 0

                    val finalState = outcome.state.copy(isNewPersonalBest = isNewBest)
                    _gameState.value = finalState

                    when {
                        outcome.crashed -> {
                            feedback.onCrash(
                                hapticsEnabled = currentSettings.hapticsEnabled,
                                soundEnabled = currentSettings.soundEnabled
                            )
                            _tickProgress.value = 1f
                            persistScoreIfNeeded(finalState)
                        }
                        outcome.ateBonus -> {
                            feedback.onEatBonus(
                                hapticsEnabled = currentSettings.hapticsEnabled,
                                soundEnabled = currentSettings.soundEnabled
                            )
                        }
                        outcome.ateNormal -> {
                            feedback.onEatNormal(
                                hapticsEnabled = currentSettings.hapticsEnabled,
                                soundEnabled = currentSettings.soundEnabled
                            )
                        }
                    }
                } else if (secondsAccumulatorMs >= 1000.0) {
                    secondsAccumulatorMs -= 1000.0
                    _gameState.value = _gameState.value.copy(
                        elapsedSeconds = _gameState.value.elapsedSeconds + 1
                    )
                }

                _tickProgress.value = if (currentSettings.reducedMotionEnabled) {
                    1f
                } else {
                    (tickAccumulatorMs / stepDurationMs).toFloat().coerceIn(0f, 1f)
                }
            }
        }
    }

    private fun persistScoreIfNeeded(state: GameState) {
        if (scoreRecordedForCurrentRun || !state.mode.isCompetitive || state.score <= 0) {
            return
        }
        scoreRecordedForCurrentRun = true
        viewModelScope.launch {
            repository.recordScore(
                mode = state.mode,
                score = state.score,
                snakeLength = state.snake.size,
                durationSeconds = state.elapsedSeconds,
                skinId = settings.value.selectedSkinId
            )
        }
    }

    fun selectSkin(skinId: String) {
        val skin = SnakeSkins.findById(skinId)
        val best = bestCompetitiveScore.value
        if (best < skin.unlockScore) return
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.updateSettings { it.copy(selectedSkinId = skin.id) }
        }
    }

    fun updatePlayerAlias(alias: String) {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.updateSettings { it.copy(playerAlias = alias) }
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateSettings { it.copy(hapticsEnabled = enabled) }
        }
        if (enabled) feedback.onButtonTap(true)
    }

    fun setSoundEnabled(enabled: Boolean) {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.updateSettings { it.copy(soundEnabled = enabled) }
        }
    }

    fun setControlScheme(scheme: ControlScheme) {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.updateSettings { it.copy(controlScheme = scheme) }
        }
    }

    fun setGridSize(option: GridSizeOption) {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.updateSettings { it.copy(gridSizeOption = option) }
        }
    }

    fun setPracticeSpeed(speed: PracticeSpeed) {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.updateSettings { it.copy(practiceSpeed = speed) }
        }
    }

    fun setPracticeNoSelfCrash(enabled: Boolean) {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.updateSettings { it.copy(practiceNoSelfCrash = enabled) }
        }
    }

    fun setCrtScanlinesEnabled(enabled: Boolean) {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.updateSettings { it.copy(crtScanlinesEnabled = enabled) }
        }
    }

    fun setHighContrastEnabled(enabled: Boolean) {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.updateSettings { it.copy(highContrastEnabled = enabled) }
        }
    }

    fun setReducedMotionEnabled(enabled: Boolean) {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.updateSettings { it.copy(reducedMotionEnabled = enabled) }
        }
    }

    fun setLargeControlsEnabled(enabled: Boolean) {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.updateSettings { it.copy(largeControlsEnabled = enabled) }
        }
    }

    fun setColorblindPatternsEnabled(enabled: Boolean) {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.updateSettings { it.copy(colorblindPatternsEnabled = enabled) }
        }
    }

    fun clearPersonalVault() {
        feedback.onButtonTap(settings.value.hapticsEnabled)
        viewModelScope.launch {
            repository.clearPersonalVault()
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopGameLoop()
    }
}
