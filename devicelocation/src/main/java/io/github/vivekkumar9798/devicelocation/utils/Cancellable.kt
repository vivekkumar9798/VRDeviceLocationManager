package io.github.vivekkumar9798.devicelocation.utils

fun interface Cancellable {
    fun cancel()

    companion object {
        internal val NONE = Cancellable { }
    }
}
