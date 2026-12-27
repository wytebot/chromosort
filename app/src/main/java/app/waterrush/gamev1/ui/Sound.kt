package app.waterrush.gamev1.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import app.waterrush.gamev1.R

enum class Sfx(val res: Int) {
    SELECT(R.raw.select), POUR(R.raw.pour), INVALID(R.raw.invalid), WIN(R.raw.win), SPARKLE(R.raw.sparkle), CHEER(R.raw.cheer), YAY(R.raw.yay), CLAP(R.raw.clap)
}

class Sound(context: Context) {
    var volume = 0.8f
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
    ).build()
    private val ids = Sfx.entries.associateWith { pool.load(context, it.res, 1) }

    fun play(s: Sfx) {
        if (volume > 0f) pool.play(ids.getValue(s), volume, volume, 1, 0, 1f)
    }

    fun release() {
        pool.release()
    }
}
