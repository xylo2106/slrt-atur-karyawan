# Arah desain Fei Fei Sibuk

Aplikasi kerja harian untuk admin dan pengawas di PT SLRT, Morowali: mengatur shift, kehadiran, cuti, dan mengirim laporan WA/WeChat. Kebanyakan dibuka di HP Android (APK), juga di iPhone/iPad dan komputer.

**Pembacaan desain:** aplikasi SDM internal untuk admin lapangan, tata letak meniru pola Zoho People dari screenshot pemilik (rel kiri, kartu profil, tab, linimasa riwayat, ubin layanan), dengan identitas PT SLRT sendiri.

**Dial:** ENERGY 2 / RHYTHM 2 / MOTION 2

- ENERGY 2: tenang dan jelas, satu titik fokus per layar, warna dipakai untuk arti.
- RHYTHM 2: kartu dengan beberapa jeda (pita Beranda, kartu hari ini, linimasa), bukan grid seragam.
- MOTION 2: transisi pindah halaman, geser tanggal, dan angka yang bertambah. Tidak ada gerak berulang terus.

## Alasan tiap keputusan

| Keputusan | Alasan (satu baris) |
|---|---|
| Biru tua `#13295E` untuk rel kiri dan pita Beranda | Warna logo PT SLRT (ikon app), jadi bingkai app milik perusahaan sendiri. |
| Biru `#2F6BF6` / `#245BDB` sebagai aksen | Hanya untuk yang bisa diketuk atau dipilih: tautan, tombol utama, tab aktif, tanggal terpilih. |
| Hijau, jingga tua, ungu, merah, kuning tua | Satu warna satu keadaan kehadiran (Hadir, Cuti, Sakit, TK, Belum diatur), sama di semua layar. |
| Hijau WA dan WeChat | Pengenal tombol kirim ke aplikasi itu, bukan hiasan. |
| Warna avatar per orang | Membedakan orang dengan cepat di daftar panjang; semua 5:1 atau lebih dengan huruf putih. |
| Ikon ubin dan daftar satu nada (biru tua) | Ubin adalah tujuan yang setara; warna tidak membawa arti di sana. |
| Huruf bawaan sistem (San Francisco, Roboto, PingFang SC, Noto Sans SC) | Teks Indonesia dan 中文 tampil dengan huruf asli perangkat, tanpa unduhan saat offline. |
| Angka hadir 42px di kartu hari ini | Titik fokus Beranda: berapa yang hadir hari ini. |
| Kartu datar dengan garis tepi | Garis cukup memisahkan; bayangan hanya untuk yang melayang (lembar, toast, tab profil yang menempel). |
| Radius 6/8/12, pil hanya untuk tombol "Hari ini" dan penanda tab | Mengikuti token; bentuk membedakan kartu, isian, dan tombol. |
| Jarak 4/8/12/16/24 | Skala token; jarak antarkartu 12–16, isi kartu 16. |
| Dua kolom di Beranda (desktop) | Kiri: hari ini dan laporan yang dikirim. Kanan: siapa saja dan statusnya. |
| Profil: kartu kiri 320px + tab kanan | Identitas dan atasan selalu terlihat saat membaca jadwal atau riwayat. |
| Ubin di Beranda HP hanya 4 | Tujuan lain sudah ada di tab bawah; ubin tidak mengulang. Di desktop disembunyikan karena ada di rel kiri. |
| Ikon garis tipis buatan sendiri (icons.js) | Satu set dengan tebal garis yang cocok dengan huruf 14–15px; tiap ikon dipilih karena artinya (kalender = jadwal, payung = cuti, gedung = mulai bekerja). |
| Titik status | Menandai keadaan nyata saja, tanpa kilau atau denyut. |

## Motif identitas

Bingkai biru tua PT SLRT (rel + pita) dengan kartu putih yang menumpang di tepinya, dan penulisan orang selalu **NIK · Nama** dengan nama 中文 di sampingnya.

## Gerak

| Gerak | Tujuan |
|---|---|
| Kartu naik bergantian saat pindah tab | Menunjukkan isi baru sudah dimuat dan urutan membacanya. |
| Geser kiri/kanan saat ganti tanggal | Arah waktu: maju atau mundur. |
| Angka hadir bertambah | Menarik mata ke angka yang berubah setelah ganti tanggal. |
| Pil tab dan pil tanggal bergeser | Menunjukkan pilihan pindah ke mana. |

Semua gerak berhenti bila perangkat meminta gerak dikurangi (`prefers-reduced-motion`).

## Aksesibilitas

- Semua teks minimal 4,5:1 (diuji otomatis di semua layar, bahasa ID dan ID + 中文).
- Isian bar dan titik legenda minimal 3:1 terhadap putih.
- Semua baris dan sel kalender yang bisa diketuk juga bisa dipakai dengan Tab, Enter, dan Spasi; fokus selalu terlihat.
- Zoom tidak dikunci. Di iPhone, huruf kolom isian 16px agar layar tidak zoom sendiri.

## Mengubah tampilan

Sumber ada di `src/`. Ubah file di sana, lalu jalankan `python3 src/build.py` untuk membuat `index.html`. Tidak ada tambalan saat build.
