package uz.ovozstudiya

/**
 * Raqam, sana, vaqt, pul va birliklarni so'zga aylantiradi; kirillni lotinga o'giradi.
 * Gapiring'ning Android kutubxonasida matn normallashtirgich yo'q, shuning uchun kompyuterdagisining
 * (gapiring/text_front.py, MIT) asosiy qoidalari shu yerda qayta yozilgan.
 */
object Raqam {
    private val BIRLIK = listOf("", "bir", "ikki", "uch", "to'rt", "besh", "olti", "yetti", "sakkiz", "to'qqiz")
    private val ONLIK = listOf("", "o'n", "yigirma", "o'ttiz", "qirq", "ellik", "oltmish", "yetmish", "sakson", "to'qson")
    private val OYLAR = listOf("yanvar", "fevral", "mart", "aprel", "may", "iyun", "iyul", "avgust", "sentabr", "oktabr", "noyabr", "dekabr")
    private val OPERATORLAR = setOf("20", "33", "50", "55", "61", "62", "65", "66", "67", "69", "70", "71", "72", "73",
        "74", "75", "76", "77", "78", "79", "88", "90", "91", "93", "94", "95", "97", "98", "99")
    private const val QOSHIMCHA = "ta|da|dan|ga|ni|ning|gacha|dagi|larda|lardan"

    private fun yuzlik(n: Int, yakkaYuz: Boolean): List<String> {
        val out = ArrayList<String>()
        val y = n / 100
        val qolgan = n % 100
        if (y > 0) {
            if (y > 1) out.add(BIRLIK[y]) else if (qolgan > 0 || !yakkaYuz) out.add("bir")
            out.add("yuz")
        }
        if (qolgan / 10 > 0) out.add(ONLIK[qolgan / 10])
        if (qolgan % 10 > 0) out.add(BIRLIK[qolgan % 10])
        return out
    }

    fun son(n: Long): String {
        if (n == 0L) return "nol"
        if (n < 0) return "minus " + son(-n)
        if (n >= 1_000_000_000_000L) return n.toString().map { son((it - '0').toLong()) }.joinToString(" ")
        if (n == 1000L) return "ming"
        if (n == 1_000_000L) return "million"
        if (n == 1_000_000_000L) return "milliard"
        val out = ArrayList<String>()
        var qolgan = n
        for ((qiymat, nom) in listOf(1_000_000_000L to "milliard", 1_000_000L to "million", 1000L to "ming")) {
            val g = (qolgan / qiymat).toInt()
            if (g > 0) {
                out.addAll(yuzlik(g, true))
                out.add(nom)
                qolgan %= qiymat
            }
        }
        out.addAll(yuzlik(qolgan.toInt(), true))
        return out.joinToString(" ")
    }

    fun tartib(n: Long): String {
        val s = son(n)
        return s + if (s.last() in "aeiou") "nchi" else "inchi"
    }

    private fun raqam(s: String): Long = s.filter { it.isDigit() }.toLongOrNull() ?: 0L

    private fun kasr(butun: String, ulush: String): String {
        val b = raqam(butun)
        if (ulush == "5") return if (b == 0L) "nol yarim" else "${son(b)} yarim"
        val maxraj = when (ulush.length) { 1 -> "o'ndan"; 2 -> "yuzdan"; else -> "mingdan" }
        return "${son(b)} butun $maxraj ${son(raqam(ulush))}"
    }

    /** Boshida nol bo'lsa "nol" o'qiladi: telefon va daqiqa guruhlari. */
    private fun guruh(d: String): String = if (d.length > 1 && d[0] == '0') "nol " + guruh(d.substring(1)) else son(raqam(d))

    private fun sana(kun: String, oy: String, yil: String): String =
        "${tartib(raqam(kun))} ${OYLAR[raqam(oy).toInt() - 1]} ${tartib(raqam(yil))} yil"

    private val KIRILL = mapOf('а' to "a", 'б' to "b", 'в' to "v", 'г' to "g", 'ғ' to "g'", 'д' to "d", 'е' to "e", 'ё' to "yo",
        'ж' to "j", 'з' to "z", 'и' to "i", 'й' to "y", 'к' to "k", 'қ' to "q", 'л' to "l", 'м' to "m", 'н' to "n", 'о' to "o",
        'п' to "p", 'р' to "r", 'с' to "s", 'т' to "t", 'у' to "u", 'ў' to "o'", 'ф' to "f", 'х' to "x", 'ҳ' to "h", 'ц' to "ts",
        'ч' to "ch", 'ш' to "sh", 'щ' to "sh", 'ъ' to "'", 'ь' to "", 'ы' to "i", 'э' to "e", 'ю' to "yu", 'я' to "ya")
    private const val KIRILL_UNLI = "аеёиоуыэюяў"

    fun lotin(matn: String): String {
        val out = StringBuilder(matn.length)
        for ((i, c) in matn.withIndex()) {
            val past = c.lowercaseChar()
            val oldin = matn.getOrNull(i - 1)?.lowercaseChar()?.takeIf { it in 'Ѐ'..'ӿ' }
            val keyin = matn.getOrNull(i + 1)?.lowercaseChar()
            val t = when {
                past == 'е' && (oldin == null || oldin in KIRILL_UNLI || oldin == 'ъ' || oldin == 'ь') -> "ye"
                past == 'ъ' && keyin != null && keyin in "еёюя" && oldin != null && oldin !in KIRILL_UNLI -> ""
                else -> KIRILL[past]
            }
            when {
                t == null -> out.append(c)
                c.isUpperCase() -> out.append(t.replaceFirstChar { it.uppercaseChar() })
                else -> out.append(t)
            }
        }
        return out.toString()
    }

    private class Qoida(val naqsh: Regex, val almashtir: (MatchResult) -> String)
    private fun qoida(naqsh: String, almashtir: (MatchResult) -> String) = Qoida(Regex(naqsh, RegexOption.IGNORE_CASE), almashtir)

    // raqamli ko'rinish: "1 250 000" yoki "1250000"
    private const val SON = """(?<![\d])(\d{1,3}(?: \d{3})+(?!\d)|\d+)"""

    private val QOIDALAR: List<Qoida> = listOf(
        // telefon: +998 90 123 45 67, 998901234567, 90 123 45 67
        qoida("""(?<![\d+])(\+\s?)?998[\s\-(]*(\d\d)[\s\-)]*(\d{3})[\s\-]?(\d\d)[\s\-]?(\d\d)(?!\d)""") { m ->
            val bosh = (if (m.groupValues[1].isNotEmpty()) "plyus " else "") + son(998)
            (listOf(bosh) + (2..5).map { guruh(m.groupValues[it]) }).joinToString(", ")
        },
        qoida("""(?<![\d+])(\d\d)[\s\-](\d{3})[\s\-](\d\d)[\s\-](\d\d)(?!\d)""") { m ->
            if (m.groupValues[1] in OPERATORLAR) (1..4).joinToString(", ") { guruh(m.groupValues[it]) } else m.value
        },
        qoida("""(?<!\d)(0?[1-9]|[12]\d|3[01])\.(0?[1-9]|1[0-2])\.((?:19|20)\d\d)(?!\d)(?:\s?(da|dan|ga|gacha)\b)?""") { m ->
            sana(m.groupValues[1], m.groupValues[2], m.groupValues[3]) + m.groupValues[4]
        },
        qoida("""(?<![\d:])([01]?\d|2[0-3]):([0-5]\d)(?![\d:])(?:\s?(da|dan|ga|gacha)\b)?""") { m ->
            val daqiqa = if (m.groupValues[2] == "00") "" else " " + guruh(m.groupValues[2])
            son(raqam(m.groupValues[1])) + daqiqa + m.groupValues[3]
        },
        qoida("""[$]\s?$SON""") { m -> "${son(raqam(m.groupValues[1]))} dollar" },
        qoida("""€\s?$SON""") { m -> "${son(raqam(m.groupValues[1]))} yevro" },
        qoida("""$SON\s?€""") { m -> "${son(raqam(m.groupValues[1]))} yevro" },
        qoida("""$SON\s?[$]""") { m -> "${son(raqam(m.groupValues[1]))} dollar" },
        // kasr: 2,5 / 3.14
        qoida("""(?<![\d.,])(\d+)[.,](\d{1,3})(?![\d]|[.,]\d)""") { m -> kasr(m.groupValues[1], m.groupValues[2]) },
        qoida("""$SON\s?(?:°C|°S)(?!\p{L})""") { m -> "${son(raqam(m.groupValues[1]))} daraja" },
        qoida("""$SON\s?%(?:\s?($QOSHIMCHA)\b)?""") { m -> "${son(raqam(m.groupValues[1]))} foiz${m.groupValues[2]}" },
        // "5-chi", "20-asr", "2026-yil" -> tartib son; "5-6" -> oraliq; "10-ta" -> son + qo'shimcha
        qoida("""(?<![\d\-])(\d+)-(\d+)(?![\d])""") { m -> "${son(raqam(m.groupValues[1]))}-${m.groupValues[2]}" },
        qoida("""$SON-(?:chi|nchi|inchi)(?!\p{L})""") { m -> tartib(raqam(m.groupValues[1])) },
        qoida("""$SON[- ]?($QOSHIMCHA)(?![\p{L}'])""") { m -> son(raqam(m.groupValues[1])) + m.groupValues[2] },
        qoida("""$SON-(?=\p{L})""") { m -> tartib(raqam(m.groupValues[1])) + " " },
        qoida("""(?<![\p{L}\d])-(?=\d)""") { _ -> "minus " },
        qoida("""$SON""") { m -> son(raqam(m.groupValues[1])) },
    )

    private val BIRLIKLAR = listOf("kg" to "kilogramm", "km" to "kilometr", "sm" to "santimetr", "mm" to "millimetr",
        "m" to "metr", "g" to "gramm", "l" to "litr")

    private val EMOJI = Regex("""[\x{1F000}-\x{1FAFF}\x{2600}-\x{27BF}\x{FE0F}\x{200D}]""")

    fun tayyorla(matn: String): String {
        var s = matn.replace(Regex("[ʻʼ‘’′ʹ`]"), "'")
        s = lotin(s)
        s = s.replace(EMOJI, "").replace(Regex("[«»“”„\"]"), "")
        s = s.replace(Regex("""[#№]\s?(?=\d)"""), "raqam ").replace(Regex("""\s&\s"""), " va ")
        s = s.replace(Regex("""(?<![\p{L}'])mln(?![\p{L}'])"""), "million").replace(Regex("""(?<![\p{L}'])mlrd(?![\p{L}'])"""), "milliard")
        for ((qisqa, toliq) in BIRLIKLAR) {
            s = s.replace(Regex("""(?<=\d)\s?$qisqa(?![\p{L}'])"""), " $toliq")
        }
        for (q in QOIDALAR) s = q.naqsh.replace(s) { q.almashtir(it) }
        return s.replace(Regex("[ \\t]+"), " ").trim()
    }
}
