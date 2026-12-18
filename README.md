# Soyo

Browser Android ala Safari iOS 27: layout compact dengan address bar kapsul
melayang di bawah, material frosted tint (Compose bawaan, tanpa library blur),
start page kosong, dan fokus privasi + adblock + ringan.
Engine-nya Android System WebView (Chromium).

Nama *Soyo* dari bahasa Jepang *soyokaze* (そよ風, angin sepoi-sepoi) —
*soyo-soyo* adalah bunyi desir angin pelan. Lewat begitu saja, tanpa jejak.

## Fitur

- Compact bar Safari: expanded / minimized saat scroll / editing,
  swipe pill kiri-kanan pindah tab, swipe ke atas tab overview,
  long-press back untuk history tab
- Multi-tab + tab overview grid + thumbnail + search tabs + tab groups
- Private tabs (tidak masuk history/session, bisa dikunci device unlock)
- Session restore, history, bookmark, reading list offline (web archive)
- Search suggestions (lokal + DuckDuckGo, bisa dimatikan), pilihan search
  engine: DuckDuckGo / Google / Bing / Brave / Startpage
- Reader mode, find in page, desktop mode, per-site settings
  (zoom teks, desktop, dark mode paksa, JavaScript on/off) diingat per situs
- Download manager, upload file, popup `target=_blank` jadi tab baru,
  intent `tel:`/`mailto:`/`intent:`, add to home screen, share sheet
- Izin kamera/mic/lokasi: ditanya dulu, jawaban diingat per situs
- Adblock network (`shouldInterceptRequest`, host blocklist) + cosmetic
  filtering; mode **Standard** (default) dan **Ketat** (+ annoyance,
  cookie banner, social widget)
- Privacy report per situs + toggle proteksi per situs
- Cookie pihak ketiga mati, parameter tracking dibuang, HTTPS upgrade,
  mixed content diblokir, Safe Browsing, clear browsing data
- Tanpa telemetri, tanpa akun, tanpa analytics
- Bisa dipilih sebagai default browser Android

Batas jujur WebView: `shouldInterceptRequest` tidak melihat semua traffic
(mis. WebSocket), iklan satu domain (mis. YouTube) tidak selesai dengan
blocklist, CNAME cloaking tidak terdeteksi, dan cookie/storage WebView
dibagi per aplikasi sehingga isolasi private tab bersifat best-effort.

## Atribusi blocklist

Snapshot host dibundel dari EasyList, EasyPrivacy, ABPindo, dan Fanboy
Annoyance/Social — dual-license GPL3 / CC BY-SA 3.0. Daftar Standard
diperbarui berkala di background dari easylist.to.

## Build

Butuh JDK 17 dan Android SDK (platform 35).

```bash
gradle :app:assembleRelease
```

Build release memakai R8 minify + shrink resources (ringan++).
APK juga dibangun otomatis oleh GitHub Actions di setiap push ke `main`,
hasilnya ada di artifact workflow "Build APK".

Package: `io.github.g4mless.soyo` · minSdk 29 · Kotlin + Jetpack Compose.
