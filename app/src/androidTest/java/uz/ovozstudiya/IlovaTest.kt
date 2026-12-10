package uz.ovozstudiya

import android.content.pm.PackageManager
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Emulyatorda haqiqiy model bilan: ovoz chiqarish, saqlash va ekran. */
@RunWith(AndroidJUnit4::class)
class IlovaTest {
    @get:Rule val oyna = createAndroidComposeRule<MainActivity>()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun modelGapiradiVaM4aYoziladi() = runBlocking {
        val matn = "25-noyabr soat 14:30 da uchrashamiz."
        val bolaklar = Matn.bol(matn, tayyorla = Raqam::tayyorla)
        val audio = Dvigatel.ovoz(context, bolaklar[0], 2)
        val soniya = audio.size.toDouble() / Dvigatel.NAMUNA
        val choqqi = audio.maxOf { abs(it) }
        Log.i("OvozSinov", "aytildi: ${bolaklar[0].matn} -> $soniya s, cho'qqi $choqqi")
        assertTrue("juda qisqa: $soniya", soniya > 2.0)
        assertTrue("jim: $choqqi", choqqi > 0.05f)

        val fayl = File(context.cacheDir, "sinov.m4a")
        Eksport.m4a(audio, fayl)
        val e = MediaExtractor()
        e.setDataSource(fayl.path)
        val davom = e.getTrackFormat(0).getLong(MediaFormat.KEY_DURATION) / 1e6
        e.release()
        assertTrue("m4a davomiyligi $davom, kutilgani $soniya", abs(davom - soniya) < 0.3)
    }

    @Test fun oqibBerishTugmasiBolaklarniTayyorlaydi() {
        oyna.onNodeWithTag("matn").performTextReplacement("Tong otib chiroqlar so'ndi")
        oyna.onNodeWithText("Öqib beriş").performClick()
        oyna.waitUntil(120_000) { oyna.onAllNodes(hasTestTag("holat") and hasText("Tayyor: 1 bölak", substring = true)).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Matn hali bo'laklanmagan holda to'g'ridan-to'g'ri saqlash ham oxirigacha borishi kerak. */
    @Test fun bolaklanmaganMatnSaqlanadi() {
        val fayl = File(context.cacheDir, "saqlash.wav").apply { delete() }
        var vm: Model? = null
        oyna.activityRule.scenario.onActivity { a ->
            vm = ViewModelProvider(a)[Model::class.java]
            vm!!.matnQoy("Saqlash sinovi")
            vm!!.saqla("wav", Uri.fromFile(fayl))
        }
        oyna.waitUntil(120_000) { vm!!.holat.startsWith("Saqlandi") || vm!!.xato }
        assertFalse(vm!!.holat, vm!!.xato)
        assertTrue("fayl hajmi ${fayl.length()}", fayl.length() > 20_000)
    }

    @Test fun internetRuxsatiYoq() {
        @Suppress("DEPRECATION")
        val ruxsatlar = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse(ruxsatlar.contains("android.permission.INTERNET"))
        assertEquals("uz.ovozstudiya", context.packageName)
    }
}
