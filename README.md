# Penggaris Layar — APK Aja

Aplikasi Android offline buatan [APK Aja](https://apkaja.com/apk/penggaris-layar/). Akurasi penggaris layar bergantung pada DPI yang dilaporkan pabrikan dan ketelitian kalibrasi; gunakan panduan kartu untuk hasil terbaik. Jangan gunakan untuk pengukuran teknik yang menuntut presisi tinggi. Tanpa iklan, tanpa pelacakan.

## Fitur

- **Penggaris di layar dalam cm dan inci** — skala digambar dari kepadatan layar (DPI) dan bisa dikalibrasi agar presisi.
- **Panduan kalibrasi kartu**: gambarkan ukuran kartu ATM/KTP (85,6 × 53,98 mm) di layar, geser slider sampai pas dengan kartu asli, lalu simpan kalibrasinya.
- **Busur derajat interaktif 0–180°**: sentuh dan geser di busur, aplikasi menampilkan sudut dalam derajat.
- **Pembanding diameter lingkaran**: atur 0,5–15 cm untuk melihat ukuran lingkaran, keliling, dan luasnya.
- **Tanpa iklan, tanpa izin, tanpa internet** — semua gambar digambar langsung di kanvas.

## Patokan perhitungan

| Bagian | Patokan |
|---|---|
| Skala awal | xdpi ÷ 2,54 = piksel per cm; 1 inci = 2,54 cm |
| Kalibrasi | slider 80%–120% dari skala awal; nilai disimpan di SharedPreferences |
| Kartu acuan | ISO/IEC 7810 ID-1 (KTP/ATM): 85,60 × 53,98 mm, sudut membulat |
| Penggaris | Garis skala tiap 1 mm (cm) atau 1/16 inci (inci), angka tiap 1 cm / 1 inci |
| Busur derajat | Titik pusat busur = titik sentuh dihitung dengan atan2; sudut 0° di kanan, 180° di kiri |
| Lingkaran | Ø = 2 × r; keliling = π × Ø; luas = π × r² |

## Unduh

APK resmi hanya dirilis lewat **GitHub Releases** repositori ini:

- [Rilis terbaru](../../releases/latest) — `apkaja-penggaris-1.0.0.apk` + `.sha256`
- Halaman informasi & tautan: https://apkaja.com/apk/penggaris-layar/

Verifikasi file setelah diunduh:

```bash
sha256sum apkaja-penggaris-1.0.0.apk
```

Bandingkan dengan isi `apkaja-penggaris-1.0.0.apk.sha256` di halaman rilis.

## Kompatibilitas

| | |
|---|---|
| Paket | `com.apkaja.penggarislayar` |
| Versi | 1.0.0 (versionCode 1) |
| Android minimal | 7.0 (API 24) |
| Target SDK | 35 (Android 15) |
| Lisensi | MIT |
| Izin | tidak ada |
| Ukuran APK | lihat aset rilis |

## Privasi

Semua pengukuran, kalibrasi, dan pilihan satuan hanya disimpan lokal memakai `SharedPreferences`. Aplikasi tidak punya izin apa pun dan tidak memakai internet.

## Struktur proyek

```
AndroidManifest.xml          manifest
app.json                     metadata build (versionCode/versionName/minSdk/targetSdk)
res/values/strings.xml       nama aplikasi
res/mipmap-*/ic_launcher.png ikon peluncur
src/com/apkaja/penggarislayar/
```

Aplikasi ini ditulis dengan **Java 8 murni + Android framework** (tanpa AndroidX, tanpa Gradle) agar mudah diaudit dan APK-nya kecil. UI disusun programatik di `MainActivity.java`.

## Cara build

Prasyarat: JDK 17, Android SDK build-tools 35.0.0 + platform `android-35`. Skrip yang dipakai APK Aja ada di `tools/build_apk.py` (aapt2 → javac → d8 → zipalign → apksigner):

```bash
python build_apk.py path/ke/proyek-ini
# hasil: dist/penggaris-1.0.0.apk + dist/penggaris-1.0.0.apk.sha256
```

APK publik ditandatangani dengan kunci rilis APK Aja (bukan kunci debug). Jika kamu build sendiri, tanda tangan akan berbeda sehingga harus uninstall dulu sebelum memasang build lain.

## English

**Penggaris Layar** — offline on-screen ruler and protractor for Android: cm and inch rulers derived from display DPI with a calibration slider and a real-size ATM/ID card guide, an interactive 0–180° protractor, and a circle diameter comparator. No ads, no permissions, no internet. MIT.

## Lisensi

[MIT](LICENSE) © 2026 APK Aja (apkaja.com)
