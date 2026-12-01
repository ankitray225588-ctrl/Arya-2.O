package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.BoardType
import com.example.data.model.LeaderboardEntry
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LeaderboardRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")

    fun observeOptInLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "leaderboard"
        emitAll(
            db.collection(path)
                .whereEqualTo("optIn", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        LeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<LeaderboardEntry> { it.totalXp }
                            .thenByDescending { it.averageScore }
                    )
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncLeaderboardEntry(
        displayAlias: String,
        selectedClass: Int,
        selectedBoard: String,
        averageScore: Double,
        testsCompleted: Int,
        totalXp: Int,
        optIn: Boolean
    ): Result<Unit> {
        var path = "leaderboard"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("leaderboard").document(uid)
            path = docRef.path
            val existing = docRef.get().await()
            val safeAlias = displayAlias.trim().ifBlank { "Learner" }.take(40)
            val safeBoard = BoardType.fromString(selectedBoard).label
            val safeAvg = averageScore.coerceIn(0.0, 100.0)
            val safeTests = testsCompleted.coerceIn(0, 10000)
            val safeXp = totalXp.coerceIn(0, 10000000)
            val safeClass = selectedClass.coerceIn(1, 12)

            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "displayAlias" to safeAlias,
                        "selectedClass" to safeClass,
                        "selectedBoard" to safeBoard,
                        "averageScore" to safeAvg,
                        "testsCompleted" to safeTests,
                        "totalXp" to safeXp,
                        "optIn" to optIn,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayAlias" to safeAlias,
                        "selectedClass" to safeClass,
                        "selectedBoard" to safeBoard,
                        "averageScore" to safeAvg,
                        "testsCompleted" to safeTests,
                        "totalXp" to safeXp,
                        "optIn" to optIn,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
