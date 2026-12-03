package com.virtus.remens.ui

import com.virtus.remens.data.L.t
import com.virtus.remens.data.L.tf
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.virtus.remens.data.AppData
import com.virtus.remens.data.DoseStatus
import com.virtus.remens.domain.Actions
import com.virtus.remens.domain.CycleEngine
import com.virtus.remens.domain.DayKind
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(data: AppData, nav: Nav, modifier: Modifier) {
    val info = remember(data) { CycleEngine.analyze(data) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var sel by remember { mutableStateOf(LocalDate.now()) }
    val first = month.atDay(1)
    val last = month.atEndOfMonth()
    val kinds = remember(data, month) { CycleEngine.dayKinds(data, info, first.minusDays(7), last.plusDays(7)) }
    val fmt = DateTimeFormatter.ofPattern("MMMM yyyy", TR)

    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, t("Önceki ay")) }
            Text(month.format(fmt).replaceFirstChar { it.uppercase() }, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, t("Sonraki ay")) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            listOf(t("Pt"), t("Sa"), t("Ça"), t("Pe"), t("Cu"), t("Ct"), t("Pz")).forEach {
                Text(it, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.labelMedium)
            }
        }
        val offset = first.dayOfWeek.value - 1
        val cells = offset + month.lengthOfMonth()
        val rows = (cells + 6) / 7
        val onSurface = MaterialTheme.colorScheme.onSurface
        val primary = MaterialTheme.colorScheme.primary
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                for (c in 0 until 7) {
                    val idx = r * 7 + c - offset
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                        if (idx in 0 until month.lengthOfMonth()) {
                            val day = first.plusDays(idx.toLong())
                            val k = kinds[day] ?: DayKind.NONE
                            val bg = when (k) {
                                DayKind.PERIOD -> Pal.period
                                DayKind.PREDICTED -> Pal.periodSoft
                                DayKind.FERTILE -> Pal.fertile
                                DayKind.OVULATION -> Pal.ovulation
                                DayKind.SPOTTING -> Pal.spotting
                                DayKind.NONE -> Color.Transparent
                            }
                            val fg = if (k == DayKind.PERIOD || k == DayKind.OVULATION) Color.White else onSurface
                            var m = Modifier.size(42.dp).clip(CircleShape).background(bg)
                            if (day == info.today) m = m.border(2.dp, primary, CircleShape)
                            if (day == sel) m = m.border(3.dp, onSurface, CircleShape)
                            Box(m.clickable { sel = day }, contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("${day.dayOfMonth}", color = fg, fontWeight = if (day == info.today) FontWeight.Bold else FontWeight.Normal)
                                    if (data.logs.containsKey(day.toString())) Box(Modifier.size(4.dp).clip(CircleShape).background(fg))
                                }
                            }
                        }
                    }
                }
            }
        }
        FlowRow(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Legend(Pal.period, t("Regl")); Legend(Pal.periodSoft, t("Tahmini regl")); Legend(Pal.fertile, t("Verimli"))
            Legend(Pal.ovulation, t("Ovulasyon")); Legend(Pal.spotting, t("Lekelenme"))
        }

        val l = data.logs[sel.toString()]
        Section(sel.long()) {
            val k = kinds[sel] ?: DayKind.NONE
            Text(when (k) {
                DayKind.PERIOD -> t("Regl günü")
                DayKind.PREDICTED -> t("Tahmini regl günü")
                DayKind.FERTILE -> t("Tahmini verimli gün")
                DayKind.OVULATION -> t("Tahmini ovulasyon")
                DayKind.SPOTTING -> t("Regl dışı kanama/lekelenme")
                DayKind.NONE -> t("Özel durum yok")
            }, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (l != null) {
                val parts = mutableListOf<String>()
                if (l.flow > 0) parts += tf("Akış {0}", flowLabel(l.flow))
                if (l.pain > 0) parts += tf("Ağrı {0}/10", l.pain)
                if (l.symptoms.isNotEmpty()) parts += l.symptoms.joinToString { com.virtus.remens.data.L.t(it) }
                if (l.moods.isNotEmpty()) parts += l.moods.joinToString { com.virtus.remens.data.L.t(it) }
                l.bbt?.let { parts += tf("BBT {0} °C", it) }
                if (l.note.isNotBlank()) parts += "Not: ${l.note}"
                Text(parts.joinToString(" · ").ifBlank { t("Kayıt var") })
            }
            val doses = data.doses.filter { it.date == sel.toString() }
            if (doses.isNotEmpty()) {
                val taken = doses.count { it.status == DoseStatus.TAKEN }
                Text(tf("İlaç: {0} alındı, {1} atlandı", taken, doses.size - taken), style = MaterialTheme.typography.bodySmall)
            }
            if (!sel.isAfter(LocalDate.now())) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { nav.push(Route.Log(sel.toString())) }) { Text(if (l == null) t("Kayıt ekle") else t("Düzenle")) }
                    FilledTonalButton(onClick = { Actions.startPeriod(sel) }) { Text(t("Regl başladı")) }
                    OutlinedButton(onClick = { Actions.endPeriod(sel) }) { Text(t("Regl bitti")) }
                }
            }
        }

        val up = CycleEngine.upcoming(info, 6)
        if (up.isNotEmpty() && data.settings.goal != com.virtus.remens.data.Goal.PREGNANT) Section(t("Gelecek tahminler")) {
            up.forEachIndexed { i, d ->
                Kv(tf("{0}. regl", i + 1), tf("{0} (±{1} gün)", d.short(), info.rangeDays + i))
            }
            Text(t("Tahminler, girdiğin kayıtlarla her döngüde güncellenir."), style = MaterialTheme.typography.bodySmall)
        }
        val periods = data.periods.sortedByDescending { it.start }.take(12)
        if (periods.isNotEmpty()) Section(t("Regl geçmişi")) {
            periods.forEach { p ->
                val st = LocalDate.parse(p.start)
                val en = CycleEngine.periodEnd(p, data, info.avgPeriod, LocalDate.now())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tf("{0} – {1} · {2} gün", st.short(), en.short(), CycleEngine.between(st, en) + 1), Modifier.weight(1f))
                    androidx.compose.material3.TextButton(onClick = { Actions.deletePeriod(p.id) }) { Text(t("Sil")) }
                }
            }
        }
        Spacer(Modifier.height(90.dp))
    }
}

@Composable
private fun Legend(c: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(12.dp).clip(CircleShape).background(c))
        Text(" ${label}", style = MaterialTheme.typography.labelMedium)
    }
}

fun flowLabel(f: Int) = when (f) { 1 -> t("lekelenme"); 2 -> t("az"); 3 -> t("orta"); 4 -> t("yoğun"); 5 -> t("çok yoğun"); else -> t("yok") }
