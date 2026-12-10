package io.github.vivekkumar9798.devicelocation.callback

fun interface LocationStateListener {
    fun onLocationStateChanged(isEnabled: Boolean)
}
