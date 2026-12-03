package com.virtus.remens.domain

import com.virtus.remens.data.AppData
import com.virtus.remens.data.L.t
import com.virtus.remens.data.L.tf
import java.time.LocalDate

/** Gebelik modu: haftalık bilgi ve doğum öncesi bakım takvimi (T.C. Sağlık Bakanlığı rehberi esas alınmıştır). */
object Pregnancy {
    data class Visit(val id: String, val raw: String, val from: Int, val to: Int) { val title get() = t(raw) }

    val visits = listOf(
        Visit("v1", "1. doğum öncesi kontrol (ilk muayene, kan tahlilleri)", 6, 13),
        Visit("nt", "İkili tarama / ense kalınlığı (NT) ultrasonu", 11, 14),
        Visit("v2", "2. doğum öncesi kontrol", 18, 24),
        Visit("usg", "Ayrıntılı ultrason (anomali taraması)", 18, 22),
        Visit("ogtt", "Şeker yükleme testi (OGTT)", 24, 28),
        Visit("v3", "3. doğum öncesi kontrol", 28, 32),
        Visit("td", "Tetanoz-difteri (Td) aşısı – hekimine sor", 27, 36),
        Visit("v4", "4. doğum öncesi kontrol", 36, 38),
        Visit("plan", "Doğum planı ve hastane çantası", 34, 37)
    )

    private val sizes = listOf(
        4 to "haşhaş tanesi", 5 to "susam tanesi", 6 to "mercimek", 7 to "yaban mersini", 8 to "ahududu", 9 to "kiraz",
        10 to "çilek", 11 to "incir", 12 to "erik", 13 to "limon", 14 to "şeftali", 15 to "elma", 16 to "avokado",
        17 to "nar", 18 to "dolmalık biber", 19 to "domates", 20 to "muz", 21 to "havuç", 22 to "papaya", 23 to "greyfurt",
        24 to "mısır koçanı", 25 to "karnabahar", 26 to "marul", 27 to "brokoli", 28 to "patlıcan", 29 to "küçük balkabağı",
        30 to "lahana", 31 to "hindistancevizi", 32 to "kabak", 33 to "ananas", 34 to "kavun", 35 to "balkabağı",
        36 to "büyük lahana", 37 to "küçük karpuz", 38 to "pırasa demeti", 39 to "karpuz", 40 to "büyük karpuz"
    )

    fun size(week: Int): String? = sizes.lastOrNull { it.first <= week }?.second?.let { tf("Bebeğin yaklaşık bir {0} büyüklüğünde", t(it)) }

    fun trimester(week: Int) = when { week < 14 -> 1; week < 28 -> 2; else -> 3 }

    /** Şu an zamanı gelen ve yapılmamış kontroller. */
    fun dueNow(d: AppData): List<Visit> {
        val w = CycleEngine.pregnancyWeek(d)?.first ?: return emptyList()
        return visits.filter { w in it.from..it.to && it.id !in d.settings.pregDone }
    }

    /** Bildirim: ilgili haftanın başında bir kez. */
    fun startingThisWeek(d: AppData): List<Visit> {
        val w = CycleEngine.pregnancyWeek(d) ?: return emptyList()
        return if (w.second == 0) visits.filter { it.from == w.first && it.id !in d.settings.pregDone } else emptyList()
    }
}

/** Menopoz / perimenopoz modu yardımcıları. */
object Menopause {
    data class Summary(val daysSinceLast: Int?, val flashesWeek: Double, val flashesPrev: Double, val sweatNights: Int, val sleepAvg: Double?, val postMenoBleed: Boolean)

    fun summary(d: AppData, today: LocalDate = LocalDate.now()): Summary {
        val st = CycleEngine.starts(d)
        val last = st.lastOrNull()
        fun range(a: Int, b: Int) = (a until b).mapNotNull { d.logs[today.minusDays(it.toLong()).toString()] }
        val w1 = range(0, 7); val w2 = range(7, 14)
        val sleepQ = w1.filter { it.sleepQ > 0 }.map { it.sleepQ.toDouble() }
        // 12 ay regl olmadıktan sonra kanama: hekime başvurulmalı
        val bleed = st.zipWithNext().any { (a, b) -> CycleEngine.between(a, b) >= 365 }
        return Summary(last?.let { CycleEngine.between(it, today) },
            w1.sumOf { it.hotFlashes } / 7.0, w2.sumOf { it.hotFlashes } / 7.0,
            w1.count { it.nightSweat > 0 }, sleepQ.takeIf { it.isNotEmpty() }?.average(), bleed)
    }
}
