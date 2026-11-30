package com.tide

import android.app.Application
import com.tide.capture.CaptureScheduler
import com.tide.capture.NotificationChannels
import dagger.hilt.android.HiltAndroidApp

/** Application entry point. Sets up Hilt, notification channels and background work. */
@HiltAndroidApp
class TideApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensure(this)
        CaptureScheduler.schedule(this)
    }
}
