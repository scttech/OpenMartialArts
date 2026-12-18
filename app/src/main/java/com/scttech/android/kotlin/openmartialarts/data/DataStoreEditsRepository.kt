package com.scttech.android.kotlin.openmartialarts.data

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.Serializer
import androidx.datastore.dataStore
import com.scttech.android.kotlin.openmartialarts.model.Technique
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import kotlinx.serialization.ExperimentalSerializationApi

@OptIn(ExperimentalSerializationApi::class)
private object TechniquesSerializer : Serializer<List<Technique>> {
    private val format = ListSerializer(Technique.serializer())

    override val defaultValue: List<Technique> = emptyList()

    override suspend fun readFrom(input: InputStream): List<Technique> = try {
        Json.decodeFromStream(format, input)
    } catch (e: SerializationException) {
        // Reported to the user; never silently replaced with an empty list.
        throw CorruptionException("Saved edits can't be read", e)
    }

    override suspend fun writeTo(t: List<Technique>, output: OutputStream) = Json.encodeToStream(format, t, output)
}

private val Context.editsStore: DataStore<List<Technique>> by dataStore("edits.json", TechniquesSerializer)

class DataStoreEditsRepository(context: Context) : EditsRepository {
    private val store = context.applicationContext.editsStore

    override val edits: Flow<List<Technique>> = store.data

    override suspend fun put(techniques: List<Technique>) {
        store.updateData { it.replacedBy(techniques) }
    }
}
