package com.example.utils

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.UUID

object ImageUtils {
    /**
     * Copies an image from a content URI to the app's internal storage
     * under the "logos" directory and returns the absolute file path.
     */
    fun copyImageToInternalStorage(context: Context, uri: Uri): String? {
        return try {
            val contentResolver = context.contentResolver
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            if (inputStream != null) {
                val directory = File(context.filesDir, "logos")
                if (!directory.exists()) {
                    directory.mkdirs()
                }
                
                // Clear any existing logo file to save space
                try {
                    directory.listFiles()?.forEach { file ->
                        if (file.isFile) {
                            file.delete()
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                val file = File(directory, "store_logo_${UUID.randomUUID()}.png")
                val outputStream = FileOutputStream(file)
                inputStream.use { input ->
                    outputStream.use { output ->
                        input.copyTo(output)
                    }
                }
                file.absolutePath
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Copies an image from a content URI to the app's internal storage
     * under the "prizes" directory and returns the absolute file path.
     */
    fun copyPrizeImageToInternalStorage(context: Context, uri: Uri): String? {
        return try {
            val contentResolver = context.contentResolver
            val inputStream: InputStream? = contentResolver.openInputStream(uri)
            if (inputStream != null) {
                val directory = File(context.filesDir, "prizes")
                if (!directory.exists()) {
                    directory.mkdirs()
                }

                val file = File(directory, "prize_${UUID.randomUUID()}.png")
                val outputStream = FileOutputStream(file)
                inputStream.use { input ->
                    outputStream.use { output ->
                        input.copyTo(output)
                    }
                }
                file.absolutePath
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
