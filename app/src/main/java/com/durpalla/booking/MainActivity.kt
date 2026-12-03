package com.durpalla.booking

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.durpalla.booking.push.Notifications
import com.durpalla.booking.ui.nav.AppRoot
import com.durpalla.booking.ui.nav.CustomerLinks
import com.durpalla.booking.ui.theme.DurpallaTheme

class MainActivity : ComponentActivity() {
    private var pendingNotificationRoute by mutableStateOf<String?>(null)
    private val notifPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        val container = (application as DurpallaApp).container
        if (savedInstanceState == null) {
            intent?.getStringExtra(Notifications.INBOX_ID)?.let(container.notificationInbox::markRead)
        }
        pendingNotificationRoute = if (savedInstanceState == null) notificationRoute(intent)
            else savedInstanceState.getString("pendingNotificationRoute")
        setContent {
            val dark by container.session.darkMode.collectAsState(initial = false)
            DurpallaTheme(dark = dark) { AppRoot(container, pendingNotificationRoute) { pendingNotificationRoute = null } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(Notifications.INBOX_ID)?.let((application as DurpallaApp).container.notificationInbox::markRead)
        notificationRoute(intent)?.let { pendingNotificationRoute = it }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("pendingNotificationRoute", pendingNotificationRoute)
        super.onSaveInstanceState(outState)
    }

    private fun notificationRoute(intent: Intent?): String? {
        if (intent?.action == Intent.ACTION_VIEW) return CustomerLinks.route(intent.data)
        val link = intent?.getStringExtra("link")?.let(Uri::parse)
        return CustomerLinks.route(link) ?: Notifications.openRoute(
            intent?.getStringExtra("route"),
            intent?.getStringExtra("type"),
            intent?.getStringExtra("booking_id"),
        )
    }
}
