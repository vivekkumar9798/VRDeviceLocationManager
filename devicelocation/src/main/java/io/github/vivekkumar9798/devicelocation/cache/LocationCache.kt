package io.github.vivekkumar9798.devicelocation.cache

import android.content.Context
import android.content.SharedPreferences
import android.location.Location
import androidx.core.content.edit
import io.github.vivekkumar9798.devicelocation.model.VRAddress
import io.github.vivekkumar9798.devicelocation.model.VRLocation

internal class LocationCache(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(result: VRLocation) {
        val location = result.location
        prefs.edit {
            putBoolean(KEY_PRESENT, true)
            putString(KEY_PROVIDER, location.provider)
            putDouble(KEY_LAT, location.latitude)
            putDouble(KEY_LNG, location.longitude)
            putLong(KEY_TIME, location.time)
            putFloat(KEY_ACCURACY, if (location.hasAccuracy()) location.accuracy else NO_VALUE)
            putFloat(KEY_SPEED, if (location.hasSpeed()) location.speed else NO_VALUE)
            putFloat(KEY_BEARING, if (location.hasBearing()) location.bearing else NO_VALUE)
            putDouble(KEY_ALTITUDE, if (location.hasAltitude()) location.altitude else Double.NaN)
            putBoolean(KEY_MOCK, result.isMock)
            putBoolean(KEY_PRECISE, result.isPrecise)
            val address = result.address
            putBoolean(KEY_HAS_ADDRESS, address != null)
            if (address != null) {
                putString(KEY_FULL, address.fullAddress)
                putString(KEY_HOUSE, address.houseNumber)
                putString(KEY_STREET, address.street)
                putString(KEY_LOCALITY, address.locality)
                putString(KEY_CITY, address.city)
                putString(KEY_DISTRICT, address.district)
                putString(KEY_STATE, address.state)
                putString(KEY_COUNTRY, address.country)
                putString(KEY_COUNTRY_CODE, address.countryCode)
                putString(KEY_PINCODE, address.pincode)
            }
        }
    }

    fun read(): VRLocation? {
        if (!prefs.getBoolean(KEY_PRESENT, false)) return null
        val location = Location(prefs.getString(KEY_PROVIDER, null) ?: CACHE_PROVIDER).apply {
            latitude = prefs.getDouble(KEY_LAT)
            longitude = prefs.getDouble(KEY_LNG)
            time = prefs.getLong(KEY_TIME, 0L)
            prefs.getFloat(KEY_ACCURACY, NO_VALUE).takeIf { it >= 0 }?.let { accuracy = it }
            prefs.getFloat(KEY_SPEED, NO_VALUE).takeIf { it >= 0 }?.let { speed = it }
            prefs.getFloat(KEY_BEARING, NO_VALUE).takeIf { it >= 0 }?.let { bearing = it }
            prefs.getDouble(KEY_ALTITUDE).takeIf { !it.isNaN() }?.let { altitude = it }
        }
        val address = if (prefs.getBoolean(KEY_HAS_ADDRESS, false)) {
            VRAddress(
                fullAddress = prefs.text(KEY_FULL),
                houseNumber = prefs.text(KEY_HOUSE),
                street = prefs.text(KEY_STREET),
                locality = prefs.text(KEY_LOCALITY),
                city = prefs.text(KEY_CITY),
                district = prefs.text(KEY_DISTRICT),
                state = prefs.text(KEY_STATE),
                country = prefs.text(KEY_COUNTRY),
                countryCode = prefs.text(KEY_COUNTRY_CODE),
                pincode = prefs.text(KEY_PINCODE),
                latitude = location.latitude,
                longitude = location.longitude,
            )
        } else {
            null
        }
        return VRLocation(
            location = location,
            address = address,
            isMock = prefs.getBoolean(KEY_MOCK, false),
            isPrecise = prefs.getBoolean(KEY_PRECISE, true),
            isFromCache = true,
        )
    }

    fun clear() {
        prefs.edit { clear() }
    }

    private fun SharedPreferences.Editor.putDouble(key: String, value: Double) {
        putLong(key, value.toRawBits())
    }

    private fun SharedPreferences.getDouble(key: String): Double =
        Double.fromBits(getLong(key, Double.NaN.toRawBits()))

    private fun SharedPreferences.text(key: String): String = getString(key, null).orEmpty()

    private companion object {
        const val PREFS_NAME = "vr_device_location_cache"
        const val CACHE_PROVIDER = "vr_cache"
        const val NO_VALUE = -1f
        const val KEY_PRESENT = "present"
        const val KEY_PROVIDER = "provider"
        const val KEY_LAT = "lat"
        const val KEY_LNG = "lng"
        const val KEY_TIME = "time"
        const val KEY_ACCURACY = "accuracy"
        const val KEY_SPEED = "speed"
        const val KEY_BEARING = "bearing"
        const val KEY_ALTITUDE = "altitude"
        const val KEY_MOCK = "mock"
        const val KEY_PRECISE = "precise"
        const val KEY_HAS_ADDRESS = "has_address"
        const val KEY_FULL = "address_full"
        const val KEY_HOUSE = "address_house"
        const val KEY_STREET = "address_street"
        const val KEY_LOCALITY = "address_locality"
        const val KEY_CITY = "address_city"
        const val KEY_DISTRICT = "address_district"
        const val KEY_STATE = "address_state"
        const val KEY_COUNTRY = "address_country"
        const val KEY_COUNTRY_CODE = "address_country_code"
        const val KEY_PINCODE = "address_pincode"
    }
}
