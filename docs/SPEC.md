# Soyo — Browser Android ala Safari iOS 27

Spesifikasi awal.

Status: keputusan desain & fitur awal terkunci 18 Des 2026.
Nama app: **Soyo** (dari bahasa Jepang *soyokaze*, angin sepoi-sepoi), dipilih Salang 18 Des 2026.
Package usulan: `io.github.g4mless.soyo`.

## Konsep

Browser Android dengan layout dan gesture semirip mungkin dengan Safari iOS 27,
engine Android System WebView (Chromium), dan pembeda utama privasi + adblock.
Material UI cukup frosted glass; prioritasnya layout, bukan efek Liquid Glass penuh.

## Stack (usulan Mase, belum disetujui final)

- Kotlin + Jetpack Compose, WebView ditanam via `AndroidView`
- minSdk 29
- Room untuk history/bookmark/session, DataStore untuk settings
- Build APK via GitHub Actions (Android SDK belum terinstall di komputer Mase)

## Layout (terkunci)

Layout utama: **Compact** ala Safari.

- **Expanded**: margin 14dp, tinggi bar 50dp. Lingkaran back 50dp, pill alamat
  fleksibel di tengah, lingkaran `•••` 50dp, gap 8dp. Konten web edge-to-edge
  di belakang bar; bar melayang di atas gesture inset Android.
- **Minimized**: scroll ke bawah → tombol hilang, pill menyusut ke tengah
  (tinggi 40dp, isi domain saja). Scroll ke atas / tap pill → expanded lagi.
  Transisi morph pakai spring.
- **Editing**: tap pill → alamat ter-select, pill full-width, tombol Cancel,
  sheet saran history/bookmark/search di atas keyboard.
- **Tab Overview**: swipe pill ke atas. Grid kartu 2 kolom + thumbnail,
  segmented Private/Tabs, Search Tabs + tombol `+` + Done di bawah.
  Kartu aktif zoom-out dari halaman yang sedang dibuka.

Gesture wajib:

- Swipe pill kiri/kanan: pindah tab (halaman ikut mengintip)
- Swipe pill ke atas: tab overview
- Long-press tombol back: daftar history tab tersebut
- Tombol back berubah jadi kapsul back|forward saat ada forward history

Catatan material: frosted glass dimulai sebagai translucent tint; backdrop blur
asli di atas WebView diuji terpisah (spike, mis. library Haze) di perangkat
nyata. Layout tidak boleh bergantung pada hasil spike itu.

Start page (terkunci): **kosong**. Tab baru menampilkan halaman kosong polos
mengikuti tema terang/gelap — tanpa favorites grid, tanpa frequently visited,
tanpa widget apa pun. Selain bersih, ini juga privasi: tidak ada riwayat yang
terpampang di layar. Akses bookmark/history lewat menu.

## Fitur

### P0 — wajib

Tabs + session restore, history, bookmark, search suggestions, download
manager, upload file, popup/`target=_blank`, izin kamera/mic/lokasi,
intent `tel:`/`mailto:`/`intent:`, find in page, desktop mode, pilihan
search engine, clear data, bisa jadi default browser Android.

### P1 — khas Safari

- Reader mode (ekstrak artikel via script readability, render native)
- Reading list offline (`saveWebArchive`)
- Tab groups, private browsing dikunci biometrik
- Per-site settings: zoom teks, desktop mode, dark mode, JavaScript on/off
- Add to Home Screen, share sheet

### P2 — pembeda: privasi & adblock (fokus terpilih)

Empat lapis:

1. **Network blocking** via `shouldInterceptRequest`: host blocklist
   (EasyList + EasyPrivacy + ABPindo, dual-license GPL3/CC BY-SA, atribusi
   wajib), hash set + suffix match, cache keputusan per host, main frame
   tidak pernah diblokir. Snapshot dibundel, update berkala di background.
2. **Cosmetic filtering**: inject CSS penyembunyi elemen iklan, selector
   generik + per-situs, MutationObserver.
3. **Default privasi**: cookie pihak ketiga mati (pengecualian per situs),
   parameter tracking (`utm_*`, `fbclid`, `gclid`) dibuang dari URL dan
   saat copy/share, HTTPS upgrade, mixed content diblokir, Safe Browsing,
   izin situs default ditolak dan diingat per situs, search default
   DuckDuckGo, tanpa telemetri/akun/analytics.
4. **Privacy report**: shield di menu halaman, jumlah + daftar tracker yang
   diblokir per situs, toggle proteksi per situs. Statistik lokal saja.

Mode proteksi (terkunci): **Standard sebagai default** (EasyList +
EasyPrivacy + ABPindo + cosmetic), **Ketat** sebagai opsi di settings
(+ list annoyance/cookie-banner/social widget, cookie pihak ketiga lebih
galak). Mode Ketat bukan default karena paling sering merusak situs.

Batas jujur WebView:

- `shouldInterceptRequest` tidak melihat semua traffic (mis. WebSocket)
- Iklan satu domain (mis. YouTube) tidak selesai dengan blocklist
- CNAME cloaking tidak terdeteksi dari dalam WebView
- Target realistis: setara Brave Standard, bukan uBlock Origin penuh

### Dicoret

Sync antar-device, Hide IP/Private Relay, extension asli, Apple Pay,
vertical tabs (layar HP terlalu sempit), extension bahasa natural
(pengganti potensial: userscript, fase lanjut).

## Urutan rilis

- v0.1: shell layout + P0 inti (satu tab dulu, browsing beneran)
- v0.2: tabs + tab overview + private
- v0.3: history/bookmark/reading list (start page tetap kosong)
- v0.4: menu halaman + reader + per-site settings
- v0.5: privasi & adblock (network + cosmetic + privacy report, mode Ketat)

## Keputusan terbuka

- Persetujuan stack Kotlin + Compose dan mulai scaffold
