@file:OptIn(ExperimentalLayoutApi::class)

package uz.ovozstudiya

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import uz.gapi.gapiring.Speech

private val ROL_NOMI = mapOf("operator" to "operator", "assistant" to "yordamçi", "assistant_formal" to "rasmiy yordamçi",
    "narrator" to "hikoyaçi", "emotional" to "hissiyotli")
private val OHANG_NOMI = mapOf("neutral" to "betaraf", "warm" to "iliq", "cheerful" to "quvnoq", "empathetic" to "hamdard",
    "calm" to "xotirjam", "dictation" to "diktant", "persuasive" to "ishontiruvçi", "brisk" to "çaqqon", "serious" to "jiddiy",
    "soothing" to "tinçlantiruvçi", "book" to "kitob", "article" to "maqola", "news" to "yangilik", "tale" to "ertak",
    "angry" to "jahldor", "upset" to "xafa", "irritated" to "asabiy", "worried" to "xavotirli", "tired" to "çarçagan",
    "sceptical" to "şubhali", "confused" to "dovdiragan", "hurried" to "şoşilgan", "joking" to "hazilkaş",
    "grateful" to "minnatdor", "curious" to "qiziquvçan", "friendly" to "döstona", "elderly" to "keksa")
private val BOLISH_NOMI = linkedMapOf("avto" to "avtomatik", "band" to "bandma-band", "misra" to "misrama-misra", "jumla" to "jumlama-jumla")

@Composable
private fun Sarlavha(matn: String) = Text(matn, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))

@Composable
private fun Chip(tanlangan: Boolean, matn: String, bos: () -> Unit) =
    FilterChip(selected = tanlangan, onClick = bos, label = { Text(matn) })

@Composable
private fun Tanlagich(nom: String, qiymatlar: List<String>, nomi: (String) -> String, tanlangan: String, tanla: (String) -> Unit) {
    var ochiq by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(nom, Modifier.weight(1f))
        Column {
            OutlinedButton(onClick = { ochiq = true }) { Text("${nomi(tanlangan)} ▾") }
            DropdownMenu(expanded = ochiq, onDismissRequest = { ochiq = false }) {
                for (q in qiymatlar) DropdownMenuItem(text = { Text(nomi(q)) }, onClick = { ochiq = false; tanla(q) })
            }
        }
    }
}

@Composable
private fun Belgi(matn: String, qiymat: Boolean, yoqiq: Boolean = true, ozgar: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled = yoqiq) { ozgar(!qiymat) }, verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = qiymat, onCheckedChange = ozgar, enabled = yoqiq)
        Text(matn)
    }
}

@Composable
private fun SonMaydoni(nom: String, qiymat: String, ozgar: (String) -> Unit) {
    var yozuv by remember(qiymat) { mutableStateOf(qiymat) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(nom, Modifier.weight(1f))
        OutlinedTextField(
            yozuv, { yozuv = it; if (it.replace(',', '.').toDoubleOrNull() != null && !it.endsWith('.') && !it.endsWith(',')) ozgar(it.replace(',', '.')) },
            Modifier.weight(0.5f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
    }
}

@Composable
fun Ekran(vm: Model) {
    val context = LocalContext.current
    val p = vm.p
    var tahrir by rememberSaveable { mutableStateOf<Int?>(null) }
    var tozalash by rememberSaveable { mutableStateOf(false) }

    val ochish = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(vm::faylOch) }
    val wav = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/wav")) { u -> u?.let { vm.saqla("wav", it) } }
    val m4a = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/mp4")) { u -> u?.let { vm.saqla("m4a", it) } }
    val srt = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/x-subrip")) { u -> u?.let { vm.saqla("srt", it) } }
    val loyiha = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { u -> u?.let(vm::loyihaSaqla) }
    val ulashish: (Intent) -> Unit = { context.startActivity(it) }

    Scaffold(
        modifier = Modifier.imePadding(),
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    if (vm.holat.isNotEmpty()) {
                        Text(vm.holat, maxLines = 3, style = MaterialTheme.typography.bodySmall,
                            color = if (vm.xato) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("holat"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = vm::oqi, enabled = !vm.band, modifier = Modifier.weight(1f)) { Text("Öqib beriş") }
                        OutlinedButton(onClick = vm::pauzaDavom, enabled = vm.ijroda) { Text(if (vm.pauzada) "Davom" else "Pauza") }
                        OutlinedButton(onClick = vm::toxtatildi, enabled = vm.ijroda || vm.band) { Text("Töxtat") }
                    }
                }
            }
        },
    ) { chet ->
        LazyColumn(
            Modifier.fillMaxWidth().padding(chet),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item("bosh") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Ovoz Studiyasi", style = MaterialTheme.typography.headlineSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip(!p.kengaytirilgan, "Standart") { vm.ozgartir(false) { it.copy(kengaytirilgan = false) } }
                        Chip(p.kengaytirilgan, "Kengaytirilgan") { vm.ozgartir(false) { it.copy(kengaytirilgan = true) } }
                    }
                    OutlinedTextField(p.nom, { n -> vm.ozgartir(false) { it.copy(nom = n) } }, Modifier.fillMaxWidth(),
                        label = { Text("Loyiha nomi") }, singleLine = true)
                }
            }

            item("matn") {
                var maydon by remember { mutableStateOf(TextFieldValue(p.matn)) }
                val qiymat = if (maydon.text == p.matn) maydon else TextFieldValue(p.matn, TextRange(p.matn.length))
                fun qoy(belgi: String) {
                    val matn = if (belgi.startsWith("[jim")) "\n$belgi\n" else " $belgi "
                    val a = qiymat.selection.min
                    val yangi = qiymat.text.replaceRange(a, qiymat.selection.max, matn)
                    maydon = TextFieldValue(yangi, TextRange(a + matn.length))
                    vm.matnQoy(yangi)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AssistChip({ ochish.launch(arrayOf("*/*")) }, { Text("Fayl oçiş") })
                        AssistChip({ vm.matnQoy(Matn.ula(p.matn)) }, { Text("Qatorlarni ulaş") })
                        AssistChip({ if (p.matn.isNotEmpty()) tozalash = true }, { Text("Tozalaş") })
                        for ((nom, belgi) in listOf("Kulgi" to "[laugh]", "Xörsiniş" to "[sigh]", "Nafas" to "[breath]", "Pauza belgisi" to "[pause]", "Jimlik" to "[jim 2]")) {
                            AssistChip({ qoy(belgi) }, { Text(nom) })
                        }
                    }
                    OutlinedTextField(
                        qiymat, { maydon = it; if (it.text != p.matn) vm.matnQoy(it.text) },
                        Modifier.fillMaxWidth().testTag("matn"), minLines = 6, maxLines = 14,
                        placeholder = { Text("Matn yoki şeʼr yozing, yoki fayl oçing (txt, pdf, docx). Şeʼr bandlarini boş qator bilan ajrating.") },
                    )
                    var sahna by rememberSaveable { mutableStateOf(false) }
                    TextButton({ sahna = !sahna }) { Text("Bir matnda bir neça ovoz (sahna) ${if (sahna) "▴" else "▾"}") }
                    if (sahna) {
                        Text("Qator boşida @ yozib, keyingi qatorlar uçun ovoz va uslubni almaştiring. Yakka @ asosiy sozlamaga qaytaradi.\n\n" +
                            "@ayol emotional curious\nYillik obunaga ötsam, qança tejayman?\n@erkak operator calm\nHozir hisoblab beraman.\n[jim 1,5]\n@\nSuhbat şu bilan tugadi.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item("sozlama") {
                val z = p.sozlama
                fun soz(f: (Sozlama) -> Sozlama) = vm.ozgartir { it.copy(sozlama = f(it.sozlama)) }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Sarlavha("Ovoz")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Chip(z.voice == "m1", "Erkak") { soz { it.copy(voice = "m1") } }
                        Chip(z.voice == "f1", "Ayol") { soz { it.copy(voice = "f1") } }
                    }
                    if (!p.kengaytirilgan) {
                        Sarlavha("Uslub")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (u in USLUBLAR) Chip(p.uslub == u.kalit, u.nom) { vm.ozgartir { it.uslubQoy(u) } }
                        }
                        if (p.uslub == "kayfiyat") {
                            Tanlagich("Kayfiyat", Speech.ROLE_MANNERS.getValue("emotional"), { OHANG_NOMI[it] ?: it }, z.manner) { m -> soz { it.copy(manner = m) } }
                        }
                    }
                    Sarlavha("Tezlik %.2f×".format(p.tezlik))
                    Slider(p.tezlik, { t -> vm.ozgartir(false) { it.copy(tezlik = Math.round(t * 20) / 20f) } }, valueRange = 0.7f..1.3f, steps = 11)

                    if (p.kengaytirilgan) {
                        HorizontalDivider()
                        Sarlavha("Ohang")
                        Tanlagich("Rol", Speech.ROLE_MANNERS.keys.toList(), { ROL_NOMI[it] ?: it }, z.role) { r -> soz { it.copy(role = r) } }
                        Tanlagich("Ohang", Speech.ROLE_MANNERS[z.role].orEmpty(), { OHANG_NOMI[it] ?: it }, z.manner) { m -> soz { it.copy(manner = m) } }
                        val suratlar = listOf("") + listOf("slow", "fast").filter { Speech.PACE_MANNERS[z.role]?.get(it)?.contains(z.manner) == true }
                        Tanlagich("Model surʼati", suratlar, { mapOf("" to "odatiy", "slow" to "sekin", "fast" to "tez").getValue(it) }, z.pace ?: "") { s ->
                            soz { it.copy(pace = s.ifEmpty { null }, serious = false, hesitant = false) }
                        }
                        Belgi("Jiddiy (maqola, yangilik)", z.serious, z.role == "narrator" && z.manner in listOf("article", "news")) { v ->
                            soz { it.copy(serious = v, pace = null) }
                        }
                        Belgi("Tabiiy ikkilaniş (yordamçi)", z.hesitant, z.role == "assistant" && z.manner != "serious") { v ->
                            soz { it.copy(hesitant = v, pace = null) }
                        }
                        SonMaydoni("Variant raqami (seed)", p.seed.toString()) { v -> v.toIntOrNull()?.let { n -> vm.ozgartir { it.copy(seed = n.coerceIn(0, 999_999)) } } }
                        SonMaydoni("Protsessor oqimlari", p.threads.toString()) { v -> v.toIntOrNull()?.let { n -> vm.ozgartir(false) { it.copy(threads = n.coerceIn(1, 8)) } } }

                        HorizontalDivider()
                        Sarlavha("Böliş va pauzalar")
                        Tanlagich("Böliş", BOLISH_NOMI.keys.toList(), { BOLISH_NOMI.getValue(it) }, p.rejim) { r -> vm.ozgartir { it.copy(rejim = r) } }
                        SonMaydoni("Banddagi misralar", p.misraSoni.toString()) { v -> v.toIntOrNull()?.let { n -> vm.ozgartir { it.copy(misraSoni = n.coerceIn(1, 20)) } } }
                        SonMaydoni("Bölaklar orasi, s", p.pauza.toString()) { v -> v.toDoubleOrNull()?.let { n -> vm.ozgartir { it.copy(pauza = n.coerceIn(0.0, 10.0)) } } }
                        SonMaydoni("Bandlar orasi, s", p.bandPauza.toString()) { v -> v.toDoubleOrNull()?.let { n -> vm.ozgartir { it.copy(bandPauza = n.coerceIn(0.0, 10.0)) } } }
                        Belgi("Misra oxirida qisqa töxtaş", p.vergul) { v -> vm.ozgartir { it.copy(vergul = v) } }
                        Belgi("Raqam va sanalar sözga aylantirilsin", p.normalize.isNotEmpty()) { v -> vm.ozgartir { it.copy(normalize = if (v) "literary" else "") } }
                        OutlinedButton(vm::korish) { Text("Ovozga nima beriladi?") }
                    }

                    HorizontalDivider()
                    Sarlavha("Saqlaş")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton({ wav.launch(vm.faylNomi("wav")) }, enabled = !vm.band) { Text("WAV") }
                        OutlinedButton({ m4a.launch(vm.faylNomi("m4a")) }, enabled = !vm.band) { Text("M4A") }
                        OutlinedButton({ srt.launch(vm.faylNomi("srt")) }, enabled = !vm.band) { Text("Subtitr") }
                        OutlinedButton({ vm.ulash("m4a", ulashish) }, enabled = !vm.band) { Text("Ulaşiş") }
                        OutlinedButton({ loyiha.launch(vm.faylNomi("ovoz.json")) }) { Text("Loyihani saqlaş") }
                    }
                }
            }

            if (vm.bolaklar.isEmpty()) {
                item("izoh") {
                    Text("“Öqib beriş”ni bossangiz, matn bölaklarga bölinib şu yerda körinadi. Har bir bölakni alohida eşitiş va boşqa variantini tanlaş mumkin.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            itemsIndexed(vm.bolaklar) { i, b ->
                val rang = if (vm.faol == i) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                Card(colors = CardDefaults.cardColors(containerColor = rang), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) {
                        Text("${i + 1}. ${b.matn}", Modifier.fillMaxWidth().clickable { vm.ijroEt(i) },
                            color = if (vm.eskirgan) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface)
                        val z = b.sozlama
                        val izoh = listOfNotNull(
                            if (z.voice == "f1") "ayol" else "erkak", ROL_NOMI[z.role], OHANG_NOMI[z.manner],
                            z.pace?.let { if (it == "slow") "sekin" else "tez" }, vm.davomlar[vm.kalit(b)]?.let { "%.1f s".format(it) },
                        ).joinToString(" · ")
                        Text(izoh, style = MaterialTheme.typography.labelSmall)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton({ vm.ijroEt(i, true) }) { Text("▶") }
                            TextButton({ vm.variant(i, -1) }) { Text("‹") }
                            Text("v${b.seed}", style = MaterialTheme.typography.labelMedium)
                            TextButton({ vm.variant(i, 1) }) { Text("›") }
                            TextButton({ tahrir = i }) { Text("✎ Tahrir") }
                        }
                    }
                }
            }

            item("muallif") {
                Text("Gapiring by Gapi (https://gapi.uz), an adaptation of Kyutai Pocket TTS, CC BY 4.0",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            }
        }
    }

    tahrir?.let { i ->
        val b = vm.bolaklar.getOrNull(i)
        if (b == null) tahrir = null else {
            var matn by remember(i) { mutableStateOf(b.matn) }
            AlertDialog(
                onDismissRequest = { tahrir = null },
                title = { Text("${i + 1}-bölak matni") },
                text = { OutlinedTextField(matn, { matn = it }, minLines = 3) },
                confirmButton = { TextButton({ vm.tahrirla(i, matn); tahrir = null }) { Text("Saqlaş") } },
                dismissButton = { TextButton({ tahrir = null }) { Text("Bekor qiliş") } },
            )
        }
    }

    if (tozalash) {
        AlertDialog(
            onDismissRequest = { tozalash = false },
            title = { Text("Matnni tozalaşmi?") },
            text = { Text("Yozilgan matn öçiriladi.") },
            confirmButton = { TextButton({ vm.tozala(); tozalash = false }) { Text("Tozalaş") } },
            dismissButton = { TextButton({ tozalash = false }) { Text("Bekor qiliş") } },
        )
    }

    vm.aytilishi?.let { matn ->
        AlertDialog(
            onDismissRequest = vm::korishYop,
            title = { Text("Ovozga beriladigan matn") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { Text(matn) } },
            confirmButton = { TextButton(vm::korishYop) { Text("Yopiş") } },
        )
    }
}
