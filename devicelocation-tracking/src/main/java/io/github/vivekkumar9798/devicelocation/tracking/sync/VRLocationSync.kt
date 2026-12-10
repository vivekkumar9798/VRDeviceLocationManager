package io.github.vivekkumar9798.devicelocation.tracking.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import io.github.vivekkumar9798.devicelocation.tracking.model.TripPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.TimeUnit

object VRLocationSync {

    private const val WORK_NAME = "vr_location_sync"
    private const val BACKOFF_SECONDS = 30L

    @Volatile
    var uploader: LocationUploader? = null
        private set

    private val mutableStatus = MutableStateFlow(SyncStatus())
    val status: StateFlow<SyncStatus> = mutableStatus.asStateFlow()

    @JvmStatic
    fun setUploader(uploader: LocationUploader?) {
        this.uploader = uploader
    }

    @JvmStatic
    fun enqueue(context: Context, points: List<TripPoint>, syncNow: Boolean = true) {
        val queue = SyncQueue(context)
        queue.add(points)
        mutableStatus.update { it.copy(pendingCount = queue.size()) }
        if (syncNow) syncNow(context)
    }

    @JvmStatic
    fun syncNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<LocationSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, BACKOFF_SECONDS, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.KEEP, request)
    }

    @JvmStatic
    fun pendingCount(context: Context): Int = SyncQueue(context).size().also { count ->
        mutableStatus.update { it.copy(pendingCount = count) }
    }

    @JvmStatic
    fun clear(context: Context) {
        SyncQueue(context).clear()
        mutableStatus.update { it.copy(pendingCount = 0) }
    }

    internal fun onSyncStarted(pending: Int) {
        mutableStatus.update { it.copy(isSyncing = true, pendingCount = pending) }
    }

    internal fun onSyncFinished(pending: Int, uploaded: Int, succeeded: Boolean) {
        mutableStatus.update {
            it.copy(
                isSyncing = false,
                pendingCount = pending,
                uploadedCount = it.uploadedCount + uploaded,
                lastSyncAtMillis = System.currentTimeMillis(),
                lastSyncSucceeded = succeeded,
            )
        }
    }
}
