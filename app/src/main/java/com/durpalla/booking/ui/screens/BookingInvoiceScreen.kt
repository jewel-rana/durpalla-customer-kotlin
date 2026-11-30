package com.durpalla.booking.ui.screens

import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.durpalla.booking.R
import com.durpalla.booking.core.o
import com.durpalla.booking.core.s
import com.durpalla.booking.l10n.t
import com.durpalla.booking.ui.components.DTopBar
import com.durpalla.booking.ui.components.ErrorState
import com.durpalla.booking.ui.components.LoadingList
import com.durpalla.booking.ui.nav.LocalContainer
import com.durpalla.booking.ui.nav.LocalNav
import com.durpalla.booking.ui.nav.Routes

@Composable
fun BookingInvoiceScreen(id: Int) {
    val bookings = LocalContainer.current.bookings
    val nav = LocalNav.current
    val vm = rememberLoad("invoice-$id") { bookings.bookingDetails(id) }
    val state by vm.state.collectAsState()

    Scaffold(topBar = { DTopBar(t(R.string.invoice), onBack = nav::back) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val result = state) {
                Load.Loading -> LoadingList(2)
                is Load.Err -> ErrorState(result.message) { vm.reload() }
                is Load.Ok -> {
                    val response = result.value
                    val booking = response.o("booking") ?: response.o("data")?.let { it.o("booking") ?: it } ?: response
                    val url = booking.s("invoice_view")?.takeIf { Uri.parse(it).scheme == "https" }
                    if (url == null) {
                        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(t(R.string.invoice_preview_unavailable))
                            TextButton({ nav.go(Routes.ticket(id)) }) { Text(t(R.string.view_ticket)) }
                        }
                    } else {
                        key(url) {
                            AndroidView(
                                factory = { context ->
                                    WebView(context).apply {
                                        settings.allowFileAccess = false
                                        settings.allowContentAccess = false
                                        webViewClient = WebViewClient()
                                        loadUrl(url)
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                                onRelease = { it.destroy() },
                            )
                        }
                    }
                }
            }
        }
    }
}
