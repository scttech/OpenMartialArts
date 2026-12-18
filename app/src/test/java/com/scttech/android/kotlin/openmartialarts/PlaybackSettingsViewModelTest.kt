package com.scttech.android.kotlin.openmartialarts

import com.scttech.android.kotlin.openmartialarts.data.PlaybackSettingsRepository
import com.scttech.android.kotlin.openmartialarts.model.PlaybackSettings
import com.scttech.android.kotlin.openmartialarts.model.SavedSection
import com.scttech.android.kotlin.openmartialarts.model.Section
import com.scttech.android.kotlin.openmartialarts.ui.PlaybackSettingsViewModel
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private class FakePlaybackSettingsRepository : PlaybackSettingsRepository {
    override val settings = MutableStateFlow(PlaybackSettings())

    override suspend fun setLoop(loop: Boolean) = settings.update { it.copy(loop = loop) }

    override suspend fun setSpeed(speed: Float) = settings.update { it.copy(speed = speed) }

    override val sections = MutableStateFlow(emptyMap<String, SavedSection>())

    override suspend fun setSection(video: String, section: SavedSection) =
        sections.update { it + (video to section) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackSettingsViewModelTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun changesAreSavedAndShown() = runTest {
        val viewModel = PlaybackSettingsViewModel(FakePlaybackSettingsRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.settings.collect() }

        viewModel.setLoop(true)
        viewModel.setSpeed(0.5f)

        assertEquals(PlaybackSettings(loop = true, speed = 0.5f), viewModel.settings.value)
    }

    @Test
    fun sectionsAreSavedPerVideo() = runTest {
        val viewModel = PlaybackSettingsViewModel(FakePlaybackSettingsRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.sections.collect() }
        val saved = SavedSection(Section(1.seconds, 3.seconds), enabled = true)

        viewModel.setSection("a.mp4", saved)

        assertEquals(mapOf("a.mp4" to saved), viewModel.sections.value)
    }
}
