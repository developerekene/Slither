package com.devekene.neonsnake.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SlitherDao {
    @Query("SELECT * FROM encrypted_scores ORDER BY scoreIndex DESC, timestampMs ASC")
    fun observeAllScores(): Flow<List<ScoreEntity>>

    @Query("SELECT COUNT(*) FROM encrypted_scores")
    suspend fun countScores(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScore(entity: ScoreEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScores(entities: List<ScoreEntity>)

    @Query("DELETE FROM encrypted_scores WHERE isHouseRival = 0")
    suspend fun deletePlayerScores()

    @Query("SELECT * FROM player_settings WHERE id = 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM player_settings WHERE id = 1")
    suspend fun getSettingsOnce(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(entity: SettingsEntity)
}
