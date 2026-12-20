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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalAppStrings
import com.example.core.security.SecureScreenGuard
import com.example.data.model.Category
import com.example.data.model.ChatMessage
import com.example.data.model.Order
import com.example.data.model.OrderStatus
import com.example.data.model.Product
import com.example.data.model.ServiceRequest
import com.example.data.model.ServiceStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatPrice

@Composable
fun AdminDashboardScreen(
    products: List<Product>,
    categories: List<Category>,
    orders: List<Order>,
    serviceRequests: List<ServiceRequest>,
    messages: List<ChatMessage>,
    users: List<UserProfile>,
    onSaveProduct: (Product, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSaveCategory: (Category) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onUpdateServiceStatus: (String, ServiceStatus) -> Unit,
    onReplyMessage: (String, String) -> Unit,
    onUpdateUserRole: (String, UserRole) -> Unit,
    onSeedCatalog: () -> Unit,
    onBack: () -> Unit
) {
    // منع لقطات الشاشة وتسجيل الشاشة في لوحة تحكم الإدارة
    SecureScreenGuard()

    val strings = LocalAppStrings.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var replyTargetUid by remember { mutableStateOf<String?>(null) }

    val tabs = listOf(
        strings.statsTab,
        strings.productsTab,
        strings.ordersTab,
        strings.servicesTab,
        strings.messagesTab,
        strings.usersTab,
        strings.categoriesTab
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = strings.adminDashboard,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        ScrollableTabRow(selectedTabIndex = tabIndex, edgePadding = 12.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = tabIndex == idx,
                    onClick = { tabIndex = idx },
                    text = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("admin_tab_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tabIndex) {
                0 -> { // الإحصائيات
                    val revenue = orders.filter { it.parsedStatus != OrderStatus.CANCELLED }.sumOf { it.total }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatMetricCard(strings.productsTab, products.size.toString(), Icons.Rounded.Inventory2, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            StatMetricCard(strings.ordersTab, orders.size.toString(), Icons.Rounded.ShoppingCart, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StatMetricCard(strings.messagesTab, messages.size.toString(), Icons.Rounded.Chat, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                            StatMetricCard(strings.servicesTab, serviceRequests.size.toString(), Icons.Rounded.Build, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        }
                    }
                    item {
                        StatMetricCard(
                            title = if (strings.isArabic) "إجمالي المبيعات المسجلة" else "Total Revenue",
                            value = formatPrice(revenue, strings.currency),
                            icon = Icons.Rounded.MonetizationOn,
                            accent = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Button(
                            onClick = onSeedCatalog,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_seed_btn")
                        ) {
                            Icon(Icons.Rounded.CloudUpload, null)
                            Spacer(Modifier.width(8.dp))
                            Text(strings.seedCatalog, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                1 -> { // المنتجات CRUD
                    item {
                        Button(
                            onClick = { editingProduct = null; showProductDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_product_btn")
                        ) {
                            Icon(Icons.Rounded.Add, null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.addProduct)
                        }
                    }
                    items(products, key = { it.id }) { p ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text("${formatPrice(p.price, strings.currency)} • ${p.stock}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { editingProduct = p; showProductDialog = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = strings.edit)
                                }
                                IconButton(onClick = { onDeleteProduct(p.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }

                2 -> { // الطلبات
                    items(orders, key = { it.id }) { o ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(o.customerName, style = MaterialTheme.typography.titleSmall)
                                    Text(formatPrice(o.total, strings.currency), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                Text(o.customerPhone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(OrderStatus.entries) { st ->
                                        FilterChip(
                                            selected = o.parsedStatus == st,
                                            onClick = { onUpdateOrderStatus(o.id, st) },
                                            label = { Text(st.key, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> { // طلبات الصيانة والبرمجة
                    items(serviceRequests, key = { it.id }) { sr ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${sr.customerName} • ${sr.deviceModel}", style = MaterialTheme.typography.titleSmall)
                                    StatusBadge(sr.type, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary)
                                }
                                Text(sr.description, style = MaterialTheme.typography.bodySmall)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(ServiceStatus.entries) { st ->
                                        FilterChip(
                                            selected = sr.parsedStatus == st,
                                            onClick = { onUpdateServiceStatus(sr.id, st) },
                                            label = { Text(st.key, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                4 -> { // رسائل العملاء والرد
                    val grouped = messages.groupBy { it.userId }.entries.toList()
                    items(grouped, key = { it.key }) { (threadUid, threadMsgs) ->
                        val latest = threadMsgs.lastOrNull()
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(latest?.senderName ?: threadUid, style = MaterialTheme.typography.titleSmall)
                                Text(latest?.content ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(onClick = { replyTargetUid = threadUid }) {
                                    Text(if (strings.isArabic) "رد على المحادثة" else "Reply")
                                }
                            }
                        }
                    }
                }

                5 -> { // إدارة المستخدمين والصلاحيات
                    items(users, key = { it.userId }) { u ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${u.name} (${u.email})", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    UserRole.entries.forEach { role ->
                                        FilterChip(
                                            selected = u.parsedRole == role,
                                            onClick = { onUpdateUserRole(u.userId, role) },
                                            label = { Text(role.key) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                6 -> { // الأقسام
                    item {
                        Button(onClick = { showCategoryDialog = true }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.Add, null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (strings.isArabic) "إضافة تصنيف" else "Add Category")
                        }
                    }
                    items(categories, key = { it.id }) { c ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${c.name} / ${c.nameEn}", style = MaterialTheme.typography.titleSmall)
                                IconButton(onClick = { onDeleteCategory(c.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = strings.delete, tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProductDialog) {
        ProductEditorDialog(
            initial = editingProduct,
            categories = categories,
            onDismiss = { showProductDialog = false },
            onSave = { p ->
                onSaveProduct(p, editingProduct == null || editingProduct?.id?.startsWith("seed_") == true)
                showProductDialog = false
            }
        )
    }

    if (replyTargetUid != null) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { replyTargetUid = null },
            title = { Text(if (strings.isArabic) "رد فريق الإدارة" else "Admin Reply") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(strings.typeMessage) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReplyMessage(replyTargetUid!!, text)
                        replyTargetUid = null
                    },
                    enabled = text.isNotBlank()
                ) { Text(strings.send) }
            },
            dismissButton = { TextButton(onClick = { replyTargetUid = null }) { Text(strings.cancel) } }
        )
    }

    if (showCategoryDialog) {
        var ar by remember { mutableStateOf("") }
        var en by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text(if (strings.isArabic) "تصنيف جديد" else "New Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ar, onValueChange = { ar = it }, label = { Text("الاسم بالعربية") }, singleLine = true)
                    OutlinedTextField(value = en, onValueChange = { en = it }, label = { Text("English Name") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCategory(Category(id = "", name = ar, nameEn = en, icon = "phone", sortOrder = categories.size.toLong() + 1L))
                        showCategoryDialog = false
                    },
                    enabled = ar.isNotBlank() && en.isNotBlank()
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showCategoryDialog = false }) { Text(strings.cancel) } }
        )
    }
}
