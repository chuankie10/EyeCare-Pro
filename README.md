# EyeCare Pro

Aplikasi Android untuk edukasi dan skrining awal penglihatan. **Aplikasi ini bukan alat diagnosis medis.**

## Fitur yang tersedia pada build saat ini
- Pemeriksaan pencahayaan sekitar melalui `Sensor.TYPE_LIGHT`, dengan panduan rentang terpisah untuk pekerjaan dominan layar (300–500 lux) dan membaca/menulis (500–750 lux). Angka tersebut adalah rentang panduan edukatif, bukan ambang medis.
- Saran tindakan ketika cahaya di bawah/di atas rentang aktivitas; pembacaan sensor ponsel hanya proksi dan bukan pengukuran terkalibrasi pada bidang kerja.
- Eksperimen visual kedip dengan panduan mulai 5 Hz, kenaikan bertahap, pencatatan apakah kedipan masih terlihat/menyatu/tidak pasti, dan peringatan keselamatan. Ini bukan pengukuran CFF klinis.
- Estimasi jarak wajah melalui kamera depan dan ML Kit Face Detection. Referensi kalibrasi dikunci sampai pengguna menghapus atau memperbaruinya; hasil berikutnya adalah perkiraan relatif.
- Pengingat aturan 20-20-20 menggunakan WorkManager dan notifikasi Android.
- Simulasi persepsi warna dengan lima pelat titik berwarna orisinal, input jawaban, dan ringkasan respons sesi. Simulasi ini tidak menilai normal/abnormal dan bukan tes Ishihara resmi.
- Ringkasan status edukatif untuk modul.

## Batas sampling eksperimen flicker

Domain helper `FlickerSamplingLimits` menghitung batas Nyquist teoritis paling tinggi (setengah refresh rate yang dilaporkan Android), lalu membatasi hasil dengan konfigurasi aplikasi. Unit test mencakup refresh rate 60, 90, dan 120 Hz serta input tidak valid.

Batas Nyquist adalah batas representasi sampling teoretis, bukan pengukuran emisi optik dan bukan ambang CFF/FFF klinis. Frame pacing, compositor, PWM, respons panel, kecerahan, dan refresh adaptif dapat mengubah stimulus yang benar-benar terlihat. Jangan menyajikan nilai helper sebagai hasil pengukuran CFF.

## Modul yang menunggu aset resmi

Tes Ishihara belum diaktifkan karena belum ada pelat asli yang disertai izin distribusi digital, identitas edisi, kunci jawaban yang cocok, dan protokol administrasi yang dapat diverifikasi. Aplikasi sengaja tidak membuat pelat acak atau tiruan. Simulasi persepsi warna yang tersedia harus tetap diberi label edukatif.

## Batasan dan keselamatan

- Hasil tidak menggantikan pemeriksaan dokter mata atau optometris.
- Simulasi persepsi warna di aplikasi bukan tes Ishihara resmi dan tidak memiliki validitas klinis.
- CFF melalui layar ponsel bersifat eksperimental. Refresh rate Android bukan pengukuran cahaya panel; frame pacing, PWM, kecerahan, dan karakteristik panel membatasi akurasi frekuensi kedipan fisik.
- Jangan menjalankan eksperimen flicker pada orang dengan epilepsi/riwayat kejang fotosensitif atau sensitivitas cahaya yang diketahui. Hentikan segera jika timbul ketidaknyamanan, pusing, atau gejala visual.
- Estimasi jarak wajah memerlukan kalibrasi manual. Perubahan zoom, orientasi, kamera, posisi, atau pencahayaan dapat memengaruhi hasil.
- Rentang pencahayaan pada aplikasi adalah panduan edukatif berdasarkan aktivitas, bukan standar medis atau batas diagnosis.
- Pengingat berkala WorkManager dapat tertunda oleh kebijakan baterai Android.

## Target teknis

- Minimum Android: 7.0 (API 24)
- Bahasa: Kotlin
- UI: Jetpack Compose; fitur kamera memakai CameraX + ML Kit on-device.
- Java/JVM: 17
- Compile/target SDK pada konfigurasi saat ini: 36

## Build lokal

Gunakan JDK 17, Android SDK 36, dan Gradle 8.13. Dari direktori repository jalankan:

```bash
gradle testDebugUnitTest
gradle assembleDebug
```

APK debug dihasilkan pada `app/build/outputs/apk/debug/app-debug.apk`. GitHub Actions menjalankan unit test dan mengunggah APK sebagai artifact `EyeCare-Pro-debug`.

## Status validasi

CI yang tercatat untuk commit `ea7e3b4` selesai sukses (run 48247518324). Itu membuktikan unit test dan build pada konfigurasi workflow, bukan validasi optik atau pengujian perangkat fisik. Fitur kamera, tampilan, notifikasi, sensor, dan animasi tetap memerlukan pengujian pada perangkat Android fisik sebelum dianggap siap rilis.
