package uz.ovozstudiya

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.PlaybackParams
import kotlinx.coroutines.delay

/** Bitta ijro davomidagi oqim: ovoz va jimlikni ketma-ket yozadi, pauza va tezlik (ton o'zgarmaydi) bor. */
class Pleyer(tezlik: Float) {
    private val bufer = maxOf(
        AudioTrack.getMinBufferSize(Dvigatel.NAMUNA, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_FLOAT),
        Dvigatel.NAMUNA * 4 / 2,
    )
    private val track = AudioTrack.Builder()
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
        .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setSampleRate(Dvigatel.NAMUNA)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
        .setBufferSizeInBytes(bufer).setTransferMode(AudioTrack.MODE_STREAM).build()
    private var yozilgan = 0
    var pauzada = false
        set(v) {
            field = v
            if (v) track.pause() else track.play()
        }

    init {
        track.play()
        tezlikQoy(tezlik)
    }

    fun tezlikQoy(tezlik: Float) {
        runCatching { track.playbackParams = PlaybackParams().setSpeed(tezlik).setPitch(1f) }
    }

    suspend fun yoz(audio: FloatArray) {
        var o = 0
        while (o < audio.size) {
            val n = if (pauzada) 0 else track.write(audio, o, minOf(4800, audio.size - o), AudioTrack.WRITE_NON_BLOCKING)
            check(n >= 0) { "Ovoz qurilmasi xatosi ($n)" }
            o += n
            yozilgan += n
            if (n == 0) delay(20)
        }
    }

    suspend fun jimlik(soniya: Double) {
        if (soniya > 0) yoz(FloatArray((soniya * Dvigatel.NAMUNA).toInt()))
    }

    /** Buferda qolgan ovoz eshitilib bo'lguncha kutadi. */
    suspend fun tugat() {
        val oxiri = yozilgan
        yoz(FloatArray(bufer / 4))   // qisqa ovoz ham boshlanishi uchun ortidan jimlik
        var kutildi = 0
        while (track.playbackHeadPosition < oxiri && kutildi < 5000) {
            delay(30)
            if (!pauzada) kutildi += 30
        }
    }

    fun yop() {
        runCatching { track.pause(); track.flush() }
        track.release()
    }
}
