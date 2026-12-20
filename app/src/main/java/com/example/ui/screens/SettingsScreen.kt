package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.localization.LocalAppStrings
import com.example.core.security.RootDetector
import com.example.core.security.SecureScreenGuard

@Composable
fun SettingsScreen(
    darkMode: Boolean,
    language: String,
    notificationsEnabled: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleLanguage: (String) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    // حماية شاشة الإعدادات الأمنية من لقطات الشاشة
    SecureScreenGuard()

    val strings = LocalAppStrings.current
    val isRooted = RootDetector.isDeviceRooted()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = strings.settings,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettingSwitchRow(
                    icon = Icons.Rounded.DarkMode,
                    title = strings.darkMode,
                    checked = darkMode,
                    onCheckedChange = onToggleDarkMode,
                    testTag = "settings_dark_mode_switch"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingSwitchRow(
                    icon = Icons.Rounded.Language,
                    title = if (language == "ar") "التبديل إلى English (LTR)" else "Switch to العربية (RTL)",
                    checked = language == "ar",
                    onCheckedChange = { isAr -> onToggleLanguage(if (isAr) "ar" else "en") },
                    testTag = "settings_language_switch"
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SettingSwitchRow(
                    icon = Icons.Rounded.Notifications,
                    title = strings.notifications,
                    checked = notificationsEnabled,
                    onCheckedChange = onToggleNotifications,
                    testTag = "settings_notifications_switch"
                )
            }
        }

        // حالة الأمان والحماية
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Security, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.securityStatus, style = MaterialTheme.typography.titleMedium)
                }
                SecurityItemRow(
                    ok = true,
                    text = if (strings.isArabic) "اتصال مشفّر HTTPS فقط (Cleartext معطّل)" else "HTTPS-only enforced (Cleartext blocked)"
                )
                SecurityItemRow(
                    ok = true,
                    text = if (strings.isArabic) "منع لقطات الشاشة (FLAG_SECURE) للشاشات الحساسة" else "Screenshot block (FLAG_SECURE) active on sensitive screens"
                )
                SecurityItemRow(
                    ok = true,
                    text = if (strings.isArabic) "تسجيل خروج تلقائي بعد 15 دقيقة من الخمول" else "Auto-logout after 15 minutes of inactivity"
                )
                SecurityItemRow(
                    ok = !isRooted,
                    text = if (isRooted) strings.rootWarningTitle
                    else if (strings.isArabic) "الجهاز سليم (لم يتم اكتشاف Root)" else "Device integrity OK (No Root detected)"
                )
            }
        }

        // عن المتجر
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.aboutStore, style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "${strings.appName} • v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (strings.isArabic)
                        "متجر أبو درغام المتكامل لبيع الهواتف الذكية والإكسسوارات الأصلية وخدمات الصيانة والبرمجة الاحترافية بأعلى معايير الأمان."
                    else
                        "Abu Dargham smart store for flagship smartphones, genuine accessories, and certified repair & programming services.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SettingSwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.bodyLarge)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SecurityItemRow(ok: Boolean, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
            contentDescription = null,
            tint = if (ok) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
