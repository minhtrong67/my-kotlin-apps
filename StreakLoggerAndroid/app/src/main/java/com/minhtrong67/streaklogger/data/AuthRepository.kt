package com.minhtrong67.streaklogger.data

import android.content.Context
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
    data class Failure(val reason: Reason) : SignInResult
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
        val resId = activityContext.resources.getIdentifier("default_web_client_id", "string", activityContext.packageName)
        if (resId == 0) return SignInResult.Failure(SignInResult.Reason.NOT_CONFIGURED)
        val webClientId = activityContext.getString(resId)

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
        } catch (_: NoCredentialException) {
            SignInResult.Failure(SignInResult.Reason.GENERIC)
        } catch (_: GetCredentialException) {
            SignInResult.Failure(SignInResult.Reason.GENERIC)
        } catch (_: GoogleIdTokenParsingException) {
            SignInResult.Failure(SignInResult.Reason.GENERIC)
        } catch (_: FirebaseNetworkException) {
            SignInResult.Failure(SignInResult.Reason.NETWORK)
        } catch (e: FirebaseAuthException) {
            if (e.errorCode == "ERROR_OPERATION_NOT_ALLOWED") SignInResult.Failure(SignInResult.Reason.NOT_ALLOWED)
            else SignInResult.Failure(SignInResult.Reason.GENERIC)
        }
    }

    suspend fun signOut(context: Context) {
        auth.signOut()
        // Xóa trạng thái đăng nhập đã chọn để lần sau hiện lại hộp chọn tài khoản.
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }
}
