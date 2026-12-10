package com.tecorb.vrdevicelocationmanager

import android.app.Application
import android.util.Log
import io.github.vivekkumar9798.devicelocation.tracking.sync.VRLocationSync
import kotlinx.coroutines.delay

class SampleApp : Application() {

    override fun onCreate() {
        super.onCreate()
        VRLocationSync.setUploader { points ->
            delay(DEMO_UPLOAD_DELAY)
            Log.i(TAG, "Uploaded ${points.size} points")
            true
        }
    }

    private companion object {
        const val TAG = "VRSampleSync"
        const val DEMO_UPLOAD_DELAY = 800L
    }
}
