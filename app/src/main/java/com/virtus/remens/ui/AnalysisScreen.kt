package com.virtus.remens.ui

import com.virtus.remens.data.L.t
import com.virtus.remens.data.L.tf
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtus.remens.data.AppData
import com.virtus.remens.data.Module
import com.virtus.remens.domain.CycleEngine
import com.virtus.remens.domain.MedEngine

@Composable
fun AnalysisScreen(data: AppData, modifier: Modifier) {
    val info = remember(data) { CycleEngine.analyze(data) }
    val s = data.settings
    val today = info.today
    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        if (s.cycleOn) Section(t("Döngü özeti")) {
            if (!info.hasData) Text(t("Analiz için regl kayıtlarını gir."))
            else {
                Kv(t("Ortalama döngü"), tf("{0} gün", "%.1f".format(info.avgCycle)))
                Kv(t("Değişkenlik (±)"), tf("{0} gün", "%.1f".format(info.sd)))
                Kv(t("Ortalama regl süresi"), tf("{0} gün", info.avgPeriod))
                Kv(t("Kayıtlı döngü"), "${info.cycleLengths.size}")
                Kv(t("Tahmin güveni"), "%${info.confidence}")
                Kv(t("Ovulasyon kaynağı"), com.virtus.remens.data.L.t(info.ovulationSource))
            }
        }
        if (s.cycleOn) PatternsCard(data, max = 8)
        if (s.cycleOn) Section(t("Döngü süreleri (son 12)")) {
            val l = info.cycleLengths.takeLast(12)
            BarChart(l.map { it.toFloat() }, l.map { "${it}" }, Pal.period, band = 21f..35f, highlight = { it < 21f || it > 35f })
            Text(t("Yeşil bant 21–35 gün olağan aralığı gösterir; turuncu çubuklar aralık dışıdır."), style = MaterialTheme.typography.bodySmall)
        }
        if (s.cycleOn) Section(t("Regl süreleri")) {
            val p = info.periodLengths
            BarChart(p.map { it.toFloat() }, p.map { "${it}" }, Pal.periodSoft.copy(alpha = 0.9f), band = 2f..7f, highlight = { it > 7f })
        }
        if (s.cycleOn) Section(t("Döngü gününe göre ortalama ağrı")) {
            val pain = remember(data) { CycleEngine.painByCycleDay(data, 30) }
            if (pain.all { it == 0f }) Text(t("Ağrı kaydı yok.")) else {
                BarChart(pain, (1..30).map { if (it % 5 == 1) "${it}" else "" }, Pal.luteal)
                val peak = pain.indices.maxByOrNull { pain[it] } ?: 0
                Text(tf("En yoğun ağrı genellikle döngünün {0}. günü.", peak + 1), style = MaterialTheme.typography.bodySmall)
            }
        }
        val lastStart = info.lastStart
        if (s.cycleOn && lastStart != null) Section(t("Bazal ateş (bu döngü)")) {
            val days = CycleEngine.between(lastStart, today) + 1
            val temps = (0 until days.coerceAtMost(45)).map { data.logs[lastStart.plusDays(it.toLong()).toString()]?.bbt?.toFloat() }
            val ovIdx = if (info.ovulationSource != "Takvim") CycleEngine.between(lastStart, info.ovulation) else null
            LineChart(temps, Pal.ovulation, marker = ovIdx)
            Text(t("Dikey çizgi tespit edilen ovulasyon günüdür. Her sabah kalkmadan aynı saatte ölçüm önerilir."), style = MaterialTheme.typography.bodySmall)
        }
        if (s.cycleOn) Section(t("Kişisel kalıplar")) {
            val ins = remember(data) { CycleEngine.insights(data, info) }
            if (ins.isEmpty()) Text(t("Kalıp bulmak için birkaç döngü boyunca günlük kayıt gerekiyor."))
            ins.forEach { Text("• ${it}") }
        }
        Section(t("En sık semptomlar")) {
            val f = remember(data) { CycleEngine.symptomFrequency(data).take(10) }
            if (f.isEmpty()) Text(t("Kayıt yok."))
            f.forEach { Kv(com.virtus.remens.data.L.t(it.first), tf("{0} gün", it.second)) }
        }
        Section(t("Ruh hali")) {
            val f = remember(data) { CycleEngine.moodFrequency(data).take(8) }
            if (f.isEmpty()) Text(t("Kayıt yok."))
            f.forEach { Kv(com.virtus.remens.data.L.t(it.first), tf("{0} gün", it.second)) }
        }
        Section(t("İlaç uyumu")) {
            Kv(t("Son 7 gün"), MedEngine.adherence(data, info, 7)?.let { "%${it}" } ?: "-")
            Kv(t("Son 30 gün"), MedEngine.adherence(data, info, 30)?.let { "%${it}" } ?: "-")
            val prnDays = (0 until 30).map { i ->
                val d = today.minusDays((29 - i).toLong()).toString()
                data.doses.count { it.date == d && it.slot.startsWith("PRN") }.toFloat()
            }
            if (prnDays.any { it > 0 }) {
                Text(t("Gerektiğinde alınan ilaçlar (son 30 gün)"))
                BarChart(prnDays, emptyList(), Pal.warn, height = 80.dp)
            }
        }
        val last14 = (13 downTo 0).map { today.minusDays(it.toLong()) }
        if (s.has(Module.WATER)) Section(t("Su (son 14 gün)")) {
            BarChart(last14.map { (data.logs[it.toString()]?.waterMl ?: 0).toFloat() }, last14.map { "${it.dayOfMonth}" }, Pal.water, target = s.waterGoal.toFloat())
        }
        if (s.has(Module.EXERCISE)) Section(t("Egzersiz (dk, son 14 gün)")) {
            BarChart(last14.map { (data.logs[it.toString()]?.exerciseMin ?: 0).toFloat() }, last14.map { "${it.dayOfMonth}" }, Pal.ok)
        }
        if (s.has(Module.SLEEP)) Section(t("Uyku (saat, son 14 gün)")) {
            BarChart(last14.map { (data.logs[it.toString()]?.sleepH ?: 0.0).toFloat() }, last14.map { "${it.dayOfMonth}" }, Pal.luteal, band = 7f..9f)
        }
        if (s.has(Module.WEIGHT)) Section(t("Kilo")) {
            val w = data.logs.values.filter { it.weight != null }.sortedBy { it.date }.takeLast(60)
            LineChart(w.map { it.weight?.toFloat() }, Pal.follicular)
            if (w.size >= 2) Text(tf("{0} → {1} kg. Regl öncesi su tutulumu 1-2 kg dalgalanmaya yol açabilir.", w.first().weight, w.last().weight), style = MaterialTheme.typography.bodySmall)
        }
        if (s.has(Module.VITALS)) Section(t("Tansiyon (büyük)")) {
            val v = data.logs.values.filter { it.sys != null }.sortedBy { it.date }.takeLast(30)
            LineChart(v.map { it.sys?.toFloat() }, Pal.red)
        }
        Text(DISCLAIMER, Modifier.fillMaxWidth().then(Modifier), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(90.dp))
    }
}
