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
        assertTrue(Matn.bol(List(5) { SHER }.joinToString("\n")).size > 1)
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
