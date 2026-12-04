package com.example.data.engine

import android.content.Context
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/**
 * Gestor de almacenamiento segmentado:
 * - Sandbox: Almacenamiento privado para datos críticos y caché.
 * - External: Almacenamiento accesible para multimedia, proyectos y APKs.
 */
class StorageManager(private val context: Context) {

    val sandboxDir: File = context.filesDir
    val externalDir: File = context.getExternalFilesDir(null) ?: context.filesDir

    fun getSandboxFile(fileName: String): File = File(sandboxDir, fileName)
    
    fun getExternalFile(category: String, fileName: String): File {
        val dir = File(externalDir, category).apply { if (!exists()) mkdirs() }
        return File(dir, fileName)
    }

    fun saveToExternal(category: String, fileName: String, inputStream: InputStream): File {
        val file = getExternalFile(category, fileName)
        file.outputStream().use { output ->
            inputStream.copyTo(output)
        }
        return file
    }
}
