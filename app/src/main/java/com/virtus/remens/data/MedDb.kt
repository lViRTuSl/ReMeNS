package com.virtus.remens.data

import com.virtus.remens.data.MedCategory.*

/**
 * Hazır ilaç / takviye listesi (arama önerisi içindir, doz önermez).
 * Ticari adlar yalnızca aramayı kolaylaştırmak içindir. Kesin bilgi için prospektüs ve hekim/eczacı esastır.
 */
data class MedInfo(
    val name: String,
    val ingredient: String,
    val category: MedCategory,
    val form: String = "Tablet",
    val keywords: String = "",
    val info: String = ""
)

object MedDb {
    val all: List<MedInfo> = listOf(
        // Ağrı kesici / ateş düşürücü
        MedInfo("Parasetamol", "parasetamol", PAIN, keywords = "parol minoset tylol calpol", info = "Birden fazla soğuk algınlığı ilacında da bulunur; toplam günlük miktara dikkat."),
        MedInfo("İbuprofen", "ibuprofen", PAIN, keywords = "brufen nurofen pedifen", info = "NSAİİ. Tok karnına alınması önerilir."),
        MedInfo("Naproksen sodyum", "naproksen", PAIN, keywords = "apranax naprosyn", info = "NSAİİ. Tok karnına."),
        MedInfo("Deksketoprofen", "deksketoprofen", PAIN, keywords = "arveles", info = "NSAİİ."),
        MedInfo("Flurbiprofen", "flurbiprofen", PAIN, keywords = "majezik", info = "NSAİİ."),
        MedInfo("Diklofenak", "diklofenak", PAIN, keywords = "voltaren cataflam", info = "NSAİİ."),
        MedInfo("Mefenamik asit", "mefenamik asit", PAIN, form = "Kapsül", keywords = "ponstan", info = "NSAİİ, regl ağrısında sık kullanılır."),
        MedInfo("Metamizol", "metamizol", PAIN, keywords = "novalgin", info = "Reçeteli ağrı kesici."),
        MedInfo("Asetilsalisilik asit", "asetilsalisilik asit", PAIN, keywords = "aspirin", info = "Kanamayı artırabilir; yoğun regl kanamasında dikkat."),
        MedInfo("Etodolak", "etodolak", PAIN, keywords = "etol", info = "NSAİİ."),
        MedInfo("Meloksikam", "meloksikam", PAIN, info = "NSAİİ."),
        // Kramp / spazm
        MedInfo("Hiyosin butilbromür", "hiyosin butilbromür", SPASM, form = "Draje", keywords = "buscopan"),
        MedInfo("Drotaverin", "drotaverin", SPASM, keywords = "no-spa nospa"),
        MedInfo("Simetikon", "simetikon", STOMACH, form = "Çiğneme tableti", keywords = "metsil gaz"),
        // Antibiyotik
        MedInfo("Amoksisilin", "amoksisilin", ANTIBIOTIC, keywords = "largopen penisilin", info = "Kuru tamamla. Penisilin alerjisinde kullanılmaz."),
        MedInfo("Amoksisilin + klavulanik asit", "amoksisilin", ANTIBIOTIC, keywords = "augmentin klamoks penisilin", info = "Kuru tamamla. Penisilin alerjisinde kullanılmaz."),
        MedInfo("Sefuroksim", "sefuroksim", ANTIBIOTIC, keywords = "zinnat aksef"),
        MedInfo("Sefiksim", "sefiksim", ANTIBIOTIC, keywords = "suprax"),
        MedInfo("Azitromisin", "azitromisin", ANTIBIOTIC, keywords = "zitromax azitro"),
        MedInfo("Klaritromisin", "klaritromisin", ANTIBIOTIC, keywords = "klacid"),
        MedInfo("Siprofloksasin", "siprofloksasin", ANTIBIOTIC, keywords = "cipro ciproxin", info = "Demir, kalsiyum, magnezyum, çinko ve antasitlerden ayrı alınır."),
        MedInfo("Levofloksasin", "levofloksasin", ANTIBIOTIC, keywords = "tavanic", info = "Mineral takviyelerinden ayrı alınır."),
        MedInfo("Doksisiklin", "doksisiklin", ANTIBIOTIC, form = "Kapsül", keywords = "tetradox", info = "Gebelikte kullanılmaz. Mineral takviyeleri ve süt ürünlerinden ayrı alınır."),
        MedInfo("Nitrofurantoin", "nitrofurantoin", ANTIBIOTIC, form = "Kapsül", info = "İdrar yolu enfeksiyonunda kullanılır."),
        MedInfo("Fosfomisin", "fosfomisin", ANTIBIOTIC, form = "Saşe", keywords = "monurol", info = "Genellikle tek doz."),
        MedInfo("Metronidazol", "metronidazol", ANTIBIOTIC, keywords = "flagyl", info = "Tedavi süresince ve sonrasında alkol alınmamalı."),
        MedInfo("Rifampisin", "rifampisin", ANTIBIOTIC, form = "Kapsül", info = "Hormonal doğum kontrolünün etkisini azaltır."),
        // Mantar
        MedInfo("Flukonazol", "flukonazol", ANTIFUNGAL, form = "Kapsül", keywords = "triflucan fungustatin"),
        MedInfo("Klotrimazol vajinal", "klotrimazol", ANTIFUNGAL, form = "Vajinal tablet/krem", keywords = "canesten"),
        // Doğum kontrol / hormonal
        MedInfo("Kombine doğum kontrol hapı", "etinilestradiol", CONTRACEPTIVE, keywords = "yasmin yaz diane microgynon hap", info = "Her gün aynı saatte alınır."),
        MedInfo("Progestin hap (mini hap)", "desogestrel", CONTRACEPTIVE, keywords = "cerazette", info = "Saat hassasiyeti yüksektir."),
        MedInfo("Acil kontrasepsiyon", "levonorgestrel", CONTRACEPTIVE, keywords = "postinor", info = "Tek doz; en kısa sürede alınmalıdır."),
        MedInfo("Vajinal halka", "etonogestrel", CONTRACEPTIVE, form = "Halka", keywords = "nuvaring"),
        MedInfo("Doğum kontrol bandı", "norelgestromin", CONTRACEPTIVE, form = "Bant", keywords = "evra"),
        MedInfo("Doğum kontrol iğnesi", "medroksiprogesteron", CONTRACEPTIVE, form = "Enjeksiyon", keywords = "depo-provera"),
        MedInfo("Traneksamik asit", "traneksamik asit", HORMONAL, keywords = "transamin", info = "Yoğun regl kanamasında kullanılır."),
        MedInfo("Progesteron", "progesteron", HORMONAL, form = "Kapsül", keywords = "progestan"),
        MedInfo("Dienogest", "dienogest", HORMONAL, keywords = "visanne endometriozis"),
        MedInfo("Letrozol", "letrozol", HORMONAL, keywords = "femara", info = "Gebelikte kullanılmaz."),
        MedInfo("Klomifen sitrat", "klomifen", HORMONAL, keywords = "klomen"),
        MedInfo("Levotiroksin", "levotiroksin", HORMONAL, keywords = "euthyrox levotiron tiroid", info = "Aç karnına, kahvaltıdan 30-60 dk önce; demir/kalsiyumdan ayrı."),
        MedInfo("İzotretinoin", "izotretinoin", OTHER, form = "Kapsül", keywords = "roaccutane zoretanin akne", info = "Gebelikte kesinlikle kullanılmaz; etkili doğum kontrolü gerekir."),
        // Vitamin
        MedInfo("D3 vitamini", "d vitamini", VITAMIN, form = "Damla/tablet", keywords = "devit kolekalsiferol", info = "Yağlı bir öğünle alınması emilimi artırır."),
        MedInfo("B12 vitamini", "b12 vitamini", VITAMIN, keywords = "kobalamin"),
        MedInfo("B kompleks", "b vitamini", VITAMIN),
        MedInfo("Folik asit", "folik asit", VITAMIN, keywords = "folbiol", info = "Gebelik planlarken ve erken gebelikte önerilir."),
        MedInfo("C vitamini", "c vitamini", VITAMIN, form = "Efervesan"),
        MedInfo("E vitamini", "e vitamini", VITAMIN, form = "Kapsül"),
        MedInfo("A vitamini", "a vitamini", VITAMIN, form = "Kapsül", info = "Gebelikte yüksek doz kullanılmamalı."),
        MedInfo("K2 vitamini", "k2 vitamini", VITAMIN),
        MedInfo("Biotin", "biotin", VITAMIN, info = "Bazı tahlil sonuçlarını (ör. tiroid) etkileyebilir; tahlil öncesi hekime söyle."),
        MedInfo("Multivitamin", "multivitamin", VITAMIN),
        // Mineral
        MedInfo("Demir", "demir", MINERAL, keywords = "ferro sanol ferrum maltofer", info = "C vitaminiyle alınması emilimi artırır; kalsiyum, çay ve kahveden ayrı al."),
        MedInfo("Kalsiyum", "kalsiyum", MINERAL, form = "Efervesan/tablet"),
        MedInfo("Magnezyum", "magnezyum", MINERAL, info = "Kramp ve PMS için sık kullanılır."),
        MedInfo("Çinko", "çinko", MINERAL),
        MedInfo("İyot", "iyot", MINERAL),
        MedInfo("Selenyum", "selenyum", MINERAL),
        MedInfo("Kalsiyum + D vitamini", "kalsiyum", MINERAL),
        // Gebelik / emzirme
        MedInfo("Prenatal multivitamin", "multivitamin", PREGNANCY, keywords = "elevit pregnacare"),
        MedInfo("DHA (Omega-3)", "omega-3", PREGNANCY, form = "Kapsül"),
        // Takviye / ek besin
        MedInfo("Omega-3 balık yağı", "omega-3", SUPPLEMENT, form = "Kapsül"),
        MedInfo("Probiyotik", "probiyotik", SUPPLEMENT, form = "Kapsül/saşe"),
        MedInfo("Kolajen", "kolajen", SUPPLEMENT, form = "Toz/saşe"),
        MedInfo("Koenzim Q10", "koenzim q10", SUPPLEMENT, form = "Kapsül"),
        MedInfo("Myo-inositol", "inositol", SUPPLEMENT, form = "Saşe", keywords = "pkos"),
        MedInfo("Çuha çiçeği yağı", "çuha çiçeği yağı", SUPPLEMENT, form = "Kapsül", keywords = "evening primrose"),
        MedInfo("Hayıt (Vitex agnus-castus)", "vitex", SUPPLEMENT, form = "Kapsül", keywords = "agnus castus"),
        MedInfo("Melatonin", "melatonin", SUPPLEMENT),
        MedInfo("Ashwagandha", "ashwagandha", SUPPLEMENT, form = "Kapsül"),
        MedInfo("Sarı kantaron", "sarı kantaron", SUPPLEMENT, form = "Kapsül", keywords = "st john's wort hypericum", info = "Doğum kontrol hapı ve birçok ilaçla etkileşir."),
        MedInfo("Zerdeçal / kurkumin", "kurkumin", SUPPLEMENT, form = "Kapsül"),
        MedInfo("Protein tozu", "protein", SUPPLEMENT, form = "Toz"),
        MedInfo("Kreatin", "kreatin", SUPPLEMENT, form = "Toz"),
        MedInfo("Lif takviyesi", "lif", SUPPLEMENT, form = "Toz"),
        MedInfo("Kızılcık ekstresi", "kızılcık", SUPPLEMENT, form = "Kapsül", keywords = "cranberry idrar yolu"),
        // Alerji
        MedInfo("Setirizin", "setirizin", ALLERGY, keywords = "zyrtec"),
        MedInfo("Levosetirizin", "levosetirizin", ALLERGY, keywords = "xyzal"),
        MedInfo("Desloratadin", "desloratadin", ALLERGY, keywords = "aerius"),
        MedInfo("Feniramin", "feniramin", ALLERGY, keywords = "avil"),
        // Mide
        MedInfo("Pantoprazol", "pantoprazol", STOMACH, keywords = "pulcet controloc", info = "Kahvaltıdan önce aç karnına."),
        MedInfo("Omeprazol", "omeprazol", STOMACH, form = "Kapsül", keywords = "losec"),
        MedInfo("Lansoprazol", "lansoprazol", STOMACH, form = "Kapsül"),
        MedInfo("Antasit", "antasit", STOMACH, form = "Çiğneme tableti/şurup", keywords = "rennie gaviscon talcid", info = "Birçok ilacın emilimini azaltır; 2 saat ara ver."),
        MedInfo("Metoklopramid", "metoklopramid", STOMACH, keywords = "metpamid bulantı"),
        MedInfo("Ondansetron", "ondansetron", STOMACH, keywords = "zofran bulantı"),
        MedInfo("Loperamid", "loperamid", STOMACH, form = "Kapsül", keywords = "ishal"),
        // Kronik
        MedInfo("Metformin", "metformin", CHRONIC, keywords = "glifor glucophage diyabet pkos", info = "Yemekle birlikte."),
        MedInfo("Varfarin", "varfarin", CHRONIC, keywords = "coumadin", info = "Kanamayı artıran ilaçlarla dikkat."),
        MedInfo("Salbutamol inhaler", "salbutamol", CHRONIC, form = "İnhaler", keywords = "ventolin astım"),
        MedInfo("Amlodipin", "amlodipin", CHRONIC, keywords = "norvasc tansiyon"),
        // Psikiyatri / nöroloji
        MedInfo("Sertralin", "sertralin", PSYCH, keywords = "lustral"),
        MedInfo("Essitalopram", "essitalopram", PSYCH, keywords = "cipralex"),
        MedInfo("Fluoksetin", "fluoksetin", PSYCH, form = "Kapsül", keywords = "prozac"),
        MedInfo("Venlafaksin", "venlafaksin", PSYCH, form = "Kapsül", keywords = "efexor"),
        MedInfo("Duloksetin", "duloksetin", PSYCH, form = "Kapsül", keywords = "cymbalta"),
        MedInfo("Karbamazepin", "karbamazepin", PSYCH, keywords = "tegretol", info = "Hormonal doğum kontrolünün etkisini azaltabilir."),
        MedInfo("Lamotrijin", "lamotrijin", PSYCH, keywords = "lamictal", info = "Doğum kontrol hapı ile kan düzeyleri değişebilir."),
        MedInfo("Valproik asit", "valproik asit", PSYCH, keywords = "depakin", info = "Gebelikte ciddi risk; doğum kontrolü gerekir."),
        MedInfo("Triptan (migren)", "sumatriptan", PSYCH, keywords = "imigran migren")
    )

    fun search(q: String): List<MedInfo> {
        val k = q.trim().lowercase()
        if (k.length < 2) return emptyList()
        return all.filter {
            it.name.lowercase().contains(k) || it.ingredient.contains(k) || it.keywords.contains(k)
        }.take(10)
    }

    fun infoFor(m: Medication): MedInfo? =
        all.firstOrNull { it.name.equals(m.name, true) } ?: all.firstOrNull { it.ingredient == m.ingredient.lowercase() }

    val symptoms = listOf(
        "Kramp", "Bel ağrısı", "Baş ağrısı", "Migren", "Göğüs hassasiyeti", "Şişkinlik", "Gaz", "Bulantı",
        "Kusma", "İshal", "Kabızlık", "Akne", "Yorgunluk", "Halsizlik", "Uykusuzluk", "Aşırı uyku",
        "Baş dönmesi", "Sıcak basması", "Gece terlemesi", "Eklem ağrısı", "Kas ağrısı", "Ödem",
        "Tatlı isteği", "Tuzlu isteği", "İştah artışı", "İştahsızlık", "Anormal akıntı", "Kaşıntı",
        "İdrarda yanma", "Sık idrar", "Ateş", "Çarpıntı", "Nefes darlığı", "Saç dökülmesi", "İlişkide ağrı"
    )
    val moods = listOf(
        "Mutlu", "Sakin", "Enerjik", "Hassas", "Sinirli", "Kaygılı", "Üzgün", "Ağlamaklı", "Öfkeli",
        "Umutsuz", "Odaklanamıyorum", "Unutkan", "Libido yüksek", "Libido düşük", "Stresli", "Motivasyonsuz"
    )
    val painAreas = listOf("Karın", "Bel", "Baş", "Göğüs", "Bacak", "Eklem", "Pelvis")
    val skin = listOf("Akne", "Yağlanma", "Kuruluk", "Saç dökülmesi", "Kepek", "Kızarıklık")
    val exerciseTypes = listOf("Yürüyüş", "Koşu", "Yoga", "Pilates", "Ağırlık", "Bisiklet", "Yüzme", "Dans", "Esneme", "HIIT")
    val forms = listOf("Tablet", "Kapsül", "Efervesan", "Şurup", "Damla", "Saşe", "Enjeksiyon", "Krem", "Vajinal", "İnhaler", "Bant", "Halka", "Toz")
}
