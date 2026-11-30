package com.durpalla.booking.ui.nav

import android.net.Uri

object CustomerLinks {
    const val HOST = "durpalla.com"
    private val numericId = Regex("[1-9][0-9]*")
    private val slug = Regex("[a-z0-9]+(?:-[a-z0-9]+)*")

    fun route(uri: Uri?): String? {
        if (uri?.scheme != "https" || uri.host != HOST || uri.userInfo != null ||
            (uri.port != -1 && uri.port != 443)
        ) return null

        val parts = uri.pathSegments
        if (parts.firstOrNull() != "go") return null
        return when {
            parts.size == 2 && parts[1] == "offers" -> Routes.OFFERS
            parts.size == 4 && parts[1] == "trips" && parts[2] in setOf("bus", "launch") ->
                parts[3].takeIf(numericId::matches)?.toLongOrNull()?.let { Routes.trip(it.toString(), parts[2]) }
            parts.size == 3 && parts[1] == "merchants" && slug.matches(parts[2]) ->
                "merchant/${parts[2]}"
            parts.size == 3 && parts[1] == "pay" ->
                parts[2].takeIf(numericId::matches)?.toIntOrNull()?.let { "pay-link/$it" }
            else -> null
        }
    }
}
