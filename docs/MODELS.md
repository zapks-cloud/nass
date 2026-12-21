# النماذج والتراخيص — Models and licences

## Tesseract4Android

`cz.adaptech.tesseract4android:tesseract4android:4.9.0` — Apache License 2.0.
https://github.com/adaptech-cz/Tesseract4Android

يجلب معه `libtesseract` و`libleptonica` لكل معمارية، لذلك لا يحتاج التطبيق أي خدمة خارجية.

## traineddata

`app/src/main/assets/tessdata/ara.traineddata` مأخوذ من
[tesseract-ocr/tessdata_best](https://github.com/tesseract-ocr/tessdata_best) (Apache License 2.0).
هذه النماذج هي الأفضل دقةً من `tessdata` و`tessdata_fast`، وهي أكبر حجماً وأبطأ قليلاً.

ملف `eng.traineddata` (نفس المصدر، ~15.4 م.ب) غير مضمّن في هذه المرحلة لأن واجهة اختيار
اللغة لم تُبنَ بعد؛ يُضاف مع المرحلة الثانية. للحصول عليه:

```
curl -L -o app/src/main/assets/tessdata/eng.traineddata \
  https://github.com/tesseract-ocr/tessdata_best/raw/main/eng.traineddata
```

## الخطوط

`IBM Plex Sans Arabic` — SIL Open Font License 1.1، حقوق 2019 IBM Corp.
نصّ الرخصة في `app/src/main/assets/fonts/OFL.txt`.
