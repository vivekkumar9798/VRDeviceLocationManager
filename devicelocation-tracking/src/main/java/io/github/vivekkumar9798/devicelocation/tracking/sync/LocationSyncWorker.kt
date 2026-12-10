package io.github.vivekkumar9798.devicelocation.tracking.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException

class LocationSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val uploader = VRLocationSync.uploader ?: return Result.success()
        val queue = SyncQueue(applicationContext)
        VRLocationSync.onSyncStarted(queue.size())
        var uploaded = 0
        while (true) {
            val batch = queue.peek(BATCH_SIZE)
            if (batch.isEmpty()) break
            val success = try {
                uploader.upload(batch)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            }
            if (!success) {
                VRLocationSync.onSyncFinished(queue.size(), uploaded, succeeded = false)
                return Result.retry()
            }
            queue.remove(batch.size)
            uploaded += batch.size
        }
        VRLocationSync.onSyncFinished(queue.size(), uploaded, succeeded = true)
        return Result.success()
    }

    private companion object {
        const val BATCH_SIZE = 50
    }
}
