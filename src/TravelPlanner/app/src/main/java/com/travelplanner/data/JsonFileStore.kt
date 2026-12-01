package com.travelplanner.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File

// Reads and writes one value as a JSON file in the app's private folder (FR-7.1, NFR-12).
// Every repository uses this, so all file handling lives in one place.
class JsonFileStore<T>(
    private val file: File,
    private val serializer: KSerializer<T>,
    private val empty: () -> T
) {
    private val json = Json {
        ignoreUnknownKeys = true // older files with fewer fields still load
        encodeDefaults = true
        prettyPrint = true
    }

    // True when the file existed but could not be read (NFR-6).
    var loadFailed: Boolean = false
        private set

    fun load(): T {
        if (!file.exists()) return empty()
        return try {
            json.decodeFromString(serializer, file.readText())
        } catch (e: Exception) {
            // Keep a copy of the damaged file instead of overwriting it, then start empty.
            loadFailed = true
            file.copyTo(File(file.path + ".damaged"), overwrite = true)
            empty()
        }
    }

    // Write to a temporary file first, then swap it in, so a crash mid-save can't leave half a file.
    fun save(value: T) {
        val temp = File(file.path + ".tmp")
        temp.writeText(json.encodeToString(serializer, value))
        if (!temp.renameTo(file)) {
            file.writeText(temp.readText())
            temp.delete()
        }
    }
}
