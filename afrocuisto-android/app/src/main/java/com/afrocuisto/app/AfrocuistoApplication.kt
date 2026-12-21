package com.afrocuisto.app

import android.app.Application
import android.net.Uri
import android.os.Build
import android.util.Base64
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.DataSource
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.decode.ImageSource
import coil.disk.DiskCache
import coil.fetch.FetchResult
import coil.fetch.Fetcher
import coil.fetch.SourceResult
import coil.memory.MemoryCache
import coil.request.Options
import okio.Buffer
import com.afrocuisto.app.data.network.NetworkMonitor
import com.afrocuisto.app.data.repository.AppNotificationCenter
import com.afrocuisto.app.data.repository.MealPlanRepository
import com.afrocuisto.app.data.repository.RecipeProgressRepository
import com.afrocuisto.app.data.repository.RecipeRepository
import com.afrocuisto.app.data.repository.ShoppingRepository
import com.afrocuisto.app.data.telemetry.CrashReporter

class AfrocuistoApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        CrashReporter.init(this)
        NetworkMonitor.init(this)
        RecipeRepository.init(this)
        ShoppingRepository.init(this)
        AppNotificationCenter.init(this)
        RecipeProgressRepository.init(this)
        MealPlanRepository.init(this)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .components {
                add(DataUriFetcher.Factory())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(100L * 1024L * 1024L)
                    .build()
            }
            .bitmapFactoryMaxParallelism(4)
            .respectCacheHeaders(false)
            .crossfade(180)
            .build()
    }
}

private class DataUriFetcher(
    private val uri: Uri,
    private val options: Options
) : Fetcher {
    override suspend fun fetch(): FetchResult? {
        val raw = uri.toString()
        val commaIdx = raw.indexOf(',')
        if (commaIdx < 0) return null
        val header = raw.substring(5, commaIdx) // after "data:"
        if (!header.contains("base64", ignoreCase = true)) return null
        val mimeType = header.substringBefore(';').ifBlank { "image/jpeg" }
        val bytes = Base64.decode(raw.substring(commaIdx + 1), Base64.DEFAULT)
        val buffer = Buffer().write(bytes)
        return SourceResult(
            source = ImageSource(buffer, options.context),
            mimeType = mimeType,
            dataSource = DataSource.MEMORY
        )
    }

    class Factory : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            return if (data.scheme.equals("data", ignoreCase = true)) {
                DataUriFetcher(data, options)
            } else {
                null
            }
        }
    }
}
