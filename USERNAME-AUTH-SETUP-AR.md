# إعداد مصادقة Nexo باسم المستخدم

## ما أُضيف في هذا الفرع
- Cloud Functions callable: `registerUsername` و`loginUsername`.
- إنشاء حساب Firebase Authentication بعنوان داخلي مشتق من اسم المستخدم؛ لا يُطلب بريد أو رقم هاتف من المستخدم.
- سجل أسماء مستخدمين فريد في Firestore.
- سجل قفل جهاز محفوظ في Firestore ولا يستطيع العميل قراءته أو تعديله.
- فرض Firebase App Check على دوال التسجيل والدخول.

## متطلبات قبل تشغيل الدوال
1. افتح مشروع Firebase الصحيح الخاص بـ Nexo.
2. فعّل Authentication > Sign-in method > Email/Password.
3. فعّل Cloud Firestore.
4. سجّل تطبيق Android في Firebase وأضف SHA-256 لشهادة التوقيع المستخدمة.
5. فعّل App Check لتطبيق Android مع Play Integrity، ثم راجع metrics قبل فرض enforcement في الإنتاج.
6. أنشئ ملف إعداد محلي للدوال واضبط `NEXO_FIREBASE_WEB_API_KEY` على Web API Key الخاص بمشروع Firebase. هذا المفتاح ليس كلمة مرور، لكن لا تضع أي Admin SDK private key أو service-account JSON في التطبيق أو Git.
7. ثبّت Firebase CLI وسجّل الدخول، ثم نفّذ `firebase use --add` لاختيار مشروع Nexo.
8. انشر أولًا إلى مشروع اختبار: `firebase deploy --only functions,firestore:rules`.

## قيد مهم حول ربط الجهاز
الـ deviceId الذي يرسله التطبيق وحده ليس إثباتًا تشفيريًا لهوية الهاتف؛ يمكن لتطبيق معدل محاولة انتحاله. الحماية الإنتاجية تتطلب أن يمرر التطبيق نتيجة Play Integrity موثقة إلى backend وأن يتحقق الخادم من token وpackage name وcertificate وnonce قبل إنشاء قفل الجهاز أو السماح بالدخول. App Check enforcement خطوة دفاعية مهمة لكنه لا يغني عن تحقق صريح من Play Integrity في مسار ربط الجهاز.

## حالة الدمج
هذه الدفعة تضيف الخلفية فقط. لم يتم بعد استبدال شاشة تسجيل الدخول في Android أو تحويل جميع طلبات Realtime Database إلى ID token. لا تنشر قواعد Realtime Database مفتوحة ولا تستخدم حسابات حقيقية حتى يكتمل ربط العميل وقواعد البيانات واختبارها.
