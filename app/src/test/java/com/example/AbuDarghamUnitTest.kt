package com.example

import com.example.core.security.PasswordPolicyValidator
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.ServiceStatus
import com.example.data.model.ServiceType
import com.example.data.model.UserRole
import com.example.data.seed.StoreSeedData
import com.example.ui.components.formatPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * اختبارات وحدة أساسية لخدمات ونماذج متجر أبو درغام.
 */
class AbuDarghamUnitTest {

    @Test
    fun passwordPolicy_enforcesLengthDigitAndSymbol() {
        assertFalse(PasswordPolicyValidator.isStrong("short1!"))
        assertFalse(PasswordPolicyValidator.isStrong("NoSymbols123"))
        assertFalse(PasswordPolicyValidator.isStrong("NoDigits!@#"))
        assertTrue(PasswordPolicyValidator.isStrong("AbuDargham#2026"))
    }

    @Test
    fun userRole_safeEnumFallback() {
        assertEquals(UserRole.ADMIN, UserRole.fromKey("admin"))
        assertEquals(UserRole.EMPLOYEE, UserRole.fromKey("EMPLOYEE"))
        assertEquals(UserRole.CUSTOMER, UserRole.fromKey("unknown_role"))
        assertEquals(UserRole.CUSTOMER, UserRole.fromKey(null))
    }

    @Test
    fun orderAndServiceEnums_parseSafely() {
        assertEquals(OrderStatus.PENDING, OrderStatus.fromKey("pending"))
        assertEquals(OrderStatus.COMPLETED, OrderStatus.fromKey("COMPLETED"))
        assertEquals(OrderStatus.PENDING, OrderStatus.fromKey("corrupted"))
        assertEquals(ServiceType.PROGRAMMING, ServiceType.fromKey("programming"))
        assertEquals(ServiceType.MAINTENANCE, ServiceType.fromKey("invalid"))
        assertEquals(ServiceStatus.IN_PROGRESS, ServiceStatus.fromKey("in_progress"))
    }

    @Test
    fun orderParsedItems_coercesNumericTypesSafely() {
        val order = Order(
            id = "o1",
            items = listOf(
                mapOf(
                    "productId" to "p1",
                    "name" to "iPhone 16 Pro Max",
                    "price" to 5299L, // Firestore returns Long/Double
                    "quantity" to 2
                )
            )
        )
        val parsed = order.parsedItems
        assertEquals(1, parsed.size)
        assertEquals(5299.0, parsed[0].price, 0.001)
        assertEquals(2L, parsed[0].quantity)
    }

    @Test
    fun seedCatalog_containsValidRequiredAssets() {
        assertTrue(StoreSeedData.defaultCategories.size >= 4)
        assertTrue(StoreSeedData.defaultProducts.all { it.name.length >= 2 && it.images.isNotEmpty() })
        assertEquals("5,299 ر.س", formatPrice(5299.0, "ر.س"))
    }
}
