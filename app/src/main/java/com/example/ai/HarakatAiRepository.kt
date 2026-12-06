package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class HarakatResult(
    val vocalizedText: String,
    val note: String
)

class HarakatAiRepository {
    private val harakatSchema = Schema.obj(
        properties = mapOf(
            "vocalizedText" to Schema.string(
                description = "Teks syair Arab yang sudah diberi harakat lengkap (fathah, kasrah, dhammah, sukun, syaddah, tanwin) sesuai kaidah Nahwu, Sharaf, dan 'Arudh, sambil mempertahankan tanda pemisah '*' dan urutan baris asli."
            ),
            "note" to Schema.string(
                description = "Ringkasan singkat berbahasa Indonesia mengenai penyesuaian harakat atau wazan yang terdeteksi."
            )
        )
    )

    private val sharedInstruction = content {
        text(
            """
            Anda adalah pakar ilmu Nahwu, Sharaf, dan 'Arudh sastra Arab klasik.
            Tugas Anda: berikan harakat (tasykil) lengkap pada teks syair/kalimat Arab yang belum berharakat atau belum lengkap harakatnya.
            Aturan wajib:
            1. Gunakan harakat lengkap termasuk sukun (ْ) pada huruf mati non-mad, syaddah (ّ) dengan harakatnya, tanwin (ً ٌ ٍ), serta memperhatikan I'rab (rafa', nashab, jar, jazm) dan wazan syair Arab ('Arudh).
            2. Pertahankan karakter pemisah '*' dan baris baru persis seperti input pengguna.
            3. Jangan menerjemahkan, menambah kata, atau menghapus kata dari input asli; hanya lengkapi harakat pada huruf Arab.
            4. Pastikan huruf mad (ا، و، ي) tidak diberi harakat yang keliru kecuali bila berfungsi sebagai konsonan berharakat.
            """.trimIndent()
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = harakatSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = sharedInstruction
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sharedInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun addHarakat(
        rawArabicText: String,
        onPartialUpdate: ((String) -> Unit)? = null,
        promptOverride: String? = null
    ): Result<HarakatResult> {
        return try {
            val prompt = promptOverride
                ?: "Berikan harakat lengkap sesuai kaidah bahasa Arab dan ilmu 'Arudh pada teks berikut:\n$rawArabicText"
            val jsonString = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onPartialUpdate?.invoke(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Model AI mengembalikan respons kosong."))
            }
            val json = JSONObject(jsonString)
            val vocalized = json.optString("vocalizedText", "").trim()
            val note = json.optString("note", "Harakat ditambahkan oleh AI sesuai kaidah Nahwu & 'Arudh.").trim()
            if (vocalized.isBlank()) {
                return Result.failure(IllegalStateException("Teks berharakat dari AI kosong."))
            }
            Result.success(HarakatResult(vocalizedText = vocalized, note = note))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Harakat timed out", e)
            Result.failure(Exception("Waktu permintaan AI habis. Periksa koneksi lalu coba lagi.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Harakat failed", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "HarakatAiRepository"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
