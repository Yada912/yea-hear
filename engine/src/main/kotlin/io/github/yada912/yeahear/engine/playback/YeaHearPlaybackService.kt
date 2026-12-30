package io.github.yada912.yeahear.engine.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import io.github.yada912.yeahear.engine.audio.StereoEqAudioProcessor

/**
 * Shared in-process holder allowing [io.github.yada912.yeahear.engine.YeaHearSystem] and
 * [YeaHearPlaybackService] to share the exact [ExoPlayer] and [StereoEqAudioProcessor] instance
 * with zero Binder/IPC overhead.
 */
@UnstableApi
object PlaybackEngineHolder {
    const val EXTRA_OPEN_PLAYER = "io.github.yada912.yeahear.OPEN_PLAYER"

    val eqProcessor = StereoEqAudioProcessor()

    @Volatile
    var player: ExoPlayer? = null
        private set

    var onTrackEnded: (() -> Unit)? = null
    var onPlaybackError: ((PlaybackException) -> Unit)? = null
    var onIsPlayingChanged: ((Boolean) -> Unit)? = null
    var onSkipNext: (() -> Unit)? = null
    var onSkipPrevious: (() -> Unit)? = null
    var hasQueueItems: (() -> Boolean)? = null
    var backgroundPlaybackEnabled: () -> Boolean = { true }
    var pauseOnUnplugEnabled: () -> Boolean = { true }
    var onSessionServiceStateChanged: ((Boolean) -> Unit)? = null

    fun applyBecomingNoisy(enabled: Boolean) {
        player?.setHandleAudioBecomingNoisy(enabled)
    }

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                onTrackEnded?.invoke()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            onPlaybackError?.invoke(error)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            onIsPlayingChanged?.invoke(isPlaying)
        }
    }

    fun getOrCreatePlayer(context: Context): ExoPlayer {
        player?.let { return it }
        synchronized(this) {
            player?.let { return it }
            val appContext = context.applicationContext
            val renderersFactory = object : DefaultRenderersFactory(appContext) {
                override fun buildAudioSink(
                    context: Context,
                    enableFloatOutput: Boolean,
                    enableAudioTrackPlaybackParams: Boolean,
                ): AudioSink = DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(true)
                    .setEnableAudioOutputPlaybackParameters(enableAudioTrackPlaybackParams)
                    .setAudioProcessorChain(
                        DefaultAudioSink.DefaultAudioProcessorChain(eqProcessor),
                    )
                    .build()
            }
            val created = ExoPlayer.Builder(appContext, renderersFactory)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    true,
                )
                .setHandleAudioBecomingNoisy(pauseOnUnplugEnabled())
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build()
            created.addListener(playerListener)
            player = created
            return created
        }
    }

    fun playMediaItem(context: Context, item: MediaItem, startPositionMs: Long = 0L, autoPlay: Boolean = true) {
        val p = getOrCreatePlayer(context)
        p.setMediaItem(item, startPositionMs)
        p.prepare()
        p.playWhenReady = autoPlay
    }

    fun release() {
        synchronized(this) {
            player?.removeListener(playerListener)
            player?.release()
            player = null
        }
    }
}

/**
 * Background Media3 service integrating automatically with Android's notification shade,
 * compact lockscreen media card, and Bluetooth/hardware media buttons.
 */
@UnstableApi
class YeaHearPlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        PlaybackEngineHolder.onSessionServiceStateChanged?.invoke(true)
        setListener(
            object : MediaSessionService.Listener {
                override fun onForegroundServiceStartNotAllowedException() {
                    // Android 12+ may defer foreground promotion if triggered while backgrounded.
                }
            },
        )
        val player = PlaybackEngineHolder.getOrCreatePlayer(this)
        // Expose queue-backed Next/Previous commands to lockscreen, notification, and BT buttons.
        val sessionPlayer = object : ForwardingPlayer(player) {
            override fun getAvailableCommands(): Player.Commands =
                super.getAvailableCommands().buildUpon()
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                    .build()

            override fun isCommandAvailable(command: Int): Boolean = when (command) {
                Player.COMMAND_SEEK_TO_NEXT,
                Player.COMMAND_SEEK_TO_PREVIOUS,
                Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM ->
                    PlaybackEngineHolder.hasQueueItems?.invoke() == true || super.isCommandAvailable(command)
                else -> super.isCommandAvailable(command)
            }

            override fun hasNextMediaItem(): Boolean =
                PlaybackEngineHolder.hasQueueItems?.invoke() == true || super.hasNextMediaItem()

            override fun hasPreviousMediaItem(): Boolean =
                PlaybackEngineHolder.hasQueueItems?.invoke() == true || super.hasPreviousMediaItem()

            override fun seekToNext() {
                PlaybackEngineHolder.onSkipNext?.invoke()
            }

            override fun seekToNextMediaItem() {
                PlaybackEngineHolder.onSkipNext?.invoke()
            }

            override fun seekToPrevious() {
                PlaybackEngineHolder.onSkipPrevious?.invoke()
            }

            override fun seekToPreviousMediaItem() {
                PlaybackEngineHolder.onSkipPrevious?.invoke()
            }
        }

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val builder = MediaSession.Builder(this, sessionPlayer)
            .setCallback(object : MediaSession.Callback {})
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            launchIntent.putExtra(PlaybackEngineHolder.EXTRA_OPEN_PLAYER, true)
            val pi = PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            builder.setSessionActivity(pi)
        }
        mediaSession = builder.build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val p = mediaSession?.player
        val keepPlaying = PlaybackEngineHolder.backgroundPlaybackEnabled() &&
            p != null &&
            p.playWhenReady &&
            p.playbackState != Player.STATE_IDLE &&
            p.playbackState != Player.STATE_ENDED
        if (!keepPlaying) {
            p?.pause()
            stopSelf()
        }
    }

    override fun onDestroy() {
        PlaybackEngineHolder.onSessionServiceStateChanged?.invoke(false)
        mediaSession?.release()
        mediaSession = null
        PlaybackEngineHolder.release()
        super.onDestroy()
    }
}
