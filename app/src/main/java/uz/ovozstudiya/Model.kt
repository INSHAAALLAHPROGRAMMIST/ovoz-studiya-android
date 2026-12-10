package uz.ovozstudiya

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val CHEGARA = 20 * 1024 * 1024

class Model(ilova: Application) : AndroidViewModel(ilova) {
    private val xotira = ilova.getSharedPreferences("ovoz", Context.MODE_PRIVATE)
    private val context get() = getApplication<Application>()

    var p by mutableStateOf(Parametr()); private set
    private val seedlar = HashMap<String, Int>()
    var bolaklar by mutableStateOf(listOf<Bolak>()); private set
    var eskirgan by mutableStateOf(true); private set
    var holat by mutableStateOf(""); private set
    var xato by mutableStateOf(false); private set
    var faol by mutableStateOf(-1); private set
    var ijroda by mutableStateOf(false); private set
    var pauzada by mutableStateOf(false); private set
    var band by mutableStateOf(false); private set
    var aytilishi by mutableStateOf<String?>(null); private set
    /** Tayyor bo'laklarning davomiyligi (soniya). */
    val davomlar = mutableStateMapOf<String, Float>()

    private var ijro: Job? = null
    private var tayyorlash: Job? = null
    private var pleyer: Pleyer? = null

    init {
        xotira.getString("loyiha", null)?.let { saqlangan ->
            runCatching { Loyiha.oqi(saqlangan) }.onSuccess { (yangi, v) -> p = yangi; seedlar.putAll(v) }
        }
        viewModelScope.launch {
            try {
                xabar("Model tayyorlanmoqda… (birinçi safar bir neça soniya)")
                Dvigatel.isit(context, p.threads)
                xabar("Tayyor. Matn yozing yoki fayl oçing.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                xatoXabar(e)
            }
        }
    }

    fun xabar(matn: String) { holat = matn; xato = false }
    private fun xatoXabar(e: Throwable) {
        holat = if (e is MatnXatosi) e.message.orEmpty() else "Xato: ${e.message ?: e.javaClass.simpleName}"
        xato = true
    }

    private fun saqlaXotiraga() = xotira.edit().putString("loyiha", Loyiha.yoz(p, seedlar)).apply()

    /** [qismi] = false: bo'laklarga ta'sir qilmaydigan o'zgarish (tezlik, interfeys, nom). */
    fun ozgartir(qismi: Boolean = true, f: (Parametr) -> Parametr) {
        val yangi = f(p)
        if (yangi.seed != p.seed) seedlar.clear()
        p = yangi.copy(sozlama = moslashtir(yangi.sozlama))
        if (qismi) eskirgan = true
        pleyer?.tezlikQoy(p.tezlik)
        saqlaXotiraga()
    }

    fun matnQoy(matn: String) = ozgartir { it.copy(matn = matn) }

    // --- bo'laklar ------------------------------------------------------------------------------

    private fun bolakla() {
        if (p.matn.isBlank()) throw MatnXatosi("Avval matn yozing.")
        val tayyorla: (String) -> String = if (p.normalize.isEmpty()) ({ it }) else Raqam::tayyorla
        val yangi = Matn.bol(p.matn, p.sozlama, p.rejim, p.pauza, p.bandPauza, p.misraSoni, p.vergul, tayyorla)
        if (yangi.isEmpty()) throw MatnXatosi("Öqiladigan matn yöq.")
        bolaklar = yangi.map { it.copy(seed = seedlar[bolakKaliti(it.matn, it.sozlama)] ?: p.seed) }
        eskirgan = false
    }

    fun kalit(b: Bolak) = bolakKaliti(b.matn, b.sozlama) + b.seed

    private suspend fun ovozOl(b: Bolak): FloatArray {
        val audio = Dvigatel.ovoz(context, b, p.threads)
        davomlar[kalit(b)] = audio.size.toFloat() / Dvigatel.NAMUNA
        return audio
    }

    private fun amal(scope: CoroutineScope = viewModelScope, ish: suspend () -> Unit): Job = scope.launch {
        try {
            ish()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            toxtat()
            xatoXabar(e)
        }
    }

    private suspend fun hammasi(royxat: List<Bolak>): List<Eksport.Qism> {
        val boshi = System.currentTimeMillis()
        val qismlar = royxat.mapIndexed { i, b ->
            xabar("Tayyorlanmoqda: ${i + 1} / ${royxat.size}")
            Eksport.Qism(b.matn, b.oldin, ovozOl(b), b.pauza)
        }
        val davom = qismlar.sumOf { it.oldin + it.keyin + it.audio.size.toDouble() / Dvigatel.NAMUNA } / p.tezlik
        val ketdi = (System.currentTimeMillis() - boshi) / 1000.0
        xabar("Tayyor: ${royxat.size} bölak, ${vaqt(davom)} ovoz (%.1f s da).".format(ketdi))
        return qismlar
    }

    fun vaqt(soniya: Double) = "%d:%02d".format(soniya.toInt() / 60, soniya.toInt() % 60)

    // --- ijro -----------------------------------------------------------------------------------

    private fun ijroToxta() {
        ijro?.cancel()
        ijro = null
        pleyer?.yop()
        pleyer = null
        faol = -1
        ijroda = false
        pauzada = false
    }

    fun toxtat() {
        tayyorlash?.cancel()
        tayyorlash = null
        band = false
        ijroToxta()
    }

    fun toxtatildi() { toxtat(); xabar("Töxtatildi.") }

    fun ijroEt(boshi: Int, bitta: Boolean = false) {
        ijroToxta()
        if (boshi !in bolaklar.indices) return
        ijroda = true
        faol = boshi
        ijro = amal {
            val pl = Pleyer(p.tezlik).also { pleyer = it }
            var i = boshi
            while (i < bolaklar.size) {
                faol = i
                val b = bolaklar[i]
                val audio = ovozOl(b)
                if (!bitta) pl.jimlik(b.oldin)
                pl.yoz(audio)
                if (bitta || i == bolaklar.lastIndex) break
                pl.jimlik(b.pauza)
                i++
            }
            pl.tugat()
            ijroToxta()
        }
    }

    fun pauzaDavom() {
        val pl = pleyer ?: return
        pl.pauzada = !pl.pauzada
        pauzada = pl.pauzada
    }

    fun oqi() {
        toxtat()
        amal {
            bolaklashKerakmi()
            xabar("Tayyorlanmoqda…")
            ijroEt(0)
            tayyorlash = amal { hammasi(bolaklar) }
        }
    }

    private fun bolaklashKerakmi() {
        if (eskirgan) bolakla()
    }

    fun variant(i: Int, qadam: Int) {
        val b = bolaklar.getOrNull(i) ?: return
        val yangi = maxOf(0, b.seed + qadam)
        if (yangi == b.seed) return
        toxtat()
        seedlar[bolakKaliti(b.matn, b.sozlama)] = yangi
        saqlaXotiraga()
        bolaklar = bolaklar.toMutableList().also { it[i] = b.copy(seed = yangi) }
        ijroEt(i, true)
    }

    fun tahrirla(i: Int, matn: String) {
        val b = bolaklar.getOrNull(i) ?: return
        val yangi = matn.replace(Regex("\\s+"), " ").trim()
        if (yangi.isEmpty() || yangi == b.matn) return
        toxtat()
        val tayyor = Matn.alifbo(yangi).let { if (p.normalize.isEmpty()) it else Raqam.tayyorla(it) }
        bolaklar = bolaklar.toMutableList().also { it[i] = b.copy(matn = tayyor) }
        xabar("Bölak özgardi. Asosiy matn özgarmaydi.")
    }

    fun korish() {
        amal {
            if (eskirgan) { toxtat(); bolakla() }
            aytilishi = bolaklar.mapIndexed { i, b -> "${i + 1}. ${b.matn}" }.joinToString("\n\n")
        }
    }

    fun korishYop() { aytilishi = null }

    // --- saqlash --------------------------------------------------------------------------------

    private fun nom() = Fayl.tozaNom(p.nom)

    fun faylNomi(format: String) = "${nom()}.$format"

    private suspend fun baytlar(format: String): ByteArray {
        if (eskirgan) bolakla()
        val qismlar = hammasi(bolaklar)
        xabar("Saqlanmoqda…")
        return withContext(Dispatchers.Default) {
            when (format) {
                "srt" -> Eksport.srt(qismlar, p.tezlik).toByteArray()
                else -> {
                    val audio = Eksport.yig(qismlar, p.tezlik)
                    if (format == "wav") {
                        ByteArrayOutputStream(audio.size * 2 + 44).also { Eksport.wav(audio, it) }.toByteArray()
                    } else {
                        val vaqtincha = File.createTempFile("ovoz", ".m4a", context.cacheDir)
                        try {
                            Eksport.m4a(audio, vaqtincha)
                            vaqtincha.readBytes()
                        } finally {
                            vaqtincha.delete()
                        }
                    }
                }
            }
        }
    }

    private fun yozUri(uri: Uri, malumot: ByteArray) {
        val chiqish = context.contentResolver.openOutputStream(uri, "wt") ?: throw MatnXatosi("Faylga yozib bölmadi.")
        chiqish.use { it.write(malumot) }
    }

    private fun bandAmal(ish: suspend () -> Unit) {
        if (band) return
        toxtat()
        band = true
        tayyorlash = amal { try { ish() } finally { band = false } }
    }

    fun saqla(format: String, uri: Uri) = bandAmal {
        val malumot = baytlar(format)
        withContext(Dispatchers.IO) { yozUri(uri, malumot) }
        xabar("Saqlandi: ${faylNomi(format)}")
    }

    fun ulash(format: String, och: (Intent) -> Unit) = bandAmal {
        val malumot = baytlar(format)
        val fayl = withContext(Dispatchers.IO) {
            val papka = File(context.cacheDir, "ulashish").apply { deleteRecursively(); mkdirs() }
            File(papka, faylNomi(format)).apply { writeBytes(malumot) }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", fayl)
        val yuborish = Intent(Intent.ACTION_SEND)
            .setType(if (format == "wav") "audio/wav" else "audio/mp4")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        och(Intent.createChooser(yuborish, "Ovozni ulaşiş"))
        xabar("Ulaşişga tayyor: ${fayl.name}")
    }

    fun loyihaSaqla(uri: Uri) {
        amal {
            val matn = Loyiha.yoz(p, seedlar)
            withContext(Dispatchers.IO) { yozUri(uri, matn.toByteArray()) }
            xabar("Loyiha saqlandi.")
        }
    }

    // --- fayl oçish -----------------------------------------------------------------------------

    private fun oqiChegarali(kirish: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val bufer = ByteArray(64 * 1024)
        while (true) {
            val n = kirish.read(bufer)
            if (n < 0) return out.toByteArray()
            out.write(bufer, 0, n)
            if (out.size() > CHEGARA) throw MatnXatosi("Fayl 20 MB dan katta.")
        }
    }

    private fun faylNomiUri(uri: Uri): String =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: uri.lastPathSegment.orEmpty()

    private fun pdf(baytlar: ByteArray): String {
        PDFBoxResourceLoader.init(context)
        return PDDocument.load(baytlar).use { PDFTextStripper().getText(it).trim() }
    }

    fun faylOch(uri: Uri) {
        amal {
            xabar("Fayl öqilmoqda…")
            val (nomi, baytlar) = withContext(Dispatchers.IO) {
                faylNomiUri(uri) to (context.contentResolver.openInputStream(uri) ?: throw MatnXatosi("Faylni öqib bölmadi.")).use(::oqiChegarali)
            }
            val kengaytma = nomi.substringAfterLast('.', "").lowercase()
            if (kengaytma == "json") {
                val (yangi, v) = Loyiha.oqi(Fayl.matn(baytlar))
                toxtat()
                p = yangi.copy(kengaytirilgan = p.kengaytirilgan)
                seedlar.clear(); seedlar.putAll(v)
                eskirgan = true
                bolaklar = emptyList()
                saqlaXotiraga()
                xabar("Loyiha oçildi.")
                return@amal
            }
            val matn = withContext(Dispatchers.Default) {
                when {
                    kengaytma == "pdf" || baytlar.take(5).toByteArray().decodeToString() == "%PDF-" -> pdf(baytlar)
                    kengaytma == "docx" -> Fayl.docx(baytlar)
                    else -> Fayl.matn(baytlar)
                }
            }
            if (matn.isBlank()) throw MatnXatosi("Faylda matn topilmadi (skaner qilingan PDF bölişi mumkin).")
            toxtat()
            ozgartir { it.copy(matn = matn, nom = it.nom.ifBlank { nomi.substringBeforeLast('.') }) }
            xabar("$nomi: ${matn.length} belgi.")
        }
    }

    fun tozala() {
        toxtat()
        seedlar.clear()
        bolaklar = emptyList()
        ozgartir { it.copy(matn = "", nom = "") }
        xabar("")
    }

    override fun onCleared() {
        toxtat()
    }
}
