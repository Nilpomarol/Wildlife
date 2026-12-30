package com.wildlife.feasibility

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import okhttp3.OkHttpClient

class WildlifeApplication : Application(), ImageLoaderFactory {
    /** The one image loader. Images seen before stay available offline while they fit the cache. */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient {
            // Wikimedia refuses image requests that do not say which app is asking.
            OkHttpClient.Builder().addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", WildlifeNetworkIdentity.REFERENCE_MEDIA_USER_AGENT)
                    .build()
                chain.proceed(request)
            }.build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve(IMAGE_CACHE))
                .maxSizeBytes(IMAGE_CACHE_BYTES)
                .build()
        }
        // An image address never gets different contents, so a stored copy stays valid.
        .respectCacheHeaders(false)
        .build()

    private companion object {
        const val IMAGE_CACHE = "images"
        const val IMAGE_CACHE_BYTES = 1024L * 1024 * 1024
    }
}
