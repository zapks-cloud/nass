# نصّ (Nass)

استخراج النص من الصور، عربياً وغيره، على الجهاز نفسه. تطبيق أندرويد أصلي بـ Java و XML، بهوية «حِبر»: حبر داكن وعنبري.

<p align="center">
  <img src="docs/screens/home-w411dp-dark.png" width="24%" alt="الرئيسية — حِبر" />
  <img src="docs/screens/camera-w411dp-dark.png" width="24%" alt="الكاميرا" />
  <img src="docs/screens/crop-w411dp-dark.png" width="24%" alt="الاقتصاص والتدوير" />
  <img src="docs/screens/preprocess-w411dp-dark.png" width="24%" alt="المعالجة المسبقة" />
</p>
<p align="center">
  <img src="docs/screens/result-w411dp-dark.png" width="24%" alt="النتيجة" />
  <img src="docs/screens/history-w411dp-dark.png" width="24%" alt="السجل" />
  <img src="docs/screens/language-w411dp-dark.png" width="24%" alt="اللغات والمظهر" />
  <img src="docs/screens/settings-w411dp-dark.png" width="24%" alt="الإعدادات" />
</p>
<p align="center">
  <img src="docs/screens/home-w411dp-light.png" width="24%" alt="الرئيسية — فاتح" />
  <img src="docs/screens/language-w411dp-light.png" width="24%" alt="اللغات — فاتح" />
  <img src="docs/screens/result-w360dp-font130.png" width="24%" alt="النتيجة بخط 1.3" />
  <img src="docs/screens/settings-w320dp-dark.png" width="24%" alt="الإعدادات على 320dp" />
</p>

أيقونة التطبيق هي اتجاه «الأسطر» من هوية «حِبر»: إطار مسح عنبري وثلاثة أسطر على حبر داكن.

> كل الصور أعلاه من التطبيق نفسه: تخطيطات الشاشات الحقيقية مصيَّرة عند 320 و360 و411dp، وبخط 1.3، وفي الوضعين الداكن والفاتح (`docs/screens/`). ليست نموذجاً تصميمياً. أول صورة هي هوية «حِبر».

## ما هو

تطبيق يقرأ النص من صورة: تختار الصورة من المعرض أو تلتقطها، فيستخرجها محرك Tesseract داخل الهاتف، ويُعرض النص في بطاقة قابلة للتحديد مع عدّاد للحروف والكلمات.

النص والصورة لا يغادران الجهاز. الإنترنت يُستخدم لشيئين فقط: تنزيل نماذج اللغات التي تختارها، وفحص وجود إصدار جديد. لا خادم استخراج، ولا تحليلات، ولا إعلانات.

## ما يعمل الآن (2.3.0)

- شاشة بداية، رئيسية، كاميرا، اقتصاص وتدوير، معالجة مسبقة، نتيجة، سجل، لغات ومظهر، إعدادات.
- التقاط بالكاميرا عبر CameraX، أو اختيار من المعرض، أو استقبال صورة عبر «مشاركة».
- اقتصاص بمقابض قابلة للسحب، وتدوير 90°، وإعادة ضبط.
- معالجة مسبقة اختيارية: تدرج رمادي، رفع التباين، تصحيح الميلان، تكبير الصور الصغيرة، مع معاينة حيّة.
- **مدير لغات كامل:** 125 لغة من `tessdata_best` مع الحجم وحالة التثبيت، تنزيل بمؤشر تقدم وإلغاء، وحذف لكل لغة. العربية مضمّنة فتعمل من أول تشغيل بلا إنترنت.
- **فحص تحديث أونلاين:** يقرأ أحدث إصدار منشور على GitHub ويقارنه بالنسخة المثبّتة، ويعرض رابط التنزيل. تثبيت من ملف APK بقي كبديل.
- **المظهر:** «حِبر» الداكن هو الأصل، ونسخة فاتحة مشتقة منه، واختيار بين داكن/فاتح/حسب النظام.
- سجل محلي (Room) مع بحث وحذف وفتح، وكل نتيجة تُحفظ تلقائياً.
- شاشة نتيجة بنص قابل للتعديل، مع نسخ ومشاركة وحفظ TXT.
- هوية بصرية واحدة على كل الشاشات: خط IBM Plex Sans Arabic، بطاقات 22dp، أزرار 16dp، عنبري على حبر.

## ما لم يُنفَّذ بعد

- **كشف اللغة تلقائياً:** التطبيق يقرأ حالياً باللغة التي تختارها. الكشف التلقائي (OSD) وتقسيم الصورة إلى مناطق بلغات مختلفة لم يُنفَّذ بعد.
- **بديل أونلاين عند غياب النموذج:** لا يوجد الآن؛ إن لم تُنزَّل اللغة لا يستخرج التطبيق بها. اختيار الخدمة قرار المستخدم.
- معمارية 32-بت (البناء الحالي arm64-v8a فقط).
- اختبار الكاميرا والمشاركة ولمس الاقتصاص ونداء Tesseract على جهاز حقيقي: **لم يُجرَّب على جهاز فعلي حتى الآن**. كل ما في `docs/screens/` تصيير للتخطيطات، لا لقطات من هاتف.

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
