package io.github.vivekkumar9798.devicelocation.tracking.sync

import android.content.Context
import io.github.vivekkumar9798.devicelocation.tracking.model.TripPoint
import io.github.vivekkumar9798.devicelocation.tracking.trip.TripPointCodec
import java.io.File

internal class SyncQueue(context: Context) {

    private val file = File(context.applicationContext.filesDir, FILE_NAME)

    fun add(points: List<TripPoint>) = synchronized(LOCK) {
        if (points.isEmpty()) return@synchronized
        file.appendText(points.joinToString(separator = "\n", postfix = "\n") { TripPointCodec.encode(it) })
    }

    fun peek(max: Int): List<TripPoint> = synchronized(LOCK) {
        lines().take(max).mapNotNull(TripPointCodec::decode)
    }

    fun remove(count: Int) = synchronized(LOCK) {
        val remaining = lines().drop(count)
        if (remaining.isEmpty()) file.delete() else file.writeText(remaining.joinToString("\n", postfix = "\n"))
    }

    fun size(): Int = synchronized(LOCK) { lines().size }

    fun clear() = synchronized(LOCK) {
        file.delete()
        Unit
    }

    private fun lines(): List<String> = if (file.exists()) file.readLines().filter { it.isNotBlank() } else emptyList()

    private companion object {
        const val FILE_NAME = "vr_sync_queue.csv"
        val LOCK = Any()
    }
}
