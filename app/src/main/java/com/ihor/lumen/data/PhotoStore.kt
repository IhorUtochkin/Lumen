package com.ihor.lumen.data

import android.content.Context
import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import java.io.File
import java.util.UUID

interface PhotoStore {

    fun newPhotoFile(extension: String = DEFAULT_EXTENSION): File

    fun importPhoto(uri: String): String?

    fun delete(paths: Collection<String>)

    fun deleteAll()

    companion object {
        const val DEFAULT_EXTENSION = "jpg"
    }
}

class LocalPhotoStore(private val context: Context) : PhotoStore {

    private val directory: File
        get() = File(context.filesDir, PHOTO_DIRECTORY).apply { mkdirs() }

    override fun newPhotoFile(extension: String): File =
        File(directory, "${UUID.randomUUID()}.$extension")

    override fun importPhoto(uri: String): String? {
        val source = uri.toUri()
        val extension = context.contentResolver.getType(source)
            ?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
            ?: PhotoStore.DEFAULT_EXTENSION
        val target = newPhotoFile(extension)
        return try {
            val input = context.contentResolver.openInputStream(source) ?: return null
            input.use { stream -> target.outputStream().use { stream.copyTo(it) } }
            target.path
        } catch (e: Exception) {
            target.delete()
            null
        }
    }

    override fun delete(paths: Collection<String>) {
        val root = directory.canonicalFile
        paths.map { File(it).canonicalFile }
            .filter { it.parentFile == root }
            .forEach { it.delete() }
    }

    override fun deleteAll() {
        directory.listFiles()?.forEach { it.delete() }
    }

    private companion object {
        const val PHOTO_DIRECTORY = "photos"
    }
}
