package com.virtus.remens.ai

import android.graphics.Bitmap
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.common.GenAiException
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.ImagePart
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import com.virtus.remens.data.Repo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Cihazdaki Gemini Nano (Android AICore / ML Kit GenAI Prompt API).
 * Google kuralı: çıkarım yalnızca uygulama ön plandayken yapılabilir (arka planda BACKGROUND_USE_BLOCKED).
 * Bu yüzden arka plan işleri kuyruğa alınır ve uygulama açılınca (onStart) sırayla işlenir.
 */
object Nano {
    enum class State { UNKNOWN, UNAVAILABLE, DOWNLOADABLE, DOWNLOADING, READY }

    val state = MutableStateFlow(State.UNKNOWN)
    val progress = MutableStateFlow(0L)
    @Volatile var foreground = false
    @Volatile var imageOk = true
    private var client: GenerativeModel? = null
    private val lock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val pending = ArrayDeque<suspend () -> Unit>()

    private fun model() = client ?: Generation.getClient().also { client = it }
    private fun enabled() = Repo.data.value.settings.nanoOn

    fun ready() = enabled() && state.value == State.READY

    suspend fun refresh(): State {
        val s = runCatching {
            when (model().checkStatus()) {
                FeatureStatus.AVAILABLE -> State.READY
                FeatureStatus.DOWNLOADABLE -> State.DOWNLOADABLE
                FeatureStatus.DOWNLOADING -> State.DOWNLOADING
                else -> State.UNAVAILABLE
            }
        }.getOrDefault(State.UNAVAILABLE)
        state.value = s
        return s
    }

    /** Modeli indirir (Wi-Fi'de AICore yapar); ilerleme [progress]'te. */
    fun download() = scope.launch {
        runCatching {
            state.value = State.DOWNLOADING
            model().download().collect { st ->
                when (st) {
                    is DownloadStatus.DownloadProgress -> progress.value = st.totalBytesDownloaded
                    is DownloadStatus.DownloadCompleted -> { state.value = State.READY; runCatching { model().warmup() } }
                    is DownloadStatus.DownloadFailed -> state.value = State.DOWNLOADABLE
                    else -> {}
                }
            }
        }.onFailure { refresh() }
    }

    /** MainActivity.onStart: durum kontrolü, ısıtma, bekleyen işler. */
    fun onForeground() {
        foreground = true
        if (!enabled()) return
        scope.launch {
            when (refresh()) {
                State.DOWNLOADABLE -> download()
                State.READY -> { runCatching { model().warmup() }; drain() }
                else -> {}
            }
        }
    }

    fun onBackground() { foreground = false }

    /** Ön planda değilken gelen iş kuyruğa girer; ön plandaysa hemen çalışır. */
    fun enqueue(job: suspend () -> Unit) {
        synchronized(pending) { pending.addLast(job) }
        if (foreground && ready()) scope.launch { drain() }
    }

    private suspend fun drain() {
        while (foreground && ready()) {
            val j = synchronized(pending) { pending.removeFirstOrNull() } ?: return
            runCatching { j() }
        }
    }

    /**
     * Tek soru-cevap. Görsel desteklenmiyorsa metinle tekrar dener. BUSY'de kısa bekleyip yeniden dener.
     * Başarısızsa null döner (çağıran bulut Gemini veya yerel yönteme düşer).
     */
    suspend fun ask(prompt: String, image: Bitmap? = null, maxTokens: Int = 256, temp: Float = 0f): String? {
        if (!ready() || !foreground) return null
        return lock.withLock {
            var img = image?.takeIf { imageOk }
            repeat(3) { attempt ->
                try {
                    val text = withTimeoutOrNull(45_000) {
                        val req = if (img != null) generateContentRequest(ImagePart(img!!), TextPart(prompt)) { temperature = temp; topK = 1; maxOutputTokens = maxTokens }
                        else generateContentRequest(TextPart(prompt)) { temperature = temp; topK = 1; maxOutputTokens = maxTokens }
                        model().generateContent(req).candidates.firstOrNull()?.text
                    }
                    return@withLock text?.trim()?.takeIf { it.isNotEmpty() }
                } catch (e: GenAiException) {
                    when (e.errorCode) {
                        GenAiException.ErrorCode.BUSY -> delay(1500L * (attempt + 1))
                        GenAiException.ErrorCode.BACKGROUND_USE_BLOCKED -> return@withLock null
                        else -> if (img != null) { imageOk = false; img = null } else return@withLock null
                    }
                } catch (e: Exception) {
                    if (img != null) { imageOk = false; img = null } else return@withLock null
                }
            }
            null
        }
    }
}
