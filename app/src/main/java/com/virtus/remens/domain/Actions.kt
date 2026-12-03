package com.virtus.remens.domain

import com.virtus.remens.data.AppData
import com.virtus.remens.data.DayLog
import com.virtus.remens.data.DoseEvent
import com.virtus.remens.data.DoseStatus
import com.virtus.remens.data.Medication
import com.virtus.remens.data.PeriodRecord
import com.virtus.remens.data.Repo
import com.virtus.remens.data.Settings
import java.time.LocalDate

/** Kullanıcı eylemleri: veri değişikliklerinin tek giriş noktası. */
object Actions {

    fun log(d: AppData, date: LocalDate): DayLog = d.logs[date.toString()] ?: DayLog(date.toString())

    fun saveLog(l: DayLog, pid: String = Repo.activeId) = Repo.updateOf(pid) { d ->
        val withLog = d.copy(logs = d.logs + (l.date to l))
        withLog.copy(periods = autoPeriod(withLog, LocalDate.parse(l.date), l.flow))
    }

    /** Kanama kaydına göre regl kaydını otomatik başlat/uzat (lekelenme hariç). */
    private fun autoPeriod(d: AppData, date: LocalDate, flow: Int): List<PeriodRecord> {
        if (flow < 2) return d.periods
        val ps = d.periods.sortedBy { it.start }
        val near = ps.lastOrNull { !LocalDate.parse(it.start).isAfter(date) }
        if (near != null) {
            val st = LocalDate.parse(near.start)
            val end = near.end?.let { LocalDate.parse(it) }
            val limit = (end ?: st.plusDays(10)).plusDays(2)
            if (!date.isAfter(limit)) {
                return if (end != null && end.isBefore(date)) ps.map { if (it.id == near.id) it.copy(end = date.toString()) else it } else ps
            }
            if (CycleEngine.between(st, date) < 15) return ps // erken kanama: regl sayılmaz, uyarı üretilir
        }
        val after = ps.firstOrNull { val s = LocalDate.parse(it.start); s.isAfter(date) && CycleEngine.between(date, s) <= 2 }
        if (after != null) return ps.map { if (it.id == after.id) it.copy(start = date.toString()) else it }
        return ps + PeriodRecord(start = date.toString())
    }

    fun startPeriod(date: LocalDate, pid: String = Repo.activeId) = Repo.updateOf(pid) { d ->
        val ap = d.settings.avgPeriod
        val covered = d.periods.any {
            val s = LocalDate.parse(it.start)
            val e = it.end?.let { x -> LocalDate.parse(x) } ?: s.plusDays((ap + 2).toLong())
            !date.isBefore(s) && !date.isAfter(e)
        }
        val l = log(d, date)
        val logs = d.logs + (date.toString() to l.copy(flow = maxOf(l.flow, 3)))
        if (covered) d.copy(logs = logs) else {
            // önceki açık kaydı tahmini bitişiyle kapat
            val closed = d.periods.map {
                if (it.end == null && LocalDate.parse(it.start).isBefore(date))
                    it.copy(end = CycleEngine.periodEnd(it, d, ap, date.minusDays(1)).toString()) else it
            }
            d.copy(periods = closed + PeriodRecord(start = date.toString()), logs = logs)
        }
    }

    fun endPeriod(date: LocalDate, pid: String = Repo.activeId) = Repo.updateOf(pid) { d ->
        val p = d.periods.filter { !LocalDate.parse(it.start).isAfter(date) }.maxByOrNull { it.start } ?: return@updateOf d
        d.copy(periods = d.periods.map { if (it.id == p.id) it.copy(end = date.toString()) else it })
    }

    fun deletePeriod(id: String, pid: String = Repo.activeId) = Repo.updateOf(pid) { d -> d.copy(periods = d.periods.filterNot { it.id == id }) }

    fun setDose(medId: String, date: LocalDate, slot: String, status: DoseStatus?, pid: String = Repo.activeId) = Repo.updateOf(pid) { d ->
        val prev = d.doses.lastOrNull { it.medId == medId && it.date == date.toString() && it.slot == slot }
        var meds = d.meds
        var doses = d.doses.filterNot { it.medId == medId && it.date == date.toString() && it.slot == slot }
        // stok düzeltmesi
        fun adjust(delta: Int) {
            meds = meds.map { m -> if (m.id == medId && m.stock >= 0) m.copy(stock = (m.stock + delta * m.perDose).coerceAtLeast(0)) else m }
        }
        if (prev?.status == DoseStatus.TAKEN) adjust(+1)
        if (status != null) {
            doses = doses + DoseEvent(medId = medId, date = date.toString(), slot = slot, status = status)
            if (status == DoseStatus.TAKEN) adjust(-1)
        }
        d.copy(meds = meds, doses = doses.takeLast(20000))
    }

    fun takePrn(medId: String, pid: String = Repo.activeId) = Repo.updateOf(pid) { d ->
        val now = java.time.LocalDateTime.now()
        val slot = "PRN-%02d:%02d:%02d".format(now.hour, now.minute, now.second)
        val meds = d.meds.map { m -> if (m.id == medId && m.stock >= 0) m.copy(stock = (m.stock - m.perDose).coerceAtLeast(0)) else m }
        d.copy(meds = meds, doses = d.doses + DoseEvent(medId = medId, date = now.toLocalDate().toString(), slot = slot, status = DoseStatus.TAKEN))
    }

    fun saveMed(med: Medication, pid: String = Repo.activeId) {
        // ATC kodu yoksa TİTCK listesinden bul (etkileşim kontrolü için)
        val m = if (med.atc.isBlank()) runCatching { med.copy(atc = com.virtus.remens.data.DrugList.findAtc(Repo.appContext, med.name, med.ingredient, med.barcode)) }.getOrDefault(med) else med
        saveMedData(m, pid)
        // TİTCK'da yoksa uluslararası kaynaktan (RxNorm) ATC sınıfını arka planda doldur
        if (m.atc.isBlank() && (m.ingredient.isNotBlank() || m.name.isNotBlank())) Thread {
            val a = runCatching { com.virtus.remens.scan.RxNorm.atcFor(m.ingredient.ifBlank { m.name }) }.getOrDefault("")
            if (a.isNotBlank()) Repo.updateOf(pid) { d -> d.copy(meds = d.meds.map { if (it.id == m.id && it.atc.isBlank()) it.copy(atc = a) else it }) }
        }.start()
    }

    private fun saveMedData(m: Medication, pid: String) = Repo.updateOf(pid) { d ->
        val exists = d.meds.any { it.id == m.id }
        d.copy(meds = if (exists) d.meds.map { if (it.id == m.id) m else it } else d.meds + m)
    }

    fun deleteMed(id: String, pid: String = Repo.activeId) {
        // İlacın fotoğrafı da kalıcı olarak silinir
        com.virtus.remens.data.MedPhoto.delete(Repo.appContext, id)
        deleteMedData(id, pid)
    }

    private fun deleteMedData(id: String, pid: String) = Repo.updateOf(pid) { d -> d.copy(meds = d.meds.filterNot { it.id == id }, doses = d.doses.filterNot { it.medId == id }) }

    fun addWater(ml: Int, pid: String = Repo.activeId) = Repo.updateOf(pid) { d ->
        val today = LocalDate.now()
        val l = log(d, today)
        d.copy(logs = d.logs + (today.toString() to l.copy(waterMl = (l.waterMl + ml).coerceAtLeast(0))))
    }

    fun addExercise(min: Int, type: String, pid: String = Repo.activeId) = Repo.updateOf(pid) { d ->
        val today = LocalDate.now()
        val l = log(d, today)
        d.copy(logs = d.logs + (today.toString() to l.copy(exerciseMin = (l.exerciseMin + min).coerceAtLeast(0), exerciseType = type.ifBlank { l.exerciseType })))
    }

    fun tamponNow(pid: String = Repo.activeId) = Repo.updateOf(pid) { d ->
        val today = LocalDate.now()
        val l = log(d, today)
        d.copy(logs = d.logs + (today.toString() to l.copy(tamponAt = System.currentTimeMillis(), pads = l.pads + 1)))
    }

    fun settings(pid: String = Repo.activeId, f: (Settings) -> Settings) = Repo.updateOf(pid) { d -> d.copy(settings = f(d.settings)) }
}
