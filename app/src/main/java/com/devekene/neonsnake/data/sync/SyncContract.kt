package com.devekene.neonsnake.data.sync

/**
 * Scalable synchronization contract designed for clean architectural separation.
 * Cloud synchronization is strictly disabled in this release to enforce offline privacy
 * and minimal battery consumption.
 */
enum class SyncStatus {
    LOCAL_ONLY
}

interface SyncAdapter {
    val isOfflineEnforced: Boolean
}

object StrictlyOfflineSyncAdapter : SyncAdapter {
    override val isOfflineEnforced: Boolean = true
}
