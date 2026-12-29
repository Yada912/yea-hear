package io.github.yada912.yeahear.core

import io.github.yada912.yeahear.core.playback.NavigationOutcome
import io.github.yada912.yeahear.core.playback.QueueEngine
import io.github.yada912.yeahear.core.playback.QueueSnapshot
import io.github.yada912.yeahear.core.playback.RepeatMode
import io.github.yada912.yeahear.core.playback.Track
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QueueEngineTest {
    private val tracks = (1..5).map { Track(id = "t$it", title = "Track $it", artist = "Artist $it") }

    @Test
    fun repeatOneAndAllBehaveCorrectly() {
        val engine = QueueEngine(Random(42))
        engine.setQueue(tracks, startIndex = 4)

        assertEquals(NavigationOutcome.EndOfQueue, engine.next(manual = false))

        engine.setRepeatMode(RepeatMode.ONE)
        assertEquals(NavigationOutcome.RestartCurrent, engine.next(manual = false))
        assertTrue(engine.next(manual = true) is NavigationOutcome.PlayTrack)
        assertEquals("t1", engine.state.currentTrack?.id)

        engine.setRepeatMode(RepeatMode.ALL)
        assertEquals("t1", (engine.selectIndex(0) as NavigationOutcome.PlayTrack).track.id)
        val wrapped = engine.previous(positionMs = 500L)
        assertEquals("t5", (wrapped as NavigationOutcome.PlayTrack).track.id)
    }

    @Test
    fun previousRestartsCurrentTrackPastThreeSeconds() {
        val engine = QueueEngine(Random(1))
        engine.setQueue(tracks, startIndex = 2)
        assertEquals(NavigationOutcome.RestartCurrent, engine.previous(positionMs = 3_500L))
        assertEquals("t2", (engine.previous(positionMs = 1_200L) as NavigationOutcome.PlayTrack).track.id)
    }

    @Test
    fun shuffleKeepsCurrentTrackFirstAndRestoresOrder() {
        val engine = QueueEngine(Random(7))
        engine.setQueue(tracks, startIndex = 2)
        val currentId = engine.state.currentTrack?.id

        engine.toggleShuffle()
        assertTrue(engine.state.shuffle)
        assertEquals(0, engine.state.currentIndex)
        assertEquals(currentId, engine.state.items.first().id)
        assertEquals(tracks.size, engine.state.items.size)

        engine.toggleShuffle()
        assertEquals(tracks.map { it.id }, engine.state.items.map { it.id })
        assertEquals(currentId, engine.state.currentTrack?.id)
    }

    @Test
    fun moveAndRemoveKeepCurrentTrackPointerValid() {
        val engine = QueueEngine(Random(1))
        engine.setQueue(tracks, startIndex = 2) // t3
        engine.move(fromIndex = 2, toIndex = 0)
        assertEquals("t3", engine.state.currentTrack?.id)
        engine.removeAt(0)
        assertEquals(4, engine.state.items.size)
        assertEquals(0, engine.state.currentIndex)
    }

    @Test
    fun snapshotAndRestoreRoundTripAndClampIndex() {
        val engine = QueueEngine(Random(3))
        engine.setQueue(tracks, startIndex = 2)
        engine.setRepeatMode(RepeatMode.ALL)
        val snap = engine.snapshot(positionMs = 42_500L)
        val encoded = Json.encodeToString(snap)
        val decoded = Json.decodeFromString<QueueSnapshot>(encoded)

        val restored = QueueEngine(Random(3))
        restored.restore(decoded)
        assertEquals("t3", restored.state.currentTrack?.id)
        assertEquals(RepeatMode.ALL, restored.state.repeatMode)
        assertEquals(42_500L, decoded.positionMs)

        // Out-of-bounds index clamps safely to last item.
        val clamped = QueueEngine(Random(3))
        clamped.restore(decoded.copy(currentIndex = 99))
        assertEquals(tracks.lastIndex, clamped.state.currentIndex)
    }
}
