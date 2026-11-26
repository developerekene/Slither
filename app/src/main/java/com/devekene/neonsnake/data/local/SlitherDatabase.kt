package com.devekene.neonsnake.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ScoreEntity::class, SettingsEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SlitherDatabase : RoomDatabase() {
    abstract fun slitherDao(): SlitherDao

    companion object {
        @Volatile
        private var INSTANCE: SlitherDatabase? = null

        fun getInstance(context: Context): SlitherDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SlitherDatabase::class.java,
                    "slither_encrypted_vault.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
