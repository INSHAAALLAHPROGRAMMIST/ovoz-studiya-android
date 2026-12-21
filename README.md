# Ovoz Studiyasi (Android)

O'zbekcha matn va she'rni **internetsiz** ovozga aylantiradigan Android ilovasi. Ilovada internet ruxsati
umuman yo'q. Ovoz: [Gapiring](https://gapi.uz/en/gapiring/) 0.2.0.

Sahifasi va yuklab oliş: [asqotar.uz/ilova/ovoz-studiyasi](https://asqotar.uz/ilova/ovoz-studiyasi/)

<img src="docs/ekran-matn.png" width="260" alt="Ovoz Studiyasi: matn kiritiş"> <img src="docs/ekran-sozlama.png" width="260" alt="Ovoz Studiyasi: ovoz, uslub, tezlik va saqlaş"> <img src="docs/ekran-bolaklar.png" width="260" alt="Ovoz Studiyasi: matn bölaklari">

> Gapiring by Gapi (https://gapi.uz), an adaptation of Kyutai Pocket TTS, CC BY 4.0

Windows versiyasi: [ovoz-studiya](https://github.com/INSHAAALLAHPROGRAMMIST/ovoz-studiya)

## Imkoniyatlar

- Standart rejim (9 uslub) va kengaytirilgan rejim (rol, ohang, sur'at, jiddiy, ikkilanish, seed, oqimlar,
  bo'lish va pauzalar).
- Ikki ovoz, bir matnda bir necha ovoz (`@ayol ...`, `@erkak ...`), `[jim 2]`, `[laugh] [sigh] [breath] [pause]`.
- Bo'laklarni bo'sh qator (ikki marta Enter) ajratadi: matn gap o'rtasidan bo'linmaydi.
- Har bo'lakni alohida eshitish, boshqa variant, matnini tuzatish.
- `ö ğ ş ç`, kirill, raqam, sana, vaqt, pul va telefon raqamlarini o'qishga tayyorlash.
- txt, pdf, docx ochish; boshqa ilovadan matnni "Ulashish" orqali yuborish.
- WAV, M4A, SRT saqlash, ulashish; loyiha fayli Windows versiyasi bilan bir xil.

## Windows versiyasidan farqi

- Faqat tez (edge) model: Android kutubxonasida Large va Nano yo'q.
- MP3 o'rniga M4A.
- "So'zlashuv (Toshkent)" talaffuzi va inglizcha atamalar lug'ati yo'q; raqam o'qish qoidalari soddaroq.

## O'rnatish

[Releases](../../releases) sahifasidan `.apk` faylni yuklab o'rnating (hozircha sinov versiyasi).
Android 7.0 va undan yuqori. Birinchi ochilishda model telefonga yoziladi (~117 MB joy).

## Yig'ish

JDK 17, Android SDK 35, Gradle 8.10.2:

```
gradle testDebugUnitTest
gradle connectedDebugAndroidTest
gradle assembleRelease
```

## Mualliflik

INSHAAALLAHPROGRAMMIST, Claude va DeepSeek yordamida. Litsenziya: [LICENSE](LICENSE)
(Hippocratic License 3.0 va qo'shimcha shartlar, [o'zbekcha](LICENSE-uz.md)). Uchinchi tomon qismlari:
[NOTICE.md](NOTICE.md).
