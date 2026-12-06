package com.example.data.remote

import androidx.annotation.Keep
import com.example.data.local.AnalysisEntity
import com.example.data.local.SyncState
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class FirestoreAnalysis(
    @DocumentId val id: String = "",
    val userId: String = "",
    val inputText: String = "",
    val harakatText: String = "",
    val aiHarakatUsed: Boolean = false,
    val mode: String = "bayt",
    val bahrArabic: String = "",
    val bahrTranslit: String = "",
    val variantLabel: String = "",
    val arudLabel: String = "",
    val darbLabel: String = "",
    val ramzSummary: String = "",
    val kitabahSummary: String = "",
    val tafilahSummary: String = "",
    val qafiyahSummary: String = "",
    val matched: Boolean = false,
    val baytCount: Long = 1L,
    val clientCreatedAtMillis: Long = 0L,
    val favorite: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity(ownerUid: String): AnalysisEntity {
        val createdMs = if (clientCreatedAtMillis > 0L) clientCreatedAtMillis else (createdAt?.toDate()?.time ?: System.currentTimeMillis())
        val updatedMs = updatedAt?.toDate()?.time ?: createdMs
        return AnalysisEntity(
            id = id,
            userId = userId.ifBlank { ownerUid },
            inputText = inputText,
            harakatText = harakatText,
            aiHarakatUsed = aiHarakatUsed,
            mode = if (mode in listOf("bayt", "shatr")) mode else "bayt",
            bahrArabic = bahrArabic,
            bahrTranslit = bahrTranslit,
            variantLabel = variantLabel,
            arudLabel = arudLabel,
            darbLabel = darbLabel,
            ramzSummary = ramzSummary,
            kitabahSummary = kitabahSummary,
            tafilahSummary = tafilahSummary,
            qafiyahSummary = qafiyahSummary,
            matched = matched,
            baytCount = baytCount.toInt().coerceIn(1, 40),
            favorite = favorite,
            syncState = SyncState.SYNCED,
            createdAtMillis = createdMs,
            updatedAtMillis = updatedMs
        )
    }

    companion object {
        fun toCreateMap(entity: AnalysisEntity, uid: String): Map<String, Any> {
            return mapOf(
                "userId" to uid,
                "inputText" to entity.inputText.take(2000).ifBlank { "-" },
                "harakatText" to entity.harakatText.take(2000).ifBlank { "-" },
                "aiHarakatUsed" to entity.aiHarakatUsed,
                "mode" to if (entity.mode in listOf("bayt", "shatr")) entity.mode else "bayt",
                "bahrArabic" to entity.bahrArabic.take(100),
                "bahrTranslit" to entity.bahrTranslit.take(100),
                "variantLabel" to entity.variantLabel.take(100),
                "arudLabel" to entity.arudLabel.take(150),
                "darbLabel" to entity.darbLabel.take(150),
                "ramzSummary" to entity.ramzSummary.take(1000),
                "kitabahSummary" to entity.kitabahSummary.take(2000),
                "tafilahSummary" to entity.tafilahSummary.take(1000),
                "qafiyahSummary" to entity.qafiyahSummary.take(500),
                "matched" to entity.matched,
                "baytCount" to entity.baytCount.coerceIn(1, 40).toLong(),
                "clientCreatedAtMillis" to entity.createdAtMillis.coerceAtLeast(0L),
                "favorite" to entity.favorite,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        }
    }
}
