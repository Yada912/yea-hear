package io.github.yada912.yeahear.engine

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.media.MediaCodecList
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import io.github.yada912.yeahear.core.audio.EqChannel
import io.github.yada912.yeahear.core.audio.StereoEqChain
import io.github.yada912.yeahear.core.audio.StereoEqProfile
import io.github.yada912.yeahear.core.config.ConfigValidation
import io.github.yada912.yeahear.core.config.PlayerConfig
import io.github.yada912.yeahear.core.config.PlayerConfigCodec
import io.github.yada912.yeahear.core.device.AudioOutputDescriptor
import io.github.yada912.yeahear.core.device.DeviceAudioProfile
import io.github.yada912.yeahear.core.device.OutputProfileManager
import io.github.yada912.yeahear.core.device.OutputProfileStoreData
import io.github.yada912.yeahear.core.lyrics.LyricsDocument
import io.github.yada912.yeahear.core.playback.NavigationOutcome
import io.github.yada912.yeahear.core.playback.QueueEngine
import io.github.yada912.yeahear.core.playback.QueueSnapshot
import io.github.yada912.yeahear.core.playback.QueueState
import io.github.yada912.yeahear.core.playback.RepeatMode
import io.github.yada912.yeahear.core.playback.Track
import io.github.yada912.yeahear.core.sync.DriftAction
import io.github.yada912.yeahear.core.sync.SyncRole
import io.github.yada912.yeahear.core.youtube.InnerTubeModels
import io.github.yada912.yeahear.core.youtube.LikeStatus
import io.github.yada912.yeahear.core.youtube.SearchResultItem
import io.github.yada912.yeahear.core.youtube.YtBrowsePage
import io.github.yada912.yeahear.core.youtube.YtChip
import io.github.yada912.yeahear.core.youtube.YtItemKind
import io.github.yada912.yeahear.core.youtube.YtMusicAccount
import io.github.yada912.yeahear.core.youtube.YtMusicAuth
import io.github.yada912.yeahear.core.youtube.YtMusicBrowse
import io.github.yada912.yeahear.core.youtube.YtMusicItem
import io.github.yada912.yeahear.core.youtube.YtUserPlaylist
import io.github.yada912.yeahear.core.youtube.YtWatchNext
import io.github.yada912.yeahear.engine.artwork.ArtworkLoader
import io.github.yada912.yeahear.engine.audio.TestToneGenerator
import io.github.yada912.yeahear.engine.device.AudioOutputMonitor
import io.github.yada912.yeahear.engine.device.OutputRouteState
import io.github.yada912.yeahear.engine.lyrics.LyricsClient
import io.github.yada912.yeahear.engine.playback.PlaybackEngineHolder
import io.github.yada912.yeahear.engine.playback.YeaHearPlaybackService
import io.github.yada912.yeahear.engine.store.AtomicJsonStore
import io.github.yada912.yeahear.engine.sync.SyncCommandListener
import io.github.yada912.yeahear.engine.sync.SyncEngine
import io.github.yada912.yeahear.engine.sync.SyncState
import io.github.yada912.yeahear.engine.youtube.InnerTubeClient
import io.github.yada912.yeahear.engine.youtube.YtMusicClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import java.io.File

data class PlaybackUiState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val volume01: Float = 1f,
    val currentTrack: Track? = null,
    val message: String? = null,
)

/**
 * Single facade entry point for the :app UI module (mirrors DeCamSystem in de-cam).
 * Coordinates config, per-device EQ profiles, audio routing, queue, YouTube InnerTube resolution,
 * LAN multi-device sync, and background Media3 playback.
 */
@UnstableApi
class YeaHearSystem(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val configStore = AtomicJsonStore(File(appContext.filesDir, "ui_config.json"))
    private val profileStoreFile = AtomicJsonStore(File(appContext.filesDir, "device_profiles.json"))
    private val queueStoreFile = AtomicJsonStore(File(appContext.filesDir, "queue_state.json"))
    private val accountStoreFile = AtomicJsonStore(File(appContext.filesDir, "ytm_account.json"))
    private val profileJson = Json { ignoreUnknownKeys = true; prettyPrint = true; encodeDefaults = true }

    val artworkLoader = ArtworkLoader()
    private val ytMusicClient = YtMusicClient()
    private val lyricsClient = LyricsClient()

    private val _account = MutableStateFlow(loadAccount())
    val account: StateFlow<YtMusicAccount?> = _account.asStateFlow()

    private val _homePage = MutableStateFlow<YtBrowsePage?>(null)
    val homePage: StateFlow<YtBrowsePage?> = _homePage.asStateFlow()

    private val _explorePage = MutableStateFlow<YtBrowsePage?>(null)
    val explorePage: StateFlow<YtBrowsePage?> = _explorePage.asStateFlow()

    private val _libraryPage = MutableStateFlow<YtBrowsePage?>(null)
    val libraryPage: StateFlow<YtBrowsePage?> = _libraryPage.asStateFlow()

    private val _detailPage = MutableStateFlow<YtBrowsePage?>(null)
    val detailPage: StateFlow<YtBrowsePage?> = _detailPage.asStateFlow()

    private val _browseLoading = MutableStateFlow(false)
    val browseLoading: StateFlow<Boolean> = _browseLoading.asStateFlow()

    private val _watchNext = MutableStateFlow<YtWatchNext?>(null)
    val watchNext: StateFlow<YtWatchNext?> = _watchNext.asStateFlow()

    private val _relatedPage = MutableStateFlow<YtBrowsePage?>(null)
    val relatedPage: StateFlow<YtBrowsePage?> = _relatedPage.asStateFlow()

    private val _lyrics = MutableStateFlow<LyricsDocument?>(null)
    val lyrics: StateFlow<LyricsDocument?> = _lyrics.asStateFlow()

    private val _lyricsLoading = MutableStateFlow(false)
    val lyricsLoading: StateFlow<Boolean> = _lyricsLoading.asStateFlow()

    private val _userPlaylists = MutableStateFlow<List<YtUserPlaylist>>(emptyList())
    val userPlaylists: StateFlow<List<YtUserPlaylist>> = _userPlaylists.asStateFlow()

    private val _currentLikeStatus = MutableStateFlow(LikeStatus.INDIFFERENT)
    val currentLikeStatus: StateFlow<LikeStatus> = _currentLikeStatus.asStateFlow()

    private var activePlaylistId: String? = null

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<PlayerConfig> = _config.asStateFlow()

    private val _profileStore = MutableStateFlow(loadProfileStore())
    val profileStore: StateFlow<OutputProfileStoreData> = _profileStore.asStateFlow()

    private val outputMonitor = AudioOutputMonitor(appContext)
    val outputs: StateFlow<OutputRouteState> = outputMonitor.state

    private val _activeProfile = MutableStateFlow(DeviceAudioProfile(
        deviceKey = outputMonitor.state.value.active.key,
        displayName = outputMonitor.state.value.active.displayName,
        kind = outputMonitor.state.value.active.kind,
    ))
    val activeProfile: StateFlow<DeviceAudioProfile> = _activeProfile.asStateFlow()

    private val _spectrum = MutableStateFlow<FloatArray?>(null)
    val spectrum: StateFlow<FloatArray?> = _spectrum.asStateFlow()

    private val queueEngine = QueueEngine()
    private val _queue = MutableStateFlow(queueEngine.state)
    val queue: StateFlow<QueueState> = _queue.asStateFlow()

    private val _playback = MutableStateFlow(PlaybackUiState())
    val playback: StateFlow<PlaybackUiState> = _playback.asStateFlow()

    private val _searchResults = MutableStateFlow<List<SearchResultItem>>(emptyList())
    val searchResults: StateFlow<List<SearchResultItem>> = _searchResults.asStateFlow()

    private val _searchLoading = MutableStateFlow(false)
    val searchLoading: StateFlow<Boolean> = _searchLoading.asStateFlow()

    private val innerTube = InnerTubeClient()

    private val syncEngine = SyncEngine(
        context = appContext,
        listener = object : SyncCommandListener {
            override fun onRemotePlayAtEpoch(track: Track, positionMs: Long, localTargetTimeMs: Long) {
                scope.launch {
                    val waitMs = (localTargetTimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                    queueEngine.setQueue(listOf(track), 0)
                    _queue.value = queueEngine.state
                    startResolvedPlayback(track, positionMs, autoPlay = waitMs == 0L)
                    if (waitMs > 0L) {
                        delay(waitMs)
                        PlaybackEngineHolder.player?.play()
                    }
                }
            }

            override fun onRemotePause(positionMs: Long) {
                scope.launch {
                    PlaybackEngineHolder.player?.let { p ->
                        p.pause()
                        p.seekTo(positionMs)
                    }
                }
            }

            override fun onRemoteSeek(positionMs: Long, localTargetTimeMs: Long) {
                scope.launch {
                    val waitMs = (localTargetTimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                    PlaybackEngineHolder.player?.seekTo(positionMs)
                    if (waitMs > 0L) delay(waitMs)
                }
            }

            override fun onRemoteVolume(volume01: Float) {
                scope.launch { setVolume(volume01) }
            }

            override fun onRemoteEq(eq: StereoEqProfile) {
                scope.launch { applyEqProfile(eq) }
            }

            override fun onRemoteBalance(balanceDb: Float) {
                scope.launch { setBalanceDb(balanceDb) }
            }

            override fun onDriftAction(action: DriftAction, driftMs: Double) {
                scope.launch {
                    val p = PlaybackEngineHolder.player ?: return@launch
                    when (action) {
                        DriftAction.Hold -> if (p.playbackParameters.speed != 1f) {
                            p.playbackParameters = PlaybackParameters.DEFAULT
                        }
                        is DriftAction.AdjustSpeed -> p.playbackParameters = PlaybackParameters(action.speed)
                        is DriftAction.HardSeek -> p.seekTo(action.targetPosMs)
                    }
                }
            }

            override fun queryPlaybackSnapshot(): Pair<Long, Boolean> {
                val p = PlaybackEngineHolder.player
                return (p?.currentPosition ?: 0L) to (p?.isPlaying ?: false)
            }

            override fun queryDeviceStatus(): Triple<String, Float, Pair<Float, String>> {
                val outName = outputMonitor.state.value.active.displayName
                val vol = _playback.value.volume01
                val eq = _activeProfile.value.eq
                return Triple(outName, vol, eq.balanceDb to eq.presetName)
            }
        },
    )
    val sync: StateFlow<SyncState> = syncEngine.state

    private var lastOutputKey: String? = null
    private var retryingStreamRefresh = false

    private val _serviceActive = MutableStateFlow(false)
    val serviceActive: StateFlow<Boolean> = _serviceActive.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var uiForegroundCount = 0

    init {
        restoreQueueSnapshot()
        outputMonitor.start()
        observeOutputChanges()
        wirePlayerCallbacks()
        startProgressLoop()
        if (queueEngine.state.items.isNotEmpty()) {
            ensureServiceStarted()
        }
    }

    private fun observeOutputChanges() {
        scope.launch {
            outputMonitor.state.collect { route ->
                val active = route.active
                val changed = lastOutputKey != null && lastOutputKey != active.key
                lastOutputKey = active.key
                val (updatedStore, profile) = OutputProfileManager.ensureProfile(_profileStore.value, active)
                if (updatedStore !== _profileStore.value) {
                    _profileStore.value = updatedStore
                    saveProfileStore(updatedStore)
                }
                _activeProfile.value = profile
                if (_config.value.behavior.autoRecallDeviceEq) {
                    PlaybackEngineHolder.eqProcessor.updateProfile(profile.eq)
                    if (changed) {
                        showMessage("EQ recalled for ${active.displayName} (${profile.activeSlot})")
                    }
                }
            }
        }
    }

    private fun wirePlayerCallbacks() {
        PlaybackEngineHolder.onTrackEnded = {
            scope.launch {
                when (val outcome = queueEngine.next(manual = false)) {
                    is NavigationOutcome.PlayTrack -> playTrack(outcome.track)
                    NavigationOutcome.RestartCurrent -> {
                        PlaybackEngineHolder.player?.seekTo(0L)
                        PlaybackEngineHolder.player?.play()
                    }
                    NavigationOutcome.EndOfQueue -> _playback.update { it.copy(isPlaying = false) }
                }
                _queue.value = queueEngine.state
            }
        }

        PlaybackEngineHolder.onPlaybackError = { error ->
            scope.launch {
                val track = _playback.value.currentTrack
                if (track != null && !track.isLocalAsset && !retryingStreamRefresh &&
                    error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS
                ) {
                    retryingStreamRefresh = true
                    showMessage("Refreshing expired stream URL...")
                    refreshTrackStream(track, resumeAtMs = _playback.value.positionMs)
                } else {
                    retryingStreamRefresh = false
                    showMessage("Playback error: ${error.errorCodeName}")
                }
            }
        }

        PlaybackEngineHolder.onIsPlayingChanged = { playing ->
            _playback.update { it.copy(isPlaying = playing) }
            if (!playing) saveQueueSnapshot()
        }

        PlaybackEngineHolder.onSkipNext = {
            scope.launch { skipNext() }
        }

        PlaybackEngineHolder.onSkipPrevious = {
            scope.launch { skipPrevious() }
        }

        PlaybackEngineHolder.hasQueueItems = {
            queueEngine.state.items.isNotEmpty()
        }

        PlaybackEngineHolder.backgroundPlaybackEnabled = {
            _config.value.behavior.backgroundPlayback
        }

        PlaybackEngineHolder.pauseOnUnplugEnabled = {
            _config.value.behavior.pauseOnUnplug
        }

        PlaybackEngineHolder.onSessionServiceStateChanged = { active ->
            _serviceActive.value = active
        }
    }

    fun onUiForegroundChanged(visible: Boolean) {
        uiForegroundCount = (uiForegroundCount + if (visible) 1 else -1).coerceAtLeast(0)
    }

    private fun startProgressLoop() {
        scope.launch {
            while (isActive) {
                val p = PlaybackEngineHolder.player
                val isPlaying = p?.isPlaying == true
                if (p != null) {
                    val pos = p.currentPosition.coerceAtLeast(0L)
                    val dur = p.duration.takeIf { it > 0L } ?: _playback.value.currentTrack?.durationMs ?: 0L
                    _playback.update {
                        it.copy(
                            isPlaying = isPlaying,
                            isBuffering = p.playbackState == androidx.media3.common.Player.STATE_BUFFERING,
                            positionMs = pos,
                            durationMs = dur,
                        )
                    }
                    // Proactive silent YouTube stream URL refresh 5 minutes before expiry.
                    val track = _playback.value.currentTrack
                    if (track != null && !track.isLocalAsset && !retryingStreamRefresh &&
                        InnerTubeModels.needsStreamRefresh(track.expiresAtEpochSec, System.currentTimeMillis() / 1000L)
                    ) {
                        retryingStreamRefresh = true
                        refreshTrackStream(track, resumeAtMs = pos)
                    }
                }
                // Adaptive cadence: 250 ms while UI visible for smooth lyrics/scrubber,
                // 5 s while minimized/screen-off to minimize CPU wakeups while tracking URL expiry.
                val cadenceMs = when {
                    isPlaying && uiForegroundCount > 0 -> 250L
                    isPlaying -> 5_000L
                    else -> 1_500L
                }
                delay(cadenceMs)
            }
        }
    }

    /**
     * Binds [YeaHearPlaybackService] via Media3 [MediaController] so Android registers the
     * [androidx.media3.session.MediaSession] and promotes to a foreground `mediaPlayback` service
     * automatically as soon as playback starts (avoiding ForegroundServiceDidNotStartInTimeException).
     */
    fun ensureServiceStarted() {
        if (mediaController != null || controllerFuture != null) return
        val token = SessionToken(appContext, ComponentName(appContext, YeaHearPlaybackService::class.java))
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    mediaController = future.get()
                    _serviceActive.value = true
                }.onFailure {
                    controllerFuture = null
                }
            },
            appContext.mainExecutor,
        )
    }

    fun setSpectrumEnabled(enabled: Boolean) {
        val allowed = enabled && _config.value.behavior.enableSpectrumWhenEqOpen
        if (allowed) {
            PlaybackEngineHolder.eqProcessor.setSpectrumListener { bars -> _spectrum.value = bars }
        } else {
            PlaybackEngineHolder.eqProcessor.setSpectrumListener(null)
            _spectrum.value = null
        }
    }

    // --- Transport & Queue ---

    fun togglePlayPause() {
        val p = PlaybackEngineHolder.player
        if (p == null) {
            queueEngine.state.currentTrack?.let { playTrack(it, startPositionMs = _playback.value.positionMs) }
            return
        }
        if (p.isPlaying) {
            p.pause()
            saveQueueSnapshot()
            if (syncEngine.state.value.role == SyncRole.HOST) {
                syncEngine.broadcastPause(p.currentPosition)
            }
        } else {
            ensureServiceStarted()
            p.play()
            if (syncEngine.state.value.role == SyncRole.HOST) {
                _playback.value.currentTrack?.let { track ->
                    syncEngine.broadcastPlayAtEpoch(track, p.currentPosition)
                }
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceAtLeast(0L)
        PlaybackEngineHolder.player?.seekTo(clamped)
        _playback.update { it.copy(positionMs = clamped) }
        if (syncEngine.state.value.role == SyncRole.HOST) {
            syncEngine.broadcastSeek(clamped)
        }
    }

    fun setVolume(volume01: Float) {
        val v = volume01.coerceIn(0f, 1f)
        PlaybackEngineHolder.player?.volume = v
        _playback.update { it.copy(volume01 = v) }
    }

    fun skipNext() {
        when (val outcome = queueEngine.next(manual = true)) {
            is NavigationOutcome.PlayTrack -> playTrack(outcome.track)
            NavigationOutcome.RestartCurrent -> seekTo(0L)
            NavigationOutcome.EndOfQueue -> showMessage("End of queue")
        }
        _queue.value = queueEngine.state
    }

    fun skipPrevious() {
        val pos = PlaybackEngineHolder.player?.currentPosition ?: _playback.value.positionMs
        when (val outcome = queueEngine.previous(pos)) {
            is NavigationOutcome.PlayTrack -> playTrack(outcome.track)
            NavigationOutcome.RestartCurrent -> seekTo(0L)
            NavigationOutcome.EndOfQueue -> Unit
        }
        _queue.value = queueEngine.state
    }

    fun toggleShuffle() {
        _queue.value = queueEngine.toggleShuffle()
        saveQueueSnapshot()
    }

    fun cycleRepeat() {
        _queue.value = queueEngine.cycleRepeat()
        saveQueueSnapshot()
    }

    fun setRepeatMode(mode: RepeatMode) {
        _queue.value = queueEngine.setRepeatMode(mode)
        saveQueueSnapshot()
    }

    fun selectQueueIndex(index: Int) {
        val outcome = queueEngine.selectIndex(index)
        _queue.value = queueEngine.state
        saveQueueSnapshot()
        if (outcome is NavigationOutcome.PlayTrack) playTrack(outcome.track)
    }

    fun moveQueueItem(from: Int, to: Int) {
        _queue.value = queueEngine.move(from, to)
        saveQueueSnapshot()
    }

    fun removeQueueItem(index: Int) {
        _queue.value = queueEngine.removeAt(index)
        saveQueueSnapshot()
    }

    fun clearQueue() {
        _queue.value = queueEngine.clear()
        saveQueueSnapshot()
    }

    fun addLocalAudioTracks(tracks: List<Track>, playFirst: Boolean = true) {
        if (tracks.isEmpty()) return
        if (playFirst) {
            val merged = tracks + queueEngine.state.items.filterNot { existing -> tracks.any { it.id == existing.id } }
            _queue.value = queueEngine.setQueue(merged, 0)
            saveQueueSnapshot()
            playTrack(tracks.first())
        } else {
            tracks.forEach { queueEngine.enqueue(it) }
            _queue.value = queueEngine.state
            saveQueueSnapshot()
            showMessage("Added ${tracks.size} local file(s)")
        }
    }

    fun playOfflineTestTone() {
        scope.launch(Dispatchers.IO) {
            val wav = TestToneGenerator.ensureStereoTestWav(appContext)
            val track = Track(
                id = "local:stereo-test",
                title = "Stereo Reference Chord",
                artist = "Offline Test Signal (L/R)",
                durationMs = 16_000L,
                sourceUrl = Uri.fromFile(wav).toString(),
                streamUrl = Uri.fromFile(wav).toString(),
                codec = "PCM",
                bitrateKbps = 1536,
                sampleRateHz = 48_000,
                isLocalAsset = true,
            )
            launch(Dispatchers.Main.immediate) {
                _queue.value = queueEngine.setQueue(listOf(track), 0)
                playTrack(track)
            }
        }
    }

    fun searchYouTube(queryOrUrl: String) {
        val directId = InnerTubeModels.extractVideoId(queryOrUrl)
        if (directId != null) {
            playYouTubeVideo(directId)
            return
        }
        scope.launch {
            _searchLoading.value = true
            val result = innerTube.search(queryOrUrl)
            _searchLoading.value = false
            result.fold(
                onSuccess = { items ->
                    _searchResults.value = items
                    if (items.isEmpty()) showMessage("No results found")
                },
                onFailure = { err -> showMessage("Search failed: ${err.message}") },
            )
        }
    }

    fun playYouTubeItem(item: SearchResultItem) {
        val track = item.toTrack()
        _queue.value = queueEngine.setQueue(listOf(track) + queueEngine.state.items.filterNot { it.id == track.id }, 0)
        saveQueueSnapshot()
        playTrack(track)
    }

    fun enqueueYouTubeItem(item: SearchResultItem, playNext: Boolean = false) {
        val track = item.toTrack()
        _queue.value = if (playNext) queueEngine.playNext(track) else queueEngine.enqueue(track)
        saveQueueSnapshot()
        showMessage(if (playNext) "Playing next: ${item.title}" else "Queued: ${item.title}")
    }

    private fun playYouTubeVideo(videoId: String) {
        val placeholder = Track(id = videoId, title = "Loading $videoId...", artist = "YouTube", sourceUrl = "https://youtu.be/$videoId")
        _queue.value = queueEngine.setQueue(listOf(placeholder), 0)
        saveQueueSnapshot()
        playTrack(placeholder)
    }

    fun playTrack(track: Track, startPositionMs: Long = 0L) {
        ensureServiceStarted()
        retryingStreamRefresh = false
        _playback.update { it.copy(currentTrack = track, durationMs = track.durationMs, isBuffering = true) }

        if (track.isLocalAsset && !track.streamUrl.isNullOrBlank()) {
            startResolvedPlayback(track, startPositionMs, autoPlay = true)
            return
        }

        val nowSec = System.currentTimeMillis() / 1000L
        if (!track.streamUrl.isNullOrBlank() && !InnerTubeModels.needsStreamRefresh(track.expiresAtEpochSec, nowSec)) {
            startResolvedPlayback(track, startPositionMs, autoPlay = true)
            return
        }

        scope.launch {
            val resolved = innerTube.resolveAudioStream(
                videoId = track.id,
                preferredCodec = _config.value.behavior.preferredCodec,
                cookie = _account.value?.cookie,
            )
            resolved.fold(
                onSuccess = { stream ->
                    val updated = track.copy(
                        title = stream.title.ifBlank { track.title },
                        artist = stream.artist.ifBlank { track.artist },
                        durationMs = if (stream.durationMs > 0L) stream.durationMs else track.durationMs,
                        artworkUrl = stream.artworkUrl ?: track.artworkUrl,
                        streamUrl = stream.streamUrl,
                        codec = stream.codec,
                        bitrateKbps = stream.bitrateKbps,
                        sampleRateHz = stream.sampleRateHz,
                        expiresAtEpochSec = stream.expiresAtEpochSec,
                    )
                    _queue.value = queueEngine.replaceTrackData(updated)
                    saveQueueSnapshot()
                    startResolvedPlayback(updated, startPositionMs, autoPlay = true)
                },
                onFailure = { err ->
                    _playback.update { it.copy(isBuffering = false) }
                    showMessage("Stream error: ${err.message}")
                },
            )
        }
    }

    private fun refreshTrackStream(track: Track, resumeAtMs: Long) {
        scope.launch {
            val resolved = innerTube.resolveAudioStream(
                videoId = track.id,
                preferredCodec = _config.value.behavior.preferredCodec,
                cookie = _account.value?.cookie,
            )
            retryingStreamRefresh = false
            resolved.onSuccess { stream ->
                val updated = track.copy(
                    streamUrl = stream.streamUrl,
                    codec = stream.codec,
                    bitrateKbps = stream.bitrateKbps,
                    sampleRateHz = stream.sampleRateHz,
                    expiresAtEpochSec = stream.expiresAtEpochSec,
                )
                _queue.value = queueEngine.replaceTrackData(updated)
                startResolvedPlayback(updated, resumeAtMs, autoPlay = true)
            }.onFailure { err ->
                showMessage("Stream refresh failed: ${err.message}")
            }
        }
    }

    private fun startResolvedPlayback(track: Track, startPositionMs: Long, autoPlay: Boolean) {
        val url = track.streamUrl ?: return
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .apply {
                track.artworkUrl?.takeIf { it.isNotBlank() }?.let { setArtworkUri(Uri.parse(it)) }
            }
            .build()
        val item = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(url)
            .setMediaMetadata(metadata)
            .build()

        _playback.update { it.copy(currentTrack = track, durationMs = track.durationMs) }
        if (!track.isLocalAsset) {
            fetchTrackContextAndLyrics(track)
        } else {
            _watchNext.value = null
            _relatedPage.value = null
            _currentLikeStatus.value = LikeStatus.INDIFFERENT
            _lyrics.value = null
        }
        if (syncEngine.state.value.role == SyncRole.HOST && autoPlay) {
            val targetEpoch = syncEngine.broadcastPlayAtEpoch(track, startPositionMs)
            val waitMs = (targetEpoch - syncEngine.hostNowEpochMs()).coerceAtLeast(0L)
            PlaybackEngineHolder.playMediaItem(appContext, item, startPositionMs, autoPlay = false)
            scope.launch {
                delay(waitMs)
                PlaybackEngineHolder.player?.play()
            }
        } else {
            PlaybackEngineHolder.playMediaItem(appContext, item, startPositionMs, autoPlay = autoPlay)
        }
    }

    // --- EQ & Per-Device Profiles ---

    fun applyEqProfile(eq: StereoEqProfile) {
        val activeOut = outputMonitor.state.value.active
        val normalized = eq.normalized()
        val updatedStore = OutputProfileManager.updateEq(_profileStore.value, activeOut, normalized)
        _profileStore.value = updatedStore
        _activeProfile.value = updatedStore.profiles.getValue(activeOut.key)
        PlaybackEngineHolder.eqProcessor.updateProfile(normalized)
        saveProfileStore(updatedStore)
    }

    fun setEqBand(channel: EqChannel, index: Int, gainDb: Float) {
        applyEqProfile(_activeProfile.value.eq.setBand(channel, index, gainDb))
    }

    fun setEqLinked(linked: Boolean) {
        applyEqProfile(_activeProfile.value.eq.withLinked(linked))
    }

    fun setBalanceDb(balanceDb: Float) {
        applyEqProfile(_activeProfile.value.eq.copy(balanceDb = balanceDb))
    }

    fun setPreampDb(preampDb: Float) {
        applyEqProfile(_activeProfile.value.eq.copy(preampDb = preampDb))
    }

    fun setLimiterEnabled(enabled: Boolean) {
        applyEqProfile(_activeProfile.value.eq.copy(limiterEnabled = enabled))
    }

    fun selectPreset(preset: StereoEqProfile) {
        val cur = _activeProfile.value.eq
        applyEqProfile(preset.copy(balanceDb = cur.balanceDb))
    }

    fun selectDeviceSlot(slotName: String) {
        val activeOut = outputMonitor.state.value.active
        val updatedStore = OutputProfileManager.selectSlot(_profileStore.value, activeOut, slotName)
        _profileStore.value = updatedStore
        val profile = updatedStore.profiles.getValue(activeOut.key)
        _activeProfile.value = profile
        PlaybackEngineHolder.eqProcessor.updateProfile(profile.eq)
        saveProfileStore(updatedStore)
    }

    fun deleteDeviceSlot(slotName: String) {
        val activeOut = outputMonitor.state.value.active
        val updatedStore = OutputProfileManager.deleteSlot(_profileStore.value, activeOut.key, slotName)
        _profileStore.value = updatedStore
        val profile = updatedStore.profiles[activeOut.key] ?: return
        _activeProfile.value = profile
        PlaybackEngineHolder.eqProcessor.updateProfile(profile.eq)
        saveProfileStore(updatedStore)
    }

    // --- Multi-Device Sync ---

    fun setSyncRole(role: SyncRole) {
        when (role) {
            SyncRole.OFF -> syncEngine.stopAll()
            SyncRole.HOST -> syncEngine.startHost()
            SyncRole.CLIENT -> syncEngine.startClientDiscovery()
        }
    }

    fun connectSyncHost(host: String, port: Int) = syncEngine.connectToHost(host, port)
    fun sendPeerVolume(peerId: String, volume01: Float) = syncEngine.sendPeerVolume(peerId, volume01)
    fun sendPeerBalance(peerId: String, balanceDb: Float) = syncEngine.sendPeerBalance(peerId, balanceDb)
    fun sendPeerEq(peerId: String, eq: StereoEqProfile) = syncEngine.sendPeerEq(peerId, eq)
    fun pushCurrentEqToAllPeers() = syncEngine.sendPeerEq("*", _activeProfile.value.eq)
    fun syncPlayCurrentNow() {
        val track = _playback.value.currentTrack ?: return
        syncEngine.broadcastPlayAtEpoch(track, _playback.value.positionMs)
    }

    // --- YouTube Music Account, Scenes, Interactions & Lyrics ---

    fun saveAccountSession(cookie: String, visitorData: String = "", authUser: String = "0") {
        if (!YtMusicAuth.isValidSession(cookie)) {
            showMessage("Sign-in cookie missing SAPISID")
            return
        }
        val initial = YtMusicAccount(
            cookie = cookie.trim(),
            visitorData = visitorData.trim(),
            authUser = authUser.trim().ifBlank { "0" },
        )
        _account.value = initial
        saveAccount(initial)
        scope.launch {
            ytMusicClient.fetchAccountProfile(initial).onSuccess { profile ->
                if (profile != null) {
                    val enriched = initial.copy(
                        accountName = profile.name,
                        accountHandle = profile.handle,
                        avatarUrl = profile.avatarUrl,
                    )
                    _account.value = enriched
                    saveAccount(enriched)
                    showMessage("Linked YouTube Music as ${profile.name}")
                } else {
                    showMessage("YouTube Music session saved")
                }
            }.onFailure {
                showMessage("Session saved (profile lookup failed)")
            }
            loadHome()
            refreshUserPlaylists()
        }
    }

    fun signOutAccount() {
        _account.value = null
        File(appContext.filesDir, "ytm_account.json").delete()
        _libraryPage.value = null
        _userPlaylists.value = emptyList()
        _currentLikeStatus.value = LikeStatus.INDIFFERENT
        showMessage("Signed out of YouTube Music")
    }

    fun loadHome(chip: YtChip? = null) {
        scope.launch {
            _browseLoading.value = true
            val res = ytMusicClient.browse(
                browseId = chip?.browseId ?: YtMusicBrowse.BROWSE_HOME,
                params = chip?.params,
                account = _account.value,
            )
            _browseLoading.value = false
            res.onSuccess { _homePage.value = it }
                .onFailure { showMessage("Home failed: ${it.message}") }
        }
    }

    fun loadExplore() {
        scope.launch {
            _browseLoading.value = true
            val res = ytMusicClient.browse(YtMusicBrowse.BROWSE_EXPLORE, account = _account.value)
            _browseLoading.value = false
            res.onSuccess { _explorePage.value = it }
                .onFailure { showMessage("Explore failed: ${it.message}") }
        }
    }

    fun loadLibrary(browseId: String = YtMusicBrowse.BROWSE_LIBRARY_PLAYLISTS) {
        val acc = _account.value
        if (acc == null) {
            _libraryPage.value = null
            return
        }
        scope.launch {
            _browseLoading.value = true
            val res = ytMusicClient.browse(browseId, account = acc)
            _browseLoading.value = false
            res.onSuccess { page ->
                _libraryPage.value = page
                if (browseId == YtMusicBrowse.BROWSE_LIBRARY_PLAYLISTS) {
                    _userPlaylists.value = YtMusicBrowse.parseUserPlaylists(page)
                }
            }.onFailure { showMessage("Library failed: ${it.message}") }
        }
    }

    fun openBrowseItem(item: YtMusicItem) {
        val vid = item.videoId
        if (!vid.isNullOrBlank() && (item.kind == YtItemKind.SONG || item.kind == YtItemKind.VIDEO || item.browseId == null)) {
            activePlaylistId = item.playlistId
            val track = item.toTrack()
            _queue.value = queueEngine.setQueue(listOf(track) + queueEngine.state.items.filterNot { it.id == track.id }, 0)
            saveQueueSnapshot()
            playTrack(track)
            return
        }
        val bId = item.browseId ?: item.playlistId?.let { "VL$it" } ?: return
        scope.launch {
            _browseLoading.value = true
            val res = ytMusicClient.browse(bId, account = _account.value)
            _browseLoading.value = false
            res.onSuccess { _detailPage.value = it }
                .onFailure { showMessage("Could not open ${item.title}: ${it.message}") }
        }
    }

    fun closeDetailPage() {
        _detailPage.value = null
    }

    fun playShelfTracks(
        items: List<YtMusicItem>,
        startIndex: Int = 0,
        playlistId: String? = null,
        shuffle: Boolean = false,
    ) {
        val playable = items.filter { !it.videoId.isNullOrBlank() }
        if (playable.isEmpty()) return
        activePlaylistId = playlistId ?: playable.firstOrNull()?.playlistId
        val tracks = playable.map { it.toTrack() }
        val idx = startIndex.coerceIn(0, tracks.lastIndex)
        if (shuffle && !queueEngine.state.shuffle) {
            queueEngine.toggleShuffle()
        }
        _queue.value = queueEngine.setQueue(tracks, idx)
        saveQueueSnapshot()
        queueEngine.state.currentTrack?.let { playTrack(it) }
    }

    fun enqueueYtItem(item: YtMusicItem, playNext: Boolean = false) {
        if (item.videoId.isNullOrBlank()) return
        val track = item.toTrack()
        _queue.value = if (playNext) queueEngine.playNext(track) else queueEngine.enqueue(track)
        saveQueueSnapshot()
        showMessage(if (playNext) "Playing next: ${item.title}" else "Queued: ${item.title}")
    }

    fun startRadioMix() {
        val track = _playback.value.currentTrack ?: return
        if (track.isLocalAsset) return
        val radioPlaylist = "RDAMVM${track.id}"
        activePlaylistId = radioPlaylist
        scope.launch {
            val res = ytMusicClient.watchNext(track.id, playlistId = radioPlaylist, account = _account.value)
            res.onSuccess { next ->
                _watchNext.value = next
                if (next.tracks.isNotEmpty()) {
                    val existingCurrent = track
                    val queueTracks = listOf(existingCurrent) + next.tracks.filterNot { it.videoId == track.id }.map { it.toTrack() }
                    _queue.value = queueEngine.setQueue(queueTracks, 0)
                    saveQueueSnapshot()
                    showMessage("Started ${next.playingFromTitle.ifBlank { "Radio Mix" }}")
                }
            }.onFailure { showMessage("Mix failed: ${it.message}") }
        }
    }

    fun applyAutomixChip(chip: YtChip) {
        val track = _playback.value.currentTrack ?: return
        if (track.isLocalAsset) return
        scope.launch {
            val res = ytMusicClient.watchNext(
                videoId = track.id,
                playlistId = _watchNext.value?.playlistId ?: activePlaylistId,
                params = chip.params,
                account = _account.value,
            )
            res.onSuccess { next ->
                _watchNext.value = next
                if (next.tracks.isNotEmpty()) {
                    val queueTracks = listOf(track) + next.tracks.filterNot { it.videoId == track.id }.map { it.toTrack() }
                    _queue.value = queueEngine.setQueue(queueTracks, 0)
                    saveQueueSnapshot()
                }
            }.onFailure { showMessage("Filter failed: ${it.message}") }
        }
    }

    fun loadRelatedTab() {
        val relId = _watchNext.value?.relatedBrowseId ?: return
        scope.launch {
            val res = ytMusicClient.browse(relId, account = _account.value)
            res.onSuccess { _relatedPage.value = it }
                .onFailure { showMessage("Related failed: ${it.message}") }
        }
    }

    fun toggleLike() {
        val acc = _account.value ?: run {
            showMessage("Sign in to YouTube Music to like tracks")
            return
        }
        val track = _playback.value.currentTrack ?: return
        if (track.isLocalAsset) return
        val next = if (_currentLikeStatus.value == LikeStatus.LIKE) LikeStatus.INDIFFERENT else LikeStatus.LIKE
        _currentLikeStatus.value = next
        scope.launch {
            ytMusicClient.setLikeStatus(track.id, next, acc)
                .onSuccess { showMessage(if (next == LikeStatus.LIKE) "Liked ${track.title}" else "Removed like") }
                .onFailure { err ->
                    _currentLikeStatus.value = LikeStatus.INDIFFERENT
                    showMessage("Like failed: ${err.message}")
                }
        }
    }

    fun toggleDislike() {
        val acc = _account.value ?: run {
            showMessage("Sign in to YouTube Music to rate tracks")
            return
        }
        val track = _playback.value.currentTrack ?: return
        if (track.isLocalAsset) return
        val next = if (_currentLikeStatus.value == LikeStatus.DISLIKE) LikeStatus.INDIFFERENT else LikeStatus.DISLIKE
        _currentLikeStatus.value = next
        scope.launch {
            ytMusicClient.setLikeStatus(track.id, next, acc)
                .onSuccess { showMessage(if (next == LikeStatus.DISLIKE) "Disliked ${track.title}" else "Removed dislike") }
                .onFailure { err ->
                    _currentLikeStatus.value = LikeStatus.INDIFFERENT
                    showMessage("Rating failed: ${err.message}")
                }
        }
    }

    fun refreshUserPlaylists() {
        val acc = _account.value ?: return
        scope.launch {
            ytMusicClient.browse(YtMusicBrowse.BROWSE_LIBRARY_PLAYLISTS, account = acc)
                .onSuccess { page -> _userPlaylists.value = YtMusicBrowse.parseUserPlaylists(page) }
        }
    }

    fun addTrackToPlaylist(playlistId: String, videoId: String) {
        val acc = _account.value ?: run {
            showMessage("Sign in to YouTube Music first")
            return
        }
        scope.launch {
            ytMusicClient.addToPlaylist(playlistId, listOf(videoId), acc)
                .onSuccess { showMessage("Added to playlist") }
                .onFailure { showMessage("Add failed: ${it.message}") }
        }
    }

    fun saveQueueAsPlaylist(title: String) {
        val acc = _account.value ?: run {
            showMessage("Sign in to YouTube Music first")
            return
        }
        val clean = title.trim()
        if (clean.isEmpty()) return
        val videoIds = queueEngine.state.items.filterNot { it.isLocalAsset }.map { it.id }
        if (videoIds.isEmpty()) {
            showMessage("No YouTube tracks in queue to save")
            return
        }
        scope.launch {
            ytMusicClient.createPlaylist(clean, videoIds, acc)
                .onSuccess {
                    showMessage("Saved playlist '$clean' (${videoIds.size} tracks)")
                    refreshUserPlaylists()
                }
                .onFailure { showMessage("Save playlist failed: ${it.message}") }
        }
    }

    private fun fetchTrackContextAndLyrics(track: Track) {
        _relatedPage.value = null
        _lyrics.value = null
        _lyricsLoading.value = true
        scope.launch {
            val nextRes = ytMusicClient.watchNext(track.id, playlistId = activePlaylistId, account = _account.value)
            val next = nextRes.getOrNull()
            if (_playback.value.currentTrack?.id == track.id && next != null) {
                _watchNext.value = next
                _currentLikeStatus.value = next.currentLikeStatus
            }
            val doc = lyricsClient.resolveLyrics(
                track = track,
                ytLyricsBrowseId = next?.lyricsBrowseId,
                account = _account.value,
                ytClient = ytMusicClient,
            )
            if (_playback.value.currentTrack?.id == track.id) {
                _lyrics.value = doc
                _lyricsLoading.value = false
            }
        }
    }

    // --- Config ---

    fun updateConfig(transform: (PlayerConfig) -> PlayerConfig) {
        val validation = PlayerConfigCodec.validate(transform(_config.value))
        validation.config?.let { saveConfig(it) }
    }

    fun applyConfigJson(raw: String): ConfigValidation =
        PlayerConfigCodec.decode(raw).also { it.config?.let(::saveConfig) }

    fun resetConfig() = saveConfig(PlayerConfig())
    fun configJson(): String = PlayerConfigCodec.encode(_config.value)

    fun showMessage(msg: String) {
        _playback.update { it.copy(message = msg) }
    }

    fun clearMessage() {
        _playback.update { it.copy(message = null) }
    }

    fun diagnosticsJson(): String {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val decoders = runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
                .filter { !it.isEncoder }
                .flatMap { info -> info.supportedTypes.filter { it.startsWith("audio/") }.map { "${info.name}:$it" } }
                .distinct()
                .take(24)
        }.getOrDefault(emptyList())
        val outputsText = outputMonitor.state.value.available.joinToString { "\"${it.key} (${it.displayName})\"" }
        val decodersText = decoders.joinToString { "\"$it\"" }
        return """
            {
              "app": "yea-hear 0.1",
              "manufacturer": "${Build.MANUFACTURER}",
              "model": "${Build.MODEL}",
              "sdk": ${Build.VERSION.SDK_INT},
              "abis": [${Build.SUPPORTED_ABIS.joinToString { "\"$it\"" }}],
              "totalRamMb": $totalRamMb,
              "eqBypassActive": ${StereoEqChain.isBypass(_activeProfile.value.eq)},
              "activeOutput": "${outputMonitor.state.value.active.key}",
              "outputs": [$outputsText],
              "syncRole": "${syncEngine.state.value.role}",
              "audioDecoders": [$decodersText]
            }
        """.trimIndent()
    }

    fun release() {
        saveQueueSnapshot()
        setSpectrumEnabled(false)
        outputMonitor.stop()
        syncEngine.release()
        artworkLoader.clear()
        lyricsClient.clear()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
    }

    private fun loadAccount(): YtMusicAccount? =
        accountStoreFile.read()?.let { raw ->
            runCatching { profileJson.decodeFromString<YtMusicAccount>(raw) }.getOrNull()
        }?.takeIf { YtMusicAuth.isValidSession(it.cookie) }

    private fun saveAccount(account: YtMusicAccount) {
        accountStoreFile.write(profileJson.encodeToString(account))
    }

    private fun restoreQueueSnapshot() {
        val raw = queueStoreFile.read() ?: return
        val snap = runCatching { profileJson.decodeFromString<QueueSnapshot>(raw) }.getOrNull() ?: return
        val restored = queueEngine.restore(snap)
        _queue.value = restored
        restored.currentTrack?.let { cur ->
            _playback.update {
                it.copy(
                    currentTrack = cur,
                    positionMs = snap.positionMs.coerceAtLeast(0L),
                    durationMs = cur.durationMs,
                )
            }
        }
    }

    private fun saveQueueSnapshot() {
        val pos = PlaybackEngineHolder.player?.currentPosition ?: _playback.value.positionMs
        queueStoreFile.write(profileJson.encodeToString(queueEngine.snapshot(pos)))
    }

    private fun loadConfig(): PlayerConfig =
        configStore.read()?.let { PlayerConfigCodec.decode(it).config } ?: PlayerConfig()

    private fun saveConfig(next: PlayerConfig) {
        _config.value = next
        PlaybackEngineHolder.applyBecomingNoisy(next.behavior.pauseOnUnplug)
        configStore.write(PlayerConfigCodec.encode(next))
    }

    private fun loadProfileStore(): OutputProfileStoreData =
        profileStoreFile.read()?.let { raw ->
            runCatching { profileJson.decodeFromString<OutputProfileStoreData>(raw) }.getOrNull()
        } ?: OutputProfileStoreData()

    private fun saveProfileStore(data: OutputProfileStoreData) {
        profileStoreFile.write(profileJson.encodeToString(data))
    }

    private fun SearchResultItem.toTrack() = Track(
        id = videoId,
        title = title,
        artist = artist,
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        sourceUrl = "https://youtu.be/$videoId",
    )

    private fun YtMusicItem.toTrack() = Track(
        id = videoId ?: id,
        title = title,
        artist = subtitle.ifBlank { "YouTube Music" },
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        sourceUrl = "https://music.youtube.com/watch?v=${videoId ?: id}",
    )
}
