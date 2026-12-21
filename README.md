# نصّ (Nass)

استخراج النص العربي من الصور على الجهاز نفسه. تطبيق أندرويد أصلي بـ Java و XML، بلا إنترنت وبلا أي صلاحية.

<p align="center">
  <img src="docs/screens/home.png" width="24%" alt="الرئيسية" />
  <img src="docs/screens/camera.png" width="24%" alt="الكاميرا" />
  <img src="docs/screens/crop.png" width="24%" alt="الاقتصاص والتدوير" />
</p>
<p align="center">
  <img src="docs/screens/preprocess.png" width="24%" alt="المعالجة المسبقة" />
  <img src="docs/screens/result.png" width="24%" alt="النتيجة" />
  <img src="docs/screens/history.png" width="24%" alt="السجل" />
</p>
<p align="center">
  <img src="docs/screens/language.png" width="24%" alt="اللغة" />
  <img src="docs/screens/settings.png" width="24%" alt="الإعدادات" />
  <img src="docs/screens/home-dark.png" width="24%" alt="الوضع الداكن" />
  <img src="docs/screens/result-dark.png" width="24%" alt="النتيجة داكن" />
</p>

> كل الصور أعلاه من التطبيق نفسه: التخطيطات الحقيقية مُصيَّرة على 411dp (وبعضها 360dp بخط 1.3)، وليست نموذجاً تصميمياً.

## ما هو

تطبيق يقرأ نصاً عربياً من صورة: تختار الصورة من المعرض، فيستخرجها محرك Tesseract داخل الهاتف، ويُعرض النص في بطاقة قابلة للتحديد مع عدّاد للحروف والكلمات.

لا يوجد خادم، ولا طلب شبكة واحد: التطبيق لا يعلن صلاحية `INTERNET` إطلاقاً، ولا صلاحية قراءة التخزين (اختيار الصورة يمرّ عبر منتقي النظام).

## ما يعمل الآن (2.0.0)

- شاشة بداية، رئيسية، كاميرا، اقتصاص وتدوير، معالجة مسبقة، نتيجة، سجل، لغة.
- التقاط بالكاميرا عبر CameraX، أو اختيار من المعرض، أو استقبال صورة عبر «مشاركة» من تطبيق آخر.
- اقتصاص بمقابض زوايا قابلة للسحب، وتدوير 90°، وإعادة ضبط.
- معالجة مسبقة اختيارية: تدرج رمادي، رفع التباين، تصحيح الميلان، تكبير الصور الصغيرة، مع معاينة حيّة.
- اختيار اللغة: عربي، إنجليزي، أو الاثنان. العربية مضمّنة، والإنجليزية تُستورد من ملف `eng.traineddata` يختاره المستخدم (بلا إنترنت).
- شاشة نتيجة بنص قابل للتعديل، مع نسخ ومشاركة وحفظ TXT.
- سجل محلي (Room) مع بحث وحذف وفتح.
- وضع داكن كامل، ومؤشر تقدم مع زر إلغاء أثناء الاستخراج.
- إعدادات: اللغة، التحديث من ملف APK، وبيانات الإصدار والنماذج والخصوصية.
- صفر صلاحيات شبكة: لا `INTERNET` إطلاقاً.

## ما لم يُنفَّذ بعد

- تضمين `eng.traineddata` داخل الحزمة (يُستورد الآن من الجهاز من شاشة اللغة).
- معمارية 32-بت (البناء الحالي arm64-v8a فقط للحفاظ على الحجم).
- التحديث تلقائي عبر الشبكة: التطبيق بلا صلاحية إنترنت، فالتحديث يتم باختيار ملف APK من شاشة الإعدادات.
- اختبار الكاميرا والمشاركة ولمس الاقتصاص ونداء Tesseract على جهاز حقيقي.

## كيف يعمل

1. **أول تشغيل:** `TessDataInstaller` ينسخ النموذج من `assets/tessdata/` إلى `getFilesDir()/tessdata/` ويكتب ملف بصمة صغير، فلا يتكرر النسخ.
2. **الاختيار:** الصورة تُقرأ عبر `ContentResolver` كـ URI، بلا صلاحيات.
3. **التحضير:** `ImageLoader` يقرأ الأبعاد أولاً، يختار `inSampleSize` مناسباً، يصحّح اتجاه EXIF، ثم يقصّر الضلع الأطول إلى 2200 بكسل.
4. **الاستخراج:** `OcrEngine` يهيّئ `TessBaseAPI` بوضع LSTM فقط ونمط تقسيم تلقائي للصفحة، ويمرّر الصورة، ويعيد النص.
5. **العرض:** `TextNormalizer` ينظّف النص، ثم تُعرض البطاقة مع العدّاد.

كل العمل الثقيل على خيط خلفي واحد، والواجهة تتحدث عبر `Handler` على الخيط الرئيسي.

## البناء

يحتاج: JDK 17، Android SDK (platform 34 و build-tools 34.0.0)، Gradle 8.7.

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleRelease      # الناتج: app/build/outputs/apk/release/app-release.apk
./gradlew testReleaseUnitTest  # اختبارات الوحدة
```

أو باستخدام Gradle المثبّت:

```bash
gradle assembleRelease
```

التوقيع يُقرأ من `keystore.properties` (غير مرفوع إلى المستودع):

```
storeFile=/path/to/release.jks
storePassword=...
keyAlias=nass
keyPassword=...
```

## الاختبارات

`app/src/test/java/com/zapks/nass/LaunchTest.java` — أربعة اختبارات Robolectric على JVM:

1. شاشة البداية تُبنى بلا انهيار.
2. الشاشة الرئيسية تُبنى: زر الاختيار موجود، بطاقات الحالة والنتيجة والخطأ مخفية، والتذييل يعرض رقم الإصدار.
3. نسخ `ara.traineddata` من `assets` إلى مجلد التطبيق يكتمل وحجمه أكبر من ميغابايت.
4. `TextNormalizer` يقلّم الأسطر ويعدّ الكلمات كما هو مقصود.

**ما لا تغطيه:** نداء Tesseract الأصلي (تهيئة النموذج وقراءة الصورة) لا يعمل إلا على جهاز أندرويد حقيقي، ولم يُختبر على جهاز بعد.

## الحجم

- نسخة الاختبار الحالية: 17.9 م.ب (نموذج عربي فقط، ومكتبات مضغوطة).
- مع `eng.traineddata` ومكتبات غير مضغوطة: 37.7 م.ب.

## الخصوصية

- لا صلاحية `INTERNET`، ولا صلاحية تخزين.
- لا صور ولا نصوص تغادر الجهاز.
- لا تحليلات ولا إعلانات ولا مكتبات تتبّع.

## النماذج والتراخيص

انظر [docs/MODELS.md](docs/MODELS.md): Tesseract4Android (Apache 2.0)، نماذج tessdata_best (Apache 2.0)، وخط IBM Plex Sans Arabic (SIL OFL 1.1).

## التوقيع

كل إصدار يجب أن يُوقَّع بالمفتاح نفسه، وإلا وجب حذف النسخة القديمة قبل التثبيت.
بصمة الشهادة (SHA-256) للإصدار الأول:

```
F0:EB:9A:A5:B3:A2:2E:70:50:82:6B:47:19:13:65:C2:48:05:97:E8:4D:D0:91:1C:0F:54:B7:D7:78:5A:92:37
```

المفتاح نفسه غير مرفوع إلى المستودع.

## الإصدارات

لا يوجد إصدار منشور بعد. أول إصدار يُرفع في Releases بعد اختبار المرحلة الأولى على جهاز.

---

## English

**Nass (نصّ)** is a native Android app that extracts Arabic text from pictures, fully on device.

- Java + XML only (no Kotlin, no Compose, no Flutter), minSdk 24, targetSdk 34.
- OCR: [Tesseract4Android](https://github.com/adaptech-cz/Tesseract4Android) 4.9.0 (Tesseract 4 LSTM), with `ara.traineddata` from [tessdata_best](https://github.com/tesseract-ocr/tessdata_best) bundled in `assets` and copied to `getFilesDir()/tessdata` on first run.
- **No `INTERNET` permission, no storage permission, no cloud API, no ML Kit, no analytics.**
- Phase one: splash screen, gallery picker, EXIF-aware decode with a 2200 px cap, Arabic recognition, selectable result card with character and word counts, Arabic RTL UI with Latin digits.
- Not built yet: camera (CameraX), share-target intake, crop/rotate, preprocessing, language switch, full result screen with copy/share, Room history, in-app updater, `eng.traineddata`.

Build:

```bash
export JAVA_HOME=/path/to/jdk17
export ANDROID_HOME=/path/to/android-sdk
gradle assembleRelease
gradle testReleaseUnitTest   # Robolectric smoke tests (screens inflate, model installs)
```

Release signing reads `keystore.properties` (not committed). Keep the same key for every update.

Licence: MIT, copyright ZA ID LH.
