package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.AnalysisEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreHistoryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google sebelum mengakses Cloud Sync.")
    }

    fun observeAnalyses(userId: String): Flow<List<FirestoreAnalysis>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "UID pengguna tidak sesuai." }
        val path = "users/$uid/analyses"
        emitAll(
            db.collection("users").document(uid).collection("analyses")
                .orderBy("clientCreatedAtMillis", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreAnalysis::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertAnalysis(entity: AnalysisEntity): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/analyses/${entity.id}"
        return try {
            val uid = requireUserId()
            require(entity.id.isNotBlank() && entity.id.length <= 128 && VALID_ID_REGEX.matches(entity.id)) {
                "ID analisis tidak valid."
            }
            val docRef = db.collection("users").document(uid)
                .collection("analyses").document(entity.id)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "favorite" to entity.favorite,
                        "harakatText" to entity.harakatText.take(2000).ifBlank { "-" },
                        "aiHarakatUsed" to entity.aiHarakatUsed,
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
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(FirestoreAnalysis.toCreateMap(entity, uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateFavorite(analysisId: String, favorite: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/analyses/$analysisId"
        return try {
            val uid = requireUserId()
            require(analysisId.isNotBlank() && VALID_ID_REGEX.matches(analysisId)) {
                "ID analisis tidak valid."
            }
            val docRef = db.collection("users").document(uid)
                .collection("analyses").document(analysisId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAnalysis(analysisId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/analyses/$analysisId"
        return try {
            val uid = requireUserId()
            require(analysisId.isNotBlank() && VALID_ID_REGEX.matches(analysisId)) {
                "ID analisis tidak valid."
            }
            val docRef = db.collection("users").document(uid)
                .collection("analyses").document(analysisId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private companion object {
        val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
    }
}
