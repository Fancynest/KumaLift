package com.bearbones.kumalift

import android.app.Application
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.bearbones.kumalift.core.media.ShareImageExporter
import com.bearbones.kumalift.core.notification.PlatformNotificationChannels
import com.bearbones.kumalift.core.sound.AppForegroundTracker
import com.bearbones.kumalift.core.sound.KumaSoundPlayer
import com.bearbones.kumalift.core.timer.AndroidAppProvider
import com.bearbones.kumalift.data.repository.AndroidAppBootstrap
import com.bearbones.kumalift.domain.model.AppLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class KumaApplication : Application(), ImageLoaderFactory {
    private val appInitScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        AndroidAppProvider.appContext = this
        AppForegroundTracker.register(this)
        KumaSoundPlayer.initialize(this)
        appInitScope.launch {
            com.bearbones.kumalift.core.timer.RestTimerCoordinator.rehydrateIfNeeded()
            PlatformNotificationChannels.ensureChannels(this@KumaApplication, AppLanguage.SYSTEM)
            ShareImageExporter.cleanupOldSharedImages(maxKeep = 20)
            com.bearbones.kumalift.widget.KumaWidgetMidnightWorker.scheduleNextMidnightRefresh(this@KumaApplication)
            AndroidAppBootstrap.getOrLoad(this@KumaApplication)
        }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    // Keep memory cache strictly bounded to 20% of available app memory
                    // Ensures smooth performance on budget devices (2GB-3GB RAM)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(64L * 1024 * 1024) // 64 MB
                    .build()
            }
            .components {
                if (Build.VERSION.SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .respectCacheHeaders(false)
            .build()
    }
}
