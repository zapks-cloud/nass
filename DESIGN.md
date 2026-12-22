# «حِبر» — هوية نصّ البصرية

حبر داكن، ورقة فاتحة، وعنبري واحد للتركيز. الخط IBM Plex Sans Arabic في كل الشاشات.

## القيم

| الرمز | داكن (الأصل) | فاتح (مشتق) |
| --- | --- | --- |
| `bg_gradient_start` | `#0E1116` | `#FAF7F1` |
| `bg_gradient_mid` | `#12181F` | `#FCFAF6` |
| `bg_gradient_end` | `#0B0E12` | `#F3EFE6` |
| `surface` | `#161C23` | `#FFFFFF` |
| `surface_soft` | `#1F2830` | `#F1ECE2` |
| `stroke` | `#263039` | `#E7E0D3` |
| `accent` | `#E9B45B` | `#B07A1E` |
| `accent_pressed` | `#D2A04A` | `#96660F` |
| `on_accent` | `#171004` | `#FFFFFF` |
| `text_primary` | `#F3F0E9` | `#171B1F` |
| `text_secondary` | `#98A5AF` | `#6F6A60` |
| `danger` | `#E2827A` | `#C0492B` |

## الأشكال

- بطاقة: 22dp، حدّ 1dp بلون `stroke`.
- زر رئيسي: 16dp، خلفية `accent`، نص `on_accent`.
- شريحة ثانوية: 14dp، خلفية `surface_soft`.
- الحشو الأفقي للشاشة: `screen_padding`، والفواصل `gap_s/m/l`.

## المظهر

`Appearance.wrap()` في كل شاشة يقرأ التفضيل `appearance` (`dark` افتراضياً، أو `light`، أو `auto`) ويضبط `uiMode` قبل `setContentView`. الألوان الداكنة في `values-night/`، والفاتحة في `values/`.

## الخطوط

`assets/fonts/IBMPlexSansArabic-Regular.ttf` و`SemiBold.ttf`، تُطبَّق عبر `Ui.applyFonts()`؛ الوسم `sb` على `TextView` يعطيه القاطع السميك. الأرقام لاتينية دائماً، والاتجاه RTL.

## الأيقونة

الاتجاه المختار «الأسطر»: إطار مسح بعنبرية، وتحته ثلاثة أسطر (الأول عنبري والباقي ورقي) على طبق حبري `#0E1116`.

- المشغّل: أيقونة تكيّفية (`mipmap-anydpi-v26`) بخلفية حبرية وطبقة أمامية متجهة، والفن داخل المنطقة الآمنة 66dp فلا يُقصّه قناع دائري ولا مربع، مع `mipmap-*` تقليدية لـ API 24-25.
- أيقونة الإشعار: صورة ظلية بيضاء مسطّحة (`ic_notification`).
- شاشة البداية ورأس التطبيق: `bg_logo` (طبق حبري بحدّ) + `ic_mark_lines`.
