package com.example.data.seed

import com.example.data.model.Category
import com.example.data.model.Product

/**
 * كتالوج العرض الابتدائي لمتجر أبو درغام.
 * يُستخدم للعرض الفوري دون انتظار أو عند تهيئة قاعدة البيانات لأول مرة من لوحة الإدارة.
 */
object StoreSeedData {
    val defaultCategories: List<Category> = listOf(
        Category(id = "phones", name = "الهواتف الذكية", nameEn = "Smartphones", icon = "phone", sortOrder = 1),
        Category(id = "accessories", name = "الإكسسوارات", nameEn = "Accessories", icon = "headphones", sortOrder = 2),
        Category(id = "maintenance", name = "خدمات الصيانة", nameEn = "Maintenance", icon = "build", sortOrder = 3),
        Category(id = "programming", name = "خدمات البرمجة", nameEn = "Programming", icon = "code", sortOrder = 4)
    )

    val defaultProducts: List<Product> = listOf(
        Product(
            id = "seed_iphone_16_pro_max",
            name = "iPhone 16 Pro Max 256GB",
            description = "هاتف رائد بإطار تيتانيوم مصقول، شاشة Super Retina XDR بتردد 120Hz، كاميرا احترافية ثلاثية بدقة 48MP، وضمان أبو درغام الذهبي لمدة عامين.",
            price = 5299.0,
            stock = 12,
            category = "phones",
            images = listOf("local:img_hero_flagship", "local:img_product_accessories"),
            featured = true,
            specs = mapOf(
                "الشاشة" to "6.9 بوصة OLED 120Hz",
                "المعالج" to "A18 Pro",
                "الذاكرة" to "256 جيجابايت",
                "الضمان" to "سنتان رسمي"
            )
        ),
        Product(
            id = "seed_galaxy_s25_ultra",
            name = "Samsung Galaxy S25 Ultra",
            description = "قوة الأداء مع قلم S-Pen مدمج، كاميرا 200MP وتقريب بصري مذهل، بطارية 5000mAh وشحن فائق السرعة مع حماية شاملة.",
            price = 4899.0,
            stock = 9,
            category = "phones",
            images = listOf("local:img_hero_flagship"),
            featured = true,
            specs = mapOf(
                "الشاشة" to "6.8 بوصة Dynamic AMOLED",
                "الرام" to "12 جيجابايت",
                "السعة" to "512 جيجابايت",
                "البطارية" to "5000mAh"
            )
        ),
        Product(
            id = "seed_pro_bundle_pack",
            name = "باقة الإكسسوارات الملكية 4 في 1",
            description = "مجموعة متكاملة تضم سماعات لاسلكية عازلة للضوضاء، شاحن GaN بقوة 65W، كابل USB-C مجدول بطول 2م مطلي بالذهب، وجراب كاربون فايبر فاخر.",
            price = 449.0,
            stock = 28,
            category = "accessories",
            images = listOf("local:img_product_accessories", "local:img_hero_flagship"),
            featured = true,
            specs = mapOf(
                "الشاحن" to "65W GaN PD",
                "الكابل" to "مجدول 2 متر",
                "السماعات" to "Bluetooth 5.4 + ANC",
                "الجراب" to "ألياف الكاربون"
            )
        ),
        Product(
            id = "seed_gan_charger_65w",
            name = "شاحن GaN سريع 65W أصلي",
            description = "تصميم مدمج بحماية ذكية ضد الحرارة الزائدة وتذبذب الجهد، يدعم شحن الهواتف واللابتوبات في وقت واحد.",
            price = 189.0,
            stock = 40,
            category = "accessories",
            images = listOf("local:img_product_accessories"),
            featured = false,
            specs = mapOf(
                "القدرة" to "65 واط",
                "المنافذ" to "2× USB-C + USB-A",
                "الحماية" to "نظام أمان متعدد"
            )
        ),
        Product(
            id = "seed_screen_repair",
            name = "خدمة تبديل شاشة أصلية + فحص شامل",
            description = "استبدال شاشات iPhone وSamsung بأدوات دقيقة تحت الميكروسكوب مع إعادة معايرة الألوان وختم الحماية ضد الغبار والماء.",
            price = 650.0,
            stock = 99,
            category = "maintenance",
            images = listOf("local:img_service_repair"),
            featured = true,
            specs = mapOf(
                "مدة التنفيذ" to "60 دقيقة",
                "الضمان" to "6 أشهر",
                "الجودة" to "أصلية معتمدة"
            )
        ),
        Product(
            id = "seed_firmware_programming",
            name = "خدمة برمجة الأنظمة ونقل البيانات",
            description = "تحديث كامل للنظام، إصلاح أخطاء الإقلاع والتعليق، استعادة البيانات بأمان وتشفير النسخ الاحتياطية لجميع الأجهزة الذكية.",
            price = 150.0,
            stock = 99,
            category = "programming",
            images = listOf("local:img_service_programming"),
            featured = false,
            specs = mapOf(
                "مدة التنفيذ" to "45 دقيقة",
                "السرية" to "تشفير وحذف فوري بعد التسليم",
                "الأنظمة" to "iOS & Android"
            )
        )
    )
}
