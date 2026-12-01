package com.durpalla.booking.ui.screens

import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.durpalla.booking.R
import com.durpalla.booking.core.b
import com.durpalla.booking.core.d
import com.durpalla.booking.core.o
import com.durpalla.booking.data.repo.Booking
import com.durpalla.booking.l10n.t
import com.durpalla.booking.ui.components.DTopBar
import com.durpalla.booking.ui.components.ErrorState
import com.durpalla.booking.ui.components.LoadingList
import com.durpalla.booking.ui.nav.CustomerLinks
import com.durpalla.booking.ui.nav.LocalContainer
import com.durpalla.booking.ui.nav.LocalNav
import com.durpalla.booking.ui.nav.Routes

@Composable
fun PaymentLinkScreen(id: Int) {
    val nav = LocalNav.current
    val bookings = LocalContainer.current.bookings
    val vm = rememberLoad("pay-link-$id") { bookings.bookingDetails(id) }
    val state by vm.state.collectAsState()

    Scaffold(topBar = { DTopBar(t(R.string.payment), onBack = nav::back) }) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val result = state) {
                Load.Loading -> LoadingList(2)
                is Load.Err -> ErrorState(result.message) { vm.reload() }
                is Load.Ok -> {
                    val response = result.value
                    val data = response.o("booking") ?: response.o("data")?.let { it.o("booking") ?: it } ?: response
                    val booking = Booking.from(data)
                    LaunchedEffect(result) {
                        val payable = booking.id == id && data.b("can_pay") &&
                            (data.d("payment_due_at_ms") ?: 0.0) > System.currentTimeMillis() &&
                            booking.totalPayable.isFinite() && booking.totalPayable > 0
                        val next = if (payable) Routes.payment(id, booking.totalPayable) else Routes.ticket(id)
                        nav.nav.navigate(next) { popUpTo("pay-link/{id}") { inclusive = true } }
                    }
                }
            }
        }
    }
}

@Composable
fun MerchantLinkScreen(slug: String) {
    val nav = LocalNav.current
    Scaffold(topBar = { DTopBar(t(R.string.operator_page), onBack = nav::back) }) { padding ->
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    webViewClient = WebViewClient()
                    loadUrl("https://${CustomerLinks.HOST}/operators/${Uri.encode(slug)}")
                }
            },
            modifier = Modifier.padding(padding).fillMaxSize(),
            onRelease = { it.destroy() },
        )
    }
}
