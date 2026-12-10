package uz.ovozstudiya

import org.junit.Assert.assertEquals
import org.junit.Test

class RaqamTest {
    private fun tekshir(juftlar: List<Pair<String, String>>) {
        val farqlar = juftlar.mapNotNull { (kirish, kutilgan) ->
            val chiqdi = Raqam.tayyorla(kirish).lowercase().removeSuffix(".")
            if (chiqdi == kutilgan.lowercase()) null else "$kirish -> [$chiqdi], kutilgani [${kutilgan.lowercase()}]"
        }
        assertEquals(farqlar.joinToString("\n"), 0, farqlar.size)
    }

    /** Kutilgan natijalar Python'dagi gapiring 0.2.0 normallashtirgichidan olingan (mustaqil etalon). */
    @Test fun kompyuterVersiyasiBilanBirXil() = tekshir(listOf(
        "25-noyabr soat 14:30 da" to "Yigirma beshinchi noyabr soat o'n to'rt o'ttizda",
        "Narxi 1 250 000 so'm" to "Narxi bir million ikki yuz ellik ming so'm",
        "Bugun 50% chegirma" to "Bugun ellik foiz chegirma",
        "50% dan" to "Ellik foizdan",
        "3-5 kun" to "Uch-besh kun",
        "narxi \$120" to "Narxi bir yuz yigirma dollar",
        "2026-yil" to "Ikki ming yigirma oltinchi yil",
        "2026 yil" to "Ikki ming yigirma olti yil",
        "2000-yil" to "Ikki minginchi yil",
        "XXI asr" to "XXI asr",
        "20-asr" to "Yigirmanchi asr",
        "3,5 kg" to "Uch yarim kilogramm",
        "1,5 km" to "Bir yarim kilometr",
        "0" to "Nol", "7" to "Yetti", "10" to "O'n", "11" to "O'n bir", "100" to "Yuz", "101" to "Bir yuz bir",
        "200" to "Ikki yuz", "1000" to "Ming", "1001" to "Bir ming bir", "1 000 000" to "Million",
        "3 000 000 so'm" to "Uch million so'm",
        "+998 90 123 45 67 raqamiga" to "Plyus to'qqiz yuz to'qson sakkiz, to'qson, bir yuz yigirma uch, qirq besh, oltmish yetti raqamiga",
        "998901234567" to "To'qqiz yuz to'qson sakkiz, to'qson, bir yuz yigirma uch, qirq besh, oltmish yetti",
        "90 123 45 67" to "To'qson, bir yuz yigirma uch, qirq besh, oltmish yetti",
        "1-sinf" to "Birinchi sinf",
        "5-6 sinf" to "Besh-olti sinf",
        "2-qavatda" to "Ikkinchi qavatda",
        "100-uy" to "Yuzinchi uy",
        "40-xona" to "Qirqinchi xona",
        "soat 9:00 da" to "Soat to'qqizda",
        "100 so'm" to "Yuz so'm",
        "150 ta" to "Bir yuz ellikta",
        "5ta kitob" to "Beshta kitob",
        "10-12 ta" to "O'n-o'n ikkita",
        "12 000" to "O'n ikki ming",
        "10 000 dan ortiq" to "O'n mingdan ortiq",
        "07 soni" to "Yetti soni",
        "№5 uy" to "Raqam besh uy",
        "5-chi qator" to "Beshinchi qator",
        "2,5 mln so'm" to "Ikki yarim million so'm",
        "1000 so'mga" to "Ming so'mga",
        "21-mart" to "Yigirma birinchi mart",
        "9-may" to "To'qqizinchi may",
        "31.12.2025" to "O'ttiz birinchi dekabr ikki ming yigirma beshinchi yil",
        "100%" to "Yuz foiz",
        "A & B" to "A va B",
        "Бугун ҳаво очиқ, кўчалар тинч." to "Bugun havo ochiq, ko'chalar tinch",
        "Ер юзида ёз келди, объект." to "Yer yuzida yoz keldi, obyekt",
    ))

    /** Kompyuter normallashtirgichi o'qimay qoldiradigan holatlar. */
    @Test fun qoshimcha() = tekshir(listOf(
        "2000000" to "ikki million",
        "soat 18:05" to "soat o'n sakkiz nol besh",
        "2,75" to "ikki butun yuzdan yetmish besh",
        "250 g" to "ikki yuz ellik gramm",
        "-5 daraja" to "minus besh daraja",
        "30°C" to "o'ttiz daraja",
        "50€" to "ellik yevro",
    ))
}
