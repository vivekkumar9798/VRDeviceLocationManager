package io.github.vivekkumar9798.devicelocation.model

import android.location.Address

data class VRAddress(
    val fullAddress: String,
    val houseNumber: String,
    val street: String,
    val locality: String,
    val city: String,
    val district: String,
    val state: String,
    val country: String,
    val countryCode: String,
    val pincode: String,
    val latitude: Double,
    val longitude: Double,
) {

    internal companion object {
        fun from(address: Address): VRAddress = VRAddress(
            fullAddress = (0..address.maxAddressLineIndex)
                .mapNotNull { address.getAddressLine(it) }
                .joinToString(", "),
            houseNumber = address.subThoroughfare.orEmpty(),
            street = address.thoroughfare.orEmpty(),
            locality = address.subLocality.orEmpty(),
            city = address.locality.orEmpty(),
            district = address.subAdminArea.orEmpty(),
            state = address.adminArea.orEmpty(),
            country = address.countryName.orEmpty(),
            countryCode = address.countryCode.orEmpty(),
            pincode = address.postalCode.orEmpty(),
            latitude = address.latitude,
            longitude = address.longitude,
        )
    }
}
