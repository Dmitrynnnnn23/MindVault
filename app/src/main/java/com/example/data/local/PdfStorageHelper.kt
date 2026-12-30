package com.example.data.local

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class ImportedPdfResult(
    val displayName: String,
    val localFilePath: String,
    val pageCount: Int
)

class PdfStorageHelper(private val context: Context) {

    private fun pdfDir(): File {
        val dir = File(context.filesDir, "pdfs")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    suspend fun importPdf(uri: Uri): Result<ImportedPdfResult> = withContext(Dispatchers.IO) {
        runCatching {
            val displayName = resolveDisplayName(uri) ?: "Документ.pdf"
            val targetFile = File(pdfDir(), "${UUID.randomUUID()}.pdf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Не удалось открыть выбранный PDF-файл")

            val pageCount = countPages(targetFile)
            ImportedPdfResult(
                displayName = displayName,
                localFilePath = targetFile.absolutePath,
                pageCount = pageCount
            )
        }
    }

    fun deleteLocalPdf(path: String) {
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.name == "pdfs") {
                file.delete()
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()
    }

    private fun countPages(file: File): Int {
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
        }.getOrDefault(0)
    }
}
