package com.example.data.repository

import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.core.security.StoreContactConfig
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * مستودع المصادقة وإدارة ملف المستخدم والصلاحيات (RBAC).
 * لا يقوم أبداً بتسجيل دخول مجهول أو بالبريد وكلمة المرور داخل التطبيق؛ يستخدم Google Sign-In فقط.
 */
class AuthRepository(private val db: FirebaseFirestore) {
    private val auth get() = Firebase.auth

    val currentUser: FirebaseUser? get() = auth.currentUser

    /**
     * التحقق من صلاحية المستخدم الفعلية من المستندات الموثوقة (/admins و /employees)
     * بالإضافة إلى البريد الموثّق لمدير المتجر الأساسي.
     */
    suspend fun resolveUserRole(user: FirebaseUser): UserRole {
        return try {
            if (user.isEmailVerified && user.email == StoreContactConfig.BOOTSTRAP_ADMIN_EMAIL) {
                return UserRole.ADMIN
            }
            val adminDoc = db.collection("admins").document(user.uid).get().await()
            if (adminDoc.exists()) return UserRole.ADMIN

            val empDoc = db.collection("employees").document(user.uid).get().await()
            if (empDoc.exists()) return UserRole.EMPLOYEE

            UserRole.CUSTOMER
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/${user.uid}")
            if (user.isEmailVerified && user.email == StoreContactConfig.BOOTSTRAP_ADMIN_EMAIL) {
                UserRole.ADMIN
            } else {
                UserRole.CUSTOMER
            }
        }
    }

    /**
     * مزامنة ملف المستخدم في مجموعة users/{uid} بعد تسجيل الدخول عبر Google.
     */
    suspend fun syncUserProfile(user: FirebaseUser): Result<UserProfile> {
        val docPath = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snapshot = docRef.get().await()
            val resolvedRole = resolveUserRole(user)

            if (!snapshot.exists()) {
                val safeName = user.displayName?.takeIf { it.isNotBlank() }?.take(100) ?: "عميل أبو درغام"
                val safeEmail = user.email?.takeIf { it.isNotBlank() }?.take(180) ?: "user@abudargham.local"
                val createRole = if (resolvedRole == UserRole.ADMIN) UserRole.ADMIN.key else UserRole.CUSTOMER.key
                val payload = mapOf(
                    "userId" to user.uid,
                    "name" to safeName,
                    "email" to safeEmail,
                    "phone" to (user.phoneNumber?.take(30) ?: ""),
                    "role" to createRole,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }

            val updatedSnap = docRef.get().await()
            val profile = updatedSnap.toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )?.copy(role = resolvedRole.key) ?: UserProfile(
                id = user.uid,
                userId = user.uid,
                name = user.displayName ?: "عميل أبو درغام",
                email = user.email ?: "",
                role = resolvedRole.key
            )
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOwnProfile(name: String, phone: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("يجب تسجيل الدخول أولاً"))
        val docPath = "users/$uid"
        return try {
            val trimmedName = name.trim()
            require(trimmedName.length in 1..100) { "الاسم يجب أن يكون بين 1 و 100 حرف" }
            val trimmedPhone = phone.trim().take(30)
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "name" to trimmedName,
                        "phone" to trimmedPhone,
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
}
