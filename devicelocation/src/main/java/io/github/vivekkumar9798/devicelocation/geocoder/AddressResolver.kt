package io.github.vivekkumar9798.devicelocation.geocoder

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.RequiresApi
import io.github.vivekkumar9798.devicelocation.model.VRAddress
import java.util.Locale
import java.util.concurrent.Executors

internal class AddressResolver(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())

    fun resolve(location: Location, locale: Locale, onResult: (VRAddress?) -> Unit) {
        if (!Geocoder.isPresent()) {
            onResult(null)
            return
        }
        val deliver: (Address?) -> Unit = { address ->
            mainHandler.post { onResult(address?.let(VRAddress::from)) }
        }
        val geocoder = Geocoder(context, locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            resolveAsync(geocoder, location, deliver)
        } else {
            EXECUTOR.execute { deliver(LegacyGeocoder.findAddress(geocoder, location)) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun resolveAsync(geocoder: Geocoder, location: Location, deliver: (Address?) -> Unit) {
        geocoder.getFromLocation(
            location.latitude,
            location.longitude,
            1,
            object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) = deliver(addresses.firstOrNull())
                override fun onError(errorMessage: String?) = deliver(null)
            }
        )
    }

    fun search(query: String, maxResults: Int, locale: Locale, onResult: (List<VRAddress>?) -> Unit) {
        if (!Geocoder.isPresent() || query.isBlank()) {
            mainHandler.post { onResult(if (query.isBlank()) emptyList() else null) }
            return
        }
        val deliver: (List<Address>?) -> Unit = { addresses ->
            mainHandler.post { onResult(addresses?.map(VRAddress::from)) }
        }
        val geocoder = Geocoder(context, locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            searchAsync(geocoder, query, maxResults, deliver)
        } else {
            EXECUTOR.execute { deliver(LegacyGeocoder.search(geocoder, query, maxResults)) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun searchAsync(geocoder: Geocoder, query: String, maxResults: Int, deliver: (List<Address>?) -> Unit) {
        geocoder.getFromLocationName(
            query,
            maxResults,
            object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) = deliver(addresses)
                override fun onError(errorMessage: String?) = deliver(null)
            }
        )
    }

    private companion object {
        val EXECUTOR = Executors.newSingleThreadExecutor()
    }
}
