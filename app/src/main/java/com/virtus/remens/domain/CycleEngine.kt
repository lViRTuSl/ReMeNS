package com.virtus.remens.domain

import com.virtus.remens.data.L.t
import com.virtus.remens.data.L.tf
import com.virtus.remens.data.AppData
import com.virtus.remens.data.DayLog
import com.virtus.remens.data.Goal
import com.virtus.remens.data.PeriodRecord
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sqrt

enum class Phase(private val rawLabel: String, private val rawTip: String) {
    MENSTRUAL("Regl dönemi", "Dinlenmeye öncelik ver. Hafif yürüyüş, yoga ve ılık uygulama krampa iyi gelebilir. Demir açısından zengin besinler tüket."),
    FOLLICULAR("Foliküler faz", "Enerjin artıyor. Yoğun egzersiz, yeni işlere başlamak ve sosyal planlar için iyi bir dönem."),
    OVULATION("Ovulasyon dönemi", "Doğurganlığın en yüksek olduğu günler. Enerji ve libido genellikle yüksektir."),
    LUTEAL("Luteal faz", "Regl yaklaştıkça şişkinlik ve duygu değişimi olabilir. Tuz ve kafeini azalt, uykuna dikkat et."),
    UNKNOWN("Veri bekleniyor", "Son regl başlangıcını girersen tahminler başlar.");
    val label: String get() = com.virtus.remens.data.L.t(rawLabel)
    val tip: String get() = com.virtus.remens.data.L.t(rawTip)
}

data class CycleInfo(
    val today: LocalDate,
    val lastStart: LocalDate?,
    val cycleDay: Int,
    val avgCycle: Double,
    val sd: Double,
    val avgPeriod: Int,
    val nextStart: LocalDate,
    val rangeDays: Int,
    val ovulation: LocalDate,
    val ovulationSource: String,
    val fertileStart: LocalDate,
    val fertileEnd: LocalDate,
    val inPeriod: Boolean,
    val periodDay: Int,
    val phase: Phase,
    val lateDays: Int,
    val daysUntil: Int,
    val confidence: Int,
    val cycleLengths: List<Int>,
    val periodLengths: List<Int>,
    val hasData: Boolean
)

enum class DayKind { PERIOD, SPOTTING, PREDICTED, FERTILE, OVULATION, NONE }

data class Alert(val key: String, val level: Int, val title: String, val text: String)

object CycleEngine {

    fun d(s: String): LocalDate = LocalDate.parse(s)
    fun between(a: LocalDate, b: LocalDate): Int = ChronoUnit.DAYS.between(a, b).toInt()

    fun starts(data: AppData): List<LocalDate> = data.periods.map { d(it.start) }.distinct().sorted()

    /** Bir regl kaydının bitiş günü (girilmemişse tahmin). */
    fun periodEnd(p: PeriodRecord, data: AppData, avgPeriod: Int, today: LocalDate): LocalDate {
        p.end?.let { return d(it) }
        val st = d(p.start)
        // Açık kayıt: son kanama gününe kadar, yoksa ortalama süre
        var last = st
        for (i in 0..14) {
            val day = st.plusDays(i.toLong())
            val f = data.logs[day.toString()]?.flow ?: 0
            if (f >= 1) last = day
        }
        val est = st.plusDays((avgPeriod - 1).toLong())
        val end = if (last.isAfter(est)) last else est
        return if (end.isAfter(today)) today.coerceAtLeast(st) else end
    }

    private fun LocalDate.coerceAtLeast(o: LocalDate) = if (isBefore(o)) o else this

    fun analyze(data: AppData, today: LocalDate = LocalDate.now()): CycleInfo {
        val s = data.settings
        val st = starts(data)
        val lengths = st.zipWithNext { a, b -> between(a, b) }
        val usable = robust(lengths.filter { it in 18..60 }.takeLast(12))
        val luteal = learnedLuteal(data) ?: s.luteal
        val prior = s.avgCycle.toDouble()
        val avg: Double = if (usable.isEmpty()) prior else {
            var ws = 0.0; var vs = 0.0
            usable.forEachIndexed { i, v -> val w = (i + 1).toDouble(); ws += w; vs += w * v }
            val m = vs / ws
            if (usable.size < 3) (m * usable.size + prior * (3 - usable.size)) / 3.0 else m
        }
        val sd = if (usable.size >= 2) {
            val mean = usable.average()
            sqrt(usable.sumOf { (it - mean) * (it - mean) } / (usable.size - 1))
        } else 3.0

        val sortedPeriods = data.periods.sortedBy { it.start }
        val pLens = sortedPeriods.dropLast(1).mapNotNull { p ->
            p.end?.let { between(d(p.start), d(it)) + 1 }
        }.filter { it in 1..15 }.takeLast(6)
        val avgPeriod = if (pLens.isEmpty()) s.avgPeriod else pLens.average().roundToInt().coerceIn(2, 10)

        val lastStart = st.lastOrNull()
        if (lastStart == null) {
            val next = today.plusDays(s.avgCycle.toLong())
            val ov = next.minusDays(luteal.toLong())
            return CycleInfo(today, null, 0, prior, 3.0, avgPeriod, next, 3, ov, "Takvim", ov.minusDays(5), ov.plusDays(1),
                false, 0, Phase.UNKNOWN, 0, between(today, next), 0, emptyList(), emptyList(), false)
        }

        val cycleDay = between(lastStart, today) + 1
        var predicted = lastStart.plusDays(avg.roundToLong())
        var ov = predicted.minusDays(luteal.toLong())
        var src = "Takvim"

        // LH testi ile tespit
        val cycleLogs = data.logs.values.filter { val x = d(it.date); !x.isBefore(lastStart) && !x.isAfter(today) }
            .sortedBy { it.date }
        cycleLogs.firstOrNull { it.lh == 2 }?.let { ov = d(it.date).plusDays(1); src = "LH testi" }
        // Bazal ateş (3-üzeri-6 kuralı) ile doğrulama
        bbtShift(cycleLogs)?.let { ov = it.minusDays(1); src = "Bazal ateş (doğrulandı)" }
        if (src != "Takvim") {
            val byOv = ov.plusDays(luteal.toLong())
            if (byOv.isAfter(lastStart.plusDays(15))) predicted = byOv
        }

        val lastRec = sortedPeriods.last()
        val lastEnd = periodEnd(lastRec, data, avgPeriod, today)
        val inPeriod = !today.isBefore(lastStart) && !today.isAfter(lastEnd) &&
                (lastRec.end != null || cycleDay <= max(avgPeriod, 10))
        val lateDays = if (!inPeriod && today.isAfter(predicted)) between(predicted, today) else 0
        val daysUntil = between(today, predicted)

        val phase = when {
            s.goal == Goal.PREGNANT -> Phase.UNKNOWN
            inPeriod -> Phase.MENSTRUAL
            !today.isBefore(ov.minusDays(1)) && !today.isAfter(ov.plusDays(1)) -> Phase.OVULATION
            today.isBefore(ov) -> Phase.FOLLICULAR
            else -> Phase.LUTEAL
        }
        // %80 olasılık aralığı (normal dağılım, z=1.28); vücut sinyali (LH/BBT) varsa daralır
        val signal = src != "Takvim"
        val conf = if (usable.size < 2) 40 else ((95 - sd * 8) + if (signal) 10 else 0).roundToInt().coerceIn(30, 97)
        val range = (if (signal) 1.0 else 1.28 * sd).roundToInt().coerceIn(1, 7)

        return CycleInfo(
            today, lastStart, cycleDay, avg, sd, avgPeriod, predicted, range, ov, src,
            ov.minusDays(5), ov.plusDays(1), inPeriod, if (inPeriod) cycleDay else 0, phase,
            lateDays, daysUntil, conf, lengths.filter { it in 10..120 }, pLens, true
        )
    }

    /** Aykırı döngüleri (hastalık, ilaç vb.) medyan mutlak sapma ile ayıklar. */
    fun robust(v: List<Int>): List<Int> {
        if (v.size < 4) return v
        val med = v.sorted()[v.size / 2]
        val mad = v.map { kotlin.math.abs(it - med) }.sorted()[v.size / 2].coerceAtLeast(2)
        return v.filter { kotlin.math.abs(it - med) <= 3 * mad }
    }

    /** Geçmiş döngülerde LH/BBT ile bulunan ovulasyondan kişisel luteal faz süresini öğrenir. */
    fun learnedLuteal(data: AppData): Int? {
        val st = starts(data)
        val vals = st.zipWithNext().mapNotNull { (a, b) ->
            val logs = data.logs.values.filter { val x = d(it.date); !x.isBefore(a) && x.isBefore(b) }.sortedBy { it.date }
            val ov = bbtShift(logs)?.minusDays(1) ?: logs.firstOrNull { it.lh == 2 }?.let { d(it.date).plusDays(1) }
            ov?.let { between(it, b) }?.takeIf { it in 9..17 }
        }.takeLast(6)
        return if (vals.size >= 2) vals.average().roundToInt() else null
    }

    /** 3-üzeri-6 kuralı: önceki 6 ölçümden yüksek 3 ardışık ölçüm, 3.sü en az 0,2 °C yüksek. */
    fun bbtShift(logs: List<DayLog>): LocalDate? {
        val t = logs.filter { it.bbt != null && it.bbt in 34.0..39.0 }
        if (t.size < 9) return null
        for (i in 6..t.size - 3) {
            val base = t.subList(i - 6, i).maxOf { it.bbt!! }
            val a = t[i].bbt!!; val b = t[i + 1].bbt!!; val c = t[i + 2].bbt!!
            if (a > base && b > base && c >= base + 0.2) return d(t[i].date)
        }
        return null
    }

    /** Takvim için gün türleri (geçmiş + gelecek tahmin). */
    fun dayKinds(data: AppData, info: CycleInfo, from: LocalDate, to: LocalDate): Map<LocalDate, DayKind> {
        val out = HashMap<LocalDate, DayKind>()
        val today = info.today
        // Gelecek tahminleri
        if (info.hasData && data.settings.goal != Goal.PREGNANT) {
            var k = 0
            var start = if (info.lateDays > 0) today else info.nextStart
            val cyc = info.avgCycle.roundToLong().coerceAtLeast(18)
            // içinde bulunulan döngünün verimli penceresi
            markFertile(out, info.fertileStart, info.fertileEnd, info.ovulation, from, to)
            while (!start.isAfter(to) && k < 24) {
                for (i in 0 until info.avgPeriod) {
                    val x = start.plusDays(i.toLong())
                    if (!x.isBefore(today) && !x.isBefore(from) && !x.isAfter(to)) out[x] = DayKind.PREDICTED
                }
                val nextStart = start.plusDays(cyc)
                val ov = nextStart.minusDays(data.settings.luteal.toLong())
                markFertile(out, ov.minusDays(5), ov.plusDays(1), ov, from, to)
                start = nextStart; k++
            }
        }
        // Gerçek regl günleri
        data.periods.forEach { p ->
            val st = d(p.start)
            val en = periodEnd(p, data, info.avgPeriod, today)
            var x = st
            while (!x.isAfter(en)) {
                if (!x.isBefore(from) && !x.isAfter(to)) out[x] = DayKind.PERIOD
                x = x.plusDays(1)
            }
        }
        // Lekelenme / regl dışı kanama
        data.logs.values.forEach { l ->
            val x = d(l.date)
            if (l.flow >= 1 && out[x] != DayKind.PERIOD && !x.isBefore(from) && !x.isAfter(to)) out[x] = DayKind.SPOTTING
        }
        return out
    }

    private fun markFertile(out: HashMap<LocalDate, DayKind>, a: LocalDate, b: LocalDate, ov: LocalDate, from: LocalDate, to: LocalDate) {
        var x = a
        while (!x.isAfter(b)) {
            if (!x.isBefore(from) && !x.isAfter(to) && out[x] == null) out[x] = if (x == ov) DayKind.OVULATION else DayKind.FERTILE
            x = x.plusDays(1)
        }
    }

    fun upcoming(info: CycleInfo, count: Int): List<LocalDate> {
        if (!info.hasData) return emptyList()
        val base = if (info.lateDays > 0) info.today else info.nextStart
        val c = info.avgCycle.roundToLong()
        return (0 until count).map { base.plusDays(c * it) }
    }

    /** Yarın (veya hedef gün) için semptom olasılıkları: yüzde 60 ve üzeri, en az 3 döngü verisi. */
    fun forecast(data: AppData, info: CycleInfo, target: LocalDate): List<Pair<String, Int>> {
        val st = starts(data)
        if (st.size < 4 || info.lastStart == null) return emptyList()
        val cd = between(info.lastStart, target) + 1
        val db = between(target, info.nextStart)
        val counts = HashMap<String, Int>()
        var cycles = 0
        for (i in 0 until st.size - 1) {
            val s0 = st[i]; val s1 = st[i + 1]
            val center = if (db in 0..7) s1.minusDays(db.toLong()) else s0.plusDays((cd - 1).toLong())
            val window = (-1..1).mapNotNull { data.logs[center.plusDays(it.toLong()).toString()] }
            if (window.isEmpty()) continue
            cycles++
            val seen = HashSet<String>()
            window.forEach { l ->
                seen.addAll(l.symptoms)
                if (l.pain >= 4) seen.add("Ağrı")
                l.moods.filter { it in setOf("Sinirli", "Kaygılı", "Üzgün", "Ağlamaklı", "Öfkeli", "Hassas") }.forEach { seen.add(it) }
            }
            seen.forEach { counts[it] = (counts[it] ?: 0) + 1 }
        }
        if (cycles < 3) return emptyList()
        return counts.map { it.key to (it.value * 100 / cycles) }.filter { it.second >= 60 }.sortedByDescending { it.second }.take(5)
    }

    /** Anormallik ve risk tespiti (tıbbi tanı değildir; hekime yönlendirir). */
    fun alerts(data: AppData, info: CycleInfo): List<Alert> {
        val s = data.settings
        val out = mutableListOf<Alert>()
        val today = info.today
        val st = starts(data)
        val lens = info.cycleLengths
        val noCycleGoals = setOf(Goal.PREGNANT, Goal.POSTPARTUM)

        if (s.goal !in noCycleGoals && info.hasData) {
            val last3 = lens.takeLast(3)
            if (last3.size == 3 && last3.all { it < 21 })
                out += Alert("short-${st.last()}", 2, t("Döngülerin kısa"), t("Son 3 döngün 21 günden kısa. Bir kadın doğum uzmanına danışman önerilir."))
            if (last3.size == 3 && last3.all { it > 35 } && s.goal != Goal.PERIMENOPAUSE)
                out += Alert("long-${st.last()}", 2, t("Döngülerin uzun"), t("Son 3 döngün 35 günden uzun. PKOS, tiroid gibi nedenler için hekime danış."))
            val last6 = lens.takeLast(6)
            if (last6.size >= 4 && (last6.max() - last6.min()) > 9)
                out += Alert("irreg-${st.last()}", 1, t("Düzensiz döngü"), t("Döngü sürelerin arasında 9 günden fazla fark var. Tahmin aralıkları geniş tutuldu."))
            val since = info.lastStart?.let { between(it, today) } ?: 0
            if (since > 90 && s.goal != Goal.PERIMENOPAUSE)
                out += Alert("amen-${info.lastStart}", 3, t("90 günü aşkın regl yok"), t("Gebelik dışı 3 aydan uzun regl görmemek değerlendirilmelidir. Hekime başvur."))
            if (info.lateDays >= 3) {
                val unprotected = data.logs.values.any { val x = d(it.date); it.sex == 2 && info.lastStart != null && !x.isBefore(info.lastStart) }
                out += Alert("late-${info.nextStart}", if (unprotected) 2 else 1, tf("Regl {0} gün gecikti", info.lateDays),
                    if (unprotected) t("Bu döngüde korunmasız ilişki kaydın var. Gebelik testi yapmayı düşünebilirsin.") else t("Stres, seyahat, hastalık ve kilo değişimi gecikmeye yol açabilir."))
            }
        }

        // Uzun / yoğun regl
        data.periods.sortedBy { it.start }.takeLast(3).forEach { p ->
            val en = p.end?.let { d(it) } ?: return@forEach
            val len = between(d(p.start), en) + 1
            if (len > 7) out += Alert("longp-${p.start}", 2, t("Uzun süren regl"), tf("{0} gün süren regl kaydın var (7 günden uzun). Hekime danışman önerilir.", len))
        }
        info.lastStart?.let { ls ->
            val periodLogs = (0..9).mapNotNull { data.logs[ls.plusDays(it.toLong()).toString()] }
            val heavyDays = periodLogs.count { it.flow == 5 || it.pads >= 8 }
            if (heavyDays >= 2) out += Alert("heavy-${ls}", 3, t("Çok yoğun kanama"), t("Birden fazla günde çok yoğun kanama kaydettin. Kansızlık açısından hekime başvur. Saatte bir ped dolduruyorsan ya da baş dönmesi varsa acil başvur."))
            val severe = periodLogs.any { it.pain >= 7 }
            val prevSevere = st.dropLast(1).takeLast(2).count { s0 ->
                (0..5).any { (data.logs[s0.plusDays(it.toLong()).toString()]?.pain ?: 0) >= 7 }
            }
            if (severe && prevSevere >= 2) out += Alert("pain-${ls}", 2, t("Her döngüde şiddetli ağrı"), t("Son 3 döngüde şiddetli regl ağrısı kaydettin. Endometriozis gibi nedenler için değerlendirme önerilir."))
        }

        // Regl dışı kanama
        val periodDays = HashSet<LocalDate>()
        data.periods.forEach { p ->
            var x = d(p.start); val en = periodEnd(p, data, info.avgPeriod, today)
            while (!x.isAfter(en)) { periodDays += x; x = x.plusDays(1) }
        }
        data.logs.values.filter { it.flow >= 1 && between(d(it.date), today) in 0..30 }.forEach { l ->
            val x = d(l.date)
            val nearPredicted = kotlin.math.abs(between(x, info.nextStart)) <= 2
            if (x !in periodDays && !nearPredicted && s.goal != Goal.PREGNANT) {
                val afterSex = data.logs[x.toString()]?.sex?.let { it > 0 } == true || data.logs[x.minusDays(1).toString()]?.sex?.let { it > 0 } == true
                out += Alert("inter-${l.date}", 2, if (afterSex) t("İlişki sonrası kanama") else t("Regl dışı kanama"),
                    tf("{0} tarihinde regl dışı kanama/lekelenme kaydettin. Tekrarlarsa hekime danış.", l.date))
            }
        }
        if (s.goal == Goal.PERIMENOPAUSE && st.size >= 2) {
            val gap = between(st[st.size - 2], st.last())
            if (gap >= 365) out += Alert("pmb-${st.last()}", 3, t("Menopoz sonrası kanama"), t("12 aydan uzun aradan sonra kanama oldu. Bu durum mutlaka hekim tarafından değerlendirilmelidir."))
        }
        if (s.goal == Goal.PREGNANT) {
            data.logs.values.filter { it.flow >= 2 && between(d(it.date), today) in 0..3 }.firstOrNull()?.let {
                out += Alert("pregbleed-${it.date}", 3, t("Gebelikte kanama"), t("Gebelikte kanama kaydettin. Hekimini ara veya acile başvur."))
            }
        }

        // Bazal ateş 18+ gün yüksek
        if (info.ovulationSource.startsWith("Bazal") && between(info.ovulation, today) >= 18 && !info.inPeriod && s.goal != Goal.PREGNANT)
            out += Alert("bbt18-${info.ovulation}", 2, t("Olası gebelik"), t("Bazal ateşin ovulasyondan beri 18 günden uzun süredir yüksek. Gebelik testi önerilir."))

        // Vital bulgular
        data.logs.values.filter { between(d(it.date), today) in 0..2 }.forEach { l ->
            if ((l.sys ?: 0) >= 140 || (l.dia ?: 0) >= 90)
                out += Alert("bp-${l.date}", 2, t("Yüksek tansiyon değeri"), tf("{0}/{1} mmHg. Tekrarlayan ölçümlerde hekime danış{2}.", l.sys, l.dia, if (s.goal == Goal.PREGNANT) t("; gebelikte hemen bildir") else ""))
            if ((l.temp ?: 0.0) >= 38.0)
                out += Alert("fever-${l.date}", 2, "Ateş", tf("{0} °C ateş kaydettin.", l.temp))
        }
        // Tahliller
        data.labs.filter { between(d(it.date), today) in 0..60 }.forEach { r ->
            val low = r.low; val high = r.high
            if ((low != null && r.value < low) || (high != null && r.value > high))
                out += Alert("lab-${r.id}", 1, tf("{0} referans dışı", r.name), tf("{0} {1} (referans {2}–{3}). Sonucu hekiminle değerlendir.", r.value, r.unit, low ?: "-", high ?: "-"))
        }
        val res = if (s.cycleOn) out else out.filter { it.key.startsWith("bp-") || it.key.startsWith("fever-") || it.key.startsWith("lab-") }
        return res.sortedByDescending { it.level }
    }

    /** Kişisel kalıplar (korelasyon cümleleri). */
    fun insights(data: AppData, info: CycleInfo): List<String> {
        val out = mutableListOf<String>()
        val st = starts(data)
        if (info.cycleLengths.size >= 2)
            out += tf("Ortalama döngün {0} gün (±{1}), regl süren ortalama {2} gün.", "%.1f".format(info.avgCycle), "%.1f".format(info.sd), info.avgPeriod)
        if (st.size >= 3) {
            val pre = HashMap<String, Int>()
            var n = 0
            st.drop(1).forEach { s1 ->
                n++
                val seen = HashSet<String>()
                (1..3).forEach { k -> data.logs[s1.minusDays(k.toLong()).toString()]?.let { seen.addAll(it.symptoms); seen.addAll(it.moods) } }
                seen.forEach { pre[it] = (pre[it] ?: 0) + 1 }
            }
            pre.filter { it.value * 100 / n >= 60 && n >= 2 }.keys.take(4).forEach {
                out += tf("Regl öncesi son 3 günde \"{0}\" sıklıkla görülüyor.", com.virtus.remens.data.L.t(it))
            }
        }
        val sleepLut = data.logs.values.filter { it.sleepH != null }.groupBy { phaseOf(data, info, d(it.date)) }
        val l = sleepLut[Phase.LUTEAL]?.mapNotNull { it.sleepH }?.average()
        val f = sleepLut[Phase.FOLLICULAR]?.mapNotNull { it.sleepH }?.average()
        if (l != null && f != null && !l.isNaN() && !f.isNaN() && kotlin.math.abs(l - f) >= 0.4)
            out += tf("Luteal fazda ortalama uykun foliküler faza göre {0} saat {1}.", "%.1f".format(kotlin.math.abs(l - f)), if (l < f) t("daha kısa") else t("daha uzun"))
        val stressCycles = st.zipWithNext().mapNotNull { (a, b) ->
            val logs = data.logs.values.filter { val x = d(it.date); !x.isBefore(a) && x.isBefore(b) }
            if (logs.isEmpty()) null else logs.map { it.stress }.average() to between(a, b)
        }
        if (stressCycles.size >= 3) {
            val hi = stressCycles.filter { it.first >= 3 }.map { it.second }
            val lo = stressCycles.filter { it.first < 3 }.map { it.second }
            if (hi.isNotEmpty() && lo.isNotEmpty() && hi.average() - lo.average() >= 2)
                out += tf("Stresli döngülerinde döngün ortalama {0} gün uzuyor.", (hi.average() - lo.average()).roundToInt())
        }
        return out
    }

    /** Geçmiş bir günün fazı (yaklaşık). */
    fun phaseOf(data: AppData, info: CycleInfo, day: LocalDate): Phase {
        val st = starts(data)
        val s0 = st.lastOrNull { !it.isAfter(day) } ?: return Phase.UNKNOWN
        val s1 = st.firstOrNull { it.isAfter(day) } ?: s0.plusDays(info.avgCycle.roundToLong())
        val cd = between(s0, day)
        if (cd < info.avgPeriod) return Phase.MENSTRUAL
        val ov = s1.minusDays(data.settings.luteal.toLong())
        return when {
            kotlin.math.abs(between(ov, day)) <= 1 -> Phase.OVULATION
            day.isBefore(ov) -> Phase.FOLLICULAR
            else -> Phase.LUTEAL
        }
    }

    /** Döngü gününe göre ortalama ağrı (grafik için). */
    fun painByCycleDay(data: AppData, maxDay: Int = 35): List<Float> {
        val st = starts(data)
        val sums = FloatArray(maxDay); val cnt = IntArray(maxDay)
        st.forEach { s0 ->
            for (i in 0 until maxDay) {
                data.logs[s0.plusDays(i.toLong()).toString()]?.let { sums[i] += it.pain.toFloat(); cnt[i]++ }
            }
        }
        return (0 until maxDay).map { if (cnt[it] == 0) 0f else sums[it] / cnt[it] }
    }

    fun symptomFrequency(data: AppData): List<Pair<String, Int>> {
        val c = HashMap<String, Int>()
        data.logs.values.forEach { l -> l.symptoms.forEach { c[it] = (c[it] ?: 0) + 1 } }
        return c.toList().sortedByDescending { it.second }
    }

    fun moodFrequency(data: AppData): List<Pair<String, Int>> {
        val c = HashMap<String, Int>()
        data.logs.values.forEach { l -> l.moods.forEach { c[it] = (c[it] ?: 0) + 1 } }
        return c.toList().sortedByDescending { it.second }
    }

    fun pregnancyWeek(data: AppData, today: LocalDate = LocalDate.now()): Pair<Int, Int>? {
        val lmp = data.settings.pregnancyStart.ifBlank { data.periods.maxByOrNull { it.start }?.start ?: return null }
        val days = between(d(lmp), today)
        if (days < 0) return null
        return (days / 7) to (days % 7)
    }

    fun dueDate(data: AppData): LocalDate? {
        val lmp = data.settings.pregnancyStart.ifBlank { data.periods.maxByOrNull { it.start }?.start ?: return null }
        return d(lmp).plusDays(280)
    }
}
