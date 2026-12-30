package com.example.ui.components

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.example.data.drive.GoogleDriveSyncRepository
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope

/**
 * Launches Google Play Services OAuth2 AuthorizationClient for the narrow
 * https://www.googleapis.com/auth/drive.file scope and returns a live OAuth access token.
 */
@Composable
fun rememberGoogleDriveSyncLauncher(
    onTokenReady: (String) -> Unit,
    onError: (String) -> Unit
): () -> Unit {
    val context = LocalContext.current
    val currentOnToken by rememberUpdatedState(onTokenReady)
    val currentOnError by rememberUpdatedState(onError)

    val authorizationClient = remember(context) {
        Identity.getAuthorizationClient(context)
    }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        if (activityResult.resultCode != Activity.RESULT_OK) {
            currentOnError("Авторизация Google Диска отменена")
            return@rememberLauncherForActivityResult
        }
        try {
            val authResult = authorizationClient.getAuthorizationResultFromIntent(activityResult.data)
            val token = authResult.accessToken
            if (!token.isNullOrBlank()) {
                currentOnToken(token)
            } else {
                currentOnError("Google не вернул токен доступа к Диску")
            }
        } catch (e: Exception) {
            currentOnError("Ошибка получения токена Google Диска: ${e.localizedMessage ?: "неизвестно"}")
        }
    }

    return remember(authorizationClient, consentLauncher) {
        {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(GoogleDriveSyncRepository.DRIVE_SCOPE)))
                .build()

            authorizationClient.authorize(request)
                .addOnSuccessListener { authResult ->
                    if (authResult.hasResolution()) {
                        val pendingIntent = authResult.pendingIntent
                        if (pendingIntent != null) {
                            try {
                                val senderReq = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                                consentLauncher.launch(senderReq)
                            } catch (e: Exception) {
                                currentOnError("Не удалось открыть окно входа Google: ${e.localizedMessage ?: "ошибка"}")
                            }
                        } else {
                            currentOnError("Требуется подтверждение доступа Google Диска")
                        }
                    } else {
                        val token = authResult.accessToken
                        if (!token.isNullOrBlank()) {
                            currentOnToken(token)
                        } else {
                            currentOnError("Пустой OAuth-токен Google Диска")
                        }
                    }
                }
                .addOnFailureListener { e ->
                    currentOnError("Не удалось подключиться к Google Диску: ${e.localizedMessage ?: "проверьте Google Play Services и аккаунт"}")
                }
        }
    }
}
