package com.virtus.remens.data

import java.util.Locale

/** Basit dil katmanı: Türkçe metin anahtardır; İngilizce seçiliyse sözlükten çevrilir. */
object L {
    @Volatile var en: Boolean = false
        private set

    fun apply(lang: String) {
        en = when (lang) {
            "en" -> true
            "tr" -> false
            else -> Locale.getDefault().language != "tr"
        }
    }

    val locale: Locale get() = if (en) Locale.ENGLISH else Locale.forLanguageTag("tr-TR")

    fun t(s: String): String = if (en) (En.map[s] ?: s) else s

    fun tf(s: String, vararg args: Any?): String {
        var r = t(s)
        args.forEachIndexed { i, v -> r = r.replace("{$i}", v.toString()) }
        return r
    }
}
