package com.scttech.android.kotlin.openmartialarts

import com.scttech.android.kotlin.openmartialarts.data.AttemptsRepository
import com.scttech.android.kotlin.openmartialarts.data.Recording
import com.scttech.android.kotlin.openmartialarts.ui.Attempt
import com.scttech.android.kotlin.openmartialarts.ui.CompareViewModel
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private class FakeAttempts : AttemptsRepository {
    val saved = mutableMapOf<String, String>()

    override suspend fun find(technique: String) = saved[technique]

    override fun newRecording() = Recording("new.mp4", "content://new.mp4")

    override suspend fun keep(technique: String, recording: String) {
        saved[technique] = recording
    }

    override suspend fun copy(technique: String, source: String): Unit = throw IOException("Unreadable")

    override suspend fun delete(technique: String) {
        saved.remove(technique)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CompareViewModelTest {
    private val viewModel = CompareViewModel(FakeAttempts())

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun keepsAndDeletesAnAttempt() {
        viewModel.keep("a.mp4", "one.mp4")
        assertEquals(Attempt("a.mp4", "one.mp4"), viewModel.attempt.value)
        viewModel.delete("a.mp4")
        assertEquals(Attempt("a.mp4", null), viewModel.attempt.value)
    }

    @Test
    fun aFailedCopyLeavesTheEarlierAttempt() {
        viewModel.keep("a.mp4", "one.mp4")
        viewModel.copy("a.mp4", "content://bad")
        assertEquals(Attempt("a.mp4", "one.mp4", failed = true), viewModel.attempt.value)
    }
}
