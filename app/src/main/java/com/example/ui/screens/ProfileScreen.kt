package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProductCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatPrice

@Composable
fun ProfileScreen(
    userProfile: UserProfile?,
    userRole: UserRole,
    favoriteProducts: List<Product>,
    orders: List<Order>,
    onSignInClick: () -> Unit,
    onSignOutClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onOpenEmployeeDashboard: () -> Unit,
    onProductClick: (Product) -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.navProfile,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("profile_settings_btn")
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = strings.settings)
                }
            }
        }

        // بطاقة معلومات الحساب
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (userProfile == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (strings.isArabic) "زائر" else "Guest",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = strings.guestModeNotice,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = onSignInClick,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_signin_btn")
                        ) { Text(strings.signInWithGoogle) }
                    } else {
                        val roleLabel = when (userRole) {
                            UserRole.ADMIN -> if (strings.isArabic) "مدير المتجر" else "Admin"
                            UserRole.EMPLOYEE -> if (strings.isArabic) "موظف" else "Employee"
                            UserRole.CUSTOMER -> if (strings.isArabic) "عميل" else "Customer"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(userProfile.name, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    userProfile.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusBadge(
                                label = roleLabel,
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        }

                        // لوحات التحكم للمسؤول والموظف
                        if (userRole == UserRole.ADMIN) {
                            Button(
                                onClick = onOpenAdminDashboard,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_admin_dashboard_btn")
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, null, Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.adminDashboard, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (userRole == UserRole.EMPLOYEE || userRole == UserRole.ADMIN) {
                            OutlinedButton(
                                onClick = onOpenEmployeeDashboard,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_employee_dashboard_btn")
                            ) {
                                Icon(Icons.Rounded.Badge, null, Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.employeeDashboard)
                            }
                        }

                        OutlinedButton(
                            onClick = onSignOutClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_signout_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.signOut)
                        }
                    }
                }
            }
        }

        // المفضلة
        item { SectionHeader(title = strings.favorites) }
        if (favoriteProducts.isEmpty()) {
            item {
                EmptyStateCard(icon = Icons.Rounded.FavoriteBorder, message = strings.noFavorites)
            }
        } else {
            items(favoriteProducts, key = { "fav_${it.id}" }) { product ->
                ProductCard(
                    product = product,
                    isFavorite = true,
                    onProductClick = { onProductClick(product) },
                    onToggleFavorite = { onToggleFavorite(product.id) }
                )
            }
        }

        // الطلبات
        item { SectionHeader(title = strings.myOrders) }
        if (orders.isEmpty()) {
            item {
                EmptyStateCard(icon = Icons.Rounded.ShoppingBag, message = strings.noOrders)
            }
        } else {
            items(orders, key = { "ord_${it.id}" }) { order ->
                val color = when (order.parsedStatus) {
                    OrderStatus.COMPLETED -> MaterialTheme.colorScheme.tertiary
                    OrderStatus.CANCELLED -> MaterialTheme.colorScheme.error
                    OrderStatus.SHIPPED, OrderStatus.CONFIRMED -> MaterialTheme.colorScheme.secondary
                    OrderStatus.PENDING -> MaterialTheme.colorScheme.primary
                }
                val label = when (order.parsedStatus) {
                    OrderStatus.PENDING -> if (strings.isArabic) "بانتظار التأكيد" else "Pending"
                    OrderStatus.CONFIRMED -> if (strings.isArabic) "مؤكد" else "Confirmed"
                    OrderStatus.SHIPPED -> if (strings.isArabic) "تم الشحن" else "Shipped"
                    OrderStatus.COMPLETED -> if (strings.isArabic) "مكتمل" else "Completed"
                    OrderStatus.CANCELLED -> if (strings.isArabic) "ملغي" else "Cancelled"
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                formatPrice(order.total, strings.currency),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            StatusBadge(label, color.copy(alpha = 0.16f), color)
                        }
                        Text(
                            order.parsedItems.joinToString(" • ") { "${it.name} (×${it.quantity})" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
