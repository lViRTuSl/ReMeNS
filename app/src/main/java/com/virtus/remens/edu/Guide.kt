package com.virtus.remens.edu

import com.virtus.remens.data.L

data class GuideItem(val icon: String, val trTitle: String, val trSteps: List<String>, val enTitle: String, val enSteps: List<String>) {
    val title get() = (if (L.en) enTitle else trTitle).replace("ReMeNS", L.brand)
    val steps get() = (if (L.en) enSteps else trSteps).map { it.replace("ReMeNS", L.brand) }
}

/** Uygulama içi kullanma kılavuzu: kısa, adım adım. */
object Guide {
    val items = listOf(
        GuideItem("🚀", "İlk kurulum", listOf(
            "Hedefini seç (takip, gebelik isteği, gebelik, doğum kontrol, menopoz).",
            "Son regl başlangıç tarihini gir. Hatırlamıyorsan boş bırak, ilk reglinde \"Regl başladı\"ya dokun.",
            "Uyanış ve yatış saatini gir; tüm hatırlatmalar bu saatlere göre kurulur.",
            "İstersen PIN koy. Bildirim izni sorulunca \"İzin ver\" de."
        ), "First setup", listOf(
            "Choose your goal (tracking, trying to conceive, pregnancy, contraception, menopause).",
            "Enter the first day of your last period. If you don't remember, leave it and tap \"Period started\" when it comes.",
            "Enter your wake-up and bedtime; all reminders are set around them.",
            "Set a PIN if you like. Tap \"Allow\" when asked for notifications."
        )),
        GuideItem("🩸", "Reglimi nasıl kaydederim?", listOf(
            "Regl başladığı gün Bugün ekranında \"Regl başladı\"ya dokun.",
            "Bittiğinde \"Regl bitti\"ye dokun. Unutursan ReMeNS ertesi gün sorar.",
            "Geçmiş bir tarih için Takvim'de güne dokun, \"Regl başladı / bitti\" seç.",
            "Eski kayıtlarını Ben > Sağlık kayıtları > Regl kayıtlarını düzenle bölümünden toplu ekleyebilirsin."
        ), "How do I log my period?", listOf(
            "On the day it starts, tap \"Period started\" on the Today screen.",
            "Tap \"Period ended\" when it's over. If you forget, ReMeNS asks the next day.",
            "For a past date, tap the day in Calendar and choose \"Period started / ended\".",
            "Add older periods in bulk via Me > Health records > Edit period records."
        )),
        GuideItem("📝", "Günlük kayıt", listOf(
            "Sağ alttaki + düğmesine dokun.",
            "Kanama, ağrı, semptom ve ruh halini seç; yalnızca olanları işaretlemen yeterli.",
            "Gebelik istiyorsan mukus, bazal ateş ve LH testini de gir; ovulasyon tespiti kesinleşir.",
            "\"Kaydet\"e dokun. Ne kadar düzenli kaydedersen tahminler o kadar iyileşir."
        ), "Daily log", listOf(
            "Tap the + button at the bottom right.",
            "Pick bleeding, pain, symptoms and mood; mark only what applies.",
            "If trying to conceive, also enter mucus, basal temperature and LH tests to confirm ovulation.",
            "Tap \"Save\". The more regularly you log, the better the predictions."
        )),
        GuideItem("🔮", "Tahminleri okumak", listOf(
            "Bugün ekranındaki halka döngünü gösterir: kırmızı regl, yeşil verimli günler, koyu yeşil ovulasyon, nokta bugün.",
            "\"±2 gün\" tahminin olası aralığıdır; güven yüzdesi kayıt arttıkça yükselir.",
            "Takvimde açık kırmızı günler tahmini regldir.",
            "Takvim tahmini doğum kontrol yöntemi değildir."
        ), "Reading predictions", listOf(
            "The ring on Today shows your cycle: red period, green fertile days, dark green ovulation, dot is today.",
            "\"±2 days\" is the likely range; the confidence percentage rises as you log more.",
            "Light red days on the calendar are predicted periods.",
            "Calendar predictions are not contraception."
        )),
        GuideItem("💊", "İlaç, vitamin, takviye ekleme", listOf(
            "İlaçlar sekmesinde + düğmesine dokun.",
            "\"Karekod / barkod okut\"a dokun. ReMeNS TİTCK listesinde ve (Gemini anahtarın varsa) internette arar; çıkan sonuçlardan doğru olanı seç.",
            "Bulunamazsa ilacın adını yaz ve dozunu gir (ör. 1 tablet).",
            "Günde kaç kez alacağını ve kaç gün kullanacağını seç; saatler otomatik ayarlanır.",
            "\"Kaydet\"e dokun. Stok, son kullanma, özel plan gibi ayarlar \"Gelişmiş ayarlar\" altındadır."
        ), "Adding medication, vitamins, supplements", listOf(
            "Tap + in the Meds tab.",
            "Tap \"Scan QR / barcode\". ReMeNS searches the TİTCK list and (if you have a Gemini key) the internet; pick the right result.",
            "If nothing is found, type the medicine name and its dose (e.g. 1 tablet).",
            "Choose how many times a day and for how many days; times are set automatically.",
            "Tap \"Save\". Stock, expiry and special schedules are under \"Advanced settings\"."
        )),
        GuideItem("⏰", "İlaç hatırlatmasına cevap", listOf(
            "Bildirimdeki \"Aldım\"a dokun; doz işaretlenir ve stoktan düşer.",
            "\"Ertele\" 10 dakika sonra yeniden hatırlatır (süreyi Ben > Hatırlatmalar'dan değiştir).",
            "\"Atla\" dozu atlanmış olarak kaydeder.",
            "Gerektiğinde alınan ilaçlarda (ağrı kesici) \"Aldım\" dediğinde günlük sınır ve çift doz kontrol edilir.",
            "Kutuyu okutarak da \"Aldım\" diyebilirsin: İlaçlar > Barkodla \"Aldım\"."
        ), "Responding to medication reminders", listOf(
            "Tap \"Taken\" in the notification; the dose is marked and stock is reduced.",
            "\"Snooze\" reminds you again in 10 minutes (change it in Me > Reminders).",
            "\"Skip\" records the dose as skipped.",
            "For as-needed medicines (pain relief), tapping \"Taken\" checks your daily limit and double dosing.",
            "You can also mark a dose by scanning the box: Meds > \"Taken\" by barcode."
        )),
        GuideItem("🔔", "Bildirimler gelmiyorsa", listOf(
            "Ben > Bildirim izinleri bölümünde bildirimler ve tam zamanlı alarm \"Açık\" olmalı.",
            "Telefon ayarlarında ReMeNS'i pil optimizasyonundan çıkar (özellikle Xiaomi, Huawei, Samsung).",
            "Ben > Hatırlatmalar'da ilgili hatırlatmanın açık olduğunu kontrol et.",
            "Telefonu yeniden başlattıktan sonra hatırlatmalar otomatik yeniden kurulur."
        ), "If notifications don't arrive", listOf(
            "In Me > Notification permissions, notifications and exact alarms must be \"On\".",
            "In phone settings, exclude ReMeNS from battery optimisation (especially Xiaomi, Huawei, Samsung).",
            "Check that the reminder is switched on in Me > Reminders.",
            "Reminders are set up again automatically after a restart."
        )),
        GuideItem("💧", "Su, egzersiz, uyku ve sağlık takibi", listOf(
            "Ben > Modüller'den istediğin takibi aç (su, egzersiz, uyku, kilo, tansiyon, cilt, tahliller, randevular).",
            "Su kartındaki \"+250 ml\" ile ya da bildirimdeki düğmeyle su ekle.",
            "Saat veya sağlık uygulaması kullanıyorsan Ben > Health Connect'i aç; adım, uyku ve kilo otomatik gelir.",
            "Analiz sekmesi tüm grafikleri ve kişisel kalıplarını gösterir."
        ), "Water, exercise, sleep and health tracking", listOf(
            "Turn on what you want in Me > Modules (water, exercise, sleep, weight, blood pressure, skin, labs, appointments).",
            "Add water with \"+250 ml\" on the water card or the notification button.",
            "If you use a watch or health app, turn on Me > Health Connect; steps, sleep and weight come in automatically.",
            "The Analysis tab shows all charts and your personal patterns."
        )),
        GuideItem("⚠️", "Uyarılar ne anlama gelir?", listOf(
            "Turuncu: dikkat et (ör. düzensiz döngü, ilaç etkileşimi).",
            "Kırmızı: hekime danış (ör. çok yoğun kanama, 90 gün regl yok, gebelikte kanama).",
            "Uyarılar tanı değildir; hekiminle konuşurken Ben > Doktor raporu (PDF) çok işe yarar.",
            "Acil durumda 112'yi ara."
        ), "What do alerts mean?", listOf(
            "Orange: pay attention (e.g. irregular cycle, drug interaction).",
            "Red: see a doctor (e.g. very heavy bleeding, no period for 90 days, bleeding in pregnancy).",
            "Alerts are not a diagnosis; Me > Doctor report (PDF) is very useful at your appointment.",
            "In an emergency call 112."
        )),
        GuideItem("💬", "Asistan", listOf(
            "Bugün ekranında \"Asistana sor\"a dokun.",
            "Hazır sorulardan birini seç ya da kendi sorunu yaz: \"Reglim neden gecikti?\" gibi.",
            "Asistan normalde yalnızca telefondaki verilerle çalışır.",
            "Daha geniş sorular için Ben > Asistan ve yapay zekâ bölümünden kendi Gemini anahtarını girebilirsin."
        ), "Assistant", listOf(
            "Tap \"Ask the assistant\" on Today.",
            "Pick a suggested question or type your own, e.g. \"Why is my period late?\".",
            "By default the assistant works only with data on your phone.",
            "For broader questions you can enter your own Gemini key in Me > Assistant and AI."
        )),
        GuideItem("👨‍👩‍👧", "Profiller ve paylaşım", listOf(
            "Ben > Profiller > + Profil ekle ile aynı telefonda başka biri için ayrı profil aç.",
            "Profil adına dokunarak geçiş yap; her profilin PIN'i ve verisi ayrıdır.",
            "Ben > Partner / aile ile paylaş: neyi paylaşacağını seç, \"Özeti paylaş\" ile mesaj olarak gönder."
        ), "Profiles and sharing", listOf(
            "Create a separate profile for someone else on the same phone with Me > Profiles > + Add profile.",
            "Tap a profile name to switch; each profile has its own PIN and data.",
            "Me > Share with partner / family: choose what to share and send it as a message with \"Share summary\"."
        )),
        GuideItem("🔒", "Gizlilik ve güvenlik", listOf(
            "Tüm verin şifreli olarak yalnızca telefonunda saklanır; hesap yoktur.",
            "Ben > Gizlilik: PIN, parmak izi, kilit ekranında gizli bildirim ve \"Notlarım\" adıyla kamuflaj simgesi.",
            "Panik silme tüm verileri anında siler; geri alınamaz."
        ), "Privacy and security", listOf(
            "All your data is stored encrypted only on your phone; there is no account.",
            "Me > Privacy: PIN, fingerprint, private lock-screen notifications and a disguise icon named \"Notes\".",
            "Panic wipe deletes all data instantly; it cannot be undone."
        )),
        GuideItem("💾", "Yedekleme ve telefon değiştirme", listOf(
            "Ben > Yedek ve rapor > Yedek al: bir parola belirle, dosyayı Google Drive'a veya telefona kaydet.",
            "Otomatik yedeği kur: ReMeNS her hafta aynı dosyanın üzerine şifreli yedek yazar.",
            "Yeni telefonda ReMeNS'i kur, kurulumu geç, Ben > Yedekten yükle ile dosyayı seç ve parolanı gir.",
            "Başka uygulamadan geliyorsan Ben > Sağlık kayıtları > Başka uygulamadan içe aktar."
        ), "Backup and changing phones", listOf(
            "Me > Backup and report > Back up: set a password and save the file to Google Drive or your phone.",
            "Set up automatic backup: ReMeNS writes an encrypted backup over the same file every week.",
            "On a new phone install ReMeNS, finish setup, then Me > Restore from backup, pick the file and enter your password.",
            "Coming from another app? Me > Health records > Import from another app."
        ))
    )
}
