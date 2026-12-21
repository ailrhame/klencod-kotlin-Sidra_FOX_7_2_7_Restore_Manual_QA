# بناء Sidra FOX 4.1.0

- Android Gradle Plugin كما هو في المشروع.
- JDK 17.
- Android SDK Platform 36.
- من مجلد المشروع: `gradle :app:assembleDebug` أو استخدم Gradle Wrapper عند توفره.
- ملف APK المتوقع: `app/build/outputs/apk/debug/app-debug.apk`.

لم يتم تضمين Gradle Wrapper في الأرشيف الأصلي، لذلك يلزم توفير Gradle/Wrapper في بيئة البناء.
