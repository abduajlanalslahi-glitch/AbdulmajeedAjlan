package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * حالات واجهة المستخدم الموحدة (Type-Safe Sealed Interface).
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val key: String) {
    CUSTOMER("customer"),
    EMPLOYEE("employee"),
    ADMIN("admin");

    companion object {
        fun fromKey(raw: String?): UserRole =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: CUSTOMER
    }
}

enum class OrderStatus(val key: String) {
    PENDING("pending"),
    CONFIRMED("confirmed"),
    SHIPPED("shipped"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    companion object {
        fun fromKey(raw: String?): OrderStatus =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: PENDING
    }
}

enum class ServiceType(val key: String) {
    MAINTENANCE("maintenance"),
    PROGRAMMING("programming");

    companion object {
        fun fromKey(raw: String?): ServiceType =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: MAINTENANCE
    }
}

enum class ServiceStatus(val key: String) {
    PENDING("pending"),
    IN_PROGRESS("in_progress"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    companion object {
        fun fromKey(raw: String?): ServiceStatus =
            entries.firstOrNull { it.key == raw?.lowercase() } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "customer",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromKey(role)
}

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val nameEn: String = "",
    val icon: String = "phone",
    val sortOrder: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val stock: Long = 0L,
    val category: String = "phones",
    val images: List<String> = emptyList(),
    val featured: Boolean = false,
    val specs: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val productId: String = "",
    val name: String = "",
    val price: Double = 0.0,
    val quantity: Long = 1L
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val total: Double = 0.0,
    val status: String = "pending",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromKey(status)
    val parsedItems: List<OrderItem>
        get() = items.map { raw ->
            OrderItem(
                productId = raw["productId"] as? String ?: "",
                name = raw["name"] as? String ?: "",
                price = (raw["price"] as? Number)?.toDouble() ?: 0.0,
                quantity = (raw["quantity"] as? Number)?.toLong() ?: 1L
            )
        }
}

@Keep
@IgnoreExtraProperties
data class ServiceRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val phone: String = "",
    val deviceModel: String = "",
    val type: String = "maintenance",
    val description: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: ServiceType get() = ServiceType.fromKey(type)
    val parsedStatus: ServiceStatus get() = ServiceStatus.fromKey(status)
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val content: String = "",
    val read: Boolean = false,
    @ServerTimestamp val timestamp: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FavoriteList(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productIds: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)
