package com.example.breadcrumbs.utils

import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import okio.Path.Companion.toPath

object ImageLoading {
    fun createImageLoader(context: Context): ImageLoader {
        val diskCachePath = context.cacheDir.resolve("image_cache").absolutePath.toPath()

        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(diskCachePath)
                    .maxSizeBytes(100L * 1024L * 1024L)
                    .build()
            }
            .build()
    }
}
