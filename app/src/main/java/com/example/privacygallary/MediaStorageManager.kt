package com.example.privacygallary

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream

class MediaStorageManager(private val context: Context) {

    private val directoryName = "hidden_media"

    // Get the directory for hidden media, creating it if it doesn't exist
    private fun getHiddenDirectory(): File {
        val directory = File(context.filesDir, directoryName)
        if (!directory.exists()) {
            directory.mkdirs()
        }
        return directory
    }

    // Save a file from a Uri to internal storage
    suspend fun saveMediaToInternalStorage(uri: Uri): String? {
        return withContext(Dispatchers.IO) {
            try {
                val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
                inputStream?.use { input ->
                    val fileName = "hidden_${System.currentTimeMillis()}.jpg" // Simple naming strategy
                    val file = File(getHiddenDirectory(), fileName)
                    FileOutputStream(file).use { output ->
                        input.copyTo(output)
                    }
                    file.absolutePath
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    // List all files in the hidden directory
    suspend fun getHiddenMediaFiles(): List<File> {
        return withContext(Dispatchers.IO) {
            getHiddenDirectory().listFiles()?.toList() ?: emptyList()
        }
    }

    // Delete a specific file
    suspend fun deleteMediaFile(path: String): Boolean {
        return withContext(Dispatchers.IO) {
            val file = File(path)
            if (file.exists()) {
                file.delete()
            } else {
                false
            }
        }
    }
}
