package com.scttech.android.kotlin.openmartialarts.data

import android.content.ContentResolver
import androidx.core.net.toUri
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Text files the user picks. Both calls throw [IOException] if the file can't be used. */
interface TextDocuments {
    suspend fun read(uri: String): String

    suspend fun write(uri: String, text: String)
}

class ContentTextDocuments(
    private val resolver: ContentResolver,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : TextDocuments {

    override suspend fun read(uri: String): String = withContext(ioDispatcher) {
        val stream = resolver.openInputStream(uri.toUri()) ?: throw IOException("Can't open $uri")
        stream.bufferedReader().use { it.readText() }
    }

    override suspend fun write(uri: String, text: String) = withContext(ioDispatcher) {
        // "wt" truncates, so overwriting a longer file leaves nothing behind.
        val stream = resolver.openOutputStream(uri.toUri(), "wt") ?: throw IOException("Can't open $uri")
        stream.bufferedWriter().use { it.write(text) }
    }
}
