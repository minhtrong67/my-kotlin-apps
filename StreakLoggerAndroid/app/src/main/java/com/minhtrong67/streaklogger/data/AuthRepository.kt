package com.minhtrong67.streaklogger.data

import android.content.Context
import android.util.Log
import com.minhtrong67.streaklogger.R
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Người dùng đang đăng nhập. */
data class SessionUser(val uid: String, val displayName: String?, val email: String?)

/** Kết quả đăng nhập; giao diện ánh xạ lỗi sang chuỗi đã dịch. */
sealed interface SignInResult {
    data object Success : SignInResult
    data object Cancelled : SignInResult
    data class Failure(val reason: Reason, val detail: String? = null) : SignInResult
    enum class Reason { NETWORK, NOT_CONFIGURED, NOT_ALLOWED, GENERIC }
}

class AuthRepository(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {

    /** Phát giá trị ngay khi Firebase xác định xong phiên hiện có (null nghĩa là chưa đăng nhập). */
    val user: Flow<SessionUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { fa ->
            trySend(fa.currentUser?.let { SessionUser(it.uid, it.displayName, it.email) })
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /**
     * Đăng nhập Google bằng Credential Manager (hộp chọn tài khoản của hệ thống) rồi đổi ID token lấy phiên Firebase.
     * Web client ID lấy từ `default_web_client_id`, tài nguyên do plugin google-services sinh ra từ google-services.json.
     */
    suspend fun signInWithGoogle(activityContext: Context): SignInResult {
        // Tham chiếu trực tiếp (không dùng getIdentifier) để bộ rút gọn tài nguyên của bản release không xóa mất chuỗi này.
        val webClientId = activityContext.getString(R.string.default_web_client_id)
        if (webClientId.isBlank()) return SignInResult.Failure(SignInResult.Reason.NOT_CONFIGURED)

        return try {
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId).build())
                .build()
            val result = CredentialManager.create(activityContext).getCredential(activityContext, request)
            val credential = result.credential
            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                SignInResult.Success
            } else {
                SignInResult.Failure(SignInResult.Reason.GENERIC)
            }
        } catch (_: GetCredentialCancellationException) {
            SignInResult.Cancelled
        } catch (e: GetCredentialException) {
            // NoCredentialException thường nghĩa là chưa có client OAuth Android (SHA-1 chưa đăng ký / google-services.json cũ).
            failure(SignInResult.Reason.GENERIC, e)
        } catch (e: GoogleIdTokenParsingException) {
            failure(SignInResult.Reason.GENERIC, e)
        } catch (e: FirebaseNetworkException) {
            failure(SignInResult.Reason.NETWORK, e)
        } catch (e: FirebaseAuthException) {
            failure(if (e.errorCode == "ERROR_OPERATION_NOT_ALLOWED") SignInResult.Reason.NOT_ALLOWED else SignInResult.Reason.GENERIC, e)
        }
    }

    private fun failure(reason: SignInResult.Reason, e: Exception): SignInResult.Failure {
        Log.e("StreakLogger", "Google sign-in failed", e)
        val code = (e as? FirebaseAuthException)?.errorCode ?: (e as? GetCredentialException)?.type
        return SignInResult.Failure(reason, listOfNotNull(e.javaClass.simpleName, code, e.message).joinToString(" | "))
    }

    suspend fun signOut(context: Context) {
        auth.signOut()
        // Xóa trạng thái đăng nhập đã chọn để lần sau hiện lại hộp chọn tài khoản.
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }
}
