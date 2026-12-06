package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object SyncState {
    const val LOCAL_ONLY = "LOCAL_ONLY"
    const val PENDING_SYNC = "PENDING_SYNC"
    const val SYNCED = "SYNCED"
    const val PENDING_DELETE = "PENDING_DELETE"
}

@Entity(tableName = "analyses")
data class AnalysisEntity(
    @PrimaryKey val id: String,
    val userId: String?,
    val inputText: String,
    val harakatText: String,
    val aiHarakatUsed: Boolean,
    val mode: String,
    val bahrArabic: String,
    val bahrTranslit: String,
    val variantLabel: String,
    val arudLabel: String,
    val darbLabel: String,
    val ramzSummary: String,
    val kitabahSummary: String,
    val tafilahSummary: String,
    val qafiyahSummary: String,
    val matched: Boolean,
    val baytCount: Int,
    val favorite: Boolean,
    val syncState: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)
