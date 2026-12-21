# Sidra FOX 7.2.2 — إصلاح ألوان الحدود

- إصلاح مرجع لون غير موجود `palette.border` في `SidraScreen.kt`؛ نموذج `SidraPalette` لا يحتوي على خاصية بهذا الاسم.
- استخدام `palette.dim` بشفافية منخفضة للفاصل وحدود بطاقات سجل التنفيذ، مع إبقاء لون التحديد `palette.primary`.
- رفع `versionCode` إلى 26 و`versionName` إلى 7.2.2.
- لم تُحذف ميزات أو جداول بيانات.

## التحقق
تم فحص التعديلات نصياً والتحقق من سلامة أرشيف ZIP. لم يُنفّذ بناء Android محلياً؛ يجب تأكيد `:app:assembleDebug` عبر GitHub Actions.
