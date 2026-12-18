package com.ihor.lumen.data

import android.content.Context
import android.webkit.MimeTypeMap
import androidx.core.net.toUri
import java.io.File
import java.util.UUID

// Looks after the photo files themselves. The database only stores the file path.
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

    // App-private folder (files/photos): no storage permission needed and the photos don't end up in the gallery
    private val directory: File
        get() = File(context.filesDir, PHOTO_DIRECTORY).apply { mkdirs() }

    // Random UUID file name so two photos can never overwrite each other
    override fun newPhotoFile(extension: String): File =
        File(directory, "${UUID.randomUUID()}.$extension")

    // Photo picked from the gallery: copy it into our own folder so it still works if the original gets deleted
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
            // Safety check: only ever delete files that really are inside our photos folder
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
