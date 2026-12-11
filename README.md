# RBDecon

Ruang belajar SKD CPNS untuk Android. Materi dan latihan dapat digunakan secara offline.

[Unduh APK terbaru](https://github.com/condrodr/RBCPNSDecon/releases/latest)

RBDecon 2.5 memuat materi TWK, TIU, dan TKP, latihan per materi, simulasi paket, Buku Kesalahan, serta dasbor Progres Saya.


## Kode sumber Android

- `native/NativeActivity.kt` memuat antarmuka Kotlin, latihan, progres, penyimpanan SQLite, dan pembaca PDF.
- `native/figural.cjs` memuat aturan pembangkitan soal figural.
- `app/AndroidManifest.xml` dan `res/` memuat konfigurasi Android dan ikon.

## Build lokal di Windows

Siapkan PowerShell, Python 3, Java (misalnya JBR dari Android Studio), Android SDK Platform 35, dan Build Tools 35.0.0. Skrip memakai Kotlin 2.1.20 serta dependensi compiler dari cache Gradle. Daftar artefaknya ada di `build-native.ps1`.

Unduh [APK rilis v2.5](https://github.com/condrodr/RBCPNSDecon/releases/tag/v2.5) dan jalankan dari folder checkout:

```powershell
.\build-native.ps1 -ReleaseApk 'C:\path\ke\RBDecon.apk'
```

Skrip mengambil katalog, gambar, PDF, dan OCR dari bagian aset APK. Gunakan parameter `-AndroidSdk`, `-JavaSdk`, dan `-GradleCache` jika dependensi berada di lokasi lain. Hasil build berada di `.native-build/RBDecon.apk` dan memakai kunci debug lokal. Gunakan APK GitHub Releases untuk memperbarui instalasi dari rilis.
