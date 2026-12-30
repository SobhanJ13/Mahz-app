package com.example

import android.app.Application
import android.net.Uri
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.example.data.KitDatabase
import com.example.model.AppDestination
import com.example.model.MainTab
import com.example.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MusicPickerViewModelTest {

    private lateinit var app: Application
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        app = ApplicationProvider.getApplicationContext()
        runBlocking(Dispatchers.IO) {
            KitDatabase.getInstance(app).clearAllTables()
        }
        tempDir = File(app.cacheDir, "music_picker_test_${System.nanoTime()}").apply {
            mkdirs()
        }
    }

    @After
    fun tearDown() {
        if (::tempDir.isInitialized) {
            tempDir.deleteRecursively()
        }
        Dispatchers.resetMain()
    }

    private fun awaitCondition(timeoutMs: Long = 5000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            Thread.sleep(25L)
        }
        assertTrue("Condition not met within ${timeoutMs}ms", predicate())
    }

    @Test
    fun `loadPickedAudioFiles enters music section and displays added songs`() {
        val song1 = File(tempDir, "Alpha Beat.mp3").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val song2 = File(tempDir, "Beta Bass.wav").apply { writeBytes(byteArrayOf(4, 5, 6)) }

        val vm = MainViewModel(app, SavedStateHandle())
        vm.enableDemoMode()
        vm.loadPickedAudioFiles(listOf(Uri.fromFile(song1), Uri.fromFile(song2)))

        awaitCondition {
            val state = vm.uiState.value
            state.activeTab == MainTab.MUSIC &&
                state.activePlaylistId > 0L &&
                state.playlist.size == 2
        }

        val state = vm.uiState.value
        assertEquals(MainTab.MUSIC, state.activeTab)
        assertTrue(state.activePlaylistId > 0L)
        assertEquals(listOf("Alpha Beat", "Beta Bass"), state.playlist.map { it.title })
    }

    @Test
    fun `loadPickedFolder scans subfolders enters music section and displays songs`() {
        val subDir = File(tempDir, "Album").apply { mkdirs() }
        val rootSong = File(tempDir, "01 Intro.mp3").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val nestedSong = File(subDir, "02 Drop.flac").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        File(subDir, "cover.jpg").apply { writeBytes(byteArrayOf(7, 8, 9)) }

        assertTrue(rootSong.exists() && nestedSong.exists())

        val vm = MainViewModel(app, SavedStateHandle())
        vm.enableDemoMode()
        vm.loadPickedFolder(Uri.fromFile(tempDir))

        awaitCondition {
            val state = vm.uiState.value
            state.activeTab == MainTab.MUSIC &&
                state.activePlaylistId > 0L &&
                state.playlist.size == 2
        }

        val state = vm.uiState.value
        assertEquals(MainTab.MUSIC, state.activeTab)
        assertTrue(state.activePlaylistId > 0L)
        assertEquals(listOf("01 Intro", "02 Drop"), state.playlist.map { it.title })
    }

    @Test
    fun `recreating MainViewModel with SavedStateHandle restores Music tab in MAIN`() {
        val handle = SavedStateHandle()
        val vm1 = MainViewModel(app, handle)
        vm1.skipSplash()
        vm1.enableDemoMode()
        vm1.saveOnboardingAndEnterMain()
        awaitCondition {
            val d = vm1.uiState.value.destination
            d == AppDestination.INTRO || d == AppDestination.MAIN
        }
        vm1.finishIntro()
        awaitCondition { vm1.uiState.value.destination == AppDestination.MAIN }

        vm1.enterMusicSection()

        val vm2 = MainViewModel(app, handle)
        assertEquals(AppDestination.MAIN, vm2.uiState.value.destination)
        assertEquals(MainTab.MUSIC, vm2.uiState.value.activeTab)
        assertTrue(vm2.uiState.value.demoMode)
    }
}
