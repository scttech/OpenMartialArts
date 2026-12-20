package com.scttech.android.kotlin.openmartialarts.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.dataStore
import com.scttech.android.kotlin.openmartialarts.model.Instructor
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream

/** Also named in res/xml, for sharing and to keep videos out of backups. */
private const val RECORDING_DIR = "instructors"

@OptIn(ExperimentalSerializationApi::class)
private object InstructorsSerializer : Serializer<List<Instructor>> {
    private val format = ListSerializer(Instructor.serializer())

    override val defaultValue: List<Instructor> = emptyList()

    override suspend fun readFrom(input: InputStream): List<Instructor> = try {
        Json.decodeFromStream(format, input)
    } catch (e: SerializationException) {
        throw CorruptionException("Saved instructors can't be read", e)
    }

    override suspend fun writeTo(t: List<Instructor>, output: OutputStream) = Json.encodeToStream(format, t, output)
}

private val Context.instructorsStore: DataStore<List<Instructor>> by dataStore("instructors.json", InstructorsSerializer)

class DataStoreInstructorsRepository(
    context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : InstructorsRepository {
    private val context = context.applicationContext
    private val store = this.context.instructorsStore
    private val folder = File(this.context.filesDir, RECORDING_DIR)

    override val edits: Flow<List<Instructor>> = store.data

    override suspend fun put(instructors: List<Instructor>) {
        store.updateData { it.instructorsReplacedBy(instructors) }
    }

    override fun newRecording(): Recording {
        folder.mkdirs()
        val file = File(folder, "intro-${UUID.randomUUID()}.mp4")
        return Recording(file.name, contentUri(file))
    }

    override fun playbackUri(video: String): String? = recorded(video)?.let { Uri.fromFile(it).toString() }

    override fun shareUri(video: String): String? = recorded(video)?.let(::contentUri)

    override suspend fun deleteUnusedRecordings() {
        val used = edits.first().map { it.video }.toSet()
        withContext(ioDispatcher) {
            folder.listFiles().orEmpty().filterNot { it.name in used }.forEach { it.delete() }
        }
    }

    private fun recorded(video: String): File? =
        File(folder, video).takeIf { video.isNotEmpty() && it.isFile && it.length() > 0 }

    private fun contentUri(file: File): String =
        FileProvider.getUriForFile(context, "${context.packageName}.files", file).toString()
}
