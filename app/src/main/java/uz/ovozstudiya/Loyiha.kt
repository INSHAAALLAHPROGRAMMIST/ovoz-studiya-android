package uz.ovozstudiya

import org.json.JSONObject
import uz.gapi.gapiring.Speech

/** Ilova sozlamalari va loyiha fayli (.ovoz.json). Fayl kompyuter versiyasi bilan bir xil. */

data class Parametr(
    val kengaytirilgan: Boolean = false,
    val uslub: String = "sher",
    val matn: String = "",
    val nom: String = "",
    val sozlama: Sozlama = Sozlama(),
    val seed: Int = 0,
    val rejim: String = "band",
    val pauza: Double = 0.4,
    val bandPauza: Double = 1.2,
    val misraSoni: Int = 4,
    val vergul: Boolean = true,
    /** "literary" yoki "conversational": raqamlar so'zga aylanadi; bo'sh: matn o'zgartirilmaydi. */
    val normalize: String = "literary",
    val threads: Int = 2,
    val tezlik: Float = 1f,
)

class Uslub(val kalit: String, val nom: String, val role: String, val manner: String, val rejim: String, val pauza: Double, val bandPauza: Double)

val USLUBLAR = listOf(
    Uslub("sher", "Şeʼr", "narrator", "book", "band", 0.4, 1.2),
    Uslub("kitob", "Kitob", "narrator", "book", "avto", 0.3, 0.9),
    Uslub("ertak", "Ertak", "narrator", "tale", "avto", 0.4, 1.0),
    Uslub("maqola", "Maqola", "narrator", "article", "avto", 0.3, 0.8),
    Uslub("yangilik", "Yangilik", "narrator", "news", "avto", 0.25, 0.7),
    Uslub("suhbat", "Suhbat", "assistant", "warm", "avto", 0.3, 0.7),
    Uslub("elon", "Eʼlon", "assistant_formal", "serious", "jumla", 0.5, 1.0),
    Uslub("diktant", "Diktant", "operator", "dictation", "jumla", 2.0, 3.0),
    Uslub("kayfiyat", "Taʼsirli", "emotional", "friendly", "avto", 0.3, 0.8),
)

fun Parametr.uslubQoy(u: Uslub) = copy(
    uslub = u.kalit, rejim = u.rejim, pauza = u.pauza, bandPauza = u.bandPauza, vergul = true,
    sozlama = Sozlama(sozlama.voice, u.role, u.manner),
)

/** Yaroqsiz rol/ohang juftliklari tanlanib qolmasin. */
fun moslashtir(s: Sozlama): Sozlama {
    val role = if (s.role in Speech.ROLE_MANNERS) s.role else "narrator"
    val ohanglar = Speech.ROLE_MANNERS.getValue(role)
    val manner = if (s.manner in ohanglar) s.manner else ohanglar[0]
    val pace = s.pace?.takeIf { Speech.PACE_MANNERS[role]?.get(it)?.contains(manner) == true }
    return Sozlama(
        voice = if (s.voice in Speech.VOICES) s.voice else "m1",
        role = role,
        manner = manner,
        pace = pace,
        serious = pace == null && s.serious && role == "narrator" && (manner == "article" || manner == "news"),
        hesitant = pace == null && s.hesitant && role == "assistant" && manner != "serious",
    )
}

/** JavaScript'dagi JSON.stringify bilan bir xil yozuv: tanlangan variantlar ikkala ilovada bir kalit bilan saqlanadi. */
private fun qosh(s: String): String = buildString {
    append('"')
    for (c in s) when (c) {
        '"' -> append("\\\"")
        '\\' -> append("\\\\")
        '\b' -> append("\\b")
        '\u000C' -> append("\\f")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> if (c < ' ') append("\\u%04x".format(c.code)) else append(c)
    }
    append('"')
}

fun bolakKaliti(matn: String, s: Sozlama): String =
    "[${qosh(matn)},{\"voice\":${qosh(s.voice)},\"role\":${qosh(s.role)},\"manner\":${qosh(s.manner)}," +
        "\"pace\":${s.pace?.let(::qosh) ?: "null"},\"serious\":${s.serious},\"hesitant\":${s.hesitant}}]"

object Loyiha {
    fun yoz(p: Parametr, seedlar: Map<String, Int>): String {
        val s = JSONObject()
            .put("interfeys", if (p.kengaytirilgan) "kengaytirilgan" else "standart")
            .put("uslub", p.uslub).put("matn", p.matn).put("nom", p.nom)
            .put("voice", p.sozlama.voice).put("role", p.sozlama.role).put("manner", p.sozlama.manner)
            .put("pace", p.sozlama.pace ?: "").put("serious", p.sozlama.serious).put("hesitant", p.sozlama.hesitant)
            .put("seed", p.seed).put("rejim", p.rejim).put("pauza", p.pauza).put("band_pauza", p.bandPauza)
            .put("misra_soni", p.misraSoni).put("vergul", p.vergul).put("normalize", p.normalize)
            .put("threads", p.threads).put("tezlik", Math.round(p.tezlik * 100) / 100.0)
        val v = JSONObject()
        seedlar.forEach { (k, n) -> v.put(k, n) }
        return JSONObject().put("v", 1).put("s", s).put("seedlar", v).toString(1)
    }

    fun oqi(matn: String): Pair<Parametr, Map<String, Int>> {
        val j = try { JSONObject(matn) } catch (e: Exception) { throw MatnXatosi("Bu Ovoz Studiyasi loyihasi emas.") }
        val s = j.optJSONObject("s") ?: throw MatnXatosi("Bu Ovoz Studiyasi loyihasi emas.")
        val a = Parametr()
        val p = Parametr(
            kengaytirilgan = s.optString("interfeys") == "kengaytirilgan",
            uslub = s.optString("uslub", a.uslub),
            matn = s.optString("matn"),
            nom = s.optString("nom"),
            sozlama = moslashtir(Sozlama(
                s.optString("voice", "m1"), s.optString("role", "narrator"), s.optString("manner", "book"),
                s.optString("pace").takeIf { it == "slow" || it == "fast" }, s.optBoolean("serious"), s.optBoolean("hesitant"),
            )),
            seed = s.optInt("seed", 0).coerceIn(0, 999_999),
            rejim = s.optString("rejim", a.rejim).takeIf { it in listOf("avto", "band", "misra", "jumla") } ?: "avto",
            pauza = s.optDouble("pauza", a.pauza).coerceIn(0.0, 10.0),
            bandPauza = s.optDouble("band_pauza", a.bandPauza).coerceIn(0.0, 10.0),
            misraSoni = s.optInt("misra_soni", 4).coerceIn(1, 20),
            vergul = s.optBoolean("vergul", true),
            normalize = s.optString("normalize", "literary"),
            threads = s.optInt("threads", 2).coerceIn(1, 8),
            tezlik = s.optDouble("tezlik", 1.0).toFloat().coerceIn(0.7f, 1.3f),
        )
        val v = j.optJSONObject("seedlar") ?: JSONObject()
        val seedlar = HashMap<String, Int>()
        for (k in v.keys()) seedlar[k] = v.optInt(k)
        return p to seedlar
    }
}
