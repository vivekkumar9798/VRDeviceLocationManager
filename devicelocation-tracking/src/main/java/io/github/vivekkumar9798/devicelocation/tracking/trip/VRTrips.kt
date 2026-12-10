package io.github.vivekkumar9798.devicelocation.tracking.trip

import android.content.Context
import io.github.vivekkumar9798.devicelocation.tracking.model.Trip
import java.io.File

object VRTrips {

    @JvmStatic
    fun list(context: Context): List<Trip> = TripStore(context).list()

    @JvmStatic
    fun get(context: Context, id: String): Trip? = TripStore(context).read(id)

    @JvmStatic
    fun activeTrip(context: Context): Trip? {
        val store = TripStore(context)
        return store.activeTripId?.let(store::read)
    }

    @JvmStatic
    fun delete(context: Context, id: String) = TripStore(context).delete(id)

    @JvmStatic
    fun exportGpx(context: Context, trip: Trip): File = TripStore(context).exportGpx(trip)
}
