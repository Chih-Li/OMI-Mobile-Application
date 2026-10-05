package com.example.omi.domain

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File

// Test not working now since user preference has been added. need to rejig
//added so that we can still test volume control model as exoplayer needs android file setup
class FakeTrackPlayback : TrackPlayback {
    override fun loadTracks(tracks: List<SoundTrack>) {}
    override fun updateVolume(trackId: String, volume: Float, isMuted: Boolean) {}
    override fun playAll() {}
    override fun pauseAll() {}
    override fun restartAll() {}
    override fun release() {}
}

class VolumeControlViewModelTest {
    private lateinit var viewModel: VolumeControlViewModel

    @Before
    fun setup() {
        viewModel = VolumeControlViewModel(Application(), FakeTrackPlayback())
        viewModel.loadTracks(
            listOf(
                SoundTrack("1", categoryScore = CategoryScore("Speech", 0.9f), audio = File("fake/speech.wav")),
                SoundTrack("2", categoryScore = CategoryScore("Dog Barking", 0.5f), audio = File("fake/dog.wav"))
            )
        )
    }

    @Test //Checking if Volume Changes on the right track
    fun setVolume_updatesCorrectTrack() {
        viewModel.setVolume("1", 0.4f)

        val updatedTrack = viewModel.tracks.first { it.id == "1" }
        assertEquals(0.4f, updatedTrack.volume)
    }

    @Test //Checking if nothing happens setting volume on nonexistent track
    fun setVolumeUnknownId() {
        val beforestate = viewModel.tracks.map{it.copy()}
        viewModel.setVolume("99", 0.4f)
        assertEquals(beforestate, viewModel.tracks)
    }

    @Test //make sure the boundry cases works
    fun setVolumeToBoundry(){
        viewModel.setVolume("1", 0f)
        assertEquals(0f, viewModel.tracks.first { it.id == "1" }.volume)

        viewModel.setVolume("1", 1f)
        assertEquals(1f, viewModel.tracks.first { it.id == "1" }.volume)
    }
    //The boundry for volume trusts the caller which is the slider which is set from 0 to 1 so
    //shouldn't be possible to go beyond boundry. Cant go over 1 as exoplayer only allows up to 1

    @Test // Should be able to be set past boundry maybe we set a hard limit in code to avoid
    // glitches in the slider code? but should be fine to be left without limit
    fun setVolumeToPastBoundry(){
        viewModel.setVolume("1", -5f)
        assertEquals(-5f, viewModel.tracks.first { it.id == "1" }.volume)

        viewModel.setVolume("1", 20f)
        assertEquals(20f, viewModel.tracks.first { it.id == "1" }.volume)
    }

    @Test //See if correct track is muted
    fun toggleMute_flipsIsMuted() {
        viewModel.toggleMute("2")
        assertEquals(true, viewModel.tracks.first { it.id == "2" }.isMuted)

        viewModel.toggleMute("2")
        assertEquals(false, viewModel.tracks.first { it.id == "2" }.isMuted)
    }

    @Test //Checking if nothing happens muting on nonexistent track
    fun toggleMuteUnknownId() {
        val beforeState = viewModel.tracks.map{it.copy()}
        viewModel.toggleMute("99")
        assertEquals(beforeState, viewModel.tracks)
    }

    @Test //checks if mute doesnt affect volume
    fun toggleMuteDoesntChangeVolume() {
        viewModel.setVolume("1", 0.9f)
        viewModel.toggleMute("1")

        assertEquals(0.9f, viewModel.tracks.first { it.id == "1" }.volume)
        assertTrue(viewModel.tracks.first { it.id == "1" }.isMuted)
    }

    @Test // if track is muted can volume still change
    fun setVolume_whileMuted_stillUpdatesVolumeAndStaysMuted() {
        viewModel.toggleMute("1")
        viewModel.setVolume("1", 0.7f)

        val track = viewModel.tracks.first { it.id == "1" }
        assertEquals(0.7f, track.volume)
        assertTrue(track.isMuted)
    }

    @Test //checks if loading a new track clears and works
    fun loadTracksClearsOldTracks() {
        viewModel.loadTracks(listOf(SoundTrack(id = "3", categoryScore = CategoryScore("Cat Meowing", 0.8f), audio = File("fake/cat.wav"))))
        assertEquals(1, viewModel.tracks.size)
        assertEquals("3", viewModel.tracks.first().id)
    }


}