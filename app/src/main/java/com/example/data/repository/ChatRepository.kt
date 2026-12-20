package com.example.data.repository

import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.data.model.ChatMessage
import com.google.firebase.Firebase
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
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * مستودع الدردشة المباشرة بين العميل وفريق دعم أبو درغام.
 * يضمن عزل محادثات كل عميل عبر فلتر userId مطابق لقواعد firestore.rules.
 */
class ChatRepository(private val db: FirebaseFirestore) {
    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يرجى تسجيل الدخول للمحادثة المباشرة")

    fun observeMessages(uid: String, isStaff: Boolean): Flow<List<ChatMessage>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val query: Query = if (isStaff) {
            db.collection("messages").orderBy("timestamp", Query.Direction.ASCENDING)
        } else {
            db.collection("messages").whereEqualTo("userId", uid)
        }
        query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.timestamp?.seconds ?: Long.MAX_VALUE }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "messages")
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun sendMessage(
        threadOwnerUserId: String,
        senderName: String,
        content: String
    ): Result<Unit> {
        val docRef = db.collection("messages").document()
        return try {
            val senderUid = requireUserId()
            val trimmed = content.trim()
            require(trimmed.isNotEmpty() && trimmed.length <= 1500) { "الرسالة يجب أن تكون بين 1 و 1500 حرف" }
            val safeName = senderName.trim().take(100).ifBlank { "عميل" }
            val payload = mapOf(
                "userId" to threadOwnerUserId,
                "senderId" to senderUid,
                "senderName" to safeName,
                "content" to trimmed,
                "read" to false,
                "timestamp" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markRead(messageId: String): Result<Unit> {
        val docPath = "messages/$messageId"
        return try {
            requireUserId()
            db.collection("messages").document(messageId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
