# Laporan Desain #02 & #03: Welcome Screen, Garden Preferences & Flow Aplikasi

- Tanggal: 02/12/2026
- Referensi Figma:
  - [Welcome Screen (`node-id=47-4062`)](https://www.figma.com/design/1Ms7MuRiRrYN6jg6wgnCMH/Wireframe-MobileProg?node-id=47-4062&t=SFbk9zUVewuKgivl-4)
  - [Garden Preferences (`node-id=47-4372`)](https://www.figma.com/design/1Ms7MuRiRrYN6jg6wgnCMH/Wireframe-MobileProg?node-id=47-4372&t=SFbk9zUVewuKgivl-4)
  - [AI Garden Designer (`node-id=47-4717`)](https://www.figma.com/design/1Ms7MuRiRrYN6jg6wgnCMH/Wireframe-MobileProg?node-id=47-4717&t=SFbk9zUVewuKgivl-4)
  - [Garden Design Results (`node-id=47-4232`)](https://www.figma.com/design/1Ms7MuRiRrYN6jg6wgnCMH/Wireframe-MobileProg?node-id=47-4232&t=SFbk9zUVewuKgivl-4)
  - [Plant Recommendations (`node-id=47-4571`)](https://www.figma.com/design/1Ms7MuRiRrYN6jg6wgnCMH/Wireframe-MobileProg?node-id=47-4571&t=SFbk9zUVewuKgivl-4)
  - [Partner Recommendations (`node-id=47-4088`)](https://www.figma.com/design/1Ms7MuRiRrYN6jg6wgnCMH/Wireframe-MobileProg?node-id=47-4088&t=SFbk9zUVewuKgivl-4)
- Aset desain: `welcome_hero.png`, `rindawn_logo.png`, `ic_arrow_forward.xml`, `pref_intro_plant.png`, `pref_atmo_tropical.png`, `pref_atmo_minimalist.png`, `pref_atmo_elegant.png`, `pref_atmo_natural.png`, `design_result_hero.png`, `design_plant_maple.png`, `design_plant_hydrangea.png`, `design_plant_fern.png`, `partner_verdant.png`, `partner_cedar.png`, `partner_moss_meadow.png`, `partner_willamette.png`

---

## 1. Catatan Perubahan Front End

### A. Welcome Screen (`node-id=47-4062`)
| Komponen / Area | File | Perubahan yang Dilakukan |
|---|---|---|
| Welcome Screen | `ui/screens/welcome/WelcomeScreen.kt` | Membuat `WelcomeRoute` dan `WelcomeScreen`: header logo **Rindawn**, judul `"Start to make your dream garden!"` (`#E7ECB7`), subjudul (`#F0F2DF`), gambar hero taman (`welcome_hero.png`, top radius `26dp`), serta bottom sheet cream (`#F6F6EF`, top radius `30dp`) dengan tombol `"Start Now"` + ikon panah dan footer `"Let’s grow something beautiful."`. |
| Aset Welcome | `res/drawable-nodpi/` & `res/drawable/` | `rindawn_logo.png`, `welcome_hero.png`, dan VectorDrawable `ic_arrow_forward.xml`. |

### B. Garden Preferences (`node-id=47-4372`)
| Komponen / Area | File | Perubahan yang Dilakukan |
|---|---|---|
| Garden Preferences Screen & VM | `ui/screens/preferences/GardenPreferencesScreen.kt`, `GardenPreferencesViewModel.kt` | Membuat halaman **Garden Profile (Optional)** `"Shape your sanctuary"` dengan 5 bagian interaktif bernomor (`01`–`05`): **01 Garden location** (`Indoor`, `Outdoor`), **02 Garden size** (`Small`, `Medium`, `Large`, serta tombol `I have my own size` yang membuka input teks dimensi custom), **03 Sunlight** (`Full Sun`, `Partial Shade`, `Full Shade`), **04 Garden atmosphere** (kisi 2×2 foto: `Tropical`, `Minimalist`, `Elegant`, `Natural`), dan **05 Maintenance preference** (`Low`, `Medium`, `High` dengan indikator tetes air), plus tombol pill `"Continue"` dan `"Skip optional questions"`. |
| Aset Preferences | `res/drawable-nodpi/` | `pref_intro_plant.png` (dekorasi lingkaran kanan atas header) serta 4 foto atmosfer taman (`pref_atmo_tropical.png`, `pref_atmo_minimalist.png`, `pref_atmo_elegant.png`, `pref_atmo_natural.png`). |

### C. AI Garden Designer (`node-id=47-4717`)
| Komponen / Area | File | Perubahan yang Dilakukan |
|---|---|---|
| AI Garden Designer Screen & VM | `ui/screens/home/HomeScreen.kt`, `HomeViewModel.kt`, `HomeOptions.kt` | Mengubah tampilan wireframe `HomeScreen` menjadi **AI Garden Designer** sesuai Figma: header hijau `#507B57` (sudut kanan bawah `44dp`) dengan badge **`12 AI Tokens left`** dan judul `"Tell us about the garden you’ve been dreaming of."`, bubble sapaan **Rindawn Botanist** (`#E9EDDF`), 5 chip mood `"Start with a mood"` (`Minimalist Garden`, `Tropical Garden`, `Japanese Garden`, `Cottage Garden`, `Modern Garden`) dengan perilaku *Tap to fill*, serta composer input narasi di bagian bawah dengan tombol upload foto dan tombol kirim. |

### D. Garden Design Results (`node-id=47-4232`)
| Komponen / Area | File | Perubahan yang Dilakukan |
|---|---|---|
| Garden Results Screen & VM | `ui/screens/results/GardenResultsScreen.kt`, `GardenResultsViewModel.kt` | Membuat halaman hasil desain taman: kartu hero hijau (`#507B57`, bottom-end `44dp`) dengan gambar taman + gradien, badge `"AI Curated Design"`, judul & deskripsi desain, 3 pill atribut (`Japanese Zen`, `Part Shade`, `Low Maintenance`), tombol `"Save to My Garden"`, `"Regenerate Design"`, `"View Plant Details"`, serta daftar **Included Plants** (`01 Japanese Maple`, `02 White Hydrangea`, `03 Autumn Fern`) lengkap dengan kebutuhan cahaya & air. |
| Bottom Navigation Bar | `ui/components/AppBottomBar.kt` | Memperbarui bottom navigation bar agar sesuai desain Figma (`Designer`, `Plants`, `Results`, `Partners`). |
| Aset Results | `res/drawable-nodpi/` | `design_result_hero.png`, `design_plant_maple.png`, `design_plant_hydrangea.png`, `design_plant_fern.png`. |

### E. Plant Recommendations (`node-id=47-4571`)
| Komponen / Area | File | Perubahan yang Dilakukan |
|---|---|---|
| Plant Recommendations Screen & VM | `ui/screens/plants/PlantRecommendationsScreen.kt`, `PlantRecommendationsViewModel.kt` | Membuat halaman **Curated for Your Garden** (`AI BOTANICAL MATCH`): header hijau (`#507B57`, bottom-end `44dp`), 4 tab filter kategori (`All 16`, `Trees 4`, `Shrubs 6`, `Groundcover 6`), kartu tanaman hijau dengan `% MATCH`, tombol `+`/`✓` untuk menambah tanaman ke taman, pill kondisi (cahaya, air, tingkat perawatan), tombol `"Generate My Garden"`, dan `AppBottomBar` dengan tab **Plants** aktif. |

### F. Partner Recommendations (`node-id=47-4088`)
| Komponen / Area | File | Perubahan yang Dilakukan |
|---|---|---|
| Partner Recommendations Screen & VM | `ui/screens/partners/PartnerRecommendationsScreen.kt`, `PartnerRecommendationsViewModel.kt` | Membuat halaman **Partner Recommendations** (`Ready to bring your garden to life?`): header hijau (`#507B57`, bottom-end `44dp`) dengan badge `"4 vetted partners nearby"` dan tombol `"Skip for now"`, bagian **01 Garden Contractors** (`Verdant Landscapes Studio`, `Cedar & Stone Design` dengan foto, rating bintang, lokasi, deskripsi, tombol `View Profile` & `Contact`), bagian **02 Plant Suppliers** (`Moss & Meadow Nursery`, `Willamette Native Flora` dengan badge stok, rating, dan tombol `View Profile` & `Contact`), serta `AppBottomBar` dengan tab **Partners** aktif. |
| Aset Partners | `res/drawable-nodpi/` | `partner_verdant.png`, `partner_cedar.png`, `partner_moss_meadow.png`, `partner_willamette.png`. |

### G. Floating Pill Bottom Navbar & Profile Screen
| Komponen / Area | File | Perubahan yang Dilakukan |
|---|---|---|
| Floating Bottom Navbar | `ui/components/AppBottomBar.kt` | Mengubah bottom bar menjadi floating pill gelap (`#1E2920`, sudut membulat `26dp`, shadow `10dp`) dengan tombol lingkaran menonjol di tengah untuk **Designer** (`#507B57` / `#E7ECB7` saat aktif). Urutan 5 tab dari kiri ke kanan: **Plants**, **History** (sebelumnya *Results*), **Designer** (tengah), **Partners**, **Profile**. |
| Profile Screen & VM | `ui/screens/profile/ProfileScreen.kt`, `ProfileViewModel.kt` | Membuat halaman **Profile** bertema Rindawn (header `#507B57`, avatar, ringkasan stat `Saved Designs / My Plants / AI Tokens`, kartu edit `Garden Preferences`, menu `Design History`, toggle `Care Reminders`, `Help & Support`, dan tombol `Sign Out`). |
| Alur Tab Designer | `ui/navigation/AppNavGraph.kt`, `GardenPreferencesScreen.kt`, `HomeScreen.kt` | Mengetuk tombol **Designer** di tengah navbar membuka `Routes.GARDEN_PREFERENCES` terlebih dahulu, lalu tombol **Continue** / **Skip optional questions** melanjutkan ke `Routes.HOME` (AI Garden Designer). Di `HomeScreen`, navbar otomatis disembunyikan saat keyboard muncul agar form input tetap nyaman. |

### H. Tema, String & Navigasi
| Komponen / Area | File | Perubahan yang Dilakukan |
|---|---|---|
| Warna Tema | `ui/theme/Color.kt` | Menambahkan palet warna Rindawn (`RindawnGreen`, `RindawnCream`, `RindawnInk`, `RindawnInkSecondary`, `RindawnSageLight`, `RindawnCardUnselected`, `RindawnCustomSizeBg`, dll.). |
| String Resources | `res/values/strings.xml` | Memperbarui `app_name` menjadi `Rindawn` dan menambahkan seluruh teks Welcome Screen & Garden Preferences. |
| Navigasi Utama | `ui/navigation/AppNavGraph.kt` | Menambahkan `Routes.WELCOME` (sebagai `startDestination`) dan `Routes.GARDEN_PREFERENCES`. |

---

## 2. Alur Aplikasi (App / Screen Flow)

```mermaid
flowchart LR
    W["00 Welcome Screen<br/>(Routes.WELCOME)"] -->|"Tap 'Start Now'"| S["01 Sign In<br/>(Routes.SIGN_IN)"]
    S <-->|"Create account / Sign In"| RG["01A Register<br/>(Routes.REGISTER)"]
    S -->|"Login / Google valid"| P["01B Garden Preferences<br/>(Routes.GARDEN_PREFERENCES)"]
    RG -->|"Register / Google valid"| P
    P -->|"Tap 'Continue' /<br/>'Skip optional questions'<br/>(popUpTo WELCOME inclusive)"| H["02 AI Garden Designer<br/>(Routes.HOME)"]
    H -->|"Tap 'Send garden note'<br/>(ML Kit -> Key Points)"| R["03 Garden Design Results<br/>(Routes.GARDEN_RESULTS)"]
    R -->|"Regenerate / Tab Designer"| H
    R -->|"View Plant Details / Tab Plants"| PL["04 Plant Recommendations<br/>(Routes.PLANT_RECOMMENDATIONS)"]
    PL -->|"Generate My Garden / Tab Results"| R
    R -->|"Tab Partners"| PT["05 Partner Recommendations<br/>(Routes.PARTNER_RECOMMENDATIONS)"]
    PT -->|"Tab Designer / Skip for now"| H
    S -.->|"Lupa kata sandi (TODO)"| FP["Forgot Password<br/>(Menunggu desain)"]
    S -.->|"Buat akun (TODO)"| REG["Register / Sign Up<br/>(Menunggu desain)"]
```

### Penjelasan Alur Saat Ini
1. **Welcome Screen (`Routes.WELCOME`)** — Halaman pembuka saat aplikasi dijalankan. Menekan **Start Now** mengarah ke halaman Sign In.
2. **Sign In (`Routes.SIGN_IN`)** — Pengguna masuk dengan email dan kata sandi (saat ini validasi lokal). Setelah berhasil, aplikasi mengarahkan ke **Garden Preferences**.
3. **Garden Preferences (`Routes.GARDEN_PREFERENCES`)** — Pengguna dapat mengisi 5 preferensi profil taman (semuanya opsional, bisa di-unselect dengan tap ulang) lalu menekan **Continue**, atau langsung menekan **Skip optional questions**. Keduanya menuju **Home / Kanvas Taman** dan membersihkan back stack hingga `Routes.WELCOME`.
4. **Home / AI Garden Designer (`Routes.HOME`)** — Halaman utama untuk menulis narasi taman impian (atau tap mood untuk mengisi cepat) dan mengunggah foto. Nantinya narasi user akan diproses oleh **ML Kit** menjadi beberapa poin penting sebagai panduan memilih tanaman yang paling cocok untuk tamannya sebelum dikirim ke Back End / LLM.
