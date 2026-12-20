package com.example.core.security

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.net.URLEncoder

/**
 * ثوابت التواصل الرسمية لمتجر أبو درغام.
 * يمكن للمسؤول تعديلها بسهولة من مكان واحد.
 */
object StoreContactConfig {
    const val STORE_PHONE = "+966500000000"
    const val WHATSAPP_NUMBER = "966500000000"
    const val BOOTSTRAP_ADMIN_EMAIL = "bdalmjydjlan6@gmail.com"
    const val MIN_SUPPORTED_VERSION_CODE = 1
    const val INACTIVITY_TIMEOUT_MS = 15L * 60L * 1000L // 15 دقيقة
}

/**
 * استخراج الـ Activity بأمان من أي ContextWrapper (يعمل داخل الحوارات والنوافذ السفلية).
 */
tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * التحقق من وجود صلاحيات الروت (Root Detection) على الجهاز.
 */
object RootDetector {
    private val suspiciousPaths = listOf(
        "/system/app/Superuser.apk",
        "/sbin/su",
        "/system/bin/su",
        "/system/xbin/su",
        "/data/local/xbin/su",
        "/data/local/bin/su",
        "/system/sd/xbin/su",
        "/system/bin/failsafe/su",
        "/data/local/su",
        "/su/bin/su"
    )

    fun isDeviceRooted(): Boolean {
        val buildTags = Build.TAGS
        if (buildTags != null && buildTags.contains("test-keys")) return true
        return suspiciousPaths.any { path ->
            try {
                File(path).exists()
            } catch (_: Exception) {
                false
            }
        }
    }
}

/**
 * التحقق من سياسة قوة كلمة المرور (8 أحرف على الأقل + رقم + رمز).
 */
object PasswordPolicyValidator {
    fun isStrong(password: String): Boolean {
        if (password.length < 8) return false
        val hasDigit = password.any { it.isDigit() }
        val hasSymbol = password.any { !it.isLetterOrDigit() }
        return hasDigit && hasSymbol
    }
}

/**
 * حماية الشاشات الحساسة (الإدارة / الموظف / الأمان) من لقطات الشاشة وتسجيل الشاشة باستخدام FLAG_SECURE.
 */
@Composable
fun SecureScreenGuard() {
    val context = LocalContext.current
    DisposableEffect(context) {
        val window = context.findActivity()?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

/**
 * فتح محادثة واتساب مباشرة برسالة مخصصة.
 */
fun openWhatsApp(context: Context, message: String) {
    try {
        val encoded = URLEncoder.encode(message, "UTF-8")
        val uri = Uri.parse("https://wa.me/${StoreContactConfig.WHATSAPP_NUMBER}?text=$encoded")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "تعذر فتح واتساب على هذا الجهاز", Toast.LENGTH_SHORT).show()
    }
}

/**
 * فتح شاشة الاتصال الهاتفي دون الحاجة لصلاحية CALL_PHONE الحساسة.
 */
fun dialStorePhone(context: Context, phone: String = StoreContactConfig.STORE_PHONE) {
    try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "تعذر فتح تطبيق الهاتف", Toast.LENGTH_SHORT).show()
    }
}
