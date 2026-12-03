package com.virtus.remens.domain

import com.virtus.remens.data.AppData
import com.virtus.remens.data.L.t
import com.virtus.remens.data.L.tf
import java.time.LocalDate
import kotlin.math.roundToInt

/** Kayıtlardan döngüye bağlı tekrar eden örüntüleri bulur (tamamen cihaz içinde). */
object Patterns {
    data class Pattern(val item: String, val offset: Int, val rate: Int, val lift: Double, val cycles: Int) {
        /** offset < 0: reglden önce, offset >= 0: reglin (offset+1). günü */
        val text: String get() = when {
            offset < 0 -> tf("{0} reglden yaklaşık {1} gün önce artıyor (%{2})", t(item), -offset, rate)
            else -> tf("{0} reglin {1}. gününde sık (%{2})", t(item), offset + 1, rate)
        }
    }

    private fun items(l: com.virtus.remens.data.DayLog): Set<String> =
        l.symptoms + l.moods + (if (l.pain >= 5) setOf("Şiddetli ağrı") else emptySet()) +
            (if (l.hotFlashes > 0) setOf("Sıcak basması") else emptySet()) + (if (l.energy in 1..2) setOf("Düşük enerji") else emptySet())

    fun find(d: AppData, max: Int = 6): List<Pattern> {
        val st = CycleEngine.starts(d)
        if (st.size < 3 || d.logs.size < 20) return emptyList()
        // Her kayıt gününü (döngü indexi, sonraki regle göre ofset / regl gününe göre ofset) ile etiketle
        data class Tag(val cycle: Int, val before: Int?, val inPeriod: Int?, val items: Set<String>)
        val tags = d.logs.values.mapNotNull { l ->
            val day = LocalDate.parse(l.date)
            val i = st.indexOfLast { !it.isAfter(day) }
            if (i < 0 || i >= st.size - 1) return@mapNotNull null
            val toNext = CycleEngine.between(day, st[i + 1])
            val fromStart = CycleEngine.between(st[i], day)
            Tag(i, if (toNext in 1..7) -toNext else null, if (fromStart in 0..4) fromStart else null, items(l))
        }
        if (tags.size < 15) return emptyList()
        val all = tags.flatMap { it.items }.groupingBy { it }.eachCount()
        val out = mutableListOf<Pattern>()
        for ((item, total) in all) {
            if (total < 3) continue
            val base = total.toDouble() / tags.size
            fun eval(sel: (Tag) -> Boolean, off: Int) {
                // ±1 günlük pencere
                val win = tags.filter(sel)
                if (win.size < 3) return
                val hits = win.filter { item in it.items }
                // Döngü bazında: pencerede kayıt olan döngülerin kaçında görüldü
                val cycles = hits.map { it.cycle }.distinct().size
                val logged = win.map { it.cycle }.distinct().size
                val rate = cycles.toDouble() / logged
                val days = win.size.toDouble() / logged
                val lift = rate / (1 - Math.pow(1 - base, days)).coerceAtLeast(0.01)
                if (cycles >= 3 && rate >= 0.5 && lift >= 1.8) out += Pattern(item, off, (rate * 100).roundToInt(), lift, cycles)
            }
            for (k in -6..-2) eval({ it.before != null && it.before in (k - 1)..(k + 1) }, k)
            for (k in 0..3) eval({ it.inPeriod != null && it.inPeriod in (k - 1).coerceAtLeast(0)..(k + 1) }, k)
        }
        // Her öğe için en güçlü örüntü
        return out.groupBy { it.item }.map { (_, v) -> v.maxBy { it.lift * it.rate } }
            .sortedByDescending { it.lift * it.rate }.take(max)
    }

    /** Uyku/su gibi yaşam tarzı ilişkileri (ertesi gün etkisi). */
    fun lifestyle(d: AppData): List<String> {
        val logs = d.logs.values.associateBy { LocalDate.parse(it.date) }
        val out = mutableListOf<String>()
        fun rel(cond: (com.virtus.remens.data.DayLog) -> Boolean, item: String, msg: String) {
            val pairs = logs.mapNotNull { (day, l) -> logs[day.plusDays(1)]?.let { n -> cond(l) to (item in items(n)) } }
            val a = pairs.filter { it.first }; val b = pairs.filter { !it.first }
            if (a.size < 4 || b.size < 4) return
            val ra = a.count { it.second }.toDouble() / a.size; val rb = b.count { it.second }.toDouble() / b.size
            if (ra >= 0.3 && rb > 0 && ra / rb >= 1.8) out += tf(msg, "%.1f".format(ra / rb))
        }
        rel({ (it.sleepH ?: 8.0) < 6 }, "Baş ağrısı", "Az uyuduğun (<6 sa) gecelerin ertesinde baş ağrısı {0} kat daha sık.")
        rel({ it.alcohol }, "Baş ağrısı", "Alkol aldığın günlerin ertesinde baş ağrısı {0} kat daha sık.")
        rel({ it.waterMl in 1..999 }, "Baş ağrısı", "Az su içtiğin günlerin ertesinde baş ağrısı {0} kat daha sık.")
        rel({ it.caffeine >= 4 }, "Uykusuzluk", "Çok kafein aldığın günlerden sonra uykusuzluk {0} kat daha sık.")
        return out
    }
}
