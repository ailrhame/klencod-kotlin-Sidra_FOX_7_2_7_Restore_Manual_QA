# بناء Sidra FOX 6.1.0

- Android namespace/applicationId: `com.sidra.fox`
- compileSdk: 36
- minSdk: 26
- targetSdk: 36
- versionCode: 21
- versionName: `6.1.0`
- Java toolchain في CI: Temurin 17
- Gradle في CI: 8.14
- قاعدة البيانات: Room schema v7 مع Migration 6→7

## التحقق المطلوب

شغّل من بيئة Android SDK/NDK/Gradle:

```bash
gradle --no-daemon --stacktrace :app:assembleDebug
gradle --no-daemon :app:kspDebugKotlin
```

ثم اختبر على نسخة من قاعدة بيانات v6 موجودة مسبقاً، وتأكد من بقاء المحادثات والمشاريع والذاكرة القديمة. يجب أيضاً اختبار استئناف AgentRun بعد إغلاق العملية، والموافقة على خطوة حساسة، والإلغاء أثناء تنفيذ أداة.

لم يتم تشغيل Gradle أو Android SDK داخل بيئة إعداد هذا الأرشيف؛ لذلك لا يوجد ادعاء بأن APK تم بناؤه أو أن ترحيل Room اجتاز اختباراً على جهاز.
