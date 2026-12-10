package uz.ovozstudiya

import android.content.Context
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import uz.gapi.gapiring.Gapiring

/** Model va tayyor ovozlar keshi. Bir vaqtda bitta bo'lak tayyorlanadi, navbat kelish tartibida. */
object Dvigatel {
    const val NAMUNA = 24_000

    private val qulf = Mutex()
    private var tts: Gapiring? = null
    private var oqimlar = 0

    private val kesh = object : LruCache<String, FloatArray>(64 * 1024 * 1024) {
        override fun sizeOf(key: String, value: FloatArray) = value.size * 4
    }

    private fun kalit(b: Bolak) = bolakKaliti(b.matn, b.sozlama) + b.seed

    fun tayyormi(b: Bolak): FloatArray? = kesh.get(kalit(b))

    private fun yukla(context: Context, threads: Int): Gapiring {
        tts?.let { if (oqimlar == threads) return it else it.close() }
        tts = null
        return Gapiring.create(context, threads).also { tts = it; oqimlar = threads }
    }

    /** Modelni oldindan ochib qo'yadi (birinchi marta telefonga yozadi). */
    suspend fun isit(context: Context, threads: Int) = qulf.withLock {
        withContext(Dispatchers.Default) { yukla(context, threads); Unit }
    }

    suspend fun ovoz(context: Context, b: Bolak, threads: Int): FloatArray {
        tayyormi(b)?.let { return it }
        return qulf.withLock {
            tayyormi(b) ?: withContext(Dispatchers.Default) {
                val qismlar = ArrayList<FloatArray>()
                val z = b.sozlama
                yukla(context, threads).stream(
                    b.matn, z.voice, z.role, z.manner, b.seed, z.pace, z.serious, z.hesitant,
                ) { qismlar.add(it); isActive }
                ensureActive()   // to'xtatilgan bo'lak yarim holda keshga tushmasin
                val butun = FloatArray(qismlar.sumOf { it.size })
                var o = 0
                for (q in qismlar) { q.copyInto(butun, o); o += q.size }
                kesh.put(kalit(b), butun)
                butun
            }
        }
    }
}
