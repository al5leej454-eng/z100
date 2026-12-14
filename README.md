# مشروع تطبيق أندرويد: مدمج الأكواد الذكي (APK)

يتضمن هذا المشروع الكامل البنية الأساسية لتطبيق أندرويد خفيف يعمل عبر `WebView` ويرتبط بنظام ملفات أندرويد (`Intent.ACTION_OPEN_DOCUMENT` و`Intent.ACTION_CREATE_DOCUMENT`) لفتح الملفات (`HTML`, `CSS`, `JavaScript`, `CJS`, `JSON`, `JSN`)، وتنفيذ الدمج الذكي والتعديل وحقن/توليد بايثون وفحص الكود وحفظ النتيجة في **ملف جديد**.

## خطوات بناء ملف APK
1. افتح المجلد في **Android Studio** (أو استخدم `gradle assembleDebug` من الطرفية).
2. اضغط على **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
3. بعد اكتمال البناء، ستجد ملف الـ `APK` داخل:
   `app/build/outputs/apk/debug/app-debug.apk`
