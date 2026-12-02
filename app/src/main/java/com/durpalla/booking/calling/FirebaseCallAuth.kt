package com.durpalla.booking.calling

import com.durpalla.booking.R
import com.durpalla.booking.core.AppCtx
import com.durpalla.booking.core.ApiException
import com.durpalla.booking.core.i
import com.durpalla.booking.core.o
import com.durpalla.booking.core.s
import com.durpalla.booking.data.net.ApiClient
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Sign in to Firebase with backend custom token before any Firestore signaling.
 * Firebase UID uses the gateway's customer_ prefix.
 */
object FirebaseCallAuth {
    private val signInLock = Mutex()

    suspend fun ensureSignedIn(api: ApiClient, durpallaUserId: String) = signInLock.withLock {
        val id = durpallaUserId.toLongOrNull()?.takeIf { it > 0 }
        if (id == null) {
            throw ApiException(AppCtx.str(R.string.err_call_unauthorized), 401, true)
        }
        val expectedUid = "customer_$id"
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser?.uid == expectedUid) return@withLock
        val r = api.get("auth/firebase-token")
        CallApiErrors.requireCallSuccess(r, AppCtx.str(R.string.err_call_unauthorized))
        val token = r.o("data").s("token") ?: r.s("token")
            ?: throw ApiException(AppCtx.str(R.string.err_call_unauthorized), r.i("http_status") ?: 401)
        if (auth.signInWithCustomToken(token).await().user?.uid != expectedUid) {
            auth.signOut()
            throw ApiException(AppCtx.str(R.string.err_call_unauthorized), 401)
        }
    }
}
