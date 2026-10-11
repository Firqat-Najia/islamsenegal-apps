package com.islamsenegal.platform

expect class FileStorage {
    fun getDownloadsDirectory(): String

    fun fileExists(path: String): Boolean

    fun deleteFile(path: String): Boolean

    fun getFileSize(path: String): Long
}
