package com.virtus.remens.edu

import com.virtus.remens.data.L
import com.virtus.remens.domain.Phase

data class Article(val id: String, val phase: Phase?, val trTitle: String, val trBody: String, val enTitle: String, val enBody: String) {
    val title get() = if (L.en) enTitle else trTitle
    val body get() = if (L.en) enBody else trBody
}

/** Kısa, genel bilgilendirme yazıları. Tıbbi tavsiye yerine geçmez. */
object Edu {
    val articles = listOf(
        Article("phases", null, "Döngünün 4 fazı",
            "Döngü reglin ilk günü başlar. Regl (menstrual) fazında rahim iç tabakası dökülür. Foliküler fazda östrojen yükselir, enerji genellikle artar. Ovulasyonda yumurta salınır; bu, sonraki reglden yaklaşık 12-16 gün öncedir. Luteal fazda progesteron yükselir; regl yaklaştıkça PMS belirtileri görülebilir.",
            "The 4 phases of your cycle",
            "Your cycle starts on the first day of your period. In the menstrual phase the uterine lining sheds. In the follicular phase oestrogen rises and energy often increases. At ovulation an egg is released, about 12-16 days before the next period. In the luteal phase progesterone rises; PMS symptoms may appear as your period approaches."),
        Article("normal", null, "Normal döngü nedir?",
            "Yetişkinlerde döngü genellikle 21-35 gün, regl ise 2-7 gün sürer. Döngüler arasında birkaç günlük fark normaldir. Ergenlikte ve menopoza yaklaşırken düzensizlik daha sık görülür. Sürekli 21 günden kısa veya 35 günden uzun döngüler, 7 günden uzun regl ya da 90 günü aşan regl yokluğu hekime danışmayı gerektirir.",
            "What is a normal cycle?",
            "In adults a cycle usually lasts 21-35 days and a period 2-7 days. A few days of variation between cycles is normal. Irregularity is more common in the teen years and approaching menopause. Cycles consistently shorter than 21 or longer than 35 days, periods over 7 days, or no period for more than 90 days are worth discussing with a doctor."),
        Article("pms", Phase.LUTEAL, "PMS ve PMDD",
            "PMS, reglden önceki günlerde şişkinlik, göğüs hassasiyeti, yorgunluk ve duygu değişimleriyle kendini gösterir ve regl başlayınca geçer. Düzenli egzersiz, yeterli uyku, tuz-kafein-alkolü azaltmak yardımcı olabilir. Belirtiler işini, ilişkilerini ciddi biçimde etkiliyorsa (yoğun depresif duygu, öfke, kaygı) PMDD olabilir; tedavi seçenekleri için hekime başvur.",
            "PMS and PMDD",
            "PMS shows up in the days before your period with bloating, breast tenderness, fatigue and mood changes, and eases once bleeding starts. Regular exercise, enough sleep and less salt, caffeine and alcohol can help. If symptoms seriously affect work or relationships (intense low mood, anger, anxiety) it may be PMDD; see a doctor about treatment options."),
        Article("pain", Phase.MENSTRUAL, "Regl ağrısı ne zaman normal değil?",
            "Hafif-orta kramplar sıktır; ılık uygulama, hareket ve hekimin uygun gördüğü ağrı kesiciler rahatlatabilir. Ağrı her ay giderek artıyorsa, ağrı kesiciye rağmen günlük işlerini yapamıyorsan, ilişki sırasında ağrı ya da regl dışında pelvik ağrı varsa endometriozis gibi nedenler açısından değerlendirilmelisin.",
            "When is period pain not normal?",
            "Mild to moderate cramps are common; warmth, movement and pain relief your doctor approves can help. If pain worsens month after month, stops daily activities despite pain relief, or comes with pain during sex or pelvic pain outside your period, get checked for causes such as endometriosis."),
        Article("heavy", Phase.MENSTRUAL, "Yoğun kanama ve demir eksikliği",
            "1-2 saatte bir ped/tampon dolduruyorsan, büyük pıhtılar görüyorsan veya regl 7 günden uzun sürüyorsa kanaman yoğun olabilir. Yoğun kanama demir eksikliğine yol açabilir: yorgunluk, solukluk, baş dönmesi, nefes darlığı belirtileridir. Hekimin hemoglobin ve ferritin tahlili isteyebilir. Saatte bir ped dolduruyor ve baş dönmesi yaşıyorsan acil başvur.",
            "Heavy bleeding and iron deficiency",
            "Soaking a pad or tampon every 1-2 hours, passing large clots or bleeding for more than 7 days may mean heavy bleeding. It can lead to iron deficiency: tiredness, paleness, dizziness and breathlessness are signs. Your doctor may check haemoglobin and ferritin. If you soak a pad every hour and feel dizzy, seek urgent care."),
        Article("tampon", Phase.MENSTRUAL, "Tampon güvenliği",
            "Tamponu 4-8 saatte bir değiştir ve 8 saatten uzun tutma. Akışına uygun en düşük emicilikteki tamponu kullan. Ani yüksek ateş, kusma, ishal, güneş yanığı gibi döküntü ve baş dönmesi toksik şok sendromu belirtisi olabilir: tamponu çıkar ve acil başvur.",
            "Tampon safety",
            "Change your tampon every 4-8 hours and never leave it in longer than 8 hours. Use the lowest absorbency that suits your flow. Sudden high fever, vomiting, diarrhoea, a sunburn-like rash and dizziness can be signs of toxic shock syndrome: remove the tampon and seek urgent care."),
        Article("fertile", Phase.OVULATION, "Verimli pencere",
            "Sperm vücutta 5 güne kadar yaşayabilir, yumurta ise yaklaşık 1 gün. Bu yüzden gebelik şansı ovulasyondan önceki 5 gün ile ovulasyon günü arasında en yüksektir. LH testleri, yumurta akı kıvamında akıntı ve bazal ateş yükselmesi ovulasyonu tespit etmeye yardım eder. Takvim tahmini tek başına doğum kontrol yöntemi değildir.",
            "Your fertile window",
            "Sperm can survive up to 5 days, an egg about 1 day, so pregnancy is most likely from 5 days before ovulation to ovulation day. LH tests, egg-white cervical mucus and a rise in basal temperature help detect ovulation. Calendar predictions alone are not contraception."),
        Article("bbt", null, "Bazal ateş nasıl ölçülür?",
            "Her sabah en az 3 saatlik uykudan sonra, yataktan kalkmadan ve aynı saatte, iki haneli hassas bir termometreyle ölç. Ovulasyondan sonra ateş 0,2-0,5 °C yükselir ve regle kadar yüksek kalır. Hastalık, alkol, geç yatma ve seyahat ölçümü bozabilir; o günü notlarına ekle.",
            "How to measure basal body temperature",
            "Measure every morning after at least 3 hours of sleep, before getting up, at the same time, with a two-decimal thermometer. After ovulation temperature rises by 0.2-0.5 °C and stays high until your period. Illness, alcohol, late nights and travel can disturb readings; note them."),
        Article("pill", null, "Doğum kontrol hapını unutursan",
            "Ne yapman gerektiği hapın türüne ve kaç hap unuttuğuna göre değişir; prospektüsteki \"unutulan hap\" bölümüne bak. Genel olarak hatırladığın anda unutulan hapı al. Kombine haplarda 24 saatten fazla gecikme veya birden çok hap unutma ek koruma gerektirebilir; mini haplarda zaman aralığı çok daha dardır. Hap aldıktan sonra 3-4 saat içinde kusma veya şiddetli ishal de hapın emilmemesine yol açabilir. Emin değilsen eczacına sor.",
            "If you miss a pill",
            "What to do depends on the pill type and how many you missed; check the missed-pill section of the leaflet. Generally take the missed pill as soon as you remember. With combined pills, being more than 24 hours late or missing several pills may need extra protection; progestogen-only pills have a much shorter window. Vomiting or severe diarrhoea within 3-4 hours of taking a pill can also stop it working. Ask your pharmacist if unsure."),
        Article("folic", null, "Gebelik planlarken folik asit",
            "Gebelik planlayan kadınlara, gebelikten en az 1 ay önce başlayıp ilk 3 ay boyunca her gün folik asit kullanmaları önerilir; bu, bebekte nöral tüp defekti riskini azaltır. Genel öneri günde 400 mikrogramdır; bazı durumlarda hekim daha yüksek doz önerebilir. Dozu hekiminle belirle.",
            "Folic acid when planning pregnancy",
            "Women planning pregnancy are advised to take folic acid daily, starting at least 1 month before conception and through the first 3 months; it lowers the risk of neural tube defects. The general recommendation is 400 micrograms a day; your doctor may advise more in some cases."),
        Article("pcos", null, "PKOS belirtileri",
            "Polikistik over sendromu düzensiz veya seyrek regl, akne, tüylenme artışı, saç incelmesi ve kilo vermede zorlukla kendini gösterebilir. Tanı hekim muayenesi, kan tahlilleri ve ultrasonla konur. Döngü kayıtların hekiminle görüşürken çok değerlidir.",
            "Signs of PCOS",
            "Polycystic ovary syndrome can cause irregular or infrequent periods, acne, extra hair growth, thinning hair and difficulty losing weight. Diagnosis is made by a doctor with an exam, blood tests and ultrasound. Your cycle records are valuable at that visit."),
        Article("peri", null, "Perimenopoz",
            "Genellikle 40'lı yaşlarda başlayan geçiş döneminde döngüler düzensizleşir, sıcak basması, gece terlemesi, uyku ve ruh hali değişiklikleri görülebilir. 12 ay hiç regl görmemek menopoz kabul edilir. Menopozdan sonra olan her kanama hekim tarafından değerlendirilmelidir.",
            "Perimenopause",
            "This transition, often starting in your 40s, brings irregular cycles and may cause hot flushes, night sweats, sleep and mood changes. Menopause is 12 months without a period. Any bleeding after menopause should be checked by a doctor."),
        Article("breast", Phase.FOLLICULAR, "Meme kendi muayenesi",
            "Göğüs dokusu regl bittikten sonraki günlerde en az hassastır; bu dönemde ayda bir kendini muayene et. Ayna karşısında şekil, cilt ve meme başı değişikliklerine bak; parmak uçlarınla dairesel hareketlerle tüm memeyi ve koltuk altını yokla. Yeni bir kitle, cilt çekilmesi, meme başı akıntısı fark edersen hekime başvur. Kendi muayenen, hekimin önerdiği taramaların yerine geçmez.",
            "Breast self-exam",
            "Breast tissue is least tender in the days after your period ends; check yourself once a month then. Look in a mirror for changes in shape, skin and nipples; feel the whole breast and armpit with circular finger movements. See a doctor for a new lump, skin dimpling or nipple discharge. Self-exams do not replace screening your doctor recommends."),
        Article("antibiotic", null, "Antibiyotiği doğru kullanmak",
            "Antibiyotiği hekimin söylediği süre boyunca ve eşit aralıklarla kullan; kendini iyi hissetsen bile kuru yarıda bırakma. Bazı antibiyotikler demir, kalsiyum, magnezyum ve antasitlerle birlikte alındığında emilmez; aralarına saat koy. Metronidazol ile alkol alınmamalıdır. Döküntü, nefes darlığı veya şiddetli ishal olursa hekime başvur.",
            "Using antibiotics correctly",
            "Take antibiotics for the full time your doctor says, at even intervals; do not stop early even if you feel better. Some antibiotics are not absorbed with iron, calcium, magnesium or antacids, so space them apart. Avoid alcohol with metronidazole. See a doctor for rash, breathlessness or severe diarrhoea."),
        Article("exercise", null, "Döngü ve egzersiz",
            "Her fazda hareket etmek faydalıdır; yetişkinler için haftada en az 150 dakika orta yoğunlukta aktivite önerilir. Regl döneminde hafif egzersiz krampları azaltabilir. Foliküler faz yoğun antrenman için iyi bir dönem olabilir; luteal fazda ise orta yoğunluk ve iyi bir dinlenme daha rahat gelebilir. Bedenini dinle.",
            "Your cycle and exercise",
            "Moving helps in every phase; adults are advised at least 150 minutes of moderate activity a week. Light exercise during your period may ease cramps. The follicular phase can suit harder training, while moderate intensity and good recovery may feel better in the luteal phase. Listen to your body.")
    )

    fun forPhase(p: Phase): Article? = articles.firstOrNull { it.phase == p }
}
