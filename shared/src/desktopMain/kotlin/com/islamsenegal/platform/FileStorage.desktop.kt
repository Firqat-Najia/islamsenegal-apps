package com.islamsenegal.platform

import java.io.File
import java.nio.file.Files

actual class FileStorage {
    actual fun getDownloadsDirectory(): String {
        val directory = File(System.getProperty("user.home"), ".islamsenegal/audio_downloads")
        Files.createDirectories(directory.toPath())
        return directory.absolutePath
    }

    actual fun fileExists(path: String): Boolean = File(path).exists()

    actual fun deleteFile(path: String): Boolean = File(path).delete()

    actual fun getFileSize(path: String): Long = File(path).length()
}
