package com.ihor.lumen.testing

import com.ihor.lumen.data.PhotoStore
import java.io.File

class FakePhotoStore : PhotoStore {

    private var nextId = 1

    val deleted = mutableListOf<String>()

    var deleteAllCalls = 0
        private set

    var importResult: String? = "photos/imported.jpg"

    override fun newPhotoFile(extension: String): File = File("photos/${nextId++}.$extension")

    override fun importPhoto(uri: String): String? = importResult

    override fun delete(paths: Collection<String>) {
        deleted += paths
    }

    override fun deleteAll() {
        deleteAllCalls++
    }
}
