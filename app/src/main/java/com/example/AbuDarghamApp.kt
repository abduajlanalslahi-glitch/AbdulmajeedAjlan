package com.example

import android.app.Application
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings

/**
 * كلاس التطبيق الرئيسي لمتجر أبو درغام.
 * يقوم بتفعيل التخزين المؤقت المحلي الدائم لـ Firestore لدعم الوضع دون إنترنت (Offline Mode).
 */
class AbuDarghamApp : Application() {
    override fun onCreate() {
        super.onCreate()
        configureFirestoreOfflineCache()
    }

    private fun configureFirestoreOfflineCache() {
        try {
            val dbId = getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val settings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(
                    PersistentCacheSettings.newBuilder()
                        .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                        .build()
                )
                .build()
            db.firestoreSettings = settings
        } catch (_: Exception) {
            // قد تفشل التهيئة إذا استدعيت أكثر من مرة أو قبل قراءة البيانات؛ نتجاهلها بأمان
        }
    }
}
