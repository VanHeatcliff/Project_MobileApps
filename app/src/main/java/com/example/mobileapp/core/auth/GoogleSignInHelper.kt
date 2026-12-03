package com.example.mobileapp.core.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.mobileapp.BuildConfig
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential

/**
 * Helper Google Sign-In berbasis AndroidX Credential Manager.
 *
 * Cara mengaktifkan:
 * 1. Buat OAuth 2.0 Client ID tipe "Web application" & "Android" di Google Cloud Console.
 * 2. Tambahkan `GOOGLE_WEB_CLIENT_ID=<web-client-id>` di file `gradle.properties` (root proyek)
 *    dan isi nilai yang SAMA pada `GOOGLE_CLIENT_ID` di `backend/.env`.
 */
object GoogleSignInHelper {

    sealed interface Outcome {
        data class Success(val idToken: String) : Outcome
        data object Cancelled : Outcome
        data class Error(val message: String) : Outcome
    }

    suspend fun requestIdToken(activityContext: Context): Outcome {
        val webClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID
        if (webClientId.isBlank()) {
            return Outcome.Error(
                "GOOGLE_WEB_CLIENT_ID belum diisi di gradle.properties. Lihat laporan #03 bagian Google Sign-In.",
            )
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(webClientId)
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val result = credentialManager.getCredential(
                context = activityContext,
                request = request,
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                Outcome.Success(googleCred.idToken)
            } else {
                Outcome.Error("Kredensial Google tidak dikenali.")
            }
        } catch (_: GetCredentialCancellationException) {
            Outcome.Cancelled
        } catch (_: NoCredentialException) {
            Outcome.Error("Tidak ada akun Google yang tersedia di perangkat ini.")
        } catch (e: GetCredentialException) {
            Outcome.Error(e.errorMessage?.toString() ?: "Google Sign-In gagal.")
        } catch (e: Exception) {
            Outcome.Error(e.message ?: "Terjadi kesalahan saat Google Sign-In.")
        }
    }
}
