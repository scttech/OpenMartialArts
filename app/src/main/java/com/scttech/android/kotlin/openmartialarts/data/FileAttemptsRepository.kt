package com.scttech.android.kotlin.openmartialarts.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Also named in res/xml, for the camera and to keep videos out of backups. */
private const val ATTEMPT_DIR = "attempts"

/** Each technique has a folder holding its one attempt, under a new name each time so players reload it. */
class FileAttemptsRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AttemptsRepository {
    private val context = context.applicationContext
    private val saved = File(this.context.filesDir, "$ATTEMPT_DIR/saved")
    private val incoming = File(this.context.filesDir, "$ATTEMPT_DIR/incoming")

    override suspend fun find(technique: String): String? = withContext(ioDispatcher) {
        File(saved, technique).listFiles()?.firstOrNull()?.let { Uri.fromFile(it).toString() }
    }

    override fun newRecording(): Recording {
        val file = incomingFile()
        return Recording(file.name, FileProvider.getUriForFile(context, "${context.packageName}.files", file).toString())
    }

    override suspend fun keep(technique: String, recording: String) = withContext(ioDispatcher) {
        replace(technique, File(incoming, recording))
    }

    override suspend fun copy(technique: String, source: String) = withContext(ioDispatcher) {
        val file = incomingFile()
        val input = context.contentResolver.openInputStream(source.toUri()) ?: throw IOException("Nothing to read")
        input.use { from -> file.outputStream().use { from.copyTo(it) } }
        replace(technique, file)
    }

    override suspend fun delete(technique: String) = withContext(ioDispatcher) {
        File(saved, technique).deleteRecursively()
        Unit
    }

    /** Clears out anything left by a recording or copy that didn't finish. */
    private fun incomingFile(): File {
        incoming.deleteRecursively()
        incoming.mkdirs()
        return File(incoming, "${UUID.randomUUID()}.mp4")
    }

    /** The earlier attempt is only removed once there's a new one to take its place. */
    private fun replace(technique: String, file: File) {
        if (file.length() == 0L) throw IOException("The video is empty")
        val folder = File(saved, technique)
        folder.deleteRecursively()
        if (!folder.mkdirs() || !file.renameTo(File(folder, file.name))) throw IOException("Couldn't save the video")
    }
}
