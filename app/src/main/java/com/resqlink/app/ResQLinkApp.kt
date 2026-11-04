package com.resqlink.app

import android.app.Application
import com.resqlink.app.data.local.seed.DatabaseSeeder
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import javax.inject.Inject

/**
 * Application entry point.
 *
 * Bootstraps Hilt's DI graph and initializes the MapLibre SDK.
 */
@HiltAndroidApp
class ResQLinkApp : Application() {

    @Inject lateinit var databaseSeeder: DatabaseSeeder

    override fun onCreate() {
        super.onCreate()

        // Initialize MapLibre Native SDK once per application lifecycle
        MapLibre.getInstance(this)

        // Debug-only, and dispatched off the main thread so it never delays
        // cold-start: fills Room with realistic sample data (first-aid guides,
        // hazard zones, a sample profile) so every screen is demoable before
        // a real backend exists. See DatabaseSeeder's doc comment -- this must
        // never run in a release build.
        if (BuildConfig.DEBUG) {
            CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                databaseSeeder.seedSampleData()
            }
        }
    }
}
