package com.devekene.neonsnake.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.devekene.neonsnake.data.sync.SyncStatus

@Entity(tableName = "encrypted_scores")
data class ScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val modeName: String,
    val scoreIndex: Int,
    val encryptedPayload: String,
    val integrityDigest: String,
    val isHouseRival: Boolean,
    val timestampMs: Long,
    val syncStatus: String = SyncStatus.LOCAL_ONLY.name
)

@Entity(tableName = "player_settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val encryptedAlias: String,
    val selectedSkinId: String,
    val hapticsEnabled: Boolean,
    val soundEnabled: Boolean,
    val controlSchemeName: String,
    val crtScanlinesEnabled: Boolean,
    val highContrastEnabled: Boolean,
    val reducedMotionEnabled: Boolean,
    val largeControlsEnabled: Boolean,
    val colorblindPatternsEnabled: Boolean,
    val gridSizeName: String,
    val practiceSpeedName: String,
    val practiceNoSelfCrash: Boolean
)
