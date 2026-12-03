package com.virtus.remens.domain

import com.virtus.remens.data.L
import com.virtus.remens.data.Settings
import java.time.LocalDate

/**
 * Erkekler için yaşa göre önerilen sağlık taramaları (genel öneriler; kişisel risk için hekime danışılmalı).
 * Kaynak çerçevesi: Sağlık Bakanlığı ulusal tarama programları ve uluslararası koruyucu sağlık önerileri.
 */
data class Screening(
    val id: String, val trTitle: String, val enTitle: String, val trInfo: String, val enInfo: String,
    val minAge: Int, val maxAge: Int, val everyYears: Int
) {
    val title get() = if (L.en) enTitle else trTitle
    val info get() = if (L.en) enInfo else trInfo
}

data class ScreeningStatus(val s: Screening, val last: LocalDate?, val next: LocalDate, val due: Boolean)

object Screenings {
    val men = listOf(
        Screening("bp", "Tansiyon ölçümü", "Blood pressure check",
            "18 yaşından itibaren en az yılda bir tansiyon ölçtür. Yüksek çıkarsa hekimin takip sıklığını belirler.",
            "From age 18, have your blood pressure checked at least once a year.", 18, 120, 1),
        Screening("lipid", "Kolesterol (lipid) testi", "Cholesterol (lipid) test",
            "35 yaşından itibaren düzenli kolesterol ölçümü önerilir. Sigara, şeker, tansiyon veya ailede kalp hastalığı varsa daha erken ve sık yapılır.",
            "Regular cholesterol testing is advised from 35; earlier and more often with risk factors.", 35, 120, 5),
        Screening("glucose", "Kan şekeri / HbA1c", "Blood sugar / HbA1c",
            "35–70 yaş arası, özellikle kilo fazlası varsa diyabet taraması önerilir.",
            "Diabetes screening is advised between 35 and 70, especially if overweight.", 35, 70, 3),
        Screening("colon", "Kolon kanseri taraması", "Colorectal cancer screening",
            "Gaitada gizli kan testi veya hekimin önerdiği yöntem (kolonoskopi gibi). Türkiye ulusal programında 50–70 yaş, iki yılda bir; bazı rehberler 45 yaştan başlatır. KETEM ve aile hekimleri ücretsiz yapar.",
            "Stool test or colonoscopy as advised. Turkey's national programme covers ages 50–70 every two years; some guidelines start at 45.", 45, 75, 2),
        Screening("psa", "Prostat (PSA) testini hekimle konuş", "Discuss a PSA (prostate) test",
            "55–69 yaş arasında PSA testinin fayda ve zararlarını hekiminle konuşarak karar ver. Ailede prostat kanseri varsa daha erken konuş.",
            "Between 55 and 69, decide on PSA testing together with your doctor; earlier if prostate cancer runs in your family.", 55, 69, 2),
        Screening("checkup", "Genel sağlık kontrolü", "General check-up",
            "Aile hekiminde yılda bir genel kontrol: kilo, bel çevresi, tansiyon, aşılar ve yaşam tarzı değerlendirmesi.",
            "A yearly general check-up with your family doctor.", 18, 120, 1)
    )

    fun age(s: Settings, today: LocalDate = LocalDate.now()): Int? = s.birthYear.takeIf { it in 1900..today.year }?.let { today.year - it }

    fun status(s: Settings, today: LocalDate = LocalDate.now()): List<ScreeningStatus> {
        if (s.gender != "male") return emptyList()
        val a = age(s, today) ?: return emptyList()
        return men.filter { a in it.minAge..it.maxAge }.map { sc ->
            val last = s.screenings[sc.id]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            val next = last?.plusYears(sc.everyYears.toLong()) ?: today
            ScreeningStatus(sc, last, next, !next.isAfter(today))
        }
    }
}
