package io.github.yada912.yeahear.engine.store

import android.util.AtomicFile
import java.io.File

/**
 * Atomic JSON file persistence (matches de-cam's HudConfigRepository pattern).
 * Invalid edits never overwrite the last valid file on disk.
 */
class AtomicJsonStore(file: File) {
    private val atomicFile = AtomicFile(file)

    fun read(): String? = runCatching {
        if (!atomicFile.baseFile.exists()) return null
        atomicFile.readFully().decodeToString()
    }.getOrNull()

    fun write(json: String): Boolean {
        var stream: java.io.FileOutputStream? = null
        return runCatching {
            stream = atomicFile.startWrite()
            stream!!.write(json.encodeToByteArray())
            atomicFile.finishWrite(stream)
            true
        }.getOrElse {
            stream?.let { s -> runCatching { atomicFile.failWrite(s) } }
            false
        }
    }
}
