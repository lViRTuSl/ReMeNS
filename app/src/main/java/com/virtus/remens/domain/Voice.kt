package com.virtus.remens.domain

import com.virtus.remens.data.AppData
import com.virtus.remens.data.DoseStatus
import com.virtus.remens.data.L.t
import com.virtus.remens.data.L.tf
import com.virtus.remens.data.MedDb
import com.virtus.remens.data.Repo
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import java.time.LocalDate
import java.util.Locale

/** Sesli/yazılı serbest cümleden günlük kayıt çıkarır: önce kurallar, varsa cihazdaki Gemini Nano ile zenginleştirir. */
object Voice {
    data class Parsed(
        val symptoms: Set<String> = emptySet(), val moods: Set<String> = emptySet(), val pain: Int = 0,
        val waterMl: Int = 0, val meds: Set<String> = emptySet(), val period: String = "", val hotFlashes: Int = 0,
        val note: String = ""
    ) {
        val empty get() = symptoms.isEmpty() && moods.isEmpty() && pain == 0 && waterMl == 0 && meds.isEmpty() && period.isBlank() && hotFlashes == 0
        fun lines(d: AppData): List<String> = buildList {
            if (period == "start") add("🩸 " + t("Regl başladı"))
            if (period == "end") add("🩸 " + t("Regl bitti"))
            if (pain > 0) add("😣 " + tf("Ağrı: {0}/10", pain))
            if (symptoms.isNotEmpty()) add("🤒 " + symptoms.joinToString { t(it) })
            if (moods.isNotEmpty()) add("🙂 " + moods.joinToString { t(it) })
            if (hotFlashes > 0) add("🔥 " + tf("Sıcak basması: {0}", hotFlashes))
            if (waterMl > 0) add("💧 " + tf("{0} ml su", waterMl))
            meds.mapNotNull { id -> d.meds.firstOrNull { it.id == id } }.forEach { add("💊 " + tf("{0} alındı", it.name)) }
        }
    }

    private val tr = Locale.forLanguageTag("tr-TR")
    private fun norm(s: String) = s.lowercase(tr)

    fun rules(d: AppData, text: String): Parsed {
        val q = norm(text)
        val sym = MedDb.symptoms.filter { q.contains(norm(it)) }.toMutableSet()
        if (q.contains("başım ağrı") || q.contains("başım ağrıyor")) sym += "Baş ağrısı"
        if (q.contains("karnım ağrı") || q.contains("kramp")) sym += "Kramp"
        if (q.contains("belim ağrı")) sym += "Bel ağrısı"
        if (q.contains("midem bulan")) sym += "Bulantı"
        if (q.contains("uyuyamadım")) sym += "Uykusuzluk"
        if (q.contains("yorgun")) sym += "Yorgunluk"
        val moods = MedDb.moods.filter { q.contains(norm(it)) }.toMutableSet()
        if (q.contains("gergin") || q.contains("sinirliyim")) moods += "Sinirli"
        if (q.contains("mutluyum")) moods += "Mutlu"
        if (q.contains("stres")) moods += "Stresli"
        val pain = Regex("(\\d{1,2})\\s*(/\\s*10|üzerinden)?\\s*(şiddet|ağrı)").find(q)?.groupValues?.get(1)?.toIntOrNull()
            ?: Regex("ağrı[a-zığüşöç]*\\s+(\\d{1,2})").find(q)?.groupValues?.get(1)?.toIntOrNull()
            ?: if (sym.any { "ağrı" in norm(it) || it == "Kramp" || it == "Migren" }) (if (q.contains("çok") || q.contains("şiddetli")) 7 else 4) else 0
        var water = 0
        Regex("(\\d+(?:[.,]\\d+)?)\\s*(bardak|ml|mililitre|litre|lt|şişe)").findAll(q).forEach { m ->
            val n = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: 0.0
            water += when (m.groupValues[2]) { "bardak" -> (n * 200).toInt(); "şişe" -> (n * 500).toInt(); "litre", "lt" -> (n * 1000).toInt(); else -> n.toInt() }
        }
        val took = listOf("içtim", "aldım", "kullandım", "yuttum", "taktım", "sürdüm").any { q.contains(it) }
        val meds = if (!took) emptySet() else d.meds.filter { it.active }.filter { m ->
            val w = norm(m.name).split(' ', '-').firstOrNull { it.length >= 3 } ?: return@filter false
            q.contains(w) || (m.ingredient.isNotBlank() && q.contains(norm(m.ingredient).take(6)))
        }.map { it.id }.toSet()
        val period = when {
            Regex("(regl|adet|period)[a-zığüşöç]* (başladı|oldum|geldi)").containsMatchIn(q) || q.contains("regl oldum") -> "start"
            Regex("(regl|adet)[a-zığüşöç]* (bitti|sona erdi)").containsMatchIn(q) -> "end"
            else -> ""
        }
        val flashes = Regex("(\\d+)\\s*(kez|kere|defa)?\\s*sıcak bas").find(q)?.groupValues?.get(1)?.toIntOrNull()
            ?: if (q.contains("sıcak bas")) 1 else 0
        return Parsed(sym, moods, pain.coerceIn(0, 10), water, meds, period, flashes, text.trim())
    }

    /** Nano varsa kurallarla birleştirir (Nano yalnızca bilinen listeden seçebilir). */
    suspend fun parse(d: AppData, text: String): Parsed {
        val r = rules(d, text)
        if (!com.virtus.remens.ai.Nano.ready()) return r
        val meds = d.meds.filter { it.active }
        val prompt = "Kullanıcının sağlık günlüğü cümlesini JSON'a çevir. Sadece listelerdeki değerleri kullan.\n" +
            "Semptomlar: ${MedDb.symptoms.joinToString()}\nRuh hali: ${MedDb.moods.joinToString()}\n" +
            "İlaçlar (index:ad): ${meds.mapIndexed { i, m -> "$i:${m.name}" }.joinToString()}\n" +
            "Şema: {\"symptoms\":[],\"moods\":[],\"pain\":0-10,\"water_ml\":0,\"meds\":[index],\"period\":\"start|end|\",\"hot_flashes\":0}\n" +
            "Cümle: \"$text\""
        val ans = com.virtus.remens.ai.Nano.ask(prompt, maxTokens = 200) ?: return r
        val o = runCatching { Json.parseToJsonElement(Regex("\\{[\\s\\S]*\\}").find(ans)!!.value) as JsonObject }.getOrNull() ?: return r
        fun arr(k: String) = runCatching { o[k]!!.jsonArray.map { it.jsonPrimitive.content } }.getOrDefault(emptyList())
        fun num(k: String) = runCatching { o[k]!!.jsonPrimitive.content.toDouble().toInt() }.getOrDefault(0)
        return r.copy(
            symptoms = r.symptoms + arr("symptoms").filter { it in MedDb.symptoms },
            moods = r.moods + arr("moods").filter { it in MedDb.moods },
            pain = maxOf(r.pain, num("pain").coerceIn(0, 10)),
            waterMl = if (r.waterMl > 0) r.waterMl else num("water_ml").coerceIn(0, 5000),
            meds = r.meds + arr("meds").mapNotNull { it.toIntOrNull()?.let { i -> meds.getOrNull(i)?.id } },
            period = r.period.ifBlank { o["period"]?.jsonPrimitive?.content?.takeIf { it == "start" || it == "end" } ?: "" },
            hotFlashes = maxOf(r.hotFlashes, num("hot_flashes").coerceIn(0, 50))
        )
    }

    fun apply(p: Parsed) {
        val today = LocalDate.now()
        val d = Repo.data.value
        val l = Actions.log(d, today)
        Actions.saveLog(l.copy(
            symptoms = l.symptoms + p.symptoms, moods = l.moods + p.moods, pain = maxOf(l.pain, p.pain),
            hotFlashes = l.hotFlashes + p.hotFlashes,
            note = if (p.note.isBlank()) l.note else (l.note + "\n🎙 " + p.note).trim()
        ))
        if (p.waterMl > 0) Actions.addWater(p.waterMl)
        if (p.period == "start") Actions.startPeriod(today)
        if (p.period == "end") Actions.endPeriod(today)
        val info = CycleEngine.analyze(Repo.data.value)
        p.meds.forEach { id ->
            val m = Repo.data.value.meds.firstOrNull { it.id == id } ?: return@forEach
            if (m.type == com.virtus.remens.data.ScheduleType.PRN) { Actions.takePrn(id); return@forEach }
            val slot = MedEngine.plan(Repo.data.value, info, today).filter { it.med.id == id && it.event == null }.minByOrNull {
                runCatching { kotlin.math.abs(java.time.LocalTime.parse(it.slot).toSecondOfDay() - java.time.LocalTime.now().toSecondOfDay()) }.getOrDefault(0)
            }?.slot
            if (slot != null) Actions.setDose(id, today, slot, DoseStatus.TAKEN) else Actions.takePrn(id)
        }
    }
}
