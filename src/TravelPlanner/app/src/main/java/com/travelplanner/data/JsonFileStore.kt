package com.travelplanner.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import java.io.File

// Reads and writes one value as a JSON file in the app's private folder (FR-7.1, NFR-12).
// Every repository uses this, so all file handling lives in one place.
//
// R-01: each save goes to a temporary file first, and the previous version is kept as a
// backup (".bak"). If the main file can't be read, the backup is loaded instead.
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

    private val backup = File(file.path + ".bak")

    // True when the file existed but could not be read (NFR-6).
    var loadFailed: Boolean = false
        private set

    // True when the damaged file was replaced by the backup copy.
    var restoredFromBackup: Boolean = false
        private set

    // True when the last save could not be written. The last good file is left as it was.
    var saveFailed: Boolean = false
        private set

    fun load(): T {
        if (!file.exists()) return read(backup) ?: empty()
        read(file)?.let { return it }
        // Keep a copy of the damaged file instead of overwriting it, then try the backup.
        loadFailed = true
        file.copyTo(File(file.path + ".damaged"), overwrite = true)
        val fromBackup = read(backup)
        restoredFromBackup = fromBackup != null
        return fromBackup ?: empty()
    }

    // Write to a temporary file first, then swap it in, so a crash mid-save can't leave half a file.
    fun save(value: T): Boolean {
        return try {
            val temp = File(file.path + ".tmp")
            temp.writeText(json.encodeToString(serializer, value))
            if (file.exists()) file.copyTo(backup, overwrite = true)
            if (!temp.renameTo(file)) {
                file.writeText(temp.readText())
                temp.delete()
            }
            saveFailed = false
            true
        } catch (e: Exception) {
            saveFailed = true
            false
        }
    }

    private fun read(source: File): T? =
        if (!source.exists()) null
        else try {
            json.decodeFromString(serializer, source.readText())
        } catch (e: Exception) {
            null
        }
}
