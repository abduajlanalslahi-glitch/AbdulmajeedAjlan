package com.example.data.repository

import com.example.core.firebase.OperationType
import com.example.core.firebase.handleFirestoreError
import com.example.data.model.Category
import com.example.data.model.FavoriteList
import com.example.data.model.Order
import com.example.data.model.OrderItem
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.ServiceRequest
import com.example.data.model.ServiceStatus
import com.example.data.model.ServiceType
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.seed.StoreSeedData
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
 * المستودع الرئيسي لبيانات متجر أبو درغام (المنتجات، الأقسام، الطلبات، الصيانة، المفضلة، المستخدمون).
 * يلتزم بالكامل بتوافق الحمولة مع قواعد firestore.rules ومعالجة الأخطاء المنظمة.
 */
class StoreRepository(private val db: FirebaseFirestore) {
    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("يرجى تسجيل الدخول بحساب Google لإكمال العملية")

    // ─── Categories (قراءة عامة، تعديل للمدير فقط) ───
    fun observeCategories(): Flow<List<Category>> =
        db.collection("categories")
            .orderBy("sortOrder", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Category::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                handleFirestoreError(fsError ?: error, OperationType.LIST, "categories")
                throw error
            }

    suspend fun saveCategory(category: Category): Result<Unit> {
        val docId = category.id.ifBlank { db.collection("categories").document().id }
        val docPath = "categories/$docId"
        return try {
            requireUserId()
            val payload = mapOf(
                "name" to category.name.trim().take(60),
                "nameEn" to category.nameEn.trim().take(60),
                "icon" to category.icon.trim().take(40).ifBlank { "phone" },
                "sortOrder" to category.sortOrder.coerceIn(0L, 1000L)
            )
            db.collection("categories").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val docPath = "categories/$categoryId"
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ─── Products (قراءة عامة، إضافة/تعديل للإدارة والموظف، حذف للإدارة فقط) ───
    fun observeProducts(): Flow<List<Product>> =
        db.collection("products")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                handleFirestoreError(fsError ?: error, OperationType.LIST, "products")
                throw error
            }

    suspend fun createProduct(product: Product): Result<Unit> {
        val docRef = db.collection("products").document()
        return try {
            requireUserId()
            val safeName = product.name.trim()
            val safeDesc = product.description.trim()
            require(safeName.length in 2..120) { "اسم المنتج يجب أن يكون بين 2 و 120 حرفاً" }
            require(safeDesc.length in 2..2000) { "وصف المنتج يجب أن يكون بين 2 و 2000 حرف" }
            val safeImages = product.images.filter { it.isNotBlank() }.ifEmpty { listOf("local:img_hero_flagship") }.take(10)
            val payload = mapOf(
                "name" to safeName,
                "description" to safeDesc,
                "price" to product.price.coerceIn(0.0, 1_000_000.0),
                "stock" to product.stock.coerceIn(0L, 100_000L),
                "category" to product.category.trim().ifBlank { "phones" }.take(60),
                "images" to safeImages,
                "featured" to product.featured,
                "specs" to product.specs,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateProduct(product: Product): Result<Unit> {
        val docPath = "products/${product.id}"
        return try {
            requireUserId()
            require(product.id.isNotBlank()) { "معرّف المنتج مطلوب للتعديل" }
            val safeName = product.name.trim()
            val safeDesc = product.description.trim()
            require(safeName.length in 2..120) { "اسم المنتج يجب أن يكون بين 2 و 120 حرفاً" }
            require(safeDesc.length in 2..2000) { "وصف المنتج يجب أن يكون بين 2 و 2000 حرف" }
            val safeImages = product.images.filter { it.isNotBlank() }.ifEmpty { listOf("local:img_hero_flagship") }.take(10)
            // تحديث جزئي يحافظ على createdAt دون تغيير
            db.collection("products").document(product.id)
                .update(
                    mapOf(
                        "name" to safeName,
                        "description" to safeDesc,
                        "price" to product.price.coerceIn(0.0, 1_000_000.0),
                        "stock" to product.stock.coerceIn(0L, 100_000L),
                        "category" to product.category.trim().ifBlank { "phones" }.take(60),
                        "images" to safeImages,
                        "featured" to product.featured,
                        "specs" to product.specs,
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

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val docPath = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedInitialCatalog(): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            StoreSeedData.defaultCategories.forEach { cat ->
                val ref = db.collection("categories").document(cat.id)
                batch.set(
                    ref,
                    mapOf(
                        "name" to cat.name,
                        "nameEn" to cat.nameEn,
                        "icon" to cat.icon,
                        "sortOrder" to cat.sortOrder
                    )
                )
            }
            StoreSeedData.defaultProducts.forEach { product ->
                val ref = db.collection("products").document(product.id)
                batch.set(
                    ref,
                    mapOf(
                        "name" to product.name,
                        "description" to product.description,
                        "price" to product.price,
                        "stock" to product.stock,
                        "category" to product.category,
                        "images" to product.images,
                        "featured" to product.featured,
                        "specs" to product.specs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_catalog")
            Result.failure(e)
        }
    }

    // ─── Favorites (خاصة بكل مستخدم) ───
    fun observeFavorites(uid: String): Flow<List<String>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val docPath = "favorites/$uid"
        db.collection("favorites").document(uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObject(FavoriteList::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?.productIds ?: emptyList()
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsError ?: error, OperationType.GET, docPath)
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun toggleFavorite(productId: String, currentFavorites: List<String>): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("يرجى تسجيل الدخول لحفظ المفضلة"))
        val docPath = "favorites/$uid"
        return try {
            val updated = if (productId in currentFavorites) {
                currentFavorites - productId
            } else {
                (currentFavorites + productId).distinct().take(100)
            }
            val ref = db.collection("favorites").document(uid)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "productIds" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // ─── Orders ───
    fun observeOrders(uid: String, isStaff: Boolean): Flow<List<Order>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val query: Query = if (isStaff) {
            db.collection("orders").orderBy("createdAt", Query.Direction.DESCENDING)
        } else {
            db.collection("orders").whereEqualTo("userId", uid)
        }
        query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "orders")
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun createOrder(
        customerName: String,
        customerPhone: String,
        items: List<OrderItem>,
        note: String
    ): Result<Unit> {
        val docRef = db.collection("orders").document()
        return try {
            val uid = requireUserId()
            require(items.isNotEmpty() && items.size <= 20) { "الطلب يجب أن يحتوي على منتج واحد على الأقل" }
            val safeName = customerName.trim()
            val safePhone = customerPhone.trim()
            require(safeName.length in 1..100) { "يرجى إدخال الاسم" }
            require(safePhone.length in 5..30) { "يرجى إدخال رقم هاتف صحيح" }
            val serializedItems = items.map { item ->
                mapOf(
                    "productId" to item.productId,
                    "name" to item.name,
                    "price" to item.price,
                    "quantity" to item.quantity
                )
            }
            val total = items.sumOf { it.price * it.quantity }.coerceIn(0.0, 10_000_000.0)
            val payload = mapOf(
                "userId" to uid,
                "customerName" to safeName,
                "customerPhone" to safePhone,
                "items" to serializedItems,
                "total" to total,
                "status" to OrderStatus.PENDING.key,
                "note" to note.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateOrderStatus(orderId: String, status: OrderStatus): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to status.key,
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

    // ─── Service Requests (صيانة / برمجة) ───
    fun observeServiceRequests(uid: String, isStaff: Boolean): Flow<List<ServiceRequest>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val query: Query = if (isStaff) {
            db.collection("serviceRequests").orderBy("createdAt", Query.Direction.DESCENDING)
        } else {
            db.collection("serviceRequests").whereEqualTo("userId", uid)
        }
        query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(ServiceRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(fsError ?: error, OperationType.LIST, "serviceRequests")
                }
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun createServiceRequest(
        customerName: String,
        phone: String,
        deviceModel: String,
        type: ServiceType,
        description: String
    ): Result<Unit> {
        val docRef = db.collection("serviceRequests").document()
        return try {
            val uid = requireUserId()
            val safeName = customerName.trim()
            val safePhone = phone.trim()
            val safeModel = deviceModel.trim()
            val safeDesc = description.trim()
            require(safeName.length in 1..100) { "يرجى إدخال الاسم" }
            require(safePhone.length in 5..30) { "يرجى إدخال رقم هاتف صحيح" }
            require(safeModel.length in 1..100) { "يرجى إدخال موديل الجهاز" }
            require(safeDesc.length in 4..1500) { "وصف المشكلة يجب أن لا يقل عن 4 أحرف" }

            val payload = mapOf(
                "userId" to uid,
                "customerName" to safeName,
                "phone" to safePhone,
                "deviceModel" to safeModel,
                "type" to type.key,
                "description" to safeDesc,
                "status" to ServiceStatus.PENDING.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun updateServiceRequestStatus(requestId: String, status: ServiceStatus): Result<Unit> {
        val docPath = "serviceRequests/$requestId"
        return try {
            requireUserId()
            db.collection("serviceRequests").document(requestId)
                .update(
                    mapOf(
                        "status" to status.key,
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

    // ─── Admin-only Users & Role Management ───
    fun observeAllUsers(isAdmin: Boolean): Flow<List<UserProfile>> = flow {
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        db.collection("users")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                handleFirestoreError(fsError ?: error, OperationType.LIST, "users")
                throw error
            }
            .collect { emit(it) }
    }

    suspend fun updateUserRole(targetUserId: String, newRole: UserRole): Result<Unit> {
        val docPath = "users/$targetUserId"
        return try {
            val adminUid = requireUserId()
            val batch = db.batch()
            val userRef = db.collection("users").document(targetUserId)
            batch.update(
                userRef,
                mapOf("role" to newRole.key, "updatedAt" to FieldValue.serverTimestamp())
            )
            val empRef = db.collection("employees").document(targetUserId)
            val admRef = db.collection("admins").document(targetUserId)
            when (newRole) {
                UserRole.ADMIN -> {
                    batch.set(admRef, mapOf("assignedBy" to adminUid, "createdAt" to FieldValue.serverTimestamp()))
                    batch.delete(empRef)
                }
                UserRole.EMPLOYEE -> {
                    batch.set(empRef, mapOf("assignedBy" to adminUid, "createdAt" to FieldValue.serverTimestamp()))
                    batch.delete(admRef)
                }
                UserRole.CUSTOMER -> {
                    batch.delete(empRef)
                    batch.delete(admRef)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
