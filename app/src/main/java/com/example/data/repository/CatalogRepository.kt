package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Chapter
import com.example.data.model.MockTest
import com.example.data.model.MockTestQuestion
import com.example.data.model.QuestionItem
import com.example.data.model.StudyNote
import com.example.data.model.Subject
import com.example.data.model.SubscriptionRequest
import com.example.data.model.SubscriptionTier
import com.example.data.model.TestAttempt
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VideoLesson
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

class CatalogRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val sampleBundle: SampleCatalogBundle by lazy {
        SampleCurriculumProvider.buildBundle()
    }

    private fun <T> observePublishedCollection(
        collectionName: String,
        clazz: Class<T>,
        fallbackItems: List<T>
    ): Flow<List<T>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection(collectionName)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    val cloudItems = snap.toObjects(
                        clazz,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (cloudItems.isNotEmpty()) cloudItems else fallbackItems
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, collectionName)
                    }
                    throw error
                }
        )
    }

    fun observeSubjects(): Flow<List<Subject>> =
        observePublishedCollection("subjects", Subject::class.java, sampleBundle.subjects)
            .map { list -> list.sortedWith(compareBy<Subject> { it.classNumber }.thenBy { it.name }) }

    fun observeChapters(): Flow<List<Chapter>> =
        observePublishedCollection("chapters", Chapter::class.java, sampleBundle.chapters)
            .map { list -> list.sortedWith(compareBy<Chapter> { it.classNumber }.thenBy { it.chapterNumber }) }

    fun observeStudyNotes(): Flow<List<StudyNote>> =
        observePublishedCollection("study_notes", StudyNote::class.java, sampleBundle.notes)
            .map { list -> list.sortedWith(compareBy<StudyNote> { it.classNumber }.thenBy { it.title }) }

    fun observeVideoLessons(): Flow<List<VideoLesson>> =
        observePublishedCollection("video_lessons", VideoLesson::class.java, sampleBundle.videos)
            .map { list -> list.sortedWith(compareBy<VideoLesson> { it.classNumber }.thenBy { it.title }) }

    fun observeQuestions(): Flow<List<QuestionItem>> =
        observePublishedCollection("questions", QuestionItem::class.java, sampleBundle.questions)

    fun observeMockTests(): Flow<List<MockTest>> =
        observePublishedCollection("mock_tests", MockTest::class.java, sampleBundle.mockTests)
            .map { list -> list.sortedWith(compareBy<MockTest> { it.classNumber }.thenBy { it.title }) }

    suspend fun getMockTestQuestions(testId: String): Result<List<MockTestQuestion>> {
        val path = "mock_tests/$testId/questions"
        return try {
            val snap = db.collection("mock_tests").document(testId)
                .collection("questions")
                .get()
                .await()
            val cloudQuestions = snap.toObjects(MockTestQuestion::class.java)
                .sortedBy { it.orderIndex }
            if (cloudQuestions.isNotEmpty()) {
                Result.success(cloudQuestions)
            } else {
                val fallback = sampleBundle.mockTestQuestions[testId]
                    ?: sampleBundle.mockTestQuestions.values.firstOrNull()
                    ?: emptyList()
                Result.success(fallback)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fallback = sampleBundle.mockTestQuestions[testId]
            if (!fallback.isNullOrEmpty()) {
                Result.success(fallback)
            } else {
                handleFirestoreError(e, OperationType.LIST, path)
                Result.failure(e)
            }
        }
    }

    // ---------------- ADMIN OPERATIONS ----------------

    suspend fun upsertSubject(subject: Subject): Result<Unit> = upsertDoc(
        collection = "subjects",
        docId = subject.id.ifBlank { null },
        data = subject.toCreateMap()
    )

    suspend fun deleteSubject(subjectId: String): Result<Unit> = deleteDoc("subjects", subjectId)

    suspend fun upsertChapter(chapter: Chapter): Result<Unit> = upsertDoc(
        collection = "chapters",
        docId = chapter.id.ifBlank { null },
        data = chapter.toCreateMap()
    )

    suspend fun deleteChapter(chapterId: String): Result<Unit> = deleteDoc("chapters", chapterId)

    suspend fun upsertStudyNote(note: StudyNote): Result<Unit> = upsertDoc(
        collection = "study_notes",
        docId = note.id.ifBlank { null },
        data = note.toCreateMap()
    )

    suspend fun deleteStudyNote(noteId: String): Result<Unit> = deleteDoc("study_notes", noteId)

    suspend fun upsertVideoLesson(video: VideoLesson): Result<Unit> = upsertDoc(
        collection = "video_lessons",
        docId = video.id.ifBlank { null },
        data = video.toCreateMap()
    )

    suspend fun deleteVideoLesson(videoId: String): Result<Unit> = deleteDoc("video_lessons", videoId)

    suspend fun upsertQuestion(question: QuestionItem): Result<Unit> = upsertDoc(
        collection = "questions",
        docId = question.id.ifBlank { null },
        data = question.toCreateMap()
    )

    suspend fun deleteQuestion(questionId: String): Result<Unit> = deleteDoc("questions", questionId)

    suspend fun createMockTestWithQuestions(
        test: MockTest,
        questions: List<MockTestQuestion>
    ): Result<Unit> {
        var path = "mock_tests"
        return try {
            val testRef = if (test.id.isNotBlank()) {
                db.collection("mock_tests").document(test.id)
            } else {
                db.collection("mock_tests").document()
            }
            path = testRef.path
            val existing = testRef.get().await()
            val payload = test.copy(questionCount = questions.size.coerceAtLeast(1)).toCreateMap()
                .toMutableMap()
            if (existing.exists()) {
                val created = existing.getTimestamp("createdAt")
                if (created != null) payload["createdAt"] = created
            }
            testRef.set(payload).await()

            questions.forEachIndexed { idx, q ->
                val qRef = testRef.collection("questions").document("q_${idx + 1}")
                qRef.set(q.copy(orderIndex = idx).toMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMockTest(testId: String): Result<Unit> = deleteDoc("mock_tests", testId)

    private suspend fun upsertDoc(
        collection: String,
        docId: String?,
        data: Map<String, Any>
    ): Result<Unit> {
        var path = collection
        return try {
            val ref = if (!docId.isNullOrBlank()) {
                db.collection(collection).document(docId)
            } else {
                db.collection(collection).document()
            }
            path = ref.path
            val existing = ref.get().await()
            val finalPayload = data.toMutableMap()
            if (existing.exists()) {
                val created = existing.getTimestamp("createdAt")
                if (created != null) {
                    finalPayload["createdAt"] = created
                }
            }
            ref.set(finalPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteDoc(collection: String, docId: String): Result<Unit> {
        val path = "$collection/$docId"
        return try {
            db.collection(collection).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun seedSampleCatalogToFirestore(): Result<Int> {
        return try {
            val ops = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
            sampleBundle.subjects.forEach { s ->
                ops += db.collection("subjects").document(s.id) to s.toCreateMap()
            }
            sampleBundle.chapters.forEach { c ->
                ops += db.collection("chapters").document(c.id) to c.toCreateMap()
            }
            sampleBundle.notes.forEach { n ->
                ops += db.collection("study_notes").document(n.id) to n.toCreateMap()
            }
            sampleBundle.videos.forEach { v ->
                ops += db.collection("video_lessons").document(v.id) to v.toCreateMap()
            }
            sampleBundle.questions.forEach { q ->
                ops += db.collection("questions").document(q.id) to q.toCreateMap()
            }
            sampleBundle.mockTests.forEach { t ->
                val tRef = db.collection("mock_tests").document(t.id)
                ops += tRef to t.toCreateMap()
                sampleBundle.mockTestQuestions[t.id].orEmpty().forEachIndexed { idx, q ->
                    ops += tRef.collection("questions").document("q_${idx + 1}") to q.copy(orderIndex = idx).toMap()
                }
            }

            ops.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, map) -> batch.set(ref, map) }
                batch.commit().await()
            }
            Result.success(ops.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "catalog_seed")
            Result.failure(e)
        }
    }

    fun observeAllStudents(): Flow<List<UserProfile>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "users")
                    throw error
                }
        )
    }

    fun observeAllSubscriptionRequests(): Flow<List<SubscriptionRequest>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("subscription_requests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(
                        SubscriptionRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, "subscription_requests")
                    throw error
                }
        )
    }

    suspend fun updateStudentSubscription(studentUid: String, tier: SubscriptionTier): Result<Unit> {
        val path = "users/$studentUid"
        return try {
            db.collection("users").document(studentUid).update(
                mapOf(
                    "subscriptionTier" to tier.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStudentRole(studentUid: String, email: String, role: UserRole): Result<Unit> {
        val path = "users/$studentUid"
        return try {
            db.collection("users").document(studentUid).update(
                mapOf(
                    "role" to role.wireValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val adminRef = db.collection("admins").document(studentUid)
            if (role == UserRole.ADMIN) {
                adminRef.set(
                    mapOf(
                        "userId" to studentUid,
                        "email" to email,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                adminRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveSubscriptionRequest(
        request: SubscriptionRequest,
        approve: Boolean,
        adminNote: String
    ): Result<Unit> {
        val reqPath = "subscription_requests/${request.id}"
        return try {
            db.collection("subscription_requests").document(request.id).update(
                mapOf(
                    "status" to if (approve) "approved" else "rejected",
                    "adminNote" to adminNote.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (approve) {
                db.collection("users").document(request.userId).update(
                    mapOf(
                        "subscriptionTier" to SubscriptionTier.PREMIUM.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, reqPath)
            Result.failure(e)
        }
    }

    suspend fun fetchAllAttemptsSummaryForAdmin(studentUids: List<String>): List<TestAttempt> {
        val results = mutableListOf<TestAttempt>()
        for (uid in studentUids.take(30)) {
            try {
                val snap = db.collection("users").document(uid)
                    .collection("test_attempts").get().await()
                results += snap.toObjects(
                    TestAttempt::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } catch (_: Exception) {
                // Skip individual unreadable user subcollection without failing dashboard
            }
        }
        return results.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
}
