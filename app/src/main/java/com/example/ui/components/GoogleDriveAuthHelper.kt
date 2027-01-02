package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.common.api.Scope
import java.security.MessageDigest

/**
 * Computes the SHA-1 signing certificate fingerprint of the currently installed APK
 * so the user can register an Android OAuth 2.0 Client ID for locally built APKs.
 */
fun getAppSigningSha1(context: Context): String {
    return runCatching {
        val pm = context.packageManager
        val pkgName = context.packageName
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(pkgName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo
            if (signingInfo == null) {
                emptyArray()
            } else if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners
            } else {
                signingInfo.signingCertificateHistory
            }
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkgName, PackageManager.GET_SIGNATURES).signatures ?: emptyArray()
        }
        val certBytes = signatures.firstOrNull()?.toByteArray() ?: return@runCatching ""
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { b -> String.format("%02X", b) }
    }.getOrDefault("")
}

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
        // Always attempt to inspect the intent even on RESULT_CANCELED to surface Play Services OAuth errors
        val parsed = runCatching {
            authorizationClient.getAuthorizationResultFromIntent(activityResult.data)
        }
        if (activityResult.resultCode == Activity.RESULT_OK) {
            parsed.onSuccess { authResult ->
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    currentOnToken(token)
                } else {
                    currentOnError("Google не вернул токен доступа к Диску")
                }
            }.onFailure { e ->
                currentOnError(formatDriveAuthError(e))
            }
        } else {
            val exception = parsed.exceptionOrNull()
            if (exception is ApiException) {
                currentOnError(formatDriveAuthError(exception))
            } else {
                currentOnError(
                    "Google отклонил авторизацию (частая причина для локального APK — не добавлен Android OAuth-клиент с вашим SHA-1 в Google Cloud Console). Скопируйте SHA-1 в карточке Google Диска."
                )
            }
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
                    currentOnError(formatDriveAuthError(e))
                }
        }
    }
}

private fun formatDriveAuthError(e: Throwable): String {
    if (e is ApiException) {
        return when (e.statusCode) {
            CommonStatusCodes.DEVELOPER_ERROR ->
                "Ошибка OAuth (код 10): добавьте Android OAuth-клиент для com.aistudio.nodemind.kxqtrv и SHA-1 этого APK в Google Cloud Console."
            CommonStatusCodes.CANCELED ->
                "Авторизация Google Диска закрыта (код 16): проверьте, что SHA-1 этого APK добавлен в Android OAuth-клиент Google Cloud и ваш email указан в Test Users."
            CommonStatusCodes.NETWORK_ERROR ->
                "Сетевая ошибка при подключении к Google (код 7). Проверьте интернет."
            else ->
                "Ошибка Google OAuth (код ${e.statusCode}): ${e.localizedMessage ?: "проверьте настройки OAuth"}"
        }
    }
    return "Не удалось подключиться к Google Диску: ${e.localizedMessage ?: "проверьте Google Play Services"}"
}

/**
 * Opens Google Drive's native "Save to Drive" upload screen (falling back to the Android Share sheet
 * if the Drive app is not installed). Works immediately on any locally built APK with zero OAuth/SHA-1 setup.
 */
fun launchSavePdfsToGoogleDriveApp(context: Context, pdfUris: List<Uri>): Result<Unit> {
    if (pdfUris.isEmpty()) {
        return Result.failure(IllegalStateException("Нет локальных PDF-файлов для отправки на Google Диск"))
    }
    return runCatching {
        val baseIntent = if (pdfUris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, pdfUris.first())
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "application/pdf"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(pdfUris))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

        val driveIntent = Intent(baseIntent).apply {
            setPackage("com.google.android.apps.docs")
        }
        val canOpenDriveDirectly = driveIntent.resolveActivity(context.packageManager) != null
        val finalIntent = if (canOpenDriveDirectly) {
            driveIntent
        } else {
            Intent.createChooser(baseIntent, "Сохранить PDF на Google Диск")
        }
        if (context !is Activity) {
            finalIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(finalIntent)
    }
}
