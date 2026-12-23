# تطبيق النسخة من Termux

ضع `Nexo_security_patch.zip` داخل مجلد Downloads، ثم نفّذ:

```bash
termux-setup-storage
cd ~/storage/downloads
unzip -o Nexo_security_patch.zip
cd nexo_next
```

إذا أردت استبدال مجلد المشروع الموجود في Downloads مع الاحتفاظ بنسخة احتياطية:

```bash
cd ~/storage/downloads
[ -d nexo_next ] && mv nexo_next "nexo_next_backup_$(date +%Y%m%d_%H%M%S)"
unzip -o Nexo_security_patch.zip
```

لا تحذف مجلد النسخة الاحتياطية. بعد ذلك ارفع محتويات مجلد `nexo_next` إلى فرع `main`، ثم افتح GitHub Actions وشغّل `Build Nexo Android APK`.

ملاحظة: هذا لا يصلح مصادقة Firebase ولا قواعدها تلقائيًا. راجع `SECURITY-LIMITATIONS-AR.md` قبل النشر.
