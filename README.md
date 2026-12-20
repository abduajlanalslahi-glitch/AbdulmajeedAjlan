# متجر أبو درغام — Abu Dargham Smart Store

تطبيق أندرويد أصلي متكامل (**Kotlin + Jetpack Compose + Material 3 + Firebase Firestore & Auth**) لبيع الهواتف الذكية والإكسسوارات وتقديم خدمات الصيانة والبرمجة مع دعم كامل للغة العربية (RTL) والإنجليزية (LTR).

## البنية المعمارية للمشروع
- `com.example.core.security`: كشف الروت (`RootDetector`)، منع لقطات الشاشة (`FLAG_SECURE`)، التحقق من قوة كلمة المرور، تسجيل الخروج التلقائي بعد 15 دقيقة من عدم النشاط، ومشغلات واتساب والاتصال الآمنة.
- `com.example.core.localization`: ترجمة فورية ثنائية اللغة (العربية RTL / الإنجليزية LTR).
- `com.example.core.preferences`: حفظ تفضيلات المستخدم عبر `DataStore`.
- `com.example.core.firebase`: معالج أخطاء Firestore المنظم (`handleFirestoreError`).
- `com.example.data.model`: نماذج `@Keep @IgnoreExtraProperties` متوافقة مع `firestore.rules` وR8/ProGuard.
- `com.example.data.repository`: مستودعات `AuthRepository`, `StoreRepository`, `ChatRepository` مع تخزين مؤقت دائم دون إنترنت (Offline Cache).
- `com.example.ui.viewmodel`: `StoreViewModel` وفق نمط MVVM مع `StateFlow` وفلترة وبحث فوري.
- `com.example.ui.screens`: 12 شاشة كاملة:
  1. `SplashScreen` — شاشة البداية بشعار أبو درغام الذهبي
  2. `OnboardingScreen` — 3 شرائح تعريفية
  3. `HomeScreen` — البحث، الأقسام، البانر الرئيسي، المنتجات المميزة، الصيانة والبرمجة، وزر الدعم العائم
  4. `ProductsScreen` — عرض شبكي متجاوب مع بحث وفلاتر القسم والسعر
  5. `ProductDetailsScreen` — شريط صور، مواصفات، كمية، طلب، واتساب، واتصال مباشر
  6. `ServicesScreen` — عرض خدمات الصيانة والبرمجة ونموذج حجز الخدمة
  7. `ContactScreen` — دردشة مباشرة مع الدعم الفني عبر Firestore + واتساب + اتصال + ساعات العمل والعنوان
  8. `AuthScreen` — تسجيل الدخول عبر Google باستخدام Jetpack Credential Manager
  9. `AdminDashboardScreen` — لوحة تحكم الإدارة المحمية بـ `FLAG_SECURE` (إحصائيات، تهيئة البيانات، CRUD منتجات وأقسام، طلبات، صيانة، رسائل، صلاحيات المستخدمين)
  10. `EmployeeDashboardScreen` — لوحة موظف محدودة الصلاحيات (إضافة/تعديل بدون حذف، طلبات، رسائل)
  11. `ProfileScreen` — معلومات الحساب، الدور، المفضلة، الطلبات، تسجيل الخروج
  12. `SettingsScreen` — الوضع الداكن/الفاتح، اللغة، الإشعارات، حالة الأمان، عن المتجر

## ملفات الأمان والقواعد
- `firestore.rules`: قواعد Zero-Trust تفصل بين الزائر، العميل، الموظف، والمدير مع عزل PII ومنع تصعيد الصلاحيات.
- `storage.rules`: قواعد حماية لصور المنتجات وأفتار المستخدمين عند تفعيل Firebase Storage.
- `firestore.test.js`: اختبارات أمان آلية للقواعد عبر المحاكي المحلي.
- `app/proguard-rules.pro`: قواعد حماية لنماذج البيانات وإزالة سجلات التصحيح في الإصدار النهائي.
- `app/src/main/res/xml/network_security_config.xml`: إجبار الاتصال عبر HTTPS فقط.

## خطوات التشغيل والإعداد
1. **إعداد Firebase**: تم ربط قاعدة بيانات Firestore وتسجيل الدخول بحساب Google تلقائياً عبر `app/google-services.json` و`app/src/main/res/values/firebase_applet_config.xml`.
2. **تفعيل المزايا الإضافية يدوياً (اختياري من Firebase Console)**:
   - لتفعيل **Email/Password** أو **Phone OTP**: فعّلهما من *Authentication → Sign-in method*.
   - لتفعيل **Firebase Storage**: فعّل Storage وانشر `storage.rules`.
   - لتفعيل **FCM Push Notifications**: أضف `firebase-messaging` وأعدّ خدمة الإشعارات.
3. **إنشاء حساب المدير الأول (Seed Admin)**:
   - المدير الافتراضي المُعرّف في `firestore.rules` و`StoreContactConfig.kt` هو الحساب الموثّق `bdalmjydjlan6@gmail.com`.
   - بعد تسجيل الدخول، افتح **حسابي → لوحة تحكم الإدارة** واضغط **تهيئة بيانات المتجر** لرفع التصنيفات والمنتجات الأولية إلى Firestore.
4. **بناء التطبيق (Release APK)**:
   ```bash
   ./gradlew assembleRelease
   ```
5. **تشغيل اختبارات الوحدة والقواعد**:
   ```bash
   ./gradlew :app:testDebugUnitTest
   FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
   ```
