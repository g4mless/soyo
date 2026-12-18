# Soyo

Browser Android ala Safari iOS 27: layout compact dengan address bar kapsul
melayang di bawah, material frosted glass, start page kosong, dan fokus
privasi + adblock. Engine-nya Android System WebView (Chromium).

Nama *Soyo* dari bahasa Jepang *soyokaze* (そよ風, angin sepoi-sepoi) —
*soyo-soyo* adalah bunyi desir angin pelan. Lewat begitu saja, tanpa jejak.

## Status

v0.1 (scaffold + shell):

- Satu tab, WebView dengan JavaScript, DOM storage, Safe Browsing
- Compact bar tiga state: expanded, minimized saat scroll, editing
- Start page kosong polos
- Download manager, upload file, popup `target=_blank` dibuka di tab yang sama
- Link non-http(s) dilempar ke aplikasi lain
- Cookie pihak ketiga mati, parameter tracking dibuang dari URL yang diketik
- Menu halaman: reload, share, copy link, desktop/mobile site
- Bisa dipilih sebagai default browser Android

Belum ada: multi-tab, history, bookmark, reader mode, adblock beneran.
Lihat [docs/SPEC.md](docs/SPEC.md) untuk rencana lengkap v0.1–v0.5.

## Build

Butuh JDK 17 dan Android SDK (platform 35).

```bash
gradle :app:assembleDebug
```

APK debug juga dibangun otomatis oleh GitHub Actions di setiap push ke
`main`, hasilnya ada di artifact workflow "Build APK".

Package: `io.github.g4mless.soyo` · minSdk 29 · Kotlin + Jetpack Compose.
