package vn.sochitieu.sync

import android.app.PendingIntent
import android.content.Context
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface AuthResult {
    data class Token(val value: String) : AuthResult

    /** Cần người dùng đăng nhập/đồng ý: mở [intent] bằng màn hình hệ thống. */
    data class NeedsConsent(val intent: PendingIntent) : AuthResult

    data class Error(val message: String) : AuthResult
}

/** Xin quyền truy cập thư mục dữ liệu ẩn của app trên Google Drive (scope drive.appdata). */
object DriveAuth {

    private val SCOPE = Scope("https://www.googleapis.com/auth/drive.appdata")

    suspend fun authorize(context: Context): AuthResult = suspendCancellableCoroutine { cont ->
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(SCOPE))
            .build()
        Identity.getAuthorizationClient(context.applicationContext)
            .authorize(request)
            .addOnSuccessListener { result ->
                val resolution = result.pendingIntent
                val token = result.accessToken
                val out: AuthResult = when {
                    result.hasResolution() && resolution != null -> AuthResult.NeedsConsent(resolution)
                    token != null -> AuthResult.Token(token)
                    else -> AuthResult.Error("Google không trả về quyền truy cập.")
                }
                if (cont.isActive) cont.resume(out)
            }
            .addOnFailureListener { e ->
                if (cont.isActive) cont.resume(AuthResult.Error(e.message ?: "Không đăng nhập được Google."))
            }
    }
}
