# بناء Sidra FOX 6.0.0

## متطلبات البناء
- JDK 17
- Gradle 8.14
- Android SDK Platform 36 وBuild Tools 36.0.0
- تشغيل: `gradle --no-daemon --stacktrace :app:assembleDebug`

## هوية الإصدار
- applicationId: `com.sidra.fox`
- versionCode: `20`
- versionName: `6.0.0`

## ملاحظات التحقق
- تم تحديث واجهة البداية والتنقل وإعدادات الإصدار في المصدر.
- تم الحفاظ على قاعدة البيانات وDataStore ونماذج البيانات الحالية دون إعادة إنشاء أو حذف.
- لا يحتوي هذا الأرشيف على Gradle Wrapper؛ يستخدم سير العمل Gradle 8.14 المثبت في GitHub Actions.
- لم يُنفذ بناء APK في بيئة إعداد هذه النسخة لعدم توفر Gradle وAndroid SDK هنا. يجب اعتماد نتيجة GitHub Actions قبل نشر APK.
- ملف نموذج الشخصية الحقيقي `app/src/main/assets/models/sidra_fox.glb` غير متوفر في المصدر؛ لا يعتبر عارض SceneView وحده دليلاً على اكتمال الشخصية.
