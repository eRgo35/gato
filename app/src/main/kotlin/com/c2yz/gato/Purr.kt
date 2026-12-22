package com.c2yz.gato

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * A soft purr, felt and, if wanted, heard, while it is being petted. The sound follows the media volume,
 * so the volume keys work on it, and keeps quiet when the phone is on silent or vibrate.
 */
class Purr(ctx: Context) {
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") ctx.getSystemService(Vibrator::class.java)

    private val audio = ctx.getSystemService(AudioManager::class.java)
    private var track: AudioTrack? = null

    /** Starts the sound; it loops until [stop]. */
    fun start() {
        if (track != null || audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
            )
            .setAudioFormat(
                AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(SOUND.size * 2)
            .build()
            .apply { write(SOUND, 0, SOUND.size); setLoopPoints(0, SOUND.size, -1); play() }
    }

    fun stop() {
        track?.release()
        track = null
    }

    /** One rumble: two short low buzzes. Call it every [PERIOD_MS]. */
    fun beat() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val effect = if (v.hasAmplitudeControl()) {
            VibrationEffect.createWaveform(longArrayOf(0, 70, 90, 110), intArrayOf(0, 40, 0, 60), -1)
        } else {
            VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE)
        }
        v.vibrate(effect)
    }

    companion object {
        const val PERIOD_MS = 520L
        const val RATE = 22050
        /** Its peak, of 1: soft even with the media volume up. */
        const val LOUDNESS = 0.15f
        private val SOUND by lazy { purrSound() }
    }
}

/**
 * One breath of purring, made here rather than recorded: about 25 soft thumps a second, a little
 * lower and louder breathing out than in. It starts and ends silent, so it loops without a click.
 */
fun purrSound(rate: Int = Purr.RATE): ShortArray {
    val r = Random(7)
    val out = FloatArray((rate * 2.5f).toInt())
    fun breath(from: Float, length: Float, thumps: Float, pitch: Float, loud: Float) {
        var at = 0f
        while (at < length - 0.06f) {
            val swell = sin(PI * at / length).toFloat().coerceAtLeast(0f).pow(0.6f) * loud * (0.85f + 0.3f * r.nextFloat())
            val start = ((from + at) * rate).toInt()
            var breathy = 0f
            for (i in 0 until (0.06f * rate).toInt()) {
                if (start + i >= out.size) break
                val t = i / rate.toFloat()
                breathy += 0.12f * ((r.nextFloat() * 2 - 1) - breathy)
                // Phone speakers lose the lowest tone, so its overtones carry the purr there.
                val w = 2 * PI * pitch * t
                val body = sin(w) + 0.6 * sin(2.1 * w) + 0.35 * sin(3.9 * w)
                out[start + i] += (swell * (1 - exp(-t * 900.0)) * exp(-t * 75.0) * (body + 1.6 * breathy)).toFloat()
            }
            at += (0.96f + 0.08f * r.nextFloat()) / thumps
        }
    }
    breath(0f, 1.1f, 27f, 150f, 0.75f)
    breath(1.2f, 1.25f, 24f, 125f, 1f)
    val peak = out.maxOf { kotlin.math.abs(it) }
    return ShortArray(out.size) { (out[it] / peak * Purr.LOUDNESS * Short.MAX_VALUE).toInt().toShort() }
}
