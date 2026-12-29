package com.scramble.launcher.data.icons

import android.graphics.Bitmap
import android.util.LruCache
import java.util.concurrent.atomic.AtomicLong

/**
 * Process-wide icon bitmap cache with generation tokens. [clear] drops every entry AND
 * invalidates in-flight loads, so a bitmap decoded before a refresh can never be cached
 * after it — an app that updates its icon shows the new icon on the next bind, not the
 * stale one until process death.
 */
internal object AppIconCache {
    private const val MAX_CACHE_KB = 8 * 1024

    private val generation = AtomicLong(0)

    private val bitmaps = object : LruCache<String, Bitmap>(MAX_CACHE_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun getOrLoad(key: String, load: () -> Bitmap?): Bitmap? {
        val issuedAt = generation.get()
        return bitmaps.get(key) ?: load()?.also { bitmap ->
            if (!bitmap.isRecycled && generation.get() == issuedAt) bitmaps.put(key, bitmap)
        }
    }

    fun clear() {
        generation.incrementAndGet()
        bitmaps.evictAll()
    }
}
