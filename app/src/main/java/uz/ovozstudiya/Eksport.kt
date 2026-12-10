package uz.ovozstudiya

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Bo'laklarni bitta ovozga yig'ish va WAV, M4A, SRT yozish. */
object Eksport {
    class Qism(val matn: String, val oldin: Double, val audio: FloatArray, val keyin: Double)

    private const val N = 24_000

    fun yig(qismlar: List<Qism>, tezlik: Float): FloatArray {
        val uzunlik = qismlar.sumOf { (it.oldin * N).toInt() + it.audio.size + (it.keyin * N).toInt() }
        val butun = FloatArray(uzunlik)
        var o = 0
        for (q in qismlar) {
            o += (q.oldin * N).toInt()
            q.audio.copyInto(butun, o)
            o += q.audio.size + (q.keyin * N).toInt()
        }
        return Tezlik.tezlat(butun, tezlik)
    }

    fun srt(qismlar: List<Qism>, tezlik: Float): String = Matn.subtitr(qismlar.map {
        Matn.Subtitr(it.matn, it.oldin / tezlik, it.audio.size.toDouble() / N / tezlik, it.keyin / tezlik)
    })

    private fun pcm16(audio: FloatArray, boshi: Int, soni: Int): ByteArray {
        val b = ByteBuffer.allocate(soni * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (i in boshi until boshi + soni) b.putShort((audio[i].coerceIn(-1f, 1f) * 32767).toInt().toShort())
        return b.array()
    }

    fun wav(audio: FloatArray, chiqish: OutputStream) {
        val hajm = audio.size * 2
        val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        h.put("RIFF".toByteArray()).putInt(36 + hajm).put("WAVEfmt ".toByteArray()).putInt(16)
        h.putShort(1).putShort(1).putInt(N).putInt(N * 2).putShort(2).putShort(16)
        h.put("data".toByteArray()).putInt(hajm)
        chiqish.write(h.array())
        var i = 0
        while (i < audio.size) {
            val n = minOf(8192, audio.size - i)
            chiqish.write(pcm16(audio, i, n))
            i += n
        }
    }

    /** AAC (m4a), telefonning o'z kodlagichi bilan. */
    fun m4a(audio: FloatArray, fayl: File) {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, N, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, 96_000)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
        }
        val kodlagich = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
        kodlagich.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        kodlagich.start()
        val muxer = MediaMuxer(fayl.path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var yol = -1
        var berildi = 0
        var kirishTugadi = false
        val info = MediaCodec.BufferInfo()
        try {
            while (true) {
                if (!kirishTugadi) {
                    val i = kodlagich.dequeueInputBuffer(10_000)
                    if (i >= 0) {
                        val bufer = kodlagich.getInputBuffer(i)!!
                        val n = minOf(bufer.capacity() / 2, audio.size - berildi, 4096)
                        val vaqt = berildi * 1_000_000L / N
                        if (n > 0) {
                            bufer.clear()
                            bufer.put(pcm16(audio, berildi, n))
                            kodlagich.queueInputBuffer(i, 0, n * 2, vaqt, 0)
                            berildi += n
                        } else {
                            kodlagich.queueInputBuffer(i, 0, 0, vaqt, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            kirishTugadi = true
                        }
                    }
                }
                val j = kodlagich.dequeueOutputBuffer(info, 10_000)
                if (j == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    yol = muxer.addTrack(kodlagich.outputFormat)
                    muxer.start()
                } else if (j >= 0) {
                    val bufer = kodlagich.getOutputBuffer(j)!!
                    if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                        muxer.writeSampleData(yol, bufer, info)
                    }
                    kodlagich.releaseOutputBuffer(j, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) break
                }
            }
        } finally {
            kodlagich.stop()
            kodlagich.release()
            runCatching { muxer.stop() }
            muxer.release()
        }
    }
}
