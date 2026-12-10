package uz.ovozstudiya

import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.util.zip.ZipInputStream
import javax.xml.parsers.SAXParserFactory
import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler

/** txt/md va docx o'qish (PDF Android kutubxonasini talab qiladi, u Model.kt'da). */
object Fayl {
    fun matn(baytlar: ByteArray): String = try {
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(baytlar)).toString().removePrefix("﻿")
    } catch (e: CharacterCodingException) {
        String(baytlar, Charset.forName("windows-1251"))
    }

    fun docx(baytlar: ByteArray): String {
        ZipInputStream(ByteArrayInputStream(baytlar)).use { zip ->
            while (true) {
                val e = zip.nextEntry ?: break
                if (e.name != "word/document.xml") continue
                val out = StringBuilder()
                val parser = SAXParserFactory.newInstance().newSAXParser()
                parser.parse(zip, object : DefaultHandler() {
                    private var matnda = false
                    override fun startElement(uri: String?, local: String?, q: String, a: Attributes?) {
                        when (q) {
                            "w:t" -> matnda = true
                            "w:br" -> out.append('\n')
                            "w:tab" -> out.append(' ')
                        }
                    }
                    override fun endElement(uri: String?, local: String?, q: String) {
                        if (q == "w:t") matnda = false
                        if (q == "w:p") out.append('\n')
                    }
                    override fun characters(ch: CharArray, start: Int, length: Int) {
                        if (matnda) out.append(ch, start, length)
                    }
                })
                return out.toString().trim()
            }
        }
        throw MatnXatosi("Bu docx faylda matn topilmadi.")
    }

    fun tozaNom(nom: String): String =
        nom.replace(Regex("""[\\/:*?"<>|\x00-\x1f]"""), " ").trim().trim('.').take(60).ifBlank { "ovoz" }
}
