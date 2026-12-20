package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatPrice

/**
 * لوحة تحكم الموظف (صلاحيات محدودة):
 * إضافة/تعديل المنتجات (بدون حذف)، متابعة الطلبات والرد على رسائل العملاء فقط.
 * لا تتضمن إدارة المستخدمين أو الإحصائيات المالية.
 */
@Composable
fun EmployeeDashboardScreen(
    products: List<Product>,
    categories: List<Category>,
    orders: List<Order>,
    serviceRequests: List<ServiceRequest>,
    messages: List<ChatMessage>,
    onSaveProduct: (Product, Boolean) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onUpdateServiceStatus: (String, ServiceStatus) -> Unit,
    onReplyMessage: (String, String) -> Unit,
    onBack: () -> Unit
) {
    SecureScreenGuard()

    val strings = LocalAppStrings.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showProductDialog by remember { mutableStateOf(false) }
    var replyTargetUid by remember { mutableStateOf<String?>(null) }

    val tabs = listOf(strings.productsTab, strings.ordersTab, strings.servicesTab, strings.messagesTab)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("emp_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = strings.employeeDashboard,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        TabRow(selectedTabIndex = tabIndex) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = tabIndex == idx,
                    onClick = { tabIndex = idx },
                    text = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("emp_tab_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tabIndex) {
                0 -> { // إضافة وتعديل فقط (بدون حذف)
                    item {
                        Button(
                            onClick = { editingProduct = null; showProductDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("emp_add_product_btn")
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
                            }
                        }
                    }
                }
                1 -> {
                    items(orders, key = { it.id }) { o ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(o.customerName, style = MaterialTheme.typography.titleSmall)
                                Text(o.customerPhone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val allowed = listOf(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.SHIPPED, OrderStatus.COMPLETED)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(allowed) { st ->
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
                2 -> {
                    items(serviceRequests, key = { it.id }) { sr ->
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${sr.customerName} • ${sr.deviceModel}", style = MaterialTheme.typography.titleSmall)
                                    StatusBadge(sr.type, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary)
                                }
                                Text(sr.description, style = MaterialTheme.typography.bodySmall)
                                val allowed = listOf(ServiceStatus.PENDING, ServiceStatus.IN_PROGRESS, ServiceStatus.COMPLETED)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(allowed) { st ->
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
                3 -> {
                    val grouped = messages.groupBy { it.userId }.entries.toList()
                    items(grouped, key = { it.key }) { (threadUid, threadMsgs) ->
                        val latest = threadMsgs.lastOrNull()
                        Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(latest?.senderName ?: threadUid, style = MaterialTheme.typography.titleSmall)
                                Text(latest?.content ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(onClick = { replyTargetUid = threadUid }) {
                                    Text(if (strings.isArabic) "رد" else "Reply")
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
            title = { Text(if (strings.isArabic) "رد الدعم الفني" else "Support Reply") },
            text = {
                OutlinedTextField(value = text, onValueChange = { text = it }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    onClick = { onReplyMessage(replyTargetUid!!, text); replyTargetUid = null },
                    enabled = text.isNotBlank()
                ) { Text(strings.send) }
            },
            dismissButton = { TextButton(onClick = { replyTargetUid = null }) { Text(strings.cancel) } }
        )
    }
}
