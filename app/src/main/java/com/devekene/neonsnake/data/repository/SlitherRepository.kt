package com.devekene.neonsnake.data.repository

import com.devekene.neonsnake.data.local.ScoreEntity
import com.devekene.neonsnake.data.local.SettingsEntity
import com.devekene.neonsnake.data.local.SlitherDao
import com.devekene.neonsnake.data.sync.StrictlyOfflineSyncAdapter
import com.devekene.neonsnake.data.sync.SyncAdapter
import com.devekene.neonsnake.data.sync.SyncStatus
import com.devekene.neonsnake.domain.model.ControlScheme
import com.devekene.neonsnake.domain.model.GameMode
import com.devekene.neonsnake.domain.model.GridSizeOption
import com.devekene.neonsnake.domain.model.LeaderboardEntry
import com.devekene.neonsnake.domain.model.PlayerSettings
import com.devekene.neonsnake.domain.model.PracticeSpeed
import com.devekene.neonsnake.security.LocalCryptoManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SlitherRepository {
    val syncAdapter: SyncAdapter
    fun observeLeaderboard(): Flow<List<LeaderboardEntry>>
    fun observeSettings(): Flow<PlayerSettings>
    fun observeBestCompetitiveScore(): Flow<Int>
    suspend fun ensureInitialized()
    suspend fun recordScore(
        mode: GameMode,
        score: Int,
        snakeLength: Int,
        durationSeconds: Int,
        skinId: String
    ): Boolean
    suspend fun updateSettings(transform: (PlayerSettings) -> PlayerSettings)
    suspend fun clearPersonalVault()
    fun isKeystoreEncryptionActive(): Boolean
}

class OfflineSlitherRepository(
    private val dao: SlitherDao,
    private val crypto: LocalCryptoManager,
    override val syncAdapter: SyncAdapter = StrictlyOfflineSyncAdapter
) : SlitherRepository {

    override fun isKeystoreEncryptionActive(): Boolean = crypto.isKeystoreHardwareReady()

    override fun observeLeaderboard(): Flow<List<LeaderboardEntry>> {
        return dao.observeAllScores().map { entities ->
            entities.mapNotNull { entity -> decryptScoreEntity(entity) }
        }
    }

    override fun observeSettings(): Flow<PlayerSettings> {
        return dao.observeSettings().map { entity ->
            entity?.toDomain() ?: PlayerSettings()
        }
    }

    override fun observeBestCompetitiveScore(): Flow<Int> {
        return observeLeaderboard().map { entries ->
            entries.filter { !it.isHouseRival && it.mode.isCompetitive }
                .maxOfOrNull { it.score } ?: 0
        }
    }

    override suspend fun ensureInitialized() {
        if (dao.getSettingsOnce() == null) {
            dao.upsertSettings(PlayerSettings().toEntity())
        }
        if (dao.countScores() == 0) {
            val now = System.currentTimeMillis()
            val houseRivals = listOf(
                buildEncryptedEntity("KAI", GameMode.CLASSIC, 640, 44, 152, "prism_byte", true, now - 86_400_000L * 4),
                buildEncryptedEntity("NOVA", GameMode.CLASSIC, 420, 31, 108, "solar_gold", true, now - 86_400_000L * 3),
                buildEncryptedEntity("BYTE", GameMode.CLASSIC, 230, 20, 74, "cyber_pulse", true, now - 86_400_000L * 2),
                buildEncryptedEntity("REX", GameMode.CLASSIC, 120, 13, 45, "amber_crt", true, now - 86_400_000L),

                buildEncryptedEntity("VOLT", GameMode.BLITZ, 720, 36, 98, "crimson_fang", true, now - 86_400_000L * 3),
                buildEncryptedEntity("ZAP", GameMode.BLITZ, 390, 24, 66, "cyber_pulse", true, now - 86_400_000L * 2),
                buildEncryptedEntity("PIX", GameMode.BLITZ, 180, 15, 41, "neon_viper", true, now - 86_400_000L),

                buildEncryptedEntity("GRID", GameMode.MAZE, 510, 33, 134, "solar_gold", true, now - 86_400_000L * 3),
                buildEncryptedEntity("ECHO", GameMode.MAZE, 280, 21, 82, "amber_crt", true, now - 86_400_000L * 2),
                buildEncryptedEntity("DOT", GameMode.MAZE, 140, 14, 51, "neon_viper", true, now - 86_400_000L)
            )
            dao.insertScores(houseRivals)
        }
    }

    override suspend fun recordScore(
        mode: GameMode,
        score: Int,
        snakeLength: Int,
        durationSeconds: Int,
        skinId: String
    ): Boolean {
        if (score <= 0 || !mode.isCompetitive) return false
        val settings = dao.getSettingsOnce()?.toDomain() ?: PlayerSettings()
        val existingScores = dao.getSettingsOnce()
        val now = System.currentTimeMillis()
        val entity = buildEncryptedEntity(
            alias = settings.playerAlias,
            mode = mode,
            score = score,
            snakeLength = snakeLength,
            durationSeconds = durationSeconds,
            skinId = skinId,
            isHouseRival = false,
            timestampMs = now
        )
        dao.insertScore(entity)
        return existingScores != null
    }

    override suspend fun updateSettings(transform: (PlayerSettings) -> PlayerSettings) {
        val current = dao.getSettingsOnce()?.toDomain() ?: PlayerSettings()
        val updated = transform(current)
        val sanitizedAlias = updated.playerAlias.trim().uppercase().take(12).ifEmpty { "ACE" }
        dao.upsertSettings(updated.copy(playerAlias = sanitizedAlias).toEntity())
    }

    override suspend fun clearPersonalVault() {
        dao.deletePlayerScores()
        val current = dao.getSettingsOnce()?.toDomain() ?: PlayerSettings()
        dao.upsertSettings(current.copy(playerAlias = "ACE", selectedSkinId = "neon_viper").toEntity())
    }

    private fun buildEncryptedEntity(
        alias: String,
        mode: GameMode,
        score: Int,
        snakeLength: Int,
        durationSeconds: Int,
        skinId: String,
        isHouseRival: Boolean,
        timestampMs: Long
    ): ScoreEntity {
        val cleanAlias = alias.replace("|", "").ifBlank { "ACE" }
        val payload = listOf(
            cleanAlias,
            mode.name,
            score.toString(),
            snakeLength.toString(),
            durationSeconds.toString(),
            skinId,
            isHouseRival.toString(),
            timestampMs.toString()
        ).joinToString("|")
        val encrypted = crypto.encrypt(payload)
        val digest = crypto.computeIntegrityDigest(
            cleanAlias,
            mode.name,
            score,
            snakeLength,
            durationSeconds,
            skinId,
            isHouseRival,
            timestampMs
        )
        return ScoreEntity(
            modeName = mode.name,
            scoreIndex = score,
            encryptedPayload = encrypted,
            integrityDigest = digest,
            isHouseRival = isHouseRival,
            timestampMs = timestampMs,
            syncStatus = SyncStatus.LOCAL_ONLY.name
        )
    }

    private fun decryptScoreEntity(entity: ScoreEntity): LeaderboardEntry? {
        val plain = crypto.decrypt(entity.encryptedPayload) ?: return null
        val parts = plain.split("|")
        if (parts.size != 8) return null

        val alias = parts[0]
        val mode = runCatching { GameMode.valueOf(parts[1]) }.getOrNull() ?: return null
        val score = parts[2].toIntOrNull() ?: return null
        val length = parts[3].toIntOrNull() ?: return null
        val duration = parts[4].toIntOrNull() ?: return null
        val skinId = parts[5]
        val isRival = parts[6].toBooleanStrictOrNull() ?: return null
        val ts = parts[7].toLongOrNull() ?: return null

        val expectedDigest = crypto.computeIntegrityDigest(
            alias,
            mode.name,
            score,
            length,
            duration,
            skinId,
            isRival,
            ts
        )
        val verified = expectedDigest == entity.integrityDigest && score == entity.scoreIndex

        return LeaderboardEntry(
            id = entity.id,
            playerAlias = alias,
            mode = mode,
            score = score,
            snakeLength = length,
            durationSeconds = duration,
            skinId = skinId,
            timestampMs = ts,
            isHouseRival = isRival,
            isIntegrityVerified = verified
        )
    }

    private fun PlayerSettings.toEntity(): SettingsEntity = SettingsEntity(
        id = 1,
        encryptedAlias = crypto.encrypt(playerAlias),
        selectedSkinId = selectedSkinId,
        hapticsEnabled = hapticsEnabled,
        soundEnabled = soundEnabled,
        controlSchemeName = controlScheme.name,
        crtScanlinesEnabled = crtScanlinesEnabled,
        highContrastEnabled = highContrastEnabled,
        reducedMotionEnabled = reducedMotionEnabled,
        largeControlsEnabled = largeControlsEnabled,
        colorblindPatternsEnabled = colorblindPatternsEnabled,
        gridSizeName = gridSizeOption.name,
        practiceSpeedName = practiceSpeed.name,
        practiceNoSelfCrash = practiceNoSelfCrash
    )

    private fun SettingsEntity.toDomain(): PlayerSettings {
        val decryptedAlias = crypto.decrypt(encryptedAlias)?.takeIf { it.isNotBlank() } ?: "ACE"
        return PlayerSettings(
            playerAlias = decryptedAlias,
            selectedSkinId = selectedSkinId,
            hapticsEnabled = hapticsEnabled,
            soundEnabled = soundEnabled,
            controlScheme = runCatching { ControlScheme.valueOf(controlSchemeName) }
                .getOrDefault(ControlScheme.HYBRID),
            crtScanlinesEnabled = crtScanlinesEnabled,
            highContrastEnabled = highContrastEnabled,
            reducedMotionEnabled = reducedMotionEnabled,
            largeControlsEnabled = largeControlsEnabled,
            colorblindPatternsEnabled = colorblindPatternsEnabled,
            gridSizeOption = runCatching { GridSizeOption.valueOf(gridSizeName) }
                .getOrDefault(GridSizeOption.STANDARD),
            practiceSpeed = runCatching { PracticeSpeed.valueOf(practiceSpeedName) }
                .getOrDefault(PracticeSpeed.NORMAL),
            practiceNoSelfCrash = practiceNoSelfCrash
        )
    }
}
