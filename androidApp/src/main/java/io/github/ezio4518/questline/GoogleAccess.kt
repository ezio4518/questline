package io.github.ezio4518.questline

import android.app.Activity
import android.content.MutableContextWrapper
import android.util.Base64
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import io.github.ezio4518.questline.core.logging.Logger
import io.github.ezio4518.questline.core.logging.error
import io.github.ezio4518.questline.feature.settings.GoogleAnswer
import io.github.ezio4518.questline.feature.settings.GoogleLogin
import java.security.MessageDigest
import java.security.SecureRandom

private const val NONCE_BYTES = 32

private enum class GoogleEvent { GOOGLE_SIGN_IN_FAILED }

/** Google's own sheet for choosing an account. Only an activity can show it. */
internal class GoogleAccess(private val activity: Activity, private val logger: Logger) :
    GoogleLogin {
    override suspend fun ask(): GoogleAnswer {
        val nonce = newNonce()
        // Google gets the hash and the server the nonce itself, so a stolen token is no use alone.
        val option = GetSignInWithGoogleOption.Builder(GOOGLE_WEB_CLIENT)
            .setNonce(nonce.sha256())
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        return try {
            val credential = CredentialManager.create(activity)
                .getCredential(MutableContextWrapper(activity), request).credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                GoogleAnswer.Proof(
                    GoogleIdTokenCredential.createFrom(credential.data).idToken,
                    nonce
                )
            } else {
                GoogleAnswer.Failed
            }
        } catch (_: GetCredentialCancellationException) {
            GoogleAnswer.Cancelled
        } catch (_: NoCredentialException) {
            GoogleAnswer.Unavailable
        } catch (_: GetCredentialProviderConfigurationException) {
            GoogleAnswer.Unavailable
        } catch (e: GetCredentialException) {
            failed(e)
        } catch (e: GoogleIdTokenParsingException) {
            failed(e)
        }
    }

    private fun failed(cause: Exception): GoogleAnswer {
        logger.error(GoogleEvent.GOOGLE_SIGN_IN_FAILED, cause)
        return GoogleAnswer.Failed
    }
}

private fun newNonce(): String {
    val bytes = ByteArray(NONCE_BYTES).also(SecureRandom()::nextBytes)
    return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
}

private fun String.sha256(): String = MessageDigest.getInstance("SHA-256").digest(toByteArray())
    .joinToString("") { "%02x".format(it) }
