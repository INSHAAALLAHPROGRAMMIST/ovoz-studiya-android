package uz.ovozstudiya

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Test

class LoyihaTest {
    @Test fun saqlabQaytaOchish() {
        val p = Parametr(
            kengaytirilgan = true, uslub = "suhbat", matn = "Salom\n\n\"dunyo\"", nom = "sinov",
            sozlama = Sozlama("f1", "assistant", "warm", pace = "slow"), seed = 7, rejim = "jumla",
            pauza = 0.5, bandPauza = 2.0, misraSoni = 3, vergul = false, normalize = "", threads = 4, tezlik = 1.15f,
        )
        val (q, seedlar) = Loyiha.oqi(Loyiha.yoz(p, mapOf("kalit" to 3)))
        assertEquals(p, q)
        assertEquals(mapOf("kalit" to 3), seedlar)
    }

    /** Kompyuter versiyasidagi JSON.stringify([matn, sozlama]) bilan aynan bir xil bo'lishi shart. */
    @Test fun variantKalitiKompyuterBilanBirXil() {
        assertEquals(
            """["a/b \"c\"",{"voice":"m1","role":"narrator","manner":"book","pace":null,"serious":false,"hesitant":false}]""",
            bolakKaliti("a/b \"c\"", Sozlama()),
        )
    }

    @Test fun yaroqsizJuftlikTuzatiladi() {
        assertEquals(Sozlama("m1", "narrator", "book"), moslashtir(Sozlama("x", "narrator", "angry", "slow", false, true)))
        assertEquals(Sozlama("f1", "narrator", "news", "fast"), moslashtir(Sozlama("f1", "narrator", "news", "fast", true, false)))
    }

    @Test(expected = MatnXatosi::class) fun begonaJson() { Loyiha.oqi("{}") }

    @Test fun docx() {
        val xml = """<?xml version="1.0"?><w:document xmlns:w="x"><w:body><w:p><w:r><w:t>Birinchi </w:t></w:r><w:r><w:t>qator</w:t></w:r></w:p><w:p><w:r><w:t>Ikkinchi</w:t></w:r></w:p></w:body></w:document>"""
        val zip = ByteArrayOutputStream()
        ZipOutputStream(zip).use { it.putNextEntry(ZipEntry("word/document.xml")); it.write(xml.toByteArray()) }
        assertEquals("Birinchi qator\nIkkinchi", Fayl.docx(zip.toByteArray()))
    }

    @Test fun matnKodlashi() {
        assertEquals("salom", Fayl.matn("\uFEFFsalom".toByteArray()))
        assertEquals("Салом", Fayl.matn("Салом".toByteArray(charset("windows-1251"))))
    }
}
