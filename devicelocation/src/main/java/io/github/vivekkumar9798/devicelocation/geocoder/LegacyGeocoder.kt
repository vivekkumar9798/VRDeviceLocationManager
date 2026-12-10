package io.github.vivekkumar9798.devicelocation.geocoder

import android.location.Address
import android.location.Geocoder
import android.location.Location

internal object LegacyGeocoder {

    @Suppress("DEPRECATION")
    fun findAddress(geocoder: Geocoder, location: Location): Address? = try {
        geocoder.getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
    } catch (e: Exception) {
        null
    }

    @Suppress("DEPRECATION")
    fun search(geocoder: Geocoder, query: String, maxResults: Int): List<Address> = try {
        geocoder.getFromLocationName(query, maxResults).orEmpty()
    } catch (e: Exception) {
        emptyList()
    }
}
