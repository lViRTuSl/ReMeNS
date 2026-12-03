package com.virtus.remens.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import java.io.ByteArrayOutputStream
import java.io.File

/** İlaç kutusu fotoğrafları: uygulama içinde, şifreli saklanır; ilaç silinince silinir. */
object MedPhoto {
    private val cache = LruCache<String, Bitmap>(12)

    private fun dir(ctx: Context) = File(ctx.filesDir, "med_photos").apply { mkdirs() }
    private fun file(ctx: Context, medId: String) = File(dir(ctx), "$medId.enc")

    fun has(ctx: Context, medId: String) = file(ctx, medId).exists()

    fun save(ctx: Context, medId: String, bmp: Bitmap) {
        val scaled = scale(bmp, 1280)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        file(ctx, medId).writeBytes(Crypto.encrypt(out.toByteArray()))
        cache.put(medId, scaled)
    }

    fun load(ctx: Context, medId: String): Bitmap? {
        cache.get(medId)?.let { return it }
        val f = file(ctx, medId)
        if (!f.exists()) return null
        return try {
            val b = Crypto.decrypt(f.readBytes())
            BitmapFactory.decodeByteArray(b, 0, b.size)?.also { cache.put(medId, it) }
        } catch (e: Exception) { null }
    }

    /** Yedek için çözülmüş JPEG baytları. */
    fun rawBytes(ctx: Context, medId: String): ByteArray? =
        file(ctx, medId).takeIf { it.exists() }?.let { runCatching { Crypto.decrypt(it.readBytes()) }.getOrNull() }

    fun saveRaw(ctx: Context, medId: String, jpeg: ByteArray) {
        file(ctx, medId).writeBytes(Crypto.encrypt(jpeg))
        cache.remove(medId)
    }

    fun delete(ctx: Context, medId: String) {
        cache.remove(medId)
        file(ctx, medId).delete()
    }

    /** Hiçbir profilde artık bulunmayan ilaçların fotoğraflarını temizler. */
    fun cleanup(ctx: Context, keepIds: Set<String>) {
        dir(ctx).listFiles()?.forEach { f -> if (f.nameWithoutExtension !in keepIds) f.delete() }
    }

    fun scale(b: Bitmap, max: Int): Bitmap {
        val m = maxOf(b.width, b.height)
        if (m <= max) return b
        val r = max.toFloat() / m
        return Bitmap.createScaledBitmap(b, (b.width * r).toInt(), (b.height * r).toInt(), true)
    }
}
