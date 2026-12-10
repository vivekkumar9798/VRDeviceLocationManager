package io.github.vivekkumar9798.devicelocation.gps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import androidx.core.content.ContextCompat
import io.github.vivekkumar9798.devicelocation.utils.Cancellable

internal class LocationStateObserver(context: Context, private val isEnabled: () -> Boolean) {

    private val appContext = context.applicationContext

    fun observe(onChange: (Boolean) -> Unit): Cancellable {
        var last: Boolean? = null
        val emit = {
            val current = isEnabled()
            if (current != last) {
                last = current
                onChange(current)
            }
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = emit()
        }
        val filter = IntentFilter().apply {
            addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
            addAction(LocationManager.MODE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        emit()
        var registered = true
        return Cancellable {
            if (registered) {
                registered = false
                appContext.unregisterReceiver(receiver)
            }
        }
    }
}
