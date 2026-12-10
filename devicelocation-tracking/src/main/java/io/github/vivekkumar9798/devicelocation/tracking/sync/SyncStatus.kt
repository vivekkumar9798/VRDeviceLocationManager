package io.github.vivekkumar9798.devicelocation.tracking.sync

data class SyncStatus(
    val pendingCount: Int = 0,
    val uploadedCount: Int = 0,
    val lastSyncAtMillis: Long? = null,
    val lastSyncSucceeded: Boolean? = null,
    val isSyncing: Boolean = false,
)
