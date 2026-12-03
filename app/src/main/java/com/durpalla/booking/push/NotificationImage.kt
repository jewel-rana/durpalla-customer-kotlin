package com.durpalla.booking.push

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.durpalla.booking.BuildConfig
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

internal object NotificationImage {
    private const val MAX_BYTES = 1_048_576L
    private val assetHost = BuildConfig.ASSETS_BASE_URL.toHttpUrlOrNull()?.host
    private val client = OkHttpClient.Builder()
        .callTimeout(2500, TimeUnit.MILLISECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    fun load(rawUrl: String?): Bitmap? {
        val url = rawUrl?.toHttpUrlOrNull() ?: return null
        val trustedHost = url.host == assetHost || url.host == "firebasestorage.googleapis.com" ||
            url.host == "storage.googleapis.com" || url.host == "fcm.googleapis.com"
        if (!url.isHttps || !trustedHost || url.port != 443 || url.username.isNotEmpty() || url.password.isNotEmpty()) return null

        return runCatching {
            client.newCall(Request.Builder().url(url).build()).execute().use { response ->
                val body = response.body ?: return null
                if (!response.isSuccessful || body.contentLength() > MAX_BYTES) return null
                val source = body.source()
                if (source.request(MAX_BYTES + 1)) return null
                val bytes = source.readByteArray()
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth !in 1..8192 || bounds.outHeight !in 1..8192) return null
                val options = BitmapFactory.Options().apply {
                    while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize.coerceAtLeast(1) > 1024) {
                        inSampleSize = inSampleSize.coerceAtLeast(1) * 2
                    }
                }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            }
        }.getOrNull()
    }
}
