package app.waterrush.gamev1.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import app.waterrush.gamev1.R

/**
 * Looping background music. Plays only while the app is visible and holds audio focus.
 * "Lullaby" by the_mountain (Pixabay); see licenses/.
 */
class Music(private val context: Context) {
    private var player: MediaPlayer? = null
    private var ready = false
    private var visible = false
    private var focused = false
    private var volume = 0f

    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change ->
            // A brief "duck" is handled by Android itself.
            if (change == AudioManager.AUDIOFOCUS_GAIN) { focused = true; update() }
            else if (change != AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) { focused = false; update() }
            // After a permanent loss (an ad video, say) Android never calls back: see resume().
        }.build()

    fun setVolume(value: Float) { volume = value; update() }
    fun show() { visible = true; update() }
    fun hide() { visible = false; update() }

    /** The game is in front again, for example after an ad: ask for audio focus back. */
    fun resume() {
        if (!focused) asked = false
        update()
    }

    fun release() {
        manager.abandonAudioFocusRequest(request)
        focused = false
        player?.release()
        player = null
        ready = false
    }

    private var asked = false

    private fun update() {
        val wanted = visible && volume > 0f
        if (!wanted) {
            player?.takeIf { ready && it.isPlaying }?.pause()
            if (asked) { manager.abandonAudioFocusRequest(request); asked = false; focused = false }
            return
        }
        if (!asked) {
            asked = true
            focused = manager.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
        if (!focused) { player?.takeIf { ready && it.isPlaying }?.pause(); return }
        val p = player ?: return load()
        if (!ready) return
        p.setVolume(volume, volume)
        if (!p.isPlaying) p.start()
    }

    /** Prepares off the main thread so starting the music never freezes a frame. */
    private fun load() {
        val p = MediaPlayer()
        runCatching {
            p.setAudioAttributes(attributes)
            context.resources.openRawResourceFd(R.raw.lullaby).use {
                p.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            p.isLooping = true
            p.setOnPreparedListener { it.isLooping = true; ready = true; update() }
            // Some phones ignore looping: start the song again ourselves.
            p.setOnCompletionListener { update() }
            // A broken player is thrown away; the next update builds a new one.
            p.setOnErrorListener { broken, _, _ ->
                broken.release()
                if (player === broken) { player = null; ready = false }
                true
            }
            p.prepareAsync()
            player = p
        }.onFailure { p.release() }
    }
}
