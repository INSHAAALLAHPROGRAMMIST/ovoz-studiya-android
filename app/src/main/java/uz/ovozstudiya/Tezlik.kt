package uz.ovozstudiya

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sqrt

/** Tonni saqlab tezlikni o'zgartirish (WSOLA), faylga saqlash uchun. 24 kHz mono. */
object Tezlik {
    private const val QADAM = 480
    private const val OYNA = 2 * QADAM
    private const val QIDIRUV = 240

    fun tezlat(audio: FloatArray, tezlik: Float): FloatArray {
        if (kotlin.math.abs(tezlik - 1f) <= 0.001f || audio.size < 2 * OYNA) return audio
        val kirish = audio.copyOf(audio.size + OYNA + QIDIRUV)
        val uzunlik = (audio.size / tezlik.toDouble()).toInt()
        val chiqish = FloatArray(uzunlik + OYNA)
        val ogirlik = FloatArray(uzunlik + OYNA)
        val oyna = FloatArray(OYNA) { (0.5 - 0.5 * cos(2 * PI * it / OYNA)).toFloat() }
        var oldingi = 0
        var yozish = 0
        while (yozish < uzunlik) {
            var nishon = (yozish * tezlik.toDouble()).toInt()
            if (yozish > 0) {
                val davomi = oldingi + QADAM
                if (davomi + OYNA <= kirish.size) {
                    val bosh = maxOf(0, nishon - QIDIRUV)
                    val oxir = minOf(nishon + QIDIRUV, kirish.size - OYNA)
                    var engYaxshi = Double.NEGATIVE_INFINITY
                    for (k in bosh..oxir) {
                        var moslik = 0.0
                        var quvvat = 1e-9
                        var i = 0
                        while (i < OYNA) {   // har to'rtinchi namuna: telefonda tez va natija deyarli bir xil
                            moslik += kirish[k + i] * kirish[davomi + i]
                            quvvat += kirish[k + i] * kirish[k + i]
                            i += 4
                        }
                        val baho = moslik / sqrt(quvvat)
                        if (baho > engYaxshi) { engYaxshi = baho; nishon = k }
                    }
                }
            }
            for (i in 0 until OYNA) {
                if (nishon + i >= kirish.size) break
                chiqish[yozish + i] += kirish[nishon + i] * oyna[i]
                ogirlik[yozish + i] += oyna[i]
            }
            oldingi = nishon
            yozish += QADAM
        }
        return FloatArray(uzunlik) { chiqish[it] / maxOf(ogirlik[it], 1e-3f) }
    }
}
