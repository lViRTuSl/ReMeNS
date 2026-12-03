package com.virtus.remens.importer

import com.virtus.remens.data.PeriodRecord
import com.virtus.remens.domain.CycleEngine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.time.LocalDate
import kotlin.math.abs

/**
 * Başka uygulamalardan regl geçmişi içe aktarma (en iyi çaba):
 * - Clue dışa aktarımı (JSON, "type": "period" günleri)
 * - Flo ve benzeri JSON (start/end alanlı nesneler)
 * - CSV / metin (satır başına 1 tarih = kanamalı gün, 2 tarih = başlangıç ve bitiş)
 */
object Importer {
    private val iso = Regex("(\\d{4})-(\\d{2})-(\\d{2})")
    private val tr = Regex("(\\d{1,2})[./](\\d{1,2})[./](\\d{4})")

    private fun dates(s: String): List<LocalDate> {
        val out = mutableListOf<LocalDate>()
        iso.findAll(s).forEach { m -> runCatching { out += LocalDate.of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt()) } }
        if (out.isEmpty()) tr.findAll(s).forEach { m -> runCatching { out += LocalDate.of(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt()) } }
        return out
    }

    fun parse(text: String): List<PeriodRecord> {
        val ranges = mutableListOf<Pair<LocalDate, LocalDate?>>()
        val days = mutableSetOf<LocalDate>()
        val trimmed = text.trimStart()
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) {
            runCatching { walk(Json.parseToJsonElement(trimmed), null, ranges, days) }
        } else {
            text.lines().drop(0).forEach { line ->
                val ds = dates(line)
                when {
                    ds.size >= 2 -> ranges += ds[0] to ds[1]
                    ds.size == 1 -> days += ds[0]
                }
            }
        }
        // Günleri ardışık bloklara çevir
        val sorted = days.sorted()
        var st: LocalDate? = null; var prev: LocalDate? = null
        sorted.forEach { d ->
            if (st == null) { st = d; prev = d }
            else if (CycleEngine.between(prev!!, d) <= 2) prev = d
            else { ranges += st!! to prev; st = d; prev = d }
        }
        if (st != null) ranges += st!! to prev
        // Tekilleştir
        val out = mutableListOf<PeriodRecord>()
        ranges.filter { (a, b) -> b == null || !b.isBefore(a) && CycleEngine.between(a, b) <= 15 }
            .sortedBy { it.first }
            .forEach { (a, b) ->
                if (out.none { abs(CycleEngine.between(LocalDate.parse(it.start), a)) <= 3 })
                    out += PeriodRecord(start = a.toString(), end = b?.toString())
            }
        return out
    }

    private fun walk(e: JsonElement, key: String?, ranges: MutableList<Pair<LocalDate, LocalDate?>>, days: MutableSet<LocalDate>) {
        when (e) {
            is JsonObject -> {
                val keys = e.keys.associateBy { it.lowercase() }
                val type = (e["type"] as? JsonPrimitive)?.content?.lowercase()
                val dateVal = (e["date"] as? JsonPrimitive)?.content ?: (e["day"] as? JsonPrimitive)?.content
                val startKey = keys.entries.firstOrNull { it.key.contains("start") && (it.key.contains("date") || it.key.contains("time") || it.key == "start") }?.value
                val endKey = keys.entries.firstOrNull { it.key.contains("end") && (it.key.contains("date") || it.key.contains("time") || it.key == "end") }?.value
                val periodContext = (key ?: "").lowercase().let { it.contains("period") || it.contains("menstru") || it.contains("cycle") }
                if (type != null && (type.contains("period") || type.contains("menstru") || type.contains("bleeding")) && dateVal != null) {
                    dates(dateVal).firstOrNull()?.let { days += it }
                } else if (startKey != null && (periodContext || type?.contains("period") == true || e.keys.any { it.lowercase().contains("period") })) {
                    val a = dates((e[startKey] as? JsonPrimitive)?.content ?: "").firstOrNull()
                    val b = endKey?.let { dates((e[it] as? JsonPrimitive)?.content ?: "").firstOrNull() }
                    if (a != null) ranges += a to b
                }
                e.forEach { (k, v) -> walk(v, k, ranges, days) }
            }
            is JsonArray -> e.forEach { child ->
                if (child is JsonPrimitive && (key ?: "").lowercase().let { it.contains("period") || it.contains("menstru") || it.contains("bleed") })
                    dates(child.content).firstOrNull()?.let { days += it }
                else walk(child, key, ranges, days)
            }
            else -> {}
        }
    }

    /** Mevcut kayıtlarla çakışmayanları döndürür. */
    fun newOnly(existing: List<PeriodRecord>, found: List<PeriodRecord>): List<PeriodRecord> =
        found.filter { f -> existing.none { abs(CycleEngine.between(LocalDate.parse(it.start), LocalDate.parse(f.start))) <= 3 } }
}
