package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.SubscriptionRequest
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

data class SubscriptionPlan(
    val id: String,
    val title: String,
    val subtitle: String,
    val displayPrice: String,
    val periodLabel: String,
    val features: List<String>
)

/**
 * Architecture boundary for future Google Play Billing / Play Store IAP integration.
 * Real payments are intentionally disabled until Play Billing product IDs and server receipt
 * verification are configured.
 */
interface BillingGateway {
    val isLiveBillingConfigured: Boolean
    val configurationNotice: String
}

class UnconfiguredBillingGateway : BillingGateway {
    override val isLiveBillingConfigured: Boolean = false
    override val configurationNotice: String =
        "Real payments are currently disabled. Configure Google Play Billing & server verification before enabling live purchases, or submit an access request for Admin approval."
}

class SubscriptionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    val billingGateway: BillingGateway = UnconfiguredBillingGateway()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    val availablePlans: List<SubscriptionPlan> = listOf(
        SubscriptionPlan(
            id = "monthly",
            title = "ARYA Scholar Monthly",
            subtitle = "Full Class 1–12 Notes, Videos & Unlimited Mock Tests",
            displayPrice = "Not Configured",
            periodLabel = "Monthly Plan",
            features = listOf(
                "All CBSE & Bihar Board Chapter Notes (Hindi + English)",
                "Unlimited Mock Tests & Detailed Performance Analytics",
                "All Premium Video Lectures & Offline PDF Exports",
                "Extra Short & Long Answer Practice Sets"
            )
        ),
        SubscriptionPlan(
            id = "yearly",
            title = "ARYA Scholar Annual",
            subtitle = "Complete Academic Year Access (Classes 1–12)",
            displayPrice = "Not Configured",
            periodLabel = "Annual Plan",
            features = listOf(
                "Everything in Monthly Plan for Full Academic Session",
                "Board Exam Revision Packs & Merit Leaderboard",
                "Priority Curriculum Updates from Educators"
            )
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google.")

    fun observeMyRequests(userId: String): Flow<List<SubscriptionRequest>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "subscription_requests"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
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
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitAccessRequest(studentName: String, planType: String): Result<Unit> {
        var path = "subscription_requests"
        return try {
            val uid = requireUserId()
            val safePlan = if (planType == "yearly") "yearly" else "monthly"
            val docRef = db.collection("subscription_requests").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "studentName" to studentName.trim().ifBlank { "Student" }.take(80),
                "planType" to safePlan,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
