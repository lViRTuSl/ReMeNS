package com.virtus.remens.scan

import android.content.Context
import android.graphics.Bitmap
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.virtus.remens.data.MedDb
import com.virtus.remens.data.MedInfo

/** Barkod okuma (Google kod tarayıcı, kamera izni gerektirmez) ve kutu fotoğrafından metin tanıma (cihaz içi). */
object Scan {
    fun barcode(ctx: Context, onResult: (String?) -> Unit) {
        val opts = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_DATA_MATRIX, Barcode.FORMAT_QR_CODE, Barcode.FORMAT_CODE_128)
            .build()
        GmsBarcodeScanning.getClient(ctx, opts).startScan()
            .addOnSuccessListener { onResult(gtin(it.rawValue)) }
            .addOnFailureListener { onResult(null) }
            .addOnCanceledListener { onResult(null) }
    }

    /** İlaç kutularındaki karekod (GS1 DataMatrix) içinden GTIN'i (01) ayıklar; değilse ham değeri döndürür. */
    fun gtin(raw: String?): String? {
        if (raw == null) return null
        val clean = raw.replace("\u001D", "")
        val m = Regex("^01(\\d{14})").find(clean)
        return m?.groupValues?.get(1)?.trimStart('0')?.ifEmpty { null } ?: raw.trim()
    }

    data class OcrResult(val text: String, val matches: List<MedInfo>, val strength: String, val expiry: String,
                         val barcode: String? = null, val cropped: Bitmap? = null)

    /**
     * Kutu fotoğrafını analiz eder: barkod/karekod ve metin bulur, kutu bölgesine göre otomatik kırpar.
     * Kırpma: bulunan metin bloklarının ve barkodun kapladığı alan + kenar payı.
     */
    fun analyzePhoto(bmp: Bitmap, onResult: (OcrResult?) -> Unit) {
        val img = InputImage.fromBitmap(bmp, 0)
        val bc = com.google.mlkit.vision.barcode.BarcodeScanning.getClient(
            com.google.mlkit.vision.barcode.BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_DATA_MATRIX, Barcode.FORMAT_QR_CODE, Barcode.FORMAT_CODE_128).build()
        )
        bc.process(img).addOnCompleteListener { bt ->
            val codes = if (bt.isSuccessful) bt.result else emptyList()
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(img)
                .addOnSuccessListener { txt ->
                    val boxes = txt.textBlocks.mapNotNull { it.boundingBox } + codes.mapNotNull { it.boundingBox }
                    val crop = cropTo(bmp, boxes)
                    val base = analyze(txt.text)
                    onResult(base.copy(barcode = codes.firstNotNullOfOrNull { gtin(it.rawValue) }, cropped = crop))
                }
                .addOnFailureListener { onResult(OcrResult("", emptyList(), "", "", codes.firstNotNullOfOrNull { gtin(it.rawValue) }, bmp)) }
        }
    }

    private fun cropTo(b: Bitmap, boxes: List<android.graphics.Rect>): Bitmap {
        if (boxes.isEmpty()) return b
        val r = android.graphics.Rect(boxes.minOf { it.left }, boxes.minOf { it.top }, boxes.maxOf { it.right }, boxes.maxOf { it.bottom })
        val padX = (r.width() * 0.12f).toInt() + 24; val padY = (r.height() * 0.12f).toInt() + 24
        val left = (r.left - padX).coerceAtLeast(0); val top = (r.top - padY).coerceAtLeast(0)
        val right = (r.right + padX).coerceAtMost(b.width); val bottom = (r.bottom + padY).coerceAtMost(b.height)
        val w = right - left; val h = bottom - top
        // Çok küçük bir alan bulunduysa (tek kelime) kırpma yapma
        if (w < b.width * 0.25f || h < b.height * 0.2f) return b
        return Bitmap.createBitmap(b, left, top, w, h)
    }

    fun recognize(bmp: Bitmap, onResult: (OcrResult?) -> Unit) {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS).process(InputImage.fromBitmap(bmp, 0))
            .addOnSuccessListener { onResult(analyze(it.text)) }
            .addOnFailureListener { onResult(null) }
    }

    fun analyze(text: String): OcrResult {
        val low = text.lowercase()
        val words = Regex("[a-zçğıöşü0-9-]{3,}").findAll(low).map { it.value }.toSet()
        val matches = MedDb.all.filter { mi ->
            val keys = (mi.keywords.split(' ') + mi.ingredient + mi.name.lowercase()).filter { it.length >= 4 }
            keys.any { k -> low.contains(k) || words.any { w -> w.length >= 5 && k.startsWith(w) } }
        }.take(5)
        val strength = Regex("(\\d+[.,]?\\d*)\\s?(mg|mcg|µg|g|ml|iu|ıu)\\b", RegexOption.IGNORE_CASE).find(text)?.value ?: ""
        val exp = Regex("(?:skt|son kullanma|exp)[^0-9]{0,12}(\\d{1,2})[./-](\\d{2,4})", RegexOption.IGNORE_CASE).find(text)?.let { m ->
            val mo = m.groupValues[1].padStart(2, '0'); var y = m.groupValues[2]
            if (y.length == 2) y = "20$y"
            val mi = mo.toIntOrNull()
            if (mi != null && mi in 1..12) "$y-$mo-01" else ""
        } ?: ""
        return OcrResult(text, matches, strength, exp)
    }
}
