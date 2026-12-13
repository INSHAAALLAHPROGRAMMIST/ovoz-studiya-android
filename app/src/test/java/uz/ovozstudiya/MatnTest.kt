package uz.ovozstudiya

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SHER = """Tong otib shaharda chiroqlar so'ndi
Bog'dagi daraxtga qushchalar qo'ndi
Onam derazani ochib qaradi
Quyosh ham uyg'onib, sochin taradi"""

class MatnTest {
    @Test fun alifbo() {
        assertEquals("Shu ko'p g'o'za, chiroyli qoshiq", Matn.alifbo("Şu köp ğöza, çiroyli qoşiq"))
        assertEquals("SHAHAR Chorsu ISH KO'CHA", Matn.alifbo("ŞAHAR Çorsu ISH KÖÇA"))
        assertEquals("o'zbek", Matn.alifbo("ö'zbek"))
    }

    @Test fun sozYoqolmaydi() {
        for (rejim in listOf("avto", "misra", "band", "jumla")) {
            val natija = Matn.bol(SHER, rejim = rejim, vergul = false).joinToString(" ") { it.matn }
            assertEquals(rejim, SHER.split(Regex("\\s+")), natija.split(" "))
        }
    }

    @Test fun uzunMatnBolinadi() {
        assertTrue(Matn.bol("soz ".repeat(300)).all { it.matn.length <= Matn.ENG_UZUN })
        assertTrue(Matn.bol(List(10) { SHER }.joinToString("\n")).size > 1)
    }

    @Test fun faqatBoshQatorAjratadi() {
        val abzas = "Bugun biz yangi mavzuni\nboshlaymiz. U juda qiziq va\nfoydali. ".repeat(4).trim()
        for (rejim in listOf("avto", "band")) {
            val b = Matn.bol("$abzas\n\nEndi ikkinchi qism. Savol bering.", rejim = rejim, bandPauza = 1.0)
            assertEquals(rejim, 2, b.size)
            assertEquals(rejim, "Endi ikkinchi qism. Savol bering.", b[1].matn)
            assertEquals(rejim, abzas.split(Regex("\\s+")), b[0].matn.split(" "))
            assertEquals(rejim, 1.0, b[0].pauza, 0.0)
        }
    }

    @Test fun judaUzunBoshQatorsizMatnGapOxiridaKesiladi() {
        val b = Matn.bol("Bu gap taxminan o'ttiz belgili. ".repeat(80))
        assertTrue(b.size > 1)
        assertTrue(b.all { it.matn.endsWith(".") && it.matn.length <= Matn.ENG_UZUN })
    }

    @Test fun uzunPauzaFaqatBoshQatorda() {
        val b = Matn.bol("$SHER\n\n$SHER", rejim = "band", misraSoni = 2, pauza = 0.3, bandPauza = 1.0)
        assertEquals(listOf(0.3, 1.0, 0.3, 0.0), b.map { it.pauza })
    }

    @Test fun jimlik() {
        val b = Matn.bol("[jim 2]\nbir\n[jim 1,5]\nikki", rejim = "misra", pauza = 0.3)
        assertEquals(2.0, b[0].oldin, 1e-9)
        assertEquals(1.8, b[0].pauza, 1e-9)
    }

    @Test fun sahna() {
        val b = Matn.bol("@ayol emotional curious\nSalom\n@erkak operator calm\nAssalomu alaykum\n@\nTamom")
        assertEquals(
            listOf("f1/emotional/curious", "m1/operator/calm", "m1/narrator/book"),
            b.map { "${it.sozlama.voice}/${it.sozlama.role}/${it.sozlama.manner}" },
        )
    }

    @Test(expected = MatnXatosi::class) fun yaroqsizJuftlik() { Matn.bol("@narrator angry\nSalom") }

    @Test fun subtitr() {
        val srt = Matn.subtitr(listOf(Matn.Subtitr("Bir [laugh] ikki", 0.5, 2.0, 1.0), Matn.Subtitr("Uch", 0.0, 1.0, 0.0)))
        assertTrue(srt.contains("00:00:00,500 --> 00:00:02,500\nBir ikki"))
        assertTrue(srt.contains("00:00:03,500 --> 00:00:04,500\nUch"))
    }

    @Test fun qatorlarniUlash() {
        assertEquals("uzilgan qator va davomi\n\nyangi abzas", Matn.ula("uzilgan qa-\ntor va\ndavomi\n\nyangi\nabzas"))
    }
}
