# TranslateGo

Penerjemah Indonesia ⇄ Mandarin ⇄ Inggris untuk percakapan kerja. Penyedia bisa dipilih di Pengaturan: Claude, Gemini (mode lengkap dengan pinyin, alternatif, catatan), Tencent Hy-MT2 via OpenRouter dan DeepL (mode cepat, hanya terjemahan). Kunci API milik Anda sendiri.

## Cara membuat APK (tanpa Android Studio)

1. Buat akun di github.com, lalu buat repositori baru (privat boleh).
2. Unggah seluruh isi folder ini ke repositori itu (tombol Add file → Upload files). Pastikan folder `.github` ikut terunggah.
3. Buka tab Actions → Build APK → Run workflow. Tunggu sekitar 3–5 menit.
4. Buka hasil build yang selesai, unduh artefak `TranslateGo-apk`, ekstrak zip-nya, dan salin `app-debug.apk` ke ponsel.
5. Di ponsel, izinkan pemasangan dari sumber ini, lalu pasang APK.

## Cara membuat APK dengan Android Studio

Buka folder ini di Android Studio, tunggu sinkronisasi Gradle selesai, lalu Build → Build APK(s). Berkas ada di `app/build/outputs/apk/debug/`.

## Memakai aplikasi

1. Buka Pengaturan di dalam aplikasi, pilih penyedia, tempel kuncinya (Claude: console.anthropic.com, Gemini: Google AI Studio, Hy-MT2: openrouter.ai, DeepL: akun DeepL API Free).
2. Tulis kalimat, pilih arah dan nada, ketuk Terjemahkan.

Catatan:
- Kunci Claude berasal dari akun API berbayar terpisah, bukan langganan Claude.ai. Kunci disimpan di ponsel dan hanya dikirim ke penyedia yang dipilih.
- DeepL menolak panggilan dari browser, jadi dikirim lewat kode Android (MainActivity). Itu hanya berjalan di aplikasi, tidak di browser.
- Mode cepat memunculkan tombol Lengkapi, yang mengulang teks yang sama lewat Claude atau Gemini.
- Nama model Gemini bawaan (gemini-2.5-flash) bisa diganti di kolom Model bila sudah usang.
- Glosarium nama dan istilah dapat diubah di dalam aplikasi dan ikut dikirim setiap terjemahan.
- Mode offline (model Tencent Hy-MT2-1.8B) belum ada. Itu tahap berikutnya dan perlu integrasi llama.cpp yang harus diuji di perangkat nyata.
- Berkas APK belum pernah dikompilasi atau dijalankan di lingkungan tempat proyek ini dibuat. Bila build gagal, kirim pesan galatnya.
