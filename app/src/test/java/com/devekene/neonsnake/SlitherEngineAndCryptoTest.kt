package com.devekene.neonsnake

import com.devekene.neonsnake.domain.engine.SnakeEngine
import com.devekene.neonsnake.domain.model.Direction
import com.devekene.neonsnake.domain.model.GameMode
import com.devekene.neonsnake.domain.model.GameStatus
import com.devekene.neonsnake.domain.model.GridPoint
import com.devekene.neonsnake.security.LocalCryptoManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SlitherEngineAndCryptoTest {

    @Test
    fun `start run and forward direction immediately transition READY game to RUNNING`() {
        val engine = SnakeEngine(Random(11))
        val initial = engine.createInitialState(GameMode.CLASSIC, 16)
        assertEquals(GameStatus.READY, initial.status)

        val startedViaButton = engine.start(initial)
        assertEquals(GameStatus.RUNNING, startedViaButton.status)

        val startedViaForwardSwipe = engine.enqueueDirection(initial, Direction.RIGHT)
        assertEquals(GameStatus.RUNNING, startedViaForwardSwipe.status)
        assertEquals(Direction.RIGHT, startedViaForwardSwipe.direction)
    }

    @Test
    fun `snake engine buffers rapid orthogonal turns and prevents 180 reversal`() {
        val engine = SnakeEngine(Random(42))
        var state = engine.createInitialState(GameMode.CLASSIC, 16)
        assertEquals(GameStatus.READY, state.status)

        // Immediate opposite (LEFT when facing RIGHT) must be ignored
        val ignoredOpposite = engine.enqueueDirection(state, Direction.LEFT)
        assertEquals(GameStatus.READY, ignoredOpposite.status)

        // Queue UP then LEFT rapidly before next tick
        state = engine.enqueueDirection(state, Direction.UP)
        state = engine.enqueueDirection(state, Direction.LEFT)
        assertEquals(GameStatus.RUNNING, state.status)
        assertEquals(listOf(Direction.UP, Direction.LEFT), state.queuedDirections)

        val step1 = engine.step(state)
        assertEquals(Direction.UP, step1.state.direction)
        val step2 = engine.step(step1.state)
        assertEquals(Direction.LEFT, step2.state.direction)
    }

    @Test
    fun `practice mode wraps edges without crashing while classic crashes on border`() {
        val engine = SnakeEngine(Random(7))
        val practice = engine.createInitialState(GameMode.PRACTICE, 12).copy(
            snake = listOf(GridPoint(11, 6), GridPoint(10, 6), GridPoint(9, 6)),
            direction = Direction.RIGHT,
            status = GameStatus.RUNNING
        )
        val practiceStep = engine.step(practice)
        assertEquals(GameStatus.RUNNING, practiceStep.state.status)
        assertEquals(GridPoint(0, 6), practiceStep.state.snake.first())

        val classic = practice.copy(mode = GameMode.CLASSIC, wrapEdges = false)
        val classicStep = engine.step(classic)
        assertTrue(classicStep.crashed)
        assertEquals(GameStatus.GAME_OVER, classicStep.state.status)
    }

    @Test
    fun `local crypto manager encrypts with unique IV and rejects tampered ciphertext`() {
        val crypto = LocalCryptoManager("test_alias")
        val secret = "ACE|CLASSIC|450|30|92|neon_viper|false|1700000000"
        val enc1 = crypto.encrypt(secret)
        val enc2 = crypto.encrypt(secret)

        assertNotEquals(enc1, enc2)
        assertEquals(secret, crypto.decrypt(enc1))
        assertEquals(secret, crypto.decrypt(enc2))

        // Corrupt last character to verify GCM tag rejection
        val tampered = enc1.dropLast(2) + if (enc1.endsWith("AA")) "BB" else "AA"
        assertNull(crypto.decrypt(tampered))
    }
}
