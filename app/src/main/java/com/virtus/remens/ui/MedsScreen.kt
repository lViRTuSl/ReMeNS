package com.virtus.remens.ui

import com.virtus.remens.data.L.t
import com.virtus.remens.data.L.tf
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.virtus.remens.data.AppData
import com.virtus.remens.data.DrugList
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import kotlinx.coroutines.launch
import com.virtus.remens.data.DoseStatus
import com.virtus.remens.data.FoodRule
import com.virtus.remens.data.MedCategory
import com.virtus.remens.data.MedDb
import com.virtus.remens.data.Medication
import com.virtus.remens.data.ScheduleType
import com.virtus.remens.domain.Actions
import com.virtus.remens.domain.CycleEngine
import com.virtus.remens.domain.MedEngine
import com.virtus.remens.scan.Scan
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun MedsScreen(data: AppData, nav: Nav, modifier: Modifier) {
    val ctx = LocalContext.current
    val info = remember(data) { CycleEngine.analyze(data) }
    val today = info.today
    var tab by remember { mutableIntStateOf(0) }
    val warnings = remember(data) { MedEngine.warnings(data) }
    var prnAsk by remember { mutableStateOf<Pair<Medication, String>?>(null) }

    Column(modifier) {
        TabRow(selectedTabIndex = tab) {
            listOf(t("Bugün"), t("Tümü"), tf("Uyarılar ({0})", warnings.size)).forEachIndexed { i, t -> Tab(selected = tab == i, onClick = { tab = i }, text = { Text(t) }) }
        }
        LazyColumn(Modifier.fillMaxWidth()) {
            when (tab) {
                0 -> {
                    val plan = MedEngine.plan(data, info, today)
                    val a7 = MedEngine.adherence(data, info, 7)
                    val a30 = MedEngine.adherence(data, info, 30)
                    item {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                Scan.barcode(ctx) { code ->
                                    if (code == null) return@barcode
                                    val m = data.meds.firstOrNull { it.barcode.isNotBlank() && it.barcode == code }
                                    if (m == null) { nav.push(Route.MedEdit("barcode:${code}")); return@barcode }
                                    if (m.type == ScheduleType.PRN) {
                                        val w = MedEngine.prnCheck(data, m, LocalDateTime.now())
                                        if (w == null) { Actions.takePrn(m.id); Toast.makeText(ctx, "${m.name} ✓", Toast.LENGTH_SHORT).show() } else prnAsk = m to w
                                    } else {
                                        val due = MedEngine.plan(data, info, today).firstOrNull { it.med.id == m.id && it.event == null }
                                        if (due != null) { Actions.setDose(m.id, today, due.slot, DoseStatus.TAKEN); Toast.makeText(ctx, "${m.name} ${due.slot} ✓", Toast.LENGTH_SHORT).show() }
                                        else Toast.makeText(ctx, tf("{0}: bugün bekleyen doz yok", m.name), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }) { Text(t("Barkodla \"Aldım\"")) }
                        }
                    }
                    item {
                        Section(t("Uyum")) {
                            Kv(t("Son 7 gün"), a7?.let { "%${it}" } ?: "-")
                            Kv(t("Son 30 gün"), a30?.let { "%${it}" } ?: "-")
                        }
                    }
                    if (plan.isEmpty()) item { Section("") { Text(t("Bugün planlı doz yok. + ile ilaç, vitamin veya takviye ekle.")) } }
                    plan.groupBy { it.slot }.forEach { (slot, items) ->
                        item {
                            Section(slot) {
                                items.forEach { p ->
                                    val st = p.event?.status
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(p.med.name, fontWeight = FontWeight.Medium)
                                            val extra = listOfNotNull(p.med.doseText, p.med.food.takeIf { it != FoodRule.ANY }?.label).joinToString(" · ")
                                            Text(extra, style = MaterialTheme.typography.bodySmall)
                                        }
                                        when (st) {
                                            DoseStatus.TAKEN -> TextButton(onClick = { Actions.setDose(p.med.id, today, p.slot, null) }) { Text(t("✓ Alındı"), color = Pal.ok) }
                                            DoseStatus.SKIPPED -> TextButton(onClick = { Actions.setDose(p.med.id, today, p.slot, null) }) { Text(t("Atlandı")) }
                                            null -> Row {
                                                TextButton(onClick = { Actions.setDose(p.med.id, today, p.slot, DoseStatus.SKIPPED) }) { Text(t("Atla")) }
                                                Button(onClick = { Actions.setDose(p.med.id, today, p.slot, DoseStatus.TAKEN) }) { Text(t("Aldım")) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    val prn = MedEngine.prnToday(data, today)
                    if (prn.isNotEmpty()) item {
                        Section(t("Gerektiğinde kullanılanlar")) {
                            prn.forEach { (m, c) ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(m.name, fontWeight = FontWeight.Medium)
                                        val lim = if (m.maxPerDay > 0) tf(" / üst sınır {0}", m.maxPerDay) else ""
                                        Text(tf("Bugün {0} doz{1}", c, lim), style = MaterialTheme.typography.bodySmall)
                                    }
                                    AssistChip(onClick = {
                                        val w = MedEngine.prnCheck(data, m, LocalDateTime.now())
                                        if (w == null) Actions.takePrn(m.id) else prnAsk = m to w
                                    }, label = { Text(t("Aldım")) })
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (data.meds.isEmpty()) item { Section("") { Text(t("Henüz ilaç yok. Sağ alttaki + ile ekle.")) } }
                    MedCategory.entries.forEach { cat ->
                        val list = data.meds.filter { it.category == cat }
                        if (list.isNotEmpty()) item {
                            Section(cat.label) {
                                list.forEach { m ->
                                    Column(Modifier.fillMaxWidth().clickable { nav.push(Route.MedEdit(m.id)) }.padding(vertical = 6.dp)) {
                                        Text(m.name + if (!m.active) t(" (pasif)") else "", fontWeight = FontWeight.Medium)
                                        val sched = when (m.type) {
                                            ScheduleType.PRN -> t("Gerektiğinde")
                                            ScheduleType.INTERVAL -> tf("Her {0} saatte bir", m.intervalHours)
                                            else -> "${m.type.label} · ${m.times.joinToString()}"
                                        }
                                        Text(sched, style = MaterialTheme.typography.bodySmall)
                                        val badges = mutableListOf<String>()
                                        MedEngine.stockDaysLeft(m, info)?.let { badges += tf("Stok ~{0} gün", it) }
                                        if (m.stock >= 0 && m.type == ScheduleType.PRN) badges += "Stok ${m.stock}"
                                        MedEngine.courseEnd(m)?.let { e ->
                                            val left = CycleEngine.between(today, e) + 1
                                            badges += if (left > 0) tf("Kur: {0} gün kaldı", left) else t("Kur bitti")
                                        }
                                        if (m.expiry.isNotBlank()) badges += "SKT ${m.expiry}"
                                        if (badges.isNotEmpty()) Text(badges.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (warnings.isEmpty()) item { Section("") { Text(t("Kayıtlı ilaçların arasında bilinen bir uyarı bulunamadı.")) } }
                    warnings.forEach { w -> item { AlertCard(w.level, w.title, w.text) } }
                    item {
                        Text(
                            t("Uyarılar yaygın bilinen etkileşimleri kapsar; tam liste değildir. Yeni ilaca başlamadan önce eczacına danış."),
                            Modifier.padding(16.dp), style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(90.dp)) }
        }
    }
    prnAsk?.let { (m, w) ->
        AlertDialog(
            onDismissRequest = { prnAsk = null }, title = { Text("Dikkat: ${m.name}") },
            text = { Text(tf("{0}\n\nYine de kaydetmek istiyor musun?", w)) },
            confirmButton = { TextButton(onClick = { Actions.takePrn(m.id); prnAsk = null }) { Text(t("Kaydet")) } },
            dismissButton = { TextButton(onClick = { prnAsk = null }) { Text(t("Vazgeç")) } }
        )
    }
}

@Composable
fun MedEditScreen(data: AppData, id: String?, nav: Nav) {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val newBarcode = id?.takeIf { it.startsWith("barcode:") }?.removePrefix("barcode:")
    val editId = if (newBarcode != null) null else id
    val s = data.settings
    val wake = MedEngine.t(s.wake); val sleep = MedEngine.t(s.sleep)
    fun fmt(t: java.time.LocalTime) = "%02d:%02d".format(t.hour, t.minute)
    val defTimes = mapOf(
        1 to listOf(fmt(wake.plusHours(1))),
        2 to listOf(fmt(wake.plusHours(1)), fmt(sleep.minusHours(2))),
        3 to listOf(fmt(wake.plusHours(1)), "15:00", fmt(sleep.minusHours(2)))
    )
    val orig = remember(id) {
        data.meds.firstOrNull { it.id == editId }
            ?: Medication(startDate = LocalDate.now().toString(), barcode = newBarcode ?: "", times = defTimes[1]!!, doseText = "")
    }
    var m by remember(id) { mutableStateOf(orig) }
    var query by remember { mutableStateOf("") }
    var stockText by remember(id) { mutableStateOf(if (orig.stock >= 0) orig.stock.toString() else "") }
    var confirmDelete by remember { mutableStateOf(false) }
    var advanced by remember { mutableStateOf(editId != null && (orig.type !in setOf(ScheduleType.DAILY, ScheduleType.PRN) || orig.times.size > 3)) }
    // Hibrit arama durumu
    var lookupCode by remember { mutableStateOf<String?>(null) }
    var candidates by remember { mutableStateOf<List<com.virtus.remens.scan.DrugCandidate>>(emptyList()) }
    var geminiBusy by remember { mutableStateOf(false) }
    var ocr by remember { mutableStateOf<Scan.OcrResult?>(null) }
    var ocrBusy by remember { mutableStateOf(false) }

    fun apply(c: com.virtus.remens.scan.DrugCandidate) {
        m = m.copy(name = c.name, ingredient = c.ingredient.ifBlank { m.ingredient }, strength = c.strength.ifBlank { m.strength },
            form = c.form.ifBlank { m.form }, category = c.category ?: m.category)
        lookupCode = null; candidates = emptyList()
    }
    fun lookup(code: String) {
        lookupCode = code
        m = m.copy(barcode = code)
        candidates = listOfNotNull(com.virtus.remens.scan.OnlineLookup.local(ctx, code))
        if (com.virtus.remens.scan.OnlineLookup.geminiAvailable()) {
            geminiBusy = true
            scope.launch {
                val g = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { com.virtus.remens.scan.OnlineLookup.gemini(code) }.getOrNull() }
                if (g != null) candidates = candidates + g
                geminiBusy = false
            }
        }
    }
    androidx.compose.runtime.LaunchedEffect(newBarcode) { if (newBarcode != null) lookup(newBarcode) }
    val photo = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) { ocrBusy = true; Scan.recognize(bmp) { r -> ocr = r; ocrBusy = false
            if (r != null) m = m.copy(strength = m.strength.ifBlank { r.strength }, expiry = m.expiry.ifBlank { r.expiry }) } }
    }
    val warnings = remember(m, data) { MedEngine.warnings(data, m).filter { w -> m.name.isNotBlank() && (w.text.contains(m.name) || w.title.contains(m.name)) } }
    val info = MedDb.infoFor(m)
    val freq = when { m.type == ScheduleType.PRN -> 0; m.type == ScheduleType.DAILY && m.times.size in 1..3 -> m.times.size; else -> -1 }
    val valid = m.name.isNotBlank() && (m.type == ScheduleType.PRN || m.times.isNotEmpty())

    Scaffold(topBar = {
        BackBar(if (editId == null) t("İlaç / takviye ekle") else t("Düzenle"), nav.pop) {
            TextButton(enabled = valid, onClick = {
                Actions.saveMed(m.copy(stock = stockText.toIntOrNull() ?: -1, startDate = m.startDate.ifBlank { LocalDate.now().toString() })); nav.pop()
            }) { Text(t("Kaydet")) }
        }
    }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState())) {
            if (editId == null) Section(t("Hızlı ekle")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { Scan.barcode(ctx) { c -> if (c != null) lookup(c) } }) { Text(t("Karekod / barkod okut")) }
                    OutlinedButton(onClick = { photo.launch(null) }) { Text(t("Kutu fotoğrafı")) }
                }
                if (DrugList.count(ctx) == 0) Text(t("İpucu: Ben > İlaç listesi bölümünden TİTCK listesini yüklersen karekod internetsiz tanınır."), style = MaterialTheme.typography.bodySmall)
                lookupCode?.let { code ->
                    Text(tf("Karekod: {0}", code), style = MaterialTheme.typography.bodySmall)
                    if (candidates.isEmpty() && !geminiBusy) Text(t("Bu karekod için sonuç bulunamadı. Adı elle yazabilir ya da web'de arayabilirsin."))
                    candidates.forEach { c ->
                        Card(Modifier.fillMaxWidth().clickable { apply(c) }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                            Column(Modifier.padding(12.dp)) {
                                Text(t(c.source), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(c.name, fontWeight = FontWeight.SemiBold)
                                val det = listOf(c.ingredient, c.strength, c.form).filter { it.isNotBlank() }.joinToString(" · ")
                                if (det.isNotBlank()) Text(det, style = MaterialTheme.typography.bodySmall)
                                if (c.note.isNotBlank()) Text(t(c.note), style = MaterialTheme.typography.labelSmall)
                                Text(t("Seçmek için dokun"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    if (geminiBusy) Text(t("İnternette aranıyor…"), style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { com.virtus.remens.scan.OnlineLookup.openWebSearch(ctx, code) }) { Text(t("Web'de ara")) }
                        TextButton(onClick = { lookupCode = null; candidates = emptyList() }) { Text(t("Elle gir")) }
                    }
                    if (!com.virtus.remens.scan.OnlineLookup.geminiAvailable())
                        Text(t("İnternetten otomatik bulma için Ben > Asistan ve yapay zekâ bölümüne Gemini anahtarı gir."), style = MaterialTheme.typography.labelSmall)
                }
                if (ocrBusy) Text(t("Metin okunuyor…"))
                ocr?.let { r ->
                    if (r.matches.isEmpty()) Text(t("Kutudan tanınan ilaç yok; adı elle yaz."), style = MaterialTheme.typography.bodySmall)
                    r.matches.forEach { mi ->
                        Text("• ${mi.name}", Modifier.fillMaxWidth().clickable {
                            m = m.copy(name = mi.name, ingredient = mi.ingredient, category = mi.category, form = mi.form); ocr = null
                        }.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Section(t("İlaç")) {
                TextF(t("İlacın adı"), m.name) { m = m.copy(name = it); query = it }
                if (editId == null && query.length >= 2) {
                    val sugg = MedDb.search(query).map { com.virtus.remens.scan.DrugCandidate("ReMeNS listesi", it.name, it.ingredient, "", it.form, it.category) } +
                        com.virtus.remens.scan.OnlineLookup.localByName(ctx, query)
                    sugg.take(8).forEach { c ->
                        Text("${c.name}  ·  ${t(c.source)}", Modifier.fillMaxWidth().clickable { apply(c); query = "" }.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                TextF(t("Doz (ör. 1 tablet, 500 mg, 5 ml)"), m.doseText) { m = m.copy(doseText = it) }
                info?.info?.takeIf { it.isNotBlank() }?.let { Text("ℹ $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
            }
            Section(t("Ne sıklıkla?")) {
                SingleChips(listOf(1 to t("Günde 1"), 2 to t("Günde 2"), 3 to t("Günde 3"), 0 to t("Gerektiğinde")), freq) { f ->
                    m = if (f == 0) m.copy(type = ScheduleType.PRN) else m.copy(type = ScheduleType.DAILY, times = defTimes[f]!!)
                }
                if (m.type != ScheduleType.PRN) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    m.times.forEachIndexed { i, tm ->
                        TimeButton("", tm) { nt -> m = m.copy(times = m.times.toMutableList().also { it[i] = nt }.distinct().sorted()) }
                    }
                }
            }
            Section(t("Kaç gün kullanılacak?")) {
                SingleChips(listOf(0 to t("Sürekli"), 3 to "3", 5 to "5", 7 to "7", 10 to "10", 14 to "14", 30 to "30"), m.courseDays) { m = m.copy(courseDays = it) }
                Stepper(t("Gün sayısı (0 = sürekli)"), m.courseDays, 0..365, suffix = t(" gün")) { m = m.copy(courseDays = it) }
                MedEngine.courseEnd(m.copy(startDate = m.startDate.ifBlank { LocalDate.now().toString() }))?.let {
                    Text(tf("Son doz günü: {0}", it.long()), style = MaterialTheme.typography.bodySmall)
                }
            }
            warnings.forEach { AlertCard(it.level, it.title, it.text) }
            TextButton(onClick = { advanced = !advanced }, modifier = Modifier.padding(horizontal = 12.dp)) {
                Text(if (advanced) t("▲ Gelişmiş ayarları gizle") else t("▼ Gelişmiş ayarlar (plan türü, stok, son kullanma, barkod…)"))
            }
            if (advanced) {
                Section(t("Bilgiler")) {
                    TextF(t("Etken madde"), m.ingredient) { m = m.copy(ingredient = it) }
                    TextF(t("Güç (ör. 500 mg)"), m.strength) { m = m.copy(strength = it) }
                    Text(t("Kategori"))
                    SingleChips(MedCategory.entries.map { it to it.label }, m.category) { m = m.copy(category = it) }
                    Text(t("Form"))
                    SingleChips(MedDb.forms.map { it to it }, m.form) { m = m.copy(form = it) }
                }
                Section(t("Kullanım planı")) {
                    SingleChips(ScheduleType.entries.map { it to it.label }, m.type) { m = m.copy(type = it) }
                    when (m.type) {
                        ScheduleType.INTERVAL -> Stepper(t("Kaç saatte bir"), m.intervalHours, 1..24, suffix = t(" sa")) { m = m.copy(intervalHours = it) }
                        ScheduleType.WEEKLY -> {
                            val days = listOf(1 to t("Pt"), 2 to t("Sa"), 3 to t("Ça"), 4 to t("Pe"), 5 to t("Cu"), 6 to t("Ct"), 7 to t("Pz"))
                            MultiChips(days.map { it.second }, days.filter { it.first in m.weekdays }.map { it.second }.toSet()) { sel ->
                                m = m.copy(weekdays = days.filter { it.second in sel }.map { it.first }.toSet())
                            }
                        }
                        ScheduleType.CYCLE_DAYS -> {
                            Stepper(t("Döngünün başlangıç günü"), m.cycleFrom, 1..60) { m = m.copy(cycleFrom = it, cycleTo = maxOf(it, m.cycleTo)) }
                            Stepper(t("Döngünün bitiş günü"), m.cycleTo, 1..60) { m = m.copy(cycleTo = maxOf(it, m.cycleFrom)) }
                        }
                        ScheduleType.PACK -> {
                            Stepper(t("Aktif gün"), m.packActive, 1..84) { m = m.copy(packActive = it) }
                            Stepper(t("Ara gün"), m.packBreak, 0..28) { m = m.copy(packBreak = it) }
                            Stepper(t("Aktif dönemde kaç günde bir"), m.packEvery, 1..28) { m = m.copy(packEvery = it) }
                        }
                        ScheduleType.EVERY_N_DAYS -> Stepper(t("Kaç günde bir"), m.everyNDays, 1..365) { m = m.copy(everyNDays = it) }
                        ScheduleType.PRN -> {
                            Stepper(t("Günlük üst sınır (0 = yok)"), m.maxPerDay, 0..12) { m = m.copy(maxPerDay = it) }
                            Stepper(t("İki doz arası en az"), m.minHoursBetween, 0..24, suffix = t(" sa")) { m = m.copy(minHoursBetween = it) }
                        }
                        ScheduleType.DAILY -> {}
                    }
                    if (m.type != ScheduleType.PRN) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        m.times.forEachIndexed { i, tm ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TimeButton("", tm) { nt -> m = m.copy(times = m.times.toMutableList().also { it[i] = nt }.distinct().sorted()) }
                                if (m.times.size > 1) IconButton(onClick = { m = m.copy(times = m.times.filterIndexed { j, _ -> j != i }) }) { Icon(Icons.Default.Close, t("Sil")) }
                            }
                        }
                        if (m.type != ScheduleType.INTERVAL) OutlinedButton(onClick = { m = m.copy(times = (m.times + "21:00").distinct().sorted()) }) { Text(t("+ Saat")) }
                    }
                    Text(t("Yemekle ilişkisi"))
                    SingleChips(FoodRule.entries.map { it to it.label }, m.food) { m = m.copy(food = it) }
                    DateButton(t("Başlangıç"), m.startDate.toDate()) { m = m.copy(startDate = it.toString()) }
                    SwitchRow(t("Hatırlatma gönder"), m.remind) { m = m.copy(remind = it) }
                    SwitchRow(t("Aktif"), m.active) { m = m.copy(active = it) }
                }
                Section(t("Stok ve son kullanma")) {
                    NumField(t("Elimdeki adet (boş = takip etme)"), stockText, Modifier.fillMaxWidth(), decimal = false) { stockText = it }
                    Stepper(t("Her dozda kullanılan adet"), m.perDose, 1..10) { m = m.copy(perDose = it) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DateButton(t("Son kullanma"), m.expiry.toDate()) { m = m.copy(expiry = it.toString()) }
                        if (m.expiry.isNotBlank()) TextButton(onClick = { m = m.copy(expiry = "") }) { Text(t("Temizle")) }
                    }
                }
                Section(t("Barkod")) {
                    Text(if (m.barcode.isBlank()) t("Barkod eşlenmedi. Eşlersen kutuyu okutarak dozu işaretleyebilirsin.") else tf("Barkod: {0}", m.barcode), style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { Scan.barcode(ctx) { c -> if (c != null) m = m.copy(barcode = c) } }) { Text(t("Barkod okut")) }
                }
                Section(t("Not")) { TextF(t("Not (ör. doktorun talimatı)"), m.notes, singleLine = false) { m = m.copy(notes = it) } }
            }
            if (editId != null) OutlinedButton(onClick = { confirmDelete = true }, Modifier.fillMaxWidth().padding(16.dp)) { Text(t("İlacı sil")) }
            Button(enabled = valid, onClick = {
                Actions.saveMed(m.copy(stock = stockText.toIntOrNull() ?: -1, startDate = m.startDate.ifBlank { LocalDate.now().toString() })); nav.pop()
            }, modifier = Modifier.fillMaxWidth().padding(16.dp)) { Text(t("Kaydet")) }
            Spacer(Modifier.height(40.dp))
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false }, title = { Text(t("Silinsin mi?")) },
        text = { Text(tf("{0} ve tüm doz geçmişi silinecek.", m.name)) },
        confirmButton = { TextButton(onClick = { Actions.deleteMed(m.id); confirmDelete = false; nav.pop() }) { Text(t("Sil")) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(t("Vazgeç")) } }
    )
}
