package com.virtus.remens.ui

import com.virtus.remens.data.L.t
import com.virtus.remens.data.L.tf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtus.remens.data.AppData
import com.virtus.remens.data.DayLog
import com.virtus.remens.data.Goal
import com.virtus.remens.data.MedDb
import com.virtus.remens.data.Module
import com.virtus.remens.domain.Actions
import java.time.LocalDate
import kotlin.math.roundToInt

private fun String.toD(): Double? = toDoubleOrNull()
private fun String.toI(): Int? = toDoubleOrNull()?.roundToInt()
private fun Number?.s(): String = this?.toString() ?: ""

@Composable
fun LogScreen(data: AppData, date: LocalDate, nav: Nav) {
    val s = data.settings
    val orig = data.logs[date.toString()] ?: DayLog(date.toString())
    var l by remember(date) { mutableStateOf(orig) }
    var bbt by remember(date) { mutableStateOf(orig.bbt.s()) }
    var sleepH by remember(date) { mutableStateOf(orig.sleepH.s()) }
    var weight by remember(date) { mutableStateOf(orig.weight.s()) }
    var waist by remember(date) { mutableStateOf(orig.waist.s()) }
    var sys by remember(date) { mutableStateOf(orig.sys.s()) }
    var dia by remember(date) { mutableStateOf(orig.dia.s()) }
    var pulse by remember(date) { mutableStateOf(orig.pulse.s()) }
    var glucose by remember(date) { mutableStateOf(orig.glucose.s()) }
    var temp by remember(date) { mutableStateOf(orig.temp.s()) }
    var water by remember(date) { mutableStateOf(if (orig.waterMl > 0) orig.waterMl.toString() else "") }
    var exMin by remember(date) { mutableStateOf(if (orig.exerciseMin > 0) orig.exerciseMin.toString() else "") }
    var tag by remember(date) { mutableStateOf("") }
    val teen = s.goal == Goal.TEEN

    fun save() {
        Actions.saveLog(
            l.copy(
                bbt = bbt.toD(), sleepH = sleepH.toD(), weight = weight.toD(), waist = waist.toD(),
                sys = sys.toI(), dia = dia.toI(), pulse = pulse.toI(), glucose = glucose.toI(), temp = temp.toD(),
                waterMl = water.toI() ?: 0, exerciseMin = exMin.toI() ?: 0
            )
        )
        nav.pop()
    }

    Scaffold(topBar = {
        BackBar(date.long(), nav.pop) { TextButton(onClick = { save() }) { Text(t("Kaydet")) } }
    }) { pad ->
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState())) {
            if (s.cycleOn) Section(t("Kanama")) {
                SingleChips((0..5).map { it to flowLabel(it).replaceFirstChar { c -> c.uppercase() } }, l.flow) { l = l.copy(flow = it) }
                Stepper(t("Kullanılan ped/tampon"), l.pads, 0..30) { l = l.copy(pads = it) }
                Text(t("Saatte 1'den fazla ped dolduruyorsan \"Çok yoğun\" seç."), style = MaterialTheme.typography.bodySmall)
            }
            Section(tf("Ağrı: {0}/10", l.pain)) {
                Slider(value = l.pain.toFloat(), onValueChange = { l = l.copy(pain = it.roundToInt()) }, valueRange = 0f..10f, steps = 9)
                if (l.pain > 0) MultiChips(MedDb.painAreas, l.painAreas) { l = l.copy(painAreas = it) }
            }
            Section(t("Semptomlar")) { MultiChips(MedDb.symptoms, l.symptoms) { l = l.copy(symptoms = it) } }
            if (s.goal == Goal.PERIMENOPAUSE || l.hotFlashes > 0) MenopauseLogSection(l) { l = it }
            Section(t("Ruh hali")) {
                MultiChips(MedDb.moods.filter { !teen || !it.startsWith("Libido") }, l.moods) { l = l.copy(moods = it) }
                Stepper(t("Stres"), l.stress, 0..5) { l = l.copy(stress = it) }
                Stepper(t("Enerji"), l.energy, 0..5) { l = l.copy(energy = it) }
            }
            if (s.cycleOn && !teen && s.goal != Goal.PREGNANT) Section(t("Doğurganlık işaretleri")) {
                Text(t("Servikal mukus"))
                SingleChips(listOf(0 to t("Yok"), 1 to t("Kuru"), 2 to t("Yapışkan"), 3 to t("Kremsi"), 4 to t("Sulu"), 5 to t("Yumurta akı")), l.mucus) { l = l.copy(mucus = it) }
                NumField(t("Bazal vücut sıcaklığı (°C)"), bbt, Modifier.fillMaxWidth()) { bbt = it }
                Text(t("Ovulasyon (LH) testi"))
                SingleChips(listOf(0 to t("Yapılmadı"), 1 to t("Negatif"), 2 to t("Pozitif")), l.lh) { l = l.copy(lh = it) }
                Text(t("Gebelik testi"))
                SingleChips(listOf(0 to t("Yapılmadı"), 1 to t("Negatif"), 2 to t("Pozitif")), l.pregTest) { l = l.copy(pregTest = it) }
            }
            if (s.cycleOn && !teen) Section(t("Cinsel aktivite")) {
                SingleChips(listOf(0 to t("Yok"), 1 to t("Korunmalı"), 2 to t("Korunmasız")), l.sex) { l = l.copy(sex = it) }
            }
            Section(t("Yaşam")) {
                SwitchRow(t("Alkol aldım"), l.alcohol) { l = l.copy(alcohol = it) }
                Stepper(t("Kafein (fincan)"), l.caffeine, 0..10) { l = l.copy(caffeine = it) }
                if (s.has(Module.WATER)) NumField(t("Su (ml)"), water, Modifier.fillMaxWidth(), decimal = false) { water = it }
                if (s.has(Module.EXERCISE)) {
                    NumField(t("Egzersiz (dk)"), exMin, Modifier.fillMaxWidth(), decimal = false) { exMin = it }
                    SingleChips(MedDb.exerciseTypes.map { it to it }, l.exerciseType) { l = l.copy(exerciseType = it) }
                }
                if (s.has(Module.SLEEP)) NumField(t("Uyku (saat)"), sleepH, Modifier.fillMaxWidth()) { sleepH = it }
            }
            if (s.has(Module.WEIGHT)) Section(t("Vücut")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(t("Kilo (kg)"), weight, Modifier.weight(1f)) { weight = it }
                    NumField(t("Bel (cm)"), waist, Modifier.weight(1f)) { waist = it }
                }
            }
            if (s.has(Module.VITALS)) Section(t("Vital bulgular")) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(t("Büyük tansiyon"), sys, Modifier.weight(1f), decimal = false) { sys = it }
                    NumField(t("Küçük tansiyon"), dia, Modifier.weight(1f), decimal = false) { dia = it }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(t("Nabız"), pulse, Modifier.weight(1f), decimal = false) { pulse = it }
                    NumField(t("Ateş (°C)"), temp, Modifier.weight(1f)) { temp = it }
                }
                NumField(t("Kan şekeri (mg/dL)"), glucose, Modifier.fillMaxWidth(), decimal = false) { glucose = it }
            }
            if (s.has(Module.SKIN)) Section(t("Cilt ve saç")) { MultiChips(MedDb.skin, l.skin) { l = l.copy(skin = it) } }
            Section(t("Özel etiketler ve not")) {
                if (l.tags.isNotEmpty()) MultiChips(l.tags.toList(), l.tags) { l = l.copy(tags = it) }
                Row {
                    TextF(t("Yeni etiket"), tag, Modifier.weight(1f)) { tag = it }
                    TextButton(onClick = { if (tag.isNotBlank()) { l = l.copy(tags = l.tags + tag.trim()); tag = "" } }) { Text(t("Ekle")) }
                }
                TextF(t("Not"), l.note, singleLine = false) { l = l.copy(note = it) }
            }
            Button(onClick = { save() }, Modifier.fillMaxWidth().padding(16.dp)) { Text(t("Kaydet")) }
            Spacer(Modifier.height(24.dp))
        }
    }
}
