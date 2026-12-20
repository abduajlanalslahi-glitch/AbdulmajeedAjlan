package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.LocalAppStrings
import com.example.data.model.ServiceRequest
import com.example.data.model.ServiceStatus
import com.example.data.model.ServiceType
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge

@Composable
fun ServicesScreen(
    initialType: String,
    isSignedIn: Boolean,
    defaultName: String,
    defaultPhone: String,
    serviceRequests: List<ServiceRequest>,
    onSubmitRequest: (name: String, phone: String, deviceModel: String, type: ServiceType, description: String, onDone: () -> Unit) -> Unit,
    onRequireSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var selectedType by remember(initialType) {
        mutableStateOf(if (initialType == "programming") ServiceType.PROGRAMMING else ServiceType.MAINTENANCE)
    }
    var name by remember(defaultName) { mutableStateOf(defaultName) }
    var phone by remember(defaultPhone) { mutableStateOf(defaultPhone) }
    var deviceModel by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Text(
                text = strings.servicesTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // بطاقة اختيار نوع الخدمة
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ServiceBannerMini(
                    title = strings.maintenanceTitle,
                    imageRes = R.drawable.img_service_repair,
                    selected = selectedType == ServiceType.MAINTENANCE,
                    onClick = { selectedType = ServiceType.MAINTENANCE },
                    modifier = Modifier.weight(1f)
                )
                ServiceBannerMini(
                    title = strings.programmingTitle,
                    imageRes = R.drawable.img_service_programming,
                    selected = selectedType == ServiceType.PROGRAMMING,
                    onClick = { selectedType = ServiceType.PROGRAMMING },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // نموذج طلب خدمة
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SectionHeader(title = strings.requestService)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = selectedType == ServiceType.MAINTENANCE,
                            onClick = { selectedType = ServiceType.MAINTENANCE },
                            label = { Text(if (strings.isArabic) "صيانة" else "Maintenance") },
                            leadingIcon = { Icon(Icons.Rounded.Build, null, Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("service_type_maintenance")
                        )
                        FilterChip(
                            selected = selectedType == ServiceType.PROGRAMMING,
                            onClick = { selectedType = ServiceType.PROGRAMMING },
                            label = { Text(if (strings.isArabic) "برمجة" else "Programming") },
                            leadingIcon = { Icon(Icons.Rounded.Code, null, Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier.testTag("service_type_programming")
                        )
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.customerName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("service_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(strings.phone) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("service_phone_input")
                    )
                    OutlinedTextField(
                        value = deviceModel,
                        onValueChange = { deviceModel = it },
                        label = { Text(strings.deviceModel) },
                        placeholder = { Text("iPhone 15 Pro / Galaxy S24") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("service_model_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(strings.issueDescription) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("service_desc_input")
                    )

                    Button(
                        onClick = {
                            if (!isSignedIn) {
                                onRequireSignIn()
                            } else {
                                onSubmitRequest(name, phone, deviceModel, selectedType, description) {
                                    deviceModel = ""
                                    description = ""
                                }
                            }
                        },
                        enabled = !isSignedIn || (name.isNotBlank() && phone.length >= 5 && deviceModel.isNotBlank() && description.length >= 4),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("service_submit_btn")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSignedIn) strings.submitRequest else strings.signInWithGoogle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // طلباتي السابقة
        if (serviceRequests.isNotEmpty()) {
            item {
                SectionHeader(title = if (strings.isArabic) "طلبات الخدمة المسجلة" else "Submitted Requests")
            }
            items(serviceRequests, key = { it.id }) { req ->
                val statusColor = when (req.parsedStatus) {
                    ServiceStatus.COMPLETED -> MaterialTheme.colorScheme.tertiary
                    ServiceStatus.IN_PROGRESS -> MaterialTheme.colorScheme.secondary
                    ServiceStatus.CANCELLED -> MaterialTheme.colorScheme.error
                    ServiceStatus.PENDING -> MaterialTheme.colorScheme.primary
                }
                val statusText = when (req.parsedStatus) {
                    ServiceStatus.PENDING -> if (strings.isArabic) "قيد المراجعة" else "Pending"
                    ServiceStatus.IN_PROGRESS -> if (strings.isArabic) "جاري التنفيذ" else "In Progress"
                    ServiceStatus.COMPLETED -> if (strings.isArabic) "مكتمل" else "Completed"
                    ServiceStatus.CANCELLED -> if (strings.isArabic) "ملغي" else "Cancelled"
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(req.deviceModel, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            StatusBadge(
                                label = statusText,
                                containerColor = statusColor.copy(alpha = 0.16f),
                                contentColor = statusColor
                            )
                        }
                        Text(
                            text = req.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceBannerMini(
    title: String,
    imageRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        border = if (selected) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            )
        }
    }
}
