package uz.ovozstudiya

import uz.gapi.gapiring.Speech

/** Matnni o'qishga tayyorlash: alifbo, sahna buyruqlari, bo'laklarga bo'lish, subtitr (kompyuter versiyasidagi matn.py). */

data class Sozlama(
    val voice: String = "m1",
    val role: String = "narrator",
    val manner: String = "book",
    val pace: String? = null,
    val serious: Boolean = false,
    val hesitant: Boolean = false,
)

data class Bolak(val matn: String, val sozlama: Sozlama, val pauza: Double, val oldin: Double = 0.0, val seed: Int = 0)

class MatnXatosi(xabar: String) : IllegalArgumentException(xabar)

object Matn {
    /** Xavfsizlik chegarasi: bo'sh qatorsiz bundan uzun matn gap oxirida kesiladi. */
    const val ENG_UZUN = 1000
    private val GAP_BELGISI = Regex("[.!?…]")

    private val OVOZLAR = mapOf("f1" to "f1", "ayol" to "f1", "m1" to "m1", "erkak" to "m1")
    private val SURATLAR = mapOf("slow" to "slow", "sekin" to "slow", "fast" to "fast", "tez" to "fast")
    private const val TUGASH = ".!?…,;:—–-"
    private val JIM = Regex("""^\[\s*(?:jim|pauza)\s+(\d+(?:[.,]\d+)?)\s*]$""", RegexOption.IGNORE_CASE)
    private val JUMLA = Regex("""(?<=[.!?…])["”»)]*\s+""")
    private val VERGUL = Regex("""(?<=[,;:])\s+|\s+[—–-]\s+""")
    private val BOSHLIQ = Regex("""\s+""")
    private val TOVUSH = Regex("""\s*\[(?:laugh|pause|breath|sigh)]\s*""")

    /** Yangi alifbodagi ö ğ ş ç ñ harflarini model biladigan yozuvga o'giradi. */
    fun alifbo(matn: String): String {
        val s = matn.replace(Regex("([öÖğĞ])['ʻʼ‘’`]"), "$1")
        val out = StringBuilder(s.length + 8)
        for ((i, c) in s.withIndex()) {
            when (c) {
                'ö' -> out.append("o'")
                'Ö' -> out.append("O'")
                'ğ' -> out.append("g'")
                'Ğ' -> out.append("G'")
                'ñ' -> out.append("ng")
                'Ñ' -> out.append("Ng")
                'ş' -> out.append("sh")
                'ç' -> out.append("ch")
                'Ş', 'Ç' -> {
                    val keyingi = s.getOrNull(i + 1)
                    val oldingi = s.getOrNull(i - 1)
                    val katta = if (keyingi != null && keyingi.isLetter()) keyingi.isUpperCase() else oldingi?.isUpperCase() == true
                    out.append(if (c == 'Ş') (if (katta) "SH" else "Sh") else (if (katta) "CH" else "Ch"))
                }
                else -> out.append(c)
            }
        }
        return out.toString()
    }

    fun tekshir(s: Sozlama) {
        try {
            Speech.tagsFor(s.role, s.manner, s.pace, s.serious, s.hesitant)
        } catch (e: IllegalArgumentException) {
            throw MatnXatosi("Bu juftlik yaroqsiz: ${s.role} / ${s.manner}")
        }
    }

    /** "@ayol emotional curious" kabi qatordan sozlama; yakka "@" asosiy sozlamaga qaytaradi. */
    fun buyruq(qator: String, asos: Sozlama): Sozlama {
        var s = asos
        var rolBerildi = false
        var ohangBerildi = false
        val sozlar = qator.drop(1).replace(',', ' ').split(BOSHLIQ).filter { it.isNotEmpty() }.map { it.lowercase() }
        for (soz in sozlar) {
            when {
                soz in OVOZLAR -> s = s.copy(voice = OVOZLAR.getValue(soz))
                soz in Speech.ROLE_MANNERS -> { s = s.copy(role = soz); rolBerildi = true }
                soz in SURATLAR -> s = s.copy(pace = SURATLAR.getValue(soz))
                soz == "jiddiy" -> s = s.copy(serious = true)
                soz == "hesitant" || soz == "ikkilanib" -> s = s.copy(hesitant = true)
                soz.all { it in 'a'..'z' } -> { s = s.copy(manner = soz); ohangBerildi = true }
                else -> throw MatnXatosi("noma'lum so'z: $soz")
            }
        }
        if (rolBerildi) {
            if (!ohangBerildi) s = s.copy(manner = Speech.defaultManner(s.role))
            if (sozlar.none { it in SURATLAR }) s = s.copy(pace = null)
            s = s.copy(serious = "jiddiy" in sozlar, hesitant = "hesitant" in sozlar || "ikkilanib" in sozlar)
        }
        tekshir(s)
        return s
    }

    private class Guruh(val qatorlar: List<String>, val sozlama: Sozlama, var band: Boolean, var jimlik: Double = 0.0)

    private fun guruhlar(matn: String, asos: Sozlama, tayyorla: (String) -> String): Pair<List<Guruh>, Double> {
        val natija = ArrayList<Guruh>()
        var qatorlar = ArrayList<String>()
        var sozlama = asos
        var boshi = 0.0
        fun yop(band: Boolean) {
            if (qatorlar.isNotEmpty()) {
                natija.add(Guruh(qatorlar, sozlama, band))
                qatorlar = ArrayList()
            } else if (band && natija.isNotEmpty()) {
                natija.last().band = true
            }
        }
        matn.lines().forEachIndexed { i, xom ->
            val q = xom.trim()
            val jim = JIM.matchEntire(q)
            when {
                q.isEmpty() -> yop(true)
                q.startsWith("@") -> {
                    yop(false)
                    sozlama = try {
                        buyruq(q, asos)
                    } catch (e: MatnXatosi) {
                        throw MatnXatosi("${i + 1}-qator: ${e.message}")
                    }
                }
                jim != null -> {
                    yop(false)
                    val soniya = minOf(jim.groupValues[1].replace(',', '.').toDouble(), 30.0)
                    if (natija.isNotEmpty()) natija.last().jimlik += soniya else boshi += soniya
                }
                else -> qatorlar.add(tayyorla(alifbo(q)))
            }
        }
        yop(true)
        return natija to boshi
    }

    /** Kichik harf bilan boshlangan davom qatori bor: matn gap o'rtasidan qatorga bo'lingan. */
    private fun uzilgan(qatorlar: List<String>) = qatorlar.drop(1).any { it.firstOrNull()?.isLowerCase() == true }

    /** Tinish belgisiz she'r: faqat shunda qator (misra) bo'lak chegarasi bo'la oladi. */
    private fun sher(qatorlar: List<String>) = !uzilgan(qatorlar) && qatorlar.none { GAP_BELGISI.containsMatchIn(it) }

    /** Gap o'rtasidan uzilgan matnda vergul qo'yilmaydi. */
    private fun birlashtir(qatorlar: List<String>, vergul: Boolean): String {
        if (!vergul || uzilgan(qatorlar)) return qatorlar.joinToString(" ")
        return qatorlar.mapIndexed { i, q ->
            if (i == qatorlar.lastIndex || q.isEmpty() || q.last() in TUGASH || q.last() == ']') q else "$q,"
        }.joinToString(" ")
    }

    private fun qisqart(matn: String, chegara: Int = ENG_UZUN): List<String> {
        if (matn.length <= chegara) return listOf(matn)
        var qismlar = emptyList<String>()
        for (naqsh in listOf(JUMLA, VERGUL, BOSHLIQ)) {
            qismlar = matn.split(naqsh).filter { it.isNotEmpty() }
            if (qismlar.size > 1) break
        }
        if (qismlar.size <= 1) return matn.chunked(chegara)
        val natija = ArrayList<String>()
        for (q in qismlar) {
            if (natija.isNotEmpty() && natija.last().length + 1 + q.length <= chegara) natija[natija.lastIndex] = natija.last() + " " + q
            else natija.addAll(qisqart(q, chegara))
        }
        return natija
    }

    /** [tayyorla]: har qatorga qo'llanadigan o'zgartirish (raqamlarni so'zga aylantirish). */
    fun bol(
        matn: String, asos: Sozlama = Sozlama(), rejim: String = "avto", pauza: Double = 0.3, bandPauza: Double = 1.0,
        misraSoni: Int = 4, vergul: Boolean = true, tayyorla: (String) -> String = { it },
    ): List<Bolak> {
        tekshir(asos)
        if (rejim !in listOf("avto", "misra", "band", "jumla")) throw MatnXatosi("noma'lum bo'lish rejimi: $rejim")
        val (guruhlar, boshi) = guruhlar(matn, asos, tayyorla)
        val bolaklar = ArrayList<Bolak>()
        for (g in guruhlar) {
            val qismlar = when {
                rejim == "misra" -> g.qatorlar
                rejim == "jumla" -> birlashtir(g.qatorlar, vergul).split(JUMLA).filter { it.isNotBlank() }
                rejim == "band" && sher(g.qatorlar) -> g.qatorlar.chunked(maxOf(1, misraSoni)).map { birlashtir(it, vergul) }
                // bo'sh qatorgacha bo'lgan hamma matn bitta bo'lak: bo'linishni foydalanuvchi boshqaradi
                else -> listOf(birlashtir(g.qatorlar, vergul))
            }
            qismlar.forEachIndexed { i, qism ->
                val uzun = qisqart(qism)
                uzun.forEachIndexed { j, parcha ->
                    val katta = i == qismlar.lastIndex && j == uzun.lastIndex && g.band
                    bolaklar.add(Bolak(parcha.trim(), g.sozlama, if (katta) bandPauza else pauza))
                }
            }
            if (bolaklar.isNotEmpty() && g.jimlik > 0) {
                bolaklar[bolaklar.lastIndex] = bolaklar.last().let { it.copy(pauza = it.pauza + g.jimlik) }
            }
        }
        if (bolaklar.isNotEmpty()) {
            bolaklar[0] = bolaklar[0].copy(oldin = boshi)
            val oxirgi = bolaklar.last()
            val ortiqcha = if (guruhlar.last().band) bandPauza else pauza
            bolaklar[bolaklar.lastIndex] = oxirgi.copy(pauza = maxOf(0.0, oxirgi.pauza - ortiqcha))
        }
        return bolaklar
    }

    private fun vaqt(soniya: Double): String {
        val ms = Math.round(soniya * 1000)
        return "%02d:%02d:%02d,%03d".format(ms / 3_600_000, ms / 60_000 % 60, ms / 1000 % 60, ms % 1000)
    }

    /** (matn, oldingi jimlik, davomiylik, keyingi jimlik) -> SRT. */
    fun subtitr(qismlar: List<Subtitr>): String {
        var t = 0.0
        return qismlar.mapIndexed { i, q ->
            t += q.oldin
            val qator = "${i + 1}\n${vaqt(t)} --> ${vaqt(t + q.davom)}\n${q.matn.replace(TOVUSH, " ").trim()}\n"
            t += q.davom + q.keyin
            qator
        }.joinToString("\n")
    }

    class Subtitr(val matn: String, val oldin: Double, val davom: Double, val keyin: Double)

    /** PDF'dan olingan uzilgan qatorlarni ulaydi; bo'sh qatorlar (abzaslar) qoladi. */
    fun ula(matn: String): String = matn.split(Regex("""\n\s*\n""")).joinToString("\n\n") { p ->
        p.replace(Regex("""(\p{L})-\n(\p{Ll})"""), "$1$2").replace(Regex("""[ \t]*\n[ \t]*"""), " ")
    }
}
