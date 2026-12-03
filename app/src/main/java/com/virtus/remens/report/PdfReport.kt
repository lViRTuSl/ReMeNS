package com.virtus.remens.report

import com.virtus.remens.data.L.t
import com.virtus.remens.data.L.tf
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.virtus.remens.data.AppData
import com.virtus.remens.domain.CycleEngine
import com.virtus.remens.domain.MedEngine
import java.io.File
import java.time.LocalDate

/** Doktora götürülecek PDF raporu. */
object PdfReport {

    private class Writer(val doc: PdfDocument) {
        private val w = 595; private val h = 842; private val m = 40f
        private var page: PdfDocument.Page? = null
        private var y = 0f
        private var n = 0
        val title = Paint().apply { textSize = 18f; isFakeBoldText = true; color = Color.rgb(166, 30, 77) }
        val head = Paint().apply { textSize = 13f; isFakeBoldText = true; color = Color.rgb(40, 40, 40) }
        val body = Paint().apply { textSize = 10.5f; color = Color.rgb(50, 50, 50) }
        val small = Paint().apply { textSize = 8.5f; color = Color.GRAY }

        private fun newPage() {
            page?.let { doc.finishPage(it) }
            n++
            page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, n).create())
            y = m
            page!!.canvas.drawText(tf("ReMeNS sağlık raporu · sayfa {0}", n), m, h - 20f, small)
        }

        fun line(text: String, p: Paint = body, gap: Float = 4f) {
            if (page == null) newPage()
            // satır kaydırma
            val maxW = w - 2 * m
            var rest = text
            while (rest.isNotEmpty()) {
                var cut = p.breakText(rest, true, maxW, null)
                if (cut < rest.length) {
                    val sp = rest.lastIndexOf(' ', cut)
                    if (sp > 0) cut = sp
                }
                val part = rest.substring(0, cut)
                if (y + p.textSize > h - 40) newPage()
                y += p.textSize
                page!!.canvas.drawText(part, m, y, p)
                y += gap
                rest = rest.substring(cut).trimStart()
            }
        }

        fun space(px: Float = 8f) { y += px }
        fun finish() { page?.let { doc.finishPage(it) } }
    }

    fun create(ctx: Context, d: AppData, months: Int): File {
        val info = CycleEngine.analyze(d)
        val today = LocalDate.now()
        val from = today.minusMonths(months.toLong())
        val doc = PdfDocument()
        val wr = Writer(doc)
        val s = d.settings

        wr.line(t("ReMeNS Sağlık Raporu"), wr.title, 6f)
        wr.line(tf("Oluşturma: {0} · Kapsam: son {1} ay ({2} – {3})", today, months, from, today), wr.small)
        wr.line(t("Bu rapor kullanıcının kendi kayıtlarından oluşturulmuştur; tanı amacı taşımaz."), wr.small)
        wr.space()
        wr.line(t("Profil"), wr.head)
        wr.line(tf("Ad: {0} · Doğum yılı: {1} · Mod: {2}", s.name.ifBlank { "-" }, if (s.birthYear > 0) s.birthYear else "-", s.goal.label))
        if (s.allergies.isNotEmpty()) wr.line("Alerjiler: ${s.allergies.joinToString()}")
        val e = d.emergency
        if (e.bloodType.isNotBlank() || e.conditions.isNotBlank()) wr.line(tf("Kan grubu: {0} · Bilinen durumlar: {1}", e.bloodType.ifBlank { "-" }, e.conditions.ifBlank { "-" }))
        wr.space()

        if (s.cycleOn) wr.line(t("Döngü özeti"), wr.head)
        if (!s.cycleOn) { } else if (info.hasData) {
            wr.line(tf("Ortalama döngü: {0} gün (±{1}) · Ortalama regl: {2} gün · Kayıtlı döngü: {3}", "%.1f".format(info.avgCycle), "%.1f".format(info.sd), info.avgPeriod, info.cycleLengths.size))
            wr.line(tf("Son regl başlangıcı: {0} · Tahmini sonraki: {1} (±{2} gün) · Ovulasyon: {3} ({4})", info.lastStart, info.nextStart, info.rangeDays, info.ovulation, com.virtus.remens.data.L.t(info.ovulationSource)))
        } else wr.line(t("Döngü verisi yok."))
        val periods = if (!s.cycleOn) emptyList() else d.periods.filter { !LocalDate.parse(it.start).isBefore(from) }.sortedBy { it.start }
        if (periods.isNotEmpty()) {
            wr.space(4f)
            wr.line(t("Regl kayıtları (başlangıç → bitiş, süre, döngü):"), wr.body)
            val all = CycleEngine.starts(d)
            periods.forEach { p ->
                val st = LocalDate.parse(p.start)
                val en = CycleEngine.periodEnd(p, d, info.avgPeriod, today)
                val idx = all.indexOf(st)
                val cyc = if (idx >= 0 && idx < all.size - 1) tf("{0} gün", CycleEngine.between(st, all[idx + 1])) else "-"
                val logs = (0..9).mapNotNull { d.logs[st.plusDays(it.toLong()).toString()] }
                val maxPain = logs.maxOfOrNull { it.pain } ?: 0
                val maxFlow = logs.maxOfOrNull { it.flow } ?: 0
                wr.line(tf("• {0} → {1} · {2} gün · döngü {3} · en yoğun akış {4}/5 · en yüksek ağrı {5}/10", p.start, en, CycleEngine.between(st, en) + 1, cyc, maxFlow, maxPain))
            }
        }
        wr.space()

        val alerts = CycleEngine.alerts(d, info)
        if (alerts.isNotEmpty()) {
            wr.line(t("Dikkat edilmesi gereken bulgular"), wr.head)
            alerts.forEach { wr.line("• ${it.title}: ${it.text}") }
            wr.space()
        }

        val periodLogs = d.logs.values.filter { !LocalDate.parse(it.date).isBefore(from) }
        wr.line(t("Semptomlar (gün sayısı)"), wr.head)
        val sym = HashMap<String, Int>()
        periodLogs.forEach { l -> l.symptoms.forEach { sym[it] = (sym[it] ?: 0) + 1 } }
        wr.line(sym.toList().sortedByDescending { it.second }.take(20).joinToString { "${com.virtus.remens.data.L.t(it.first)} (${it.second})" }.ifBlank { t("Kayıt yok") })
        val moods = HashMap<String, Int>()
        periodLogs.forEach { l -> l.moods.forEach { moods[it] = (moods[it] ?: 0) + 1 } }
        if (moods.isNotEmpty()) wr.line(t("Ruh hali: ") + moods.toList().sortedByDescending { it.second }.take(12).joinToString { "${com.virtus.remens.data.L.t(it.first)} (${it.second})" })
        CycleEngine.insights(d, info).forEach { wr.line("• ${it}") }
        wr.space()

        wr.line(t("İlaçlar ve takviyeler"), wr.head)
        val active = d.meds.filter { it.active }
        if (active.isEmpty()) wr.line(t("Kayıtlı ilaç yok."))
        active.forEach { m ->
            val plan = if (m.type == com.virtus.remens.data.ScheduleType.PRN) t("gerektiğinde") else "${m.type.label}: ${m.times.joinToString()}"
            val prnCount = d.doses.count { it.medId == m.id && !LocalDate.parse(it.date).isBefore(from) && it.status == com.virtus.remens.data.DoseStatus.TAKEN }
            wr.line(tf("• {0}{1} ({2}) · {3} · {4} · dönemde alınan: {5}", m.name, if (m.strength.isNotBlank()) " ${m.strength}" else "", m.ingredient.ifBlank { "-" }, m.doseText, plan, prnCount))
        }
        MedEngine.adherence(d, info, 30)?.let { wr.line(tf("Son 30 gün ilaç uyumu: %{0}", it)) }
        MedEngine.warnings(d).filter { it.level >= 2 }.forEach { wr.line("⚠ ${it.title}: ${it.text}") }
        wr.space()

        val bp = periodLogs.filter { it.sys != null }.sortedBy { it.date }.takeLast(10)
        val wt = periodLogs.filter { it.weight != null }.sortedBy { it.date }
        if (bp.isNotEmpty() || wt.isNotEmpty()) {
            wr.line(t("Vital bulgular"), wr.head)
            bp.forEach { wr.line(tf("• {0}: {1}/{2} mmHg{3}", it.date, it.sys, it.dia, it.pulse?.let { p -> tf(", nabız {0}", p) } ?: "")) }
            if (wt.isNotEmpty()) wr.line(tf("Kilo: {0} kg ({1}) → {2} kg ({3})", wt.first().weight, wt.first().date, wt.last().weight, wt.last().date))
            wr.space()
        }
        val labs = d.labs.filter { !LocalDate.parse(it.date).isBefore(from) }.sortedBy { it.date }
        if (labs.isNotEmpty()) {
            wr.line(t("Tahliller"), wr.head)
            labs.forEach { r -> wr.line(tf("• {0} {1}: {2} {3} (ref {4}–{5})", r.date, r.name, r.value, r.unit, r.low ?: "-", r.high ?: "-")) }
        }
        wr.finish()

        val dir = File(ctx.cacheDir, "reports").apply { mkdirs() }
        val f = File(dir, "ReMeNS_rapor_${today}.pdf")
        f.outputStream().use { doc.writeTo(it) }
        doc.close()
        return f
    }

    fun share(ctx: Context, f: File) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(i, t("Raporu paylaş")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
