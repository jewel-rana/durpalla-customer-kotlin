package com.durpalla.booking.push

import android.content.Context
import com.durpalla.booking.core.a
import com.durpalla.booking.core.objects
import com.durpalla.booking.core.str
import com.durpalla.booking.data.net.ApiClient
import com.durpalla.booking.data.session.SessionStore
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class InboxNotification(
    val id: String,
    val title: String,
    val body: String,
    val receivedAt: Long,
    val route: String? = null,
    val unread: Boolean = true,
)

class NotificationInbox(context: Context, private val session: SessionStore, private val api: ApiClient) {
    private val prefs = context.getSharedPreferences("notification_inbox", Context.MODE_PRIVATE)
    private val revision = MutableStateFlow(0)
    val entries = combine(session.user, revision) { user, _ ->
        user.str("id", "_id").takeIf { it.isNotBlank() }?.let(::read).orEmpty()
    }

    fun receive(notification: InboxNotification) {
        val account = accountId() ?: return
        merge(account, listOf(notification))
    }

    fun markRead(id: String) {
        val account = accountId() ?: return
        update(account) { list -> list.map { if (it.id == id) it.copy(unread = false) else it } }
    }

    suspend fun refresh() {
        val account = accountId() ?: return
        val response = try {
            api.getJson("my/notifications")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return
        }
        if (account != accountId()) return
        val incoming = response.a("notifications").objects().mapNotNull { item ->
            val id = item.str("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val title = item.str("title").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val body = item.str("message")
            if (body.isBlank() && title.equals("New notification", ignoreCase = true)) return@mapNotNull null
            val time = runCatching {
                LocalDateTime.parse(item.str("time").replace(' ', 'T')).atZone(ZoneId.of("Asia/Dhaka")).toInstant().toEpochMilli()
            }.getOrDefault(0)
            InboxNotification("server:$id", title, body, time)
        }
        merge(account, incoming)
    }

    private fun accountId() = session.user.value.str("id", "_id").takeIf { session.isAuthenticated && it.isNotBlank() }

    private fun read(account: String): List<InboxNotification> =
        prefs.getString(account, null)?.let { runCatching { Json.decodeFromString<List<InboxNotification>>(it) }.getOrNull() }.orEmpty()

    private fun merge(account: String, incoming: List<InboxNotification>) {
        if (incoming.isNotEmpty()) update(account) { current ->
            (current + incoming).distinctBy { it.id }.sortedByDescending { it.receivedAt }.take(100)
        }
    }

    @Synchronized
    private fun update(account: String, transform: (List<InboxNotification>) -> List<InboxNotification>) {
        val current = read(account)
        val updated = transform(current)
        if (updated == current) return
        prefs.edit().putString(account, Json.encodeToString(updated)).apply()
        revision.value++
    }
}
