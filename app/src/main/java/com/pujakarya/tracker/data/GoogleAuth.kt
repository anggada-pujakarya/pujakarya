package com.pujakarya.tracker.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** Thrown when Google needs the user to pick an account or grant access again. */
class NeedsSignInException(val resolution: PendingIntent? = null) : Exception("Please sign in with Google again.")

class GoogleAuth(private val context: Context) {

    private val client = Identity.getAuthorizationClient(context)

    private val request: AuthorizationRequest = AuthorizationRequest.builder()
        .setRequestedScopes(SCOPES.map { Scope(it) })
        .build()

    /** Starts (or silently refreshes) authorization. Result either has a token or needs [AuthorizationResult.getPendingIntent]. */
    suspend fun authorize(): AuthorizationResult = client.authorize(request).await()

    fun resultFromIntent(data: Intent?): AuthorizationResult = client.getAuthorizationResultFromIntent(data)

    /** A fresh access token, or [NeedsSignInException] when the user has to act. */
    suspend fun accessToken(): String {
        val result = try {
            authorize()
        } catch (e: Exception) {
            throw NeedsSignInException()
        }
        if (result.hasResolution()) throw NeedsSignInException(result.pendingIntent)
        return result.accessToken ?: throw NeedsSignInException()
    }

    /** Drops a cached token that Google rejected, so the next call fetches a new one. */
    suspend fun invalidate(token: String) = withContext(Dispatchers.IO) {
        runCatching { GoogleAuthUtil.clearToken(context, token) }
    }

    companion object {
        // Identity only: the backend verifies who you are, then writes to the Sheet and Drive as the owner.
        val SCOPES = listOf(
            "openid",
            "email",
            "profile",
        )
    }
}
