@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.islamsenegal.platform

import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

actual class FileStorage {
    actual fun getDownloadsDirectory(): String {
        val paths =
            NSSearchPathForDirectoriesInDomains(
                NSDocumentDirectory,
                NSUserDomainMask,
                true,
            )
        val documentsDir = paths.first() as String
        val downloadsDir = "$documentsDir/audio_downloads"
        val fileManager = NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(downloadsDir)) {
            fileManager.createDirectoryAtPath(downloadsDir, true, null, null)
        }
        return downloadsDir
    }

    actual fun fileExists(path: String): Boolean = NSFileManager.defaultManager.fileExistsAtPath(path)

    actual fun deleteFile(path: String): Boolean = NSFileManager.defaultManager.removeItemAtPath(path, null)

    actual fun getFileSize(path: String): Long {
        val attrs = NSFileManager.defaultManager.attributesOfItemAtPath(path, null)
        return (attrs?.get("NSFileSize") as? Number)?.toLong() ?: 0L
    }
}
