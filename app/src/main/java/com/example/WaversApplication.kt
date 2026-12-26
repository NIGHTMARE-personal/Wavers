package com.example

import android.app.Application
import com.example.diagnostics.CrashReporter

/**
 * Installs on-device crash reporting as early as possible so crashes in both UI and
 * background Bluetooth/notification receivers are captured.
 */
class WaversApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.install(this)
    }
}
