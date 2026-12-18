package com.scttech.android.kotlin.openmartialarts.data

import android.content.res.AssetManager
import android.net.Uri
import com.scttech.android.kotlin.openmartialarts.R
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val VIDEO_DIR = "videos"

/** Reads the school pack bundled into the app at build time. */
class AssetSchoolRepository(
    private val assets: AssetManager,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SchoolRepository {

    override suspend fun load(): LoadResult = withContext(ioDispatcher) {
        try {
            val json = assets.open("school.json").bufferedReader().use { it.readText() }
            when (val result = parseSchool(json)) {
                is ParseResult.Valid -> checked(buildLibrary(result.school, assets.list(VIDEO_DIR).orEmpty().toList()))

                is ParseResult.Invalid -> LoadResult.Failed(result.problems)
            }
        } catch (e: IOException) {
            LoadResult.Failed(listOf(SchoolProblem(R.string.problem_unreadable, listOf(e.message.orEmpty()))))
        }
    }

    private fun checked(library: Library): LoadResult {
        val problems = testProblems(library)
        return if (problems.isEmpty()) LoadResult.Loaded(library) else LoadResult.Failed(problems)
    }

    override fun videoUri(video: String): String =
        Uri.Builder().scheme("asset").authority("").appendPath(VIDEO_DIR).appendPath(video).build().toString()
}
