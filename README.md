# Copyright by Outliers Team
[⚠️] Not allowed to be bought and sold

---

## MULTI TOOLS — Native Android (`東京萬`)

Aplikasi **Native Android (Kotlin + Jetpack Compose)** dengan arsitektur visual **Brutalist Manga / Sumi Ink & Print Paper** terinspirasi *Tokyo Revengers*, terhubung langsung ke ekosistem **Prexzy APIs** (`https://prexzyapis.com`).

### Build APK (GitHub Actions)
Setiap *push* atau *manual trigger* pada tab **Actions -> Build Native Android APK** otomatis menghasilkan:
- `MultiTools-Release-Signed-APK` (`MultiTools-v1.0.0-Release-Signed.apk` — siap pasang langsung di Android)
- `MultiTools-Debug-APK` (`MultiTools-v1.0.0-Debug.apk`)

### Spesifikasi Teknis
- **Bahasa & UI**: 100% Kotlin `2.0.21` + Jetpack Compose (`Material3` + Custom `Canvas` Graphics)
- **Target Android**: `minSdk 24` (Android 7.0+) s/d `targetSdk 35` (Android 15)
- **Networking & Media**: `OkHttp 4.12`, `Kotlin Coroutines`, `Coil Compose`, Android `MediaPlayer`
