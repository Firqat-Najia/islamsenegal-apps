package com.islamsenegal.platform

import android.content.Context
import java.io.File

actual class FileStorage(
    private val context: Context,
) {
    actual fun getDownloadsDirectory(): String {
        val dir = File(context.filesDir, "audio_downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir.absolutePath
    }

    actual fun fileExists(path: String): Boolean = File(path).exists()

    actual fun deleteFile(path: String): Boolean = File(path).delete()

    actual fun getFileSize(path: String): Long {
        val file = File(path)
        return if (file.exists()) file.length() else 0L
    }
}
