package uz.ovozstudiya

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TezlikTest {
    private val ohang = FloatArray(48000) { (0.5 * sin(2 * PI * 220 * it / 24000)).toFloat() }

    /** Nol orqali o'tishlar sonidan chastota. */
    private fun chastota(a: FloatArray) = (1 until a.size).count { a[it - 1] < 0 && a[it] >= 0 } * 24000.0 / a.size

    @Test fun uzunlikOzgaradiTonSaqlanadi() {
        for (tezlik in listOf(0.7f, 1.3f)) {
            val natija = Tezlik.tezlat(ohang, tezlik)
            assertEquals((48000 / tezlik.toDouble()).toInt(), natija.size)
            assertEquals(220.0, chastota(natija), 4.0)
            assertTrue(abs(natija.copyOfRange(2000, natija.size - 2000).max() - 0.5f) < 0.05f)
        }
    }
}
