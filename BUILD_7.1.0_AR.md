# Sidra FOX 7.1.0 — Chat Intelligence Pack

- applicationId: `com.sidra.fox`
- compileSdk: 36
- minSdk: 26
- targetSdk: 36
- versionCode: 23
- versionName: `7.1.0`
- Java/Kotlin bytecode target: 17
- Room schema: 7 (بدون ترحيل)

## الملفات المعدلة
- `app/src/main/java/com/sidra/fox/ui/SidraScreen.kt`
- `app/src/main/java/com/sidra/fox/ui/SidraViewModel.kt`
- `app/build.gradle.kts`

## التحقق
- تم التحقق من أن جميع استدعاءات Composer تمرر وضع المحادثة ومغيره.
- تم التحقق من تطابق معرفات الأوضاع بين واجهة الدردشة وViewModel.
- لم يتم تغيير مخطط Room.
- لم يتم تشغيل Gradle أو KSP أو Android SDK في بيئة الإنشاء؛ لا يوجد APK مؤكد البناء.

## أمر التحقق المطلوب
`gradle --no-daemon --stacktrace :app:assembleDebug`
