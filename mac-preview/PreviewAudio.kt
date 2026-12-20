package com.simoneluconi.betterauto

import android.content.Context
import android.media.*
import android.media.session.MediaSession
import android.media.session.PlaybackState
import kotlin.math.*

/** Two short, quiet synthesized loops for testing Android transport controls without an account. */
internal class PreviewAudio(context: Context) : AutoCloseable {
    private val session = MediaSession(context, "CarAuto local audio test")
    private var index = 0
    private var audio: AudioTrack? = null
    private fun select(next: Int, play: Boolean) {
        audio?.release()
        index = next.mod(2)
        val rate = 24000
        val notes = if (index == 0) listOf(262,330,392,494) else listOf(440,392,330,294)
        val data = ShortArray(rate * 2) { i ->
            val t = i % (rate / 2) / rate.toDouble()
            (900 * sin(2 * PI * notes[2 * i / rate] * t) * sin(2 * PI * t)).toInt().toShort()
        }
        audio = AudioTrack.Builder().setTransferMode(AudioTrack.MODE_STATIC)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setAudioFormat(AudioFormat.Builder().setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build()).setBufferSizeInBytes(data.size * 2).build().apply {
                write(data, 0, data.size)
                setLoopPoints(0, data.size, -1)
            }
        session.setMetadata(MediaMetadata.Builder().putString(MediaMetadata.METADATA_KEY_TITLE,
            listOf("Morning loop", "Evening loop")[index]).putString(MediaMetadata.METADATA_KEY_ARTIST, "CarAuto test tones").build())
        change(play)
    }
    private fun change(play: Boolean) {
        if (play) audio?.play() else audio?.pause()
        val playing = audio?.playState == AudioTrack.PLAYSTATE_PLAYING
        session.setPlaybackState(PlaybackState.Builder().setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_SKIP_TO_PREVIOUS)
            .setState(if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED, 0L, if (playing) 1f else 0f).build())
    }
    init {
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() = change(true)
            override fun onPause() = change(false)
            override fun onSkipToNext() = select(index + 1, audio?.playState == AudioTrack.PLAYSTATE_PLAYING)
            override fun onSkipToPrevious() = select(index - 1, audio?.playState == AudioTrack.PLAYSTATE_PLAYING)
        })
        select(0, false)
        session.isActive = true
    }
    override fun close() { session.release(); audio?.release() }
}
