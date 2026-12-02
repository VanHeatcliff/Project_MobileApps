# Laporan Desain #01: Masuk (Sign In) dan Home / Kanvas Taman

- Tanggal: 28/11/2026
- File desain: dikirim lewat chat (belum disimpan di `docs/designs/`)
- Status build: `assembleDebug` berhasil

## Halaman / komponen yang dibuat
| Halaman / Komponen | File | Keterangan |
|---|---|---|
| 01 Masuk (Sign In) | `ui/screens/signin/SignInScreen.kt`, `SignInViewModel.kt` | Logo, judul, field email dan kata sandi (tombol Tampilkan/Sembunyikan), Lupa kata sandi, tombol Masuk, tautan Buat akun. Validasi format email dan kata sandi wajib diisi. |
| 02 Home / Kanvas Taman | `ui/screens/home/HomeScreen.kt`, `HomeViewModel.kt`, `HomeOptions.kt` | Top bar, kartu Kuota Harian AI, Deskripsi Taman (maksimal 300 karakter dengan penghitung), chip Pilih gaya, kisi Pilih palet warna 2×2, tombol Buat Desain Taman. |
| Tombol utama | `ui/components/PrimaryButton.kt` | Tombol hijau lebar penuh, dipakai di kedua halaman. |
| Placeholder logo | `ui/components/LogoPlaceholder.kt` | Kotak bersilang "[Logo X]", diganti saat logo asli tersedia. |
| Bottom navigation | `ui/components/AppBottomBar.kt` | Kanvas, Tanaman, Jadwal, Jurnal. |
| Tema | `ui/theme/Color.kt`, `Type.kt`, `Theme.kt` | Warna diambil dari desain. Hanya tema terang. |

## Responsif (tidak fixed)
- Lebar elemen memakai `fillMaxWidth` dan `weight`, bukan lebar tetap. Kartu palet berbagi lebar 50:50 dan tinggi kartu dalam satu baris disamakan.
- Kedua halaman bisa di-scroll, sehingga muat di layar pendek dan tetap terlihat saat keyboard terbuka (`imePadding`).
- Di tablet atau landscape, lebar konten dibatasi (Sign In 480dp, Home 640dp) dan diletakkan di tengah.
- Ukuran logo Sign In menyesuaikan lebar layar (18% lebar, 56–96dp).
- Chip gaya bisa di-scroll horizontal, jadi jumlah gaya tidak dibatasi oleh lebar layar.
- Teks memakai `sp`, jadi mengikuti pengaturan ukuran font di HP.
- Tampilan edge-to-edge dengan padding status bar dan navigation bar.
- Preview Compose tersedia untuk 3 ukuran: HP kecil 320dp, HP besar 412dp, tablet 800dp.

## Navigasi
- Route baru: `sign_in` (halaman awal) dan `home`.
- Tombol Masuk yang valid membuka `home` dan menghapus `sign_in` dari back stack.

## Integrasi ML Kit / LLM
- Belum ada. `HomeViewModel.onGenerateClick()` masih kosong (TODO) dan nanti mengirim deskripsi, gaya, dan palet ke LLM.
- Tombol Buat Desain Taman aktif hanya jika deskripsi terisi dan kuota lebih dari 0.

## Asumsi
- Catatan wireframe tidak ditampilkan di aplikasi: label `[Input ML teks bebas]`, `[Pilih 1]`, `[Kisi Wireframe 2×2]`, dan kotak "SPESIFIKASI ALUR #02".
- Default terpilih: gaya Modern dan palet Nuansa Hutan, sesuai desain. Keduanya opsional dan bisa dibatalkan dengan mengetuk lagi.
- Kuota 3/3 masih data contoh sampai ada backend.
- Deskripsi "Hijau Lumut & Daun Muda" untuk Nuansa Hutan saya buat sendiri, karena desain hanya menampilkan "Preset Aktif" saat palet itu dipilih.
- Gaya kelima "Tropis" ditambahkan karena di desain ada chip yang terpotong di kanan.
- Font: Poppins (dikonfirmasi client). File Regular, Medium, SemiBold, dan Bold disertakan di `res/font`, lisensi di `docs/licenses/Poppins-OFL.txt`.
- Login belum terhubung ke server. Email dan kata sandi yang formatnya valid langsung masuk.

## Belum dikerjakan / pertanyaan untuk client
- Halaman Lupa kata sandi, Buat akun, Pengaturan, Profil, Tanaman, Jadwal, dan Jurnal (menunggu desain). Tombol-tombolnya sudah ada tetapi belum membuka apa pun.
- Apakah catatan wireframe (label dalam kurung dan kotak spesifikasi) memang tidak perlu ditampilkan?
- Penyedia LLM yang dipakai.
