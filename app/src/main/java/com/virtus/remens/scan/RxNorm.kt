package com.virtus.remens.scan

import com.virtus.remens.data.DrugList
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Uluslararası kaynak: ABD Ulusal Tıp Kütüphanesi RxNorm / RxClass (ücretsiz, anahtar gerekmez).
 * Yurt dışı kutular ve etken madde adları için ticari ad → etken madde → WHO ATC sınıfı.
 * Ağ çağrısıdır; IO iş parçacığında kullanılmalı.
 */
object RxNorm {
    private const val BASE = "https://rxnav.nlm.nih.gov/REST"

    private fun get(path: String): JsonObject? = runCatching {
        val c = URL(BASE + path).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 12000
        c.setRequestProperty("Accept", "application/json")
        if (c.responseCode !in 200..299) return null
        Json.parseToJsonElement(c.inputStream.bufferedReader().use { it.readText() }) as JsonObject
    }.getOrNull()

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun JsonElement?.obj() = this as? JsonObject
    private fun JsonObject.s(k: String) = this[k]?.jsonPrimitive?.content ?: ""

    /** Ad → (rxcui, eşleşen ad). */
    fun match(name: String): Pair<String, String>? {
        val c = get("/approximateTerm.json?term=${enc(name)}&maxEntries=3&option=1")?.get("approximateGroup").obj()
            ?.get("candidate")?.let { runCatching { it.jsonArray }.getOrNull() }?.firstOrNull().obj() ?: return null
        if ((c.s("score").toDoubleOrNull() ?: 0.0) < 4.0) return null
        return c.s("rxcui") to c.s("name")
    }

    /** rxcui → etken madde(ler) (IN) [(rxcui, ad)]. */
    fun ingredients(rxcui: String): List<Pair<String, String>> {
        val groups = get("/rxcui/$rxcui/related.json?rela=tradename_of+has_ingredient+has_precise_ingredient")?.get("relatedGroup").obj()
            ?.get("conceptGroup")?.let { runCatching { it.jsonArray }.getOrNull() } ?: return emptyList()
        val out = groups.flatMap { g -> g.obj()?.get("conceptProperties")?.let { runCatching { it.jsonArray }.getOrNull() }?.mapNotNull { p -> p.obj()?.let { it.s("rxcui") to it.s("name") } } ?: emptyList() }
        if (out.isNotEmpty()) return out.distinctBy { it.first }
        // Zaten etken maddeyse kendisi
        val p = get("/rxcui/$rxcui/properties.json")?.get("properties").obj() ?: return emptyList()
        return if (p.s("tty") == "IN") listOf(rxcui to p.s("name")) else emptyList()
    }

    /** Etken madde rxcui → sistemik kullanım için en uygun ATC (4. düzey, ör. M01AE). */
    fun atc(ingredientRxcui: String): String {
        val list = get("/rxclass/class/byRxcui.json?rxcui=$ingredientRxcui&relaSource=ATC")?.get("rxclassDrugInfoList").obj()
            ?.get("rxclassDrugInfo")?.let { runCatching { it.jsonArray }.getOrNull() } ?: return ""
        val codes = list.mapNotNull { x ->
            val o = x.obj() ?: return@mapNotNull null
            if (o["minConcept"].obj()?.s("rxcui") != ingredientRxcui) return@mapNotNull null
            o["rxclassMinConceptItem"].obj()?.s("classId")
        }.distinct()
        val topical = listOf("D", "S", "M02", "R02", "C05", "G02", "A01")
        return codes.firstOrNull { c -> topical.none { c.startsWith(it) } } ?: codes.firstOrNull() ?: ""
    }

    /** Ticari ad veya etken madde adı ile tam arama. */
    fun lookup(name: String): DrugCandidate? {
        val clean = name.replace(Regex("[^\\p{L}\\p{N} .,/-]"), " ").trim()
        if (clean.length < 3) return null
        val (cui, matched) = match(clean) ?: return null
        val ins = ingredients(cui)
        val ing = ins.joinToString(" + ") { it.second }
        val atc = ins.firstOrNull()?.let { atc(it.first) } ?: ""
        if (ing.isBlank() && atc.isBlank()) return null
        return DrugCandidate("Uluslararası (RxNorm)", matched.ifBlank { clean }, ing.lowercase(), "", "", DrugList.categoryOf(atc), "ABD NLM RxNorm kaydı; Türkiye'deki adı farklı olabilir.", atc)
    }

    /** Etken madde adından yalnızca ATC (TİTCK'da bulunamazsa). */
    fun atcFor(ingredientOrName: String): String {
        val (cui, _) = match(ingredientOrName) ?: return ""
        val ins = ingredients(cui)
        return ins.firstOrNull()?.let { atc(it.first) } ?: ""
    }
}
