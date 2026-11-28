package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.example.data.model.UserProfile
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val context: Context
) {
    companion object {
        private const val TAG = "AuthRepository"
    }

    private fun getAuth(): FirebaseAuth? = FirebaseHelper.getAuth(context)

    val currentUser: FirebaseUser?
        get() = try { getAuth()?.currentUser } catch (_: Throwable) { null }

    fun getAuthStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val auth = getAuth()
        if (auth == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        try {
            auth.addAuthStateListener(listener)
        } catch (_: Throwable) {
            trySend(null)
        }
        awaitClose {
            try {
                auth.removeAuthStateListener(listener)
            } catch (_: Throwable) {}
        }
    }

    fun getUserProfile(): UserProfile? {
        val user = currentUser ?: return null
        return UserProfile(
            uid = user.uid,
            displayName = user.displayName?.ifBlank { "ব্যবহারকারী" } ?: "ব্যবহারকারী",
            email = user.email ?: "",
            photoUrl = user.photoUrl?.toString() ?: ""
        )
    }

    private fun findActivity(context: Context): Activity? {
        var current = context
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }

    private val credentialManager: CredentialManager by lazy {
        CredentialManager.create(context.applicationContext)
    }

    suspend fun signInWithGoogle(context: Context): Result<FirebaseUser> {
        val auth = getAuth()
            ?: return Result.failure(IllegalStateException("Firebase Auth সার্ভিস প্রস্তুত করা সম্ভব হয়নি।"))

        return try {
            val targetContext = findActivity(context) ?: context
            val webClientId = FirebaseHelper.getWebClientId(targetContext)

            // GetGoogleIdOption with autoSelectEnabled = true allows instant 1-tap/auto-selection
            // when an account is available on the phone, while filterByAuthorizedAccounts = false
            // ensures any Google account on the device can be chosen.
            val getGoogleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .setAutoSelectEnabled(true)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(getGoogleIdOption)
                .build()

            val response = credentialManager.getCredential(
                request = request,
                context = targetContext
            )

            val credential = response.credential
            val idToken = when {
                credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL -> {
                    try {
                        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                        googleIdTokenCredential.idToken
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to parse GoogleIdTokenCredential via createFrom", e)
                        credential.data.getString("com.google.android.libraries.identity.googleid.BUNDLE_KEY_ID_TOKEN")
                            ?: credential.data.getString("id_token")
                    }
                }
                credential is CustomCredential -> {
                    try {
                        GoogleIdTokenCredential.createFrom(credential.data).idToken
                    } catch (_: Throwable) {
                        credential.data.getString("com.google.android.libraries.identity.googleid.BUNDLE_KEY_ID_TOKEN")
                            ?: credential.data.getString("id_token")
                    }
                }
                else -> {
                    Log.w(TAG, "Received unexpected credential type: ${credential.type}")
                    null
                }
            }

            if (idToken.isNullOrBlank()) {
                return Result.failure(Exception("গুগল আইডি টোকেন পাওয়া যায়নি। দয়া করে আবার চেষ্টা করুন।"))
            }

            val user = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val authCredential = GoogleAuthProvider.getCredential(idToken, null)
                val authResult = auth.signInWithCredential(authCredential).await()
                authResult.user
            }

            if (user != null) {
                Result.success(user)
            } else {
                Result.failure(Exception("Firebase ব্যবহারকারী তথ্য পাওয়া যায়নি"))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.d(TAG, "Google Sign-In cancelled: ${e.message}")
            Result.failure(Exception("Sign-in cancelled"))
        } catch (e: GetCredentialException) {
            Log.e(TAG, "CredentialManager error: ${e.type} - ${e.message}", e)
            val errorText = "${e.type} ${e.message ?: ""}"
            val isNoAccount = errorText.contains("16") || errorText.contains("Cannot find a matching", ignoreCase = true)
            val isNetwork = errorText.contains("network", ignoreCase = true)
            val msg = when {
                isNoAccount -> "No Google account found on this device. Please add a Google account or continue as Guest."
                isNetwork -> "Network error. Please check your internet connection and try again."
                else -> "Google Sign-In is unavailable on this device. You can continue as Guest."
            }
            Result.failure(Exception(msg))
        } catch (e: Throwable) {
            Log.e(TAG, "Unexpected error during Google Sign In: ${e.message}", e)
            Result.failure(Exception("Unable to sign in right now. You can continue as Guest."))
        }
    }

    fun getInstalledAppCertificateSha1(context: Context): String {
        return try {
            val pm = context.packageManager
            val signatures = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                val packageInfo = pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
                packageInfo.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                val packageInfo = pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_SIGNATURES)
                @Suppress("DEPRECATION")
                packageInfo.signatures
            }
            val cert = signatures?.firstOrNull() ?: return "N/A"
            val md = java.security.MessageDigest.getInstance("SHA-1")
            val digest = md.digest(cert.toByteArray())
            digest.joinToString(":") { "%02X".format(it) }
        } catch (e: Throwable) {
            "Error: ${e.message}"
        }
    }

    fun signOut() {
        try {
            getAuth()?.signOut()
        } catch (e: Throwable) {
            Log.e(TAG, "Sign out error", e)
        }
    }
}
