package com.l0gic0l.casiocalc.ui.effects

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

private const val RATE = 44_100

/** Plays [hertz] together for [seconds], struck and dying away like a string. */
fun playTone(hertz: List<Double>, seconds: Double = 1.4) {
    if (hertz.isEmpty()) return
    // Making the sound and letting it ring must not hold up the screen.
    thread(name = "tone") {
        runCatching {
            val samples = ShortArray((RATE * seconds).toInt()) { i ->
                val t = i.toDouble() / RATE
                // A few milliseconds of rise and fall at the ends, or the speaker clicks.
                val edge = min(1.0, min(t / 0.006, (seconds - t) / 0.03))
                val sum = hertz.sumOf { f -> sin(2 * PI * f * t) + 0.35 * sin(4 * PI * f * t) + 0.12 * sin(6 * PI * f * t) }
                (sum / (1.47 * hertz.size) * exp(-3.2 * t / seconds) * edge * 0.6 * Short.MAX_VALUE).toInt().toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                .setBufferSizeInBytes(samples.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((seconds * 1000).toLong() + 100)
            track.release()
        }
    }
}
