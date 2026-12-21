# بناء Sidra FOX 4.2.0

1. افتح المشروع في Android Studio أو ارفعه إلى GitHub Actions.
2. استخدم JDK 17 وAndroid SDK 36 وGradle 8.14 وفق بيئة البناء السابقة.
3. نفّذ `gradle --no-daemon --stacktrace :app:assembleDebug`.
4. مخرجات APK المتوقعة: `app/build/outputs/apk/debug/app-debug.apk`.

ملاحظة: يتطلب عارض Sidra ملف GLB حقيقياً في `app/src/main/assets/models/sidra_fox.glb`. الأرشيف الحالي لا يتضمن هذا الأصل، لذلك يعرض العارض رسالة غياب النموذج إلى حين إنتاجه وفحصه. لا تستبدل هذا الملف بصورة أو GIF.

لم يتم إجراء بناء APK محلي في بيئة إعداد هذه النسخة.
