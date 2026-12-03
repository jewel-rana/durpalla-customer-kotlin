package com.durpalla.booking.push

import android.net.Uri
import com.durpalla.booking.ui.nav.CustomerLinks
import com.durpalla.booking.ui.nav.Routes
import com.durpalla.booking.DurpallaApp
import com.durpalla.booking.R
import com.durpalla.booking.calling.CallStatus
import com.durpalla.booking.calling.IncomingCallPayload
import com.durpalla.booking.core.LooseJson
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * FCM handlers. Calling uses high-priority data messages (contract §2):
 * `{ "event": "call.incoming", "callId", "tripId", "callerName" }`
 * Termination: `call.ended` | `call.declined` | `call.missed` with `{ callId, status }`.
 * Fields may also arrive as a JSON string in `payload`. Accepts legacy `type` as alias for `event`.
 */
class DurpallaMessagingService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        IncomingCallPayload.fromPush(data)?.let { call ->
            val app = application as DurpallaApp
            app.container.appScope.launch {
                runCatching {
                    app.container.calls.handleIncoming(
                        call.callId, call.tripIdInt, call.callerName, call.provider,
                    )
                }.onFailure {
                    android.util.Log.e("DurpallaCalls", "Could not initialize incoming call", it)
                }
            }
            return
        }
        val event = data["event"] ?: data["type"]
        val payload = data["payload"]?.let {
            runCatching { LooseJson.parseToJsonElement(it) as? JsonObject }.getOrNull()
        }
        fun field(vararg keys: String): String? = keys.firstNotNullOfOrNull { key ->
            data[key]?.trim()?.takeIf(String::isNotEmpty)
                ?: (payload?.get(key) as? JsonPrimitive)?.takeUnless { it is kotlinx.serialization.json.JsonNull }
                    ?.content?.trim()?.takeIf(String::isNotEmpty)
        }
        fun display(
            title: String,
            body: String,
            route: String?,
            actions: List<Pair<String, String>> = emptyList(),
            isReminder: Boolean = false,
            imageUrl: String? = null,
        ) {
            val inbox = (application as DurpallaApp).container.notificationInbox
            val itemId = field("notification_id")?.let { "server:$it" }
                ?: "push:${message.messageId ?: java.util.UUID.randomUUID()}"
            inbox.receive(InboxNotification(itemId, title, body, System.currentTimeMillis(), route))
            Notifications.show(this, title, body, isReminder, route, actions, NotificationImage.load(imageUrl), itemId)
        }
        if (event == "call.ended" || event == "call.declined" || event == "call.missed") {
            val callId = field("callId") ?: return
            val statusWire = data["status"] ?: event.removePrefix("call.")
            val status = CallStatus.fromWire(statusWire).takeIf { it.isTerminal } ?: CallStatus.ENDED
            val app = application as DurpallaApp
            app.container.appScope.launch {
                app.container.calls.onRemoteEnded(callId, status)
            }
            return
        }

        when (event) {
            "bid.placed", "bid.updated" -> {
                val requestId = field("requestId")?.toIntOrNull()?.takeIf { it > 0 } ?: return
                val bidId = field("bidId")?.toIntOrNull()?.takeIf { it > 0 }
                val status = field("status")
                if (status != null && status != "pending") return
                val actions = if (bidId != null) listOf(
                    getString(R.string.accept_bid) to Routes.boatBidAction(requestId, bidId, "accept"),
                    getString(R.string.decline_bid) to Routes.boatBidAction(requestId, bidId, "decline"),
                ) else emptyList()
                display(getString(R.string.boat_bid_notification_title),
                    getString(R.string.boat_bid_notification_body, requestId), Routes.boatRequestDetails(requestId), actions)
                return
            }
            "hotel_review_prompt" -> {
                val hid = data["hotel_id"]
                val route = if (!hid.isNullOrBlank()) {
                    "hotel/$hid/${java.time.LocalDate.now()}/${java.time.LocalDate.now().plusDays(1)}"
                } else data["route"]
                val title = field("title") ?: message.notification?.title ?: getString(R.string.notif_review_title)
                val body = field("body", "message") ?: message.notification?.body
                    ?: field("hotel_name")?.let { getString(R.string.hotel_review_prompt, it) }
                    ?: getString(R.string.notif_review_body)
                display(title, body, route)
                return
            }
        }

        val isReminder = field("is_reminder") == "true" || event == "trip_reminder"
        val fallback = when {
            isReminder -> R.string.notif_reminder_title to R.string.notif_reminder_body
            event == "booking_confirmed" -> R.string.notif_booking_title to R.string.notif_booking_body
            event in setOf("launch_trip_broadcast", "launch_trip") -> R.string.notif_launch_title to R.string.notif_launch_body
            event in setOf("bus_trip_broadcast", "bus_trip") -> R.string.notif_bus_title to R.string.notif_bus_body
            event in setOf("offer", "offer_broadcast") -> R.string.notif_offer_title to R.string.notif_offer_body
            else -> null
        }
        val title = listOf(field("title", "notification_title"), message.notification?.title)
            .firstOrNull { !it.isNullOrBlank() && !it.equals("New Notification", ignoreCase = true) && it != getString(R.string.notif_default_title) }
        val body = listOf(field("body", "message", "notification_body"), message.notification?.body)
            .firstOrNull { value ->
                val text = value?.trim()?.trimEnd('.')
                !text.isNullOrBlank() && !text.equals("You have a new notification", ignoreCase = true) &&
                    !text.equals("You have a new message", ignoreCase = true) && value != getString(R.string.notif_default_body)
            }
        val imageUrl = field("image_url", "imageUrl", "image") ?: message.notification?.imageUrl?.toString()
        if (title == null && body == null && fallback == null) return
        val route = CustomerLinks.route(field("link")?.let(Uri::parse))
            ?: Notifications.openRoute(field("route"), event, field("booking_id"))
        display(
            title ?: fallback?.first?.let(::getString) ?: getString(R.string.app_name),
            body ?: fallback?.second?.let(::getString).orEmpty(), route,
            isReminder = isReminder, imageUrl = imageUrl,
        )
    }

    override fun onNewToken(token: String) {
        val c = (application as DurpallaApp).container
        c.appScope.launch { c.session.saveDeviceId(token); c.auth.bindPushToken() }
    }

}
