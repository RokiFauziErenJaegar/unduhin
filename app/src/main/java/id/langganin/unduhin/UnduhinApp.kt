package id.langganin.unduhin

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import id.langganin.unduhin.domain.extractor.MediaExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class UnduhinApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var extractor: MediaExtractor

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Wires Hilt-injected workers into WorkManager (manifest disables the default initializer).
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Extract the bundled python/ffmpeg up-front so the first download isn't slowed by it.
        appScope.launch { runCatching { extractor.ensureReady() } }
    }
}
