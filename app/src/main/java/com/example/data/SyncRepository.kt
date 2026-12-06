package com.example.data

import com.example.data.local.AnalysisDao
import com.example.data.local.AnalysisEntity
import com.example.data.local.SyncState
import com.example.data.remote.FirestoreAnalysis
import com.example.data.remote.FirestoreHistoryRepository
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class SyncRepository(
    private val dao: AnalysisDao,
    private val remote: FirestoreHistoryRepository
) {
    fun observeLocalHistory(): Flow<List<AnalysisEntity>> = dao.observeAllActive()

    fun observeCloudHistory(userId: String): Flow<List<FirestoreAnalysis>> =
        remote.observeAnalyses(userId)

    suspend fun saveAnalysis(
        userId: String?,
        canSyncCloud: Boolean,
        inputText: String,
        harakatText: String,
        aiHarakatUsed: Boolean,
        mode: String,
        bahrArabic: String,
        bahrTranslit: String,
        variantLabel: String,
        arudLabel: String,
        darbLabel: String,
        ramzSummary: String,
        kitabahSummary: String,
        tafilahSummary: String,
        qafiyahSummary: String,
        matched: Boolean,
        baytCount: Int
    ): Result<AnalysisEntity> {
        val now = System.currentTimeMillis()
        val id = "taqti_${now}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        val initialSyncState = if (userId != null && canSyncCloud) SyncState.PENDING_SYNC else SyncState.LOCAL_ONLY
        val entity = AnalysisEntity(
            id = id,
            userId = userId,
            inputText = inputText.take(2000),
            harakatText = harakatText.take(2000),
            aiHarakatUsed = aiHarakatUsed,
            mode = mode,
            bahrArabic = bahrArabic.take(100),
            bahrTranslit = bahrTranslit.take(100),
            variantLabel = variantLabel.take(100),
            arudLabel = arudLabel.take(150),
            darbLabel = darbLabel.take(150),
            ramzSummary = ramzSummary.take(1000),
            kitabahSummary = kitabahSummary.take(2000),
            tafilahSummary = tafilahSummary.take(1000),
            qafiyahSummary = qafiyahSummary.take(500),
            matched = matched,
            baytCount = baytCount.coerceIn(1, 40),
            favorite = false,
            syncState = initialSyncState,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        dao.insertOrReplace(entity)

        if (userId != null && canSyncCloud) {
            val pushResult = remote.upsertAnalysis(entity)
            if (pushResult.isSuccess) {
                val synced = entity.copy(syncState = SyncState.SYNCED)
                dao.insertOrReplace(synced)
                return Result.success(synced)
            } else {
                return Result.failure(pushResult.exceptionOrNull() ?: Exception("Gagal sinkronisasi cloud"))
            }
        }
        return Result.success(entity)
    }

    suspend fun toggleFavorite(id: String, currentUserId: String?, canSyncCloud: Boolean): Result<Unit> {
        val existing = dao.getById(id) ?: return Result.success(Unit)
        val newFav = !existing.favorite
        val now = System.currentTimeMillis()
        val nextState = if (currentUserId != null && canSyncCloud) SyncState.PENDING_SYNC else SyncState.LOCAL_ONLY
        dao.updateFavorite(id, newFav, now, nextState)

        if (currentUserId != null && canSyncCloud) {
            val res = if (existing.syncState == SyncState.SYNCED) {
                remote.updateFavorite(id, newFav)
            } else {
                remote.upsertAnalysis(existing.copy(favorite = newFav, userId = currentUserId, updatedAtMillis = now))
            }
            if (res.isSuccess) {
                dao.updateFavorite(id, newFav, now, SyncState.SYNCED)
            }
            return res
        }
        return Result.success(Unit)
    }

    suspend fun deleteAnalysis(id: String, currentUserId: String?, canSyncCloud: Boolean): Result<Unit> {
        val existing = dao.getById(id) ?: return Result.success(Unit)
        if (currentUserId != null && canSyncCloud) {
            dao.markPendingDelete(id, System.currentTimeMillis())
            val res = remote.deleteAnalysis(id)
            if (res.isSuccess) {
                dao.deleteHard(id)
            }
            return res
        } else {
            if (existing.syncState == SyncState.LOCAL_ONLY) {
                dao.deleteHard(id)
            } else {
                dao.markPendingDelete(id, System.currentTimeMillis())
            }
            return Result.success(Unit)
        }
    }

    suspend fun mergeCloudSnapshots(uid: String, cloudDocs: List<FirestoreAnalysis>) {
        val toSave = mutableListOf<AnalysisEntity>()
        for (doc in cloudDocs) {
            if (doc.id.isBlank()) continue
            val local = dao.getById(doc.id)
            if (local == null) {
                toSave.add(doc.toEntity(uid))
            } else if (local.syncState == SyncState.SYNCED) {
                toSave.add(doc.toEntity(uid))
            }
        }
        if (toSave.isNotEmpty()) {
            dao.insertOrReplaceAll(toSave)
        }
    }

    suspend fun pushPendingToCloud(uid: String): Result<Int> {
        var syncedCount = 0
        var lastError: Throwable? = null

        val pendingUploads = dao.getPendingSync()
        for (item in pendingUploads) {
            val claimed = item.copy(userId = uid)
            val res = remote.upsertAnalysis(claimed)
            if (res.isSuccess) {
                dao.insertOrReplace(claimed.copy(syncState = SyncState.SYNCED))
                syncedCount++
            } else {
                lastError = res.exceptionOrNull()
            }
        }

        val pendingDeletes = dao.getPendingDeletes()
        for (item in pendingDeletes) {
            val res = remote.deleteAnalysis(item.id)
            if (res.isSuccess) {
                dao.deleteHard(item.id)
                syncedCount++
            } else {
                lastError = res.exceptionOrNull()
            }
        }

        return if (lastError != null && syncedCount == 0) {
            Result.failure(lastError)
        } else {
            Result.success(syncedCount)
        }
    }
}
