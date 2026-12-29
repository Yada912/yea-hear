package io.github.yada912.yeahear.core.playback

import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long = 0L,
    val artworkUrl: String? = null,
    val sourceUrl: String = "",
    val streamUrl: String? = null,
    val codec: String = "OPUS",
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 48_000,
    val expiresAtEpochSec: Long = 0L,
    val isLocalAsset: Boolean = false,
)

@Serializable
enum class RepeatMode {
    OFF,
    ALL,
    ONE;

    fun next(): RepeatMode = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

@Serializable
data class QueueSnapshot(
    val originalItems: List<Track> = emptyList(),
    val items: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val positionMs: Long = 0L,
)

data class QueueState(
    val originalItems: List<Track> = emptyList(),
    /** Active playback ordering (matches [originalItems] when shuffle is off). */
    val items: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val shuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
) {
    val currentTrack: Track? get() = items.getOrNull(currentIndex)
    val isEmpty: Boolean get() = items.isEmpty()
}

sealed interface NavigationOutcome {
    data class PlayTrack(val track: Track, val index: Int) : NavigationOutcome
    data object RestartCurrent : NavigationOutcome
    data object EndOfQueue : NavigationOutcome
}

/** Pure-Kotlin queue & transport logic (loop, repeat-one, reversible shuffle, queue editing). */
class QueueEngine(private val random: Random = Random.Default) {
    var state: QueueState = QueueState()
        private set

    fun setQueue(tracks: List<Track>, startIndex: Int = 0): QueueState {
        if (tracks.isEmpty()) {
            state = QueueState(shuffle = state.shuffle, repeatMode = state.repeatMode)
            return state
        }
        val clamped = startIndex.coerceIn(0, tracks.lastIndex)
        val ordered = if (state.shuffle) shuffledKeepingFirst(tracks, tracks[clamped]) else tracks
        val activeIdx = if (state.shuffle) 0 else clamped
        state = state.copy(originalItems = tracks, items = ordered, currentIndex = activeIdx)
        return state
    }

    fun enqueue(track: Track): QueueState {
        val nextOrig = state.originalItems + track
        val nextItems = state.items + track
        val nextIdx = if (state.currentIndex == -1) 0 else state.currentIndex
        state = state.copy(originalItems = nextOrig, items = nextItems, currentIndex = nextIdx)
        return state
    }

    fun playNext(track: Track): QueueState {
        if (state.items.isEmpty()) return setQueue(listOf(track), 0)
        val insertAt = (state.currentIndex + 1).coerceIn(0, state.items.size)
        val nextItems = state.items.toMutableList().apply { add(insertAt, track) }
        val nextOrig = state.originalItems.toMutableList().apply {
            val origPos = state.currentTrack?.let { cur -> indexOfFirst { it.id == cur.id } } ?: -1
            add((origPos + 1).coerceIn(0, size), track)
        }
        state = state.copy(originalItems = nextOrig, items = nextItems)
        return state
    }

    fun replaceTrackData(updated: Track): QueueState {
        state = state.copy(
            originalItems = state.originalItems.map { if (it.id == updated.id) updated else it },
            items = state.items.map { if (it.id == updated.id) updated else it },
        )
        return state
    }

    fun removeAt(index: Int): QueueState {
        if (index !in state.items.indices) return state
        val removed = state.items[index]
        val nextItems = state.items.toMutableList().apply { removeAt(index) }
        val nextOrig = state.originalItems.toMutableList().apply {
            val oi = indexOfFirst { it.id == removed.id }
            if (oi >= 0) removeAt(oi)
        }
        val nextIdx = when {
            nextItems.isEmpty() -> -1
            index < state.currentIndex -> state.currentIndex - 1
            index == state.currentIndex -> state.currentIndex.coerceAtMost(nextItems.lastIndex)
            else -> state.currentIndex
        }
        state = state.copy(originalItems = nextOrig, items = nextItems, currentIndex = nextIdx)
        return state
    }

    fun move(fromIndex: Int, toIndex: Int): QueueState {
        if (fromIndex !in state.items.indices || toIndex !in state.items.indices || fromIndex == toIndex) return state
        val nextItems = state.items.toMutableList()
        val item = nextItems.removeAt(fromIndex)
        nextItems.add(toIndex, item)
        val nextIdx = when (state.currentIndex) {
            fromIndex -> toIndex
            in (fromIndex + 1)..toIndex -> state.currentIndex - 1
            in toIndex until fromIndex -> state.currentIndex + 1
            else -> state.currentIndex
        }
        state = state.copy(
            items = nextItems,
            originalItems = if (state.shuffle) state.originalItems else nextItems,
            currentIndex = nextIdx,
        )
        return state
    }

    fun clear(): QueueState {
        state = QueueState(shuffle = state.shuffle, repeatMode = state.repeatMode)
        return state
    }

    fun selectIndex(index: Int): NavigationOutcome {
        val track = state.items.getOrNull(index) ?: return NavigationOutcome.EndOfQueue
        state = state.copy(currentIndex = index)
        return NavigationOutcome.PlayTrack(track, index)
    }

    fun next(manual: Boolean): NavigationOutcome {
        val list = state.items
        if (list.isEmpty()) return NavigationOutcome.EndOfQueue
        if (!manual && state.repeatMode == RepeatMode.ONE) {
            return NavigationOutcome.RestartCurrent
        }
        val nextIdx = state.currentIndex + 1
        return when {
            nextIdx in list.indices -> {
                state = state.copy(currentIndex = nextIdx)
                NavigationOutcome.PlayTrack(list[nextIdx], nextIdx)
            }
            state.repeatMode == RepeatMode.ALL || (manual && state.repeatMode == RepeatMode.ONE && list.size > 1) -> {
                state = state.copy(currentIndex = 0)
                NavigationOutcome.PlayTrack(list[0], 0)
            }
            else -> NavigationOutcome.EndOfQueue
        }
    }

    fun previous(positionMs: Long): NavigationOutcome {
        val list = state.items
        if (list.isEmpty()) return NavigationOutcome.EndOfQueue
        if (positionMs > RESTART_THRESHOLD_MS) return NavigationOutcome.RestartCurrent
        val prevIdx = state.currentIndex - 1
        return when {
            prevIdx in list.indices -> {
                state = state.copy(currentIndex = prevIdx)
                NavigationOutcome.PlayTrack(list[prevIdx], prevIdx)
            }
            state.repeatMode == RepeatMode.ALL -> {
                val last = list.lastIndex
                state = state.copy(currentIndex = last)
                NavigationOutcome.PlayTrack(list[last], last)
            }
            else -> NavigationOutcome.RestartCurrent
        }
    }

    fun toggleShuffle(): QueueState {
        val enable = !state.shuffle
        if (state.items.isEmpty()) {
            state = state.copy(shuffle = enable)
            return state
        }
        val current = state.currentTrack
        return if (enable) {
            val shuffled = if (current != null) shuffledKeepingFirst(state.originalItems, current) else state.originalItems.shuffled(random)
            state = state.copy(shuffle = true, items = shuffled, currentIndex = if (shuffled.isEmpty()) -1 else 0)
            state
        } else {
            val restoredIdx = if (current != null) state.originalItems.indexOfFirst { it.id == current.id }.coerceAtLeast(0) else 0
            state = state.copy(shuffle = false, items = state.originalItems, currentIndex = restoredIdx)
            state
        }
    }

    fun setRepeatMode(mode: RepeatMode): QueueState {
        state = state.copy(repeatMode = mode)
        return state
    }

    fun cycleRepeat(): QueueState = setRepeatMode(state.repeatMode.next())

    fun snapshot(positionMs: Long = 0L): QueueSnapshot = QueueSnapshot(
        originalItems = state.originalItems,
        items = state.items,
        currentIndex = state.currentIndex,
        shuffle = state.shuffle,
        repeatMode = state.repeatMode,
        positionMs = positionMs.coerceAtLeast(0L),
    )

    fun restore(snapshot: QueueSnapshot): QueueState {
        if (snapshot.items.isEmpty()) {
            state = QueueState(shuffle = snapshot.shuffle, repeatMode = snapshot.repeatMode)
            return state
        }
        val orig = snapshot.originalItems.ifEmpty { snapshot.items }
        val idx = snapshot.currentIndex.coerceIn(0, snapshot.items.lastIndex)
        state = QueueState(
            originalItems = orig,
            items = snapshot.items,
            currentIndex = idx,
            shuffle = snapshot.shuffle,
            repeatMode = snapshot.repeatMode,
        )
        return state
    }

    private fun shuffledKeepingFirst(source: List<Track>, first: Track): List<Track> {
        val rest = source.toMutableList()
        val idx = rest.indexOfFirst { it.id == first.id }
        if (idx >= 0) rest.removeAt(idx)
        rest.shuffle(random)
        return listOf(first) + rest
    }

    companion object {
        const val RESTART_THRESHOLD_MS = 3_000L
    }
}
