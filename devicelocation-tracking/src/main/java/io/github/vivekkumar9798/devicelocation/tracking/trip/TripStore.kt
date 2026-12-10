package io.github.vivekkumar9798.devicelocation.tracking.trip

import android.content.Context
import androidx.core.content.edit
import io.github.vivekkumar9798.devicelocation.tracking.model.Trip
import io.github.vivekkumar9798.devicelocation.tracking.model.TripPoint
import java.io.File
import java.util.UUID

internal class TripStore(context: Context) {

    private val appContext = context.applicationContext
    private val directory = File(appContext.filesDir, DIRECTORY).apply { mkdirs() }
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    val activeTripId: String? get() = prefs.getString(KEY_ACTIVE, null)

    @Synchronized
    fun startOrResume(): String {
        activeTripId?.let { return it }
        val id = UUID.randomUUID().toString().substring(0, ID_LENGTH)
        prefs.edit {
            putString(KEY_ACTIVE, id)
            putLong(KEY_STARTED + id, System.currentTimeMillis())
        }
        file(id).createNewFile()
        return id
    }

    @Synchronized
    fun append(id: String, point: TripPoint) {
        file(id).appendText(TripPointCodec.encode(point) + "\n")
    }

    @Synchronized
    fun finish(id: String) {
        prefs.edit {
            putLong(KEY_ENDED + id, System.currentTimeMillis())
            if (activeTripId == id) remove(KEY_ACTIVE)
        }
    }

    @Synchronized
    fun read(id: String): Trip? {
        val file = file(id)
        if (!file.exists()) return null
        val points = file.readLines().mapNotNull(TripPointCodec::decode)
        val started = prefs.getLong(KEY_STARTED + id, points.firstOrNull()?.timeMillis ?: file.lastModified())
        val ended = prefs.getLong(KEY_ENDED + id, NO_TIME).takeIf { it != NO_TIME }
        return Trip(id, started, ended, points)
    }

    @Synchronized
    fun list(): List<Trip> = directory.listFiles { file -> file.extension == EXTENSION }
        .orEmpty()
        .mapNotNull { read(it.nameWithoutExtension) }
        .sortedByDescending { it.startedAtMillis }

    @Synchronized
    fun delete(id: String) {
        file(id).delete()
        prefs.edit {
            remove(KEY_STARTED + id)
            remove(KEY_ENDED + id)
            if (activeTripId == id) remove(KEY_ACTIVE)
        }
    }

    fun exportGpx(trip: Trip): File {
        val exportDir = File(appContext.cacheDir, EXPORT_DIRECTORY).apply { mkdirs() }
        return File(exportDir, "trip_${trip.id}.gpx").apply { writeText(GpxWriter.write(trip)) }
    }

    private fun file(id: String) = File(directory, "$id.$EXTENSION")

    private companion object {
        const val DIRECTORY = "vr_trips"
        const val EXPORT_DIRECTORY = "vr_trip_exports"
        const val EXTENSION = "csv"
        const val PREFS = "vr_trips"
        const val KEY_ACTIVE = "active"
        const val KEY_STARTED = "started_"
        const val KEY_ENDED = "ended_"
        const val NO_TIME = -1L
        const val ID_LENGTH = 8
    }
}
