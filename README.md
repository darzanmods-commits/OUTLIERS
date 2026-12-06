# Copyright by Outliers Team
[⚠️] Not allowed to be bought and sold

---

## MULTI TOOLS — Native Android (`東京萬`)

Aplikasi **Native Android (Kotlin + Jetpack Compose)** dengan arsitektur visual **Brutalist Manga** terinspirasi *Tokyo Revengers*, dikembangkan oleh **Ravvion**.

### Fitur Sistem Pembaruan Wajib (`v1.3.0+`)
- **Notifikasi Update di Dalam Aplikasi**: Menampilkan banner notifikasi & layar pembaruan wajib secara otomatis setiap kali rilis versi terbaru tersedia di GitHub Releases.
- **Kunci Akses Versi Lama**: Pengguna versi lama tidak dapat masuk ke aplikasi sebelum mengunduh dan memasang versi terbaru.
- **Unduh & Pasang Langsung**: Dilengkapi pengunduh APK internal dengan indikator progres *real-time* serta opsi unduh langsung melalui browser.

### Build APK (GitHub Actions)
Setiap *push* atau *manual trigger* pada tab **Actions -> Build Native Android APK** otomatis menghasilkan:
- `MultiTools-Release-Signed-APK` (`MultiTools-v1.3.2-Release-Signed.apk` — siap pasang langsung di Android)
- `MultiTools-Debug-APK` (`MultiTools-v1.3.2-Debug.apk`)

### Spesifikasi Teknis
- **Developer**: Ravvion
- **Bahasa & UI**: 100% Kotlin `2.0.21` + Jetpack Compose (`Material3` + Custom `Canvas` Graphics)
- **Target Android**: `minSdk 24` (Android 7.0+) s/d `targetSdk 35` (Android 15)
- **Networking & Media**: `OkHttp 4.12`, `Kotlin Coroutines`, `Coil Compose`, Android `MediaPlayer`, `TextureView`, & `FileProvider`
