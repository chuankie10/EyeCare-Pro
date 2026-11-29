package com.eyecare.pro.data.ishihara

import android.content.Context
import java.io.IOException

/**
 * Reads one bundled asset by its path relative to app/src/main/assets.
 *
 * Implementations must not fetch remote URLs. The production Android reader below
 * accepts only paths rooted at ishihara/ and rejects traversal segments.
 */
fun interface IshiharaAssetReader {
    fun readBundledAsset(relativePath: String): ByteArray?
}

/** Reads only local APK assets; no network fallback is provided. */
class AndroidBundledIshiharaAssetReader(context: Context) : IshiharaAssetReader {
    private val assets = context.applicationContext.assets

    override fun readBundledAsset(relativePath: String): ByteArray? {
        if (!isSafeBundledPath(relativePath)) return null
        return try {
            assets.open(relativePath).use { it.readBytes() }
        } catch (_: IOException) {
            null
        }
    }

    private fun isSafeBundledPath(path: String): Boolean {
        if (path != path.trim() || !path.startsWith("ishihara/") || path.contains('\\')) {
            return false
        }
        val segments = path.split('/')
        return segments.size >= 3 &&
            segments.all { it.isNotBlank() && it != "." && it != ".." }
    }
}
