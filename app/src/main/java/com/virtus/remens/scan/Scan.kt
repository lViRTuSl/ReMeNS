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

    data class OcrResult(val text: String, val matches: List<MedInfo>, val strength: String, val expiry: String)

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
