# Laporan #03: Rancangan Back End (Ktor), Database (PostgreSQL), Lokasi Dataset & Gemini API

- **Aplikasi:** Rindawn (Garden Planner Mobile App)
- **Tanggal:** 03/12/2026
- **Stack Back End:** Kotlin + Ktor 2.3 + Exposed ORM + Flyway + PostgreSQL 16
- **Stack Front End:** Android (Kotlin + Jetpack Compose + Hilt + Retrofit + Coil + On-Device TFLite)
- **Image Generation:** Cloudflare Workers AI (`@cf/black-forest-labs/flux-1-schnell`) / Hugging Face Inference (gratis, tanpa kartu kredit, dipanggil dari sisi Back End)

---

## 1. Arsitektur End-to-End Sesuai Alur Aplikasi

```mermaid
flowchart TB
    subgraph Android["Front End (Android - Kotlin Compose)"]
        W["00 Welcome"] --> Auth["01 Sign In / Register"]
        Auth --> Pref["01B Garden Preferences"]
        Pref --> Home["02 AI Garden Designer<br/>(Narasi + Mood + Foto)"]
        Home --> NLP["On-Device NLP<br/>NarrativeKeyPointExtractor<br/>(TFLite / Fallback Rules)"]
        NLP --> Repo["RindawnRepository + Retrofit"]
        Repo --> Res["03 Garden Results<br/>(Hero Image Gemini + Plants)"]
        Res <--> Plants["04 Plant Recommendations<br/>(% MATCH + Filter + Pilih '+')"]
        Res --> Partners["05 Partner Recommendations<br/>(Kontraktor & Toko Tanaman)"]
    end

    subgraph Backend["Back End (Kotlin Ktor - folder backend/)"]
        API["REST API /api/v1/*<br/>JWT Auth + Quota"]
        Rec["PlantRecommender &<br/>PartnerRecommender<br/>(Content-Based Scoring)"]
        Gem["GeminiImageClient"]
        Seed["DatasetSeeder<br/>(CSV -> Upsert DB)"]
        Static["Static Files<br/>/static/generated & /static/dataset"]
    end

    subgraph Data["Data & Layanan Eksternal"]
        PG[("PostgreSQL 16<br/>(Flyway V1__init_schema.sql)")]
        CSV["3 Dataset CSV<br/>backend/datasets/"]
        GeminiAPI["Google Gemini API<br/>(GEMINI_API_KEY)"]
    end

    Repo <-->|"HTTPS / JSON + Bearer JWT"| API
    API --> Rec
    API --> Gem
    Gem <-->|"x-goog-api-key"| GeminiAPI
    Rec <--> PG
    API <--> PG
    CSV -->|"gradlew seed / start"| Seed --> PG
    Gem -->|"Simpan PNG/JPG"| Static
    Static -.->|"Coil AsyncImage"| Res
```

---

## 2. Tempat Menaruh API Token Generate Foto (Cloudflare Workers AI / Hugging Face — GRATIS)

Demi keamanan (agar token tidak bocor di dalam file APK Android dan agar kuota harian 12 token/user dapat dikontrol oleh server), **API Token generate foto diletakkan di Back End (`backend/.env`), BUKAN di aplikasi Android**.

Karena Gemini API *image generation* mewajibkan Billing berbayar (`free_tier limit: 0`), Back End Rindawn menggunakan antarmuka pluggable [ImageGenerator.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/image/ImageGenerator.kt) yang mendukung **2 layanan gratis tanpa kartu kredit**:

### Opsi 1 (Disarankan): Cloudflare Workers AI — Gratis 10.000 Neurons/Hari
1. Daftar gratis di [dash.cloudflare.com](https://dash.cloudflare.com/) (tanpa kartu kredit).
2. Buka menu **AI -> Workers AI** -> salin **Account ID** (32 karakter hex) lalu klik **Create a Workers AI API Token** (atau **My Profile -> API Tokens -> Create Token -> template Workers AI**).
3. Isi di [backend/.env](file:///d:/project/Project_MobileApps/backend/.env):
```env
IMAGE_PROVIDER=cloudflare
CF_ACCOUNT_ID=<account-id-cloudflare-kamu>
CF_API_TOKEN=<api-token-workers-ai-kamu>
CF_IMAGE_MODEL=@cf/black-forest-labs/flux-1-schnell
CF_IMAGE_STEPS=4
```

### Opsi 2 (Alternatif): Hugging Face Inference API — Gratis
1. Daftar gratis di [huggingface.co](https://huggingface.co/) -> masuk ke **Settings -> Access Tokens** -> buat token baru (centang *Make calls to Inference Providers*).
2. Isi di [backend/.env](file:///d:/project/Project_MobileApps/backend/.env):
```env
IMAGE_PROVIDER=huggingface
HF_API_TOKEN=hf_xxxxxxxxxxxxxxxxxxxxxxxxx
HF_IMAGE_MODEL=black-forest-labs/FLUX.1-schnell
HF_BASE_URL=https://router.huggingface.co/hf-inference/models
```

### Cara Kerjanya di Kode:
- Dibaca oleh [AppConfig.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/config/AppConfig.kt) dan dipilih otomatis di [Application.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/Application.kt) sesuai `IMAGE_PROVIDER`.
- Dipanggil oleh [CloudflareImageClient.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/image/CloudflareImageClient.kt) atau [HuggingFaceImageClient.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/image/HuggingFaceImageClient.kt).
- Foto hasil generate disimpan ke `backend/storage/generated/<designId>.jpg/.png` dan dikirim ke Android melalui field `heroImageUrl` (`http://127.0.0.1:8080/static/generated/...`).
- **Catatan:** Jika token belum diisi saat pengujian awal, server tetap berjalan normal (`imageStatus = "skipped"`), dan Android menampilkan gambar fallback lokal.

---

## 3. Tempat Menaruh 3 Dataset (Menyusul)

Seluruh dataset diletakkan di dalam folder **`backend/datasets/`** dalam format **CSV (UTF-8, pemisah koma `,`)**. Untuk kolom yang berisi lebih dari satu nilai (array), gunakan pemisah pipa **`|`** (contoh: `tropical|minimalist|modern`).

```text
backend/datasets/
├── plants/
│   ├── plants.csv                 <-- [Dataset 1] Tumbuhan
│   └── images/                    <-- Foto tanaman (opsional jika image_url pakai nama file)
├── nurseries/
│   ├── nurseries.csv              <-- [Dataset 2] Toko tanaman hias
│   ├── nursery_inventory.csv      <-- [Relasi Opsional] Stok tanaman per toko
│   └── images/                    <-- Foto toko tanaman
└── contractors/
    ├── contractors.csv            <-- [Dataset 3] Kontraktor taman
    └── images/                    <-- Foto/portofolio kontraktor
```

> [!TIP]
> File CSV contoh (berisi data starter Indonesia dengan harga Rupiah) sudah tersedia di ketiga folder tersebut. Saat dataset asli Anda siap, cukup **timpa/tambahkan baris** pada file CSV yang bersangkutan lalu jalankan ulang server (atau jalankan `gradlew seed`). Proses import bersifat **upsert** (aman dijalankan berkali-kali tanpa duplikasi).

### Dataset 1: Tumbuhan (`backend/datasets/plants/plants.csv`)
Digunakan oleh [PlantRecommender.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/recommendation/PlantRecommender.kt) untuk menghitung **`% MATCH`** tanaman terhadap profil taman + key points narasi user.

| Kolom | Wajib | Format / Nilai yang Valid | Contoh |
|---|---|---|---|
| `id` | Ya | Slug unik huruf kecil + underscore | `monstera_deliciosa` |
| `name` | Ya | Nama tampilan (Inggris/umum) | `Monstera Deliciosa` |
| `local_name` | Tidak | Nama lokal Indonesia | `Janda Bolong Besar` |
| `scientific_name` | Tidak | Nama ilmiah (dipakai di prompt Gemini) | `Monstera deliciosa` |
| `category` | Ya | `trees` \| `shrubs` \| `groundcover` | `shrubs` |
| `description` | Tidak | Deskripsi singkat 1–2 kalimat | `Iconic split-leaf tropical foliage...` |
| `light_levels` | Ya | Pisahkan dengan `\|`: `full_sun`, `partial_shade`, `full_shade` | `partial_shade\|full_shade` |
| `water_need` | Ya | `low` \| `moderate` \| `high` | `moderate` |
| `maintenance` | Ya | `low` \| `medium` \| `high` | `low` |
| `placement` | Ya | `indoor` \| `outdoor` \| `both` | `both` |
| `styles` | Ya | Pisahkan dengan `\|`: `tropical`, `minimalist`, `japanese`, `cottage`, `modern`, `elegant`, `natural` | `tropical\|modern\|minimalist` |
| `traits` | Tidak | Kata kunci sifat tanaman, pisahkan `\|` | `broad_leaf\|air_purifying\|foliage` |
| `suitable_sizes` | Tidak | `small`, `medium`, `large` (pisahkan `\|`) | `small\|medium\|large` |
| `mature_height_cm` | Tidak | Angka bulat (cm) | `180` |
| `pet_safe` | Tidak | `true` \| `false` | `false` |
| `price_min_idr`, `price_max_idr` | Tidak | Angka bulat (Rupiah) | `75000`, `250000` |
| `light_label`, `water_label`, `care_label` | Tidak | Teks pill UI (jika kosong otomatis di-generate) | `Part Shade`, `Moderate`, `Easy` |
| `image_url` | Tidak | URL penuh (`https://...`) **atau** nama file di `plants/images/` (mis. `monstera.jpg`) | `monstera.jpg` |
| `is_active` | Tidak | `true` \| `false` (default `true`) | `true` |

### Dataset 2: Toko Tanaman Hias (`backend/datasets/nurseries/nurseries.csv`)
Digunakan oleh [PartnerRecommender.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/recommendation/PartnerRecommender.kt) untuk menampilkan **02 Plant Suppliers**.

| Kolom | Wajib | Format / Nilai yang Valid | Contoh |
|---|---|---|---|
| `id` | Ya | Slug unik | `kebun_tropis_bogor` |
| `name` | Ya | Nama toko / nursery | `Kebun Tropis Bogor Nursery` |
| `description` | Tidak | Deskripsi singkat toko | `Sentra tanaman hias tropis...` |
| `city` | Ya | Kota/Kabupaten (untuk pencocokan lokasi) | `Bogor` |
| `province` | Tidak | Provinsi | `Jawa Barat` |
| `address` | Tidak | Alamat lengkap | `Jl. Raya Pajajaran No. 88 Bogor` |
| `latitude`, `longitude` | Tidak | Desimal (untuk hitung jarak km) | `-6.5971`, `106.8060` |
| `phone`, `whatsapp` | Tidak | `whatsapp`: format `628...` tanpa `+`/spasi (untuk deep link tombol **Contact**) | `6281234567801` |
| `email`, `instagram`, `website` | Tidak | Kontak pendukung | `halo@kebuntropis.id` |
| `specialties` | Tidak | Pisahkan `\|` | `tropical\|indoor\|ferns\|palms` |
| `styles` | Tidak | Pisahkan `\|` (sama dengan `plants.styles`) | `tropical\|natural\|modern` |
| `species_count` | Tidak | Jumlah jenis tanaman (badge stok) | `180` |
| `rating`, `review_count` | Tidak | `0.0`–`5.0` dan jumlah ulasan | `4.9`, `124` |
| `opening_hours` | Tidak | Jam operasional | `08:00 - 17:00 WIB` |
| `image_url` | Tidak | URL penuh atau nama file di `nurseries/images/` | `kebun_tropis.jpg` |
| `is_active` | Tidak | `true` \| `false` | `true` |

**File Relasi Opsional (`backend/datasets/nurseries/nursery_inventory.csv`):**
Menghubungkan toko dengan daftar tanaman yang mereka jual agar rekomendasi toko memprioritaskan nursery yang **benar-benar memiliki stok tanaman dari desain user**:
- Kolom: `nursery_id`, `plant_id`, `price_idr`, `stock_status` (`in_stock` | `low_stock` | `preorder` | `out_of_stock`).

### Dataset 3: Kontraktor Taman (`backend/datasets/contractors/contractors.csv`)
Digunakan untuk menampilkan **01 Garden Contractors**.

| Kolom | Wajib | Format / Nilai yang Valid | Contoh |
|---|---|---|---|
| `id`, `name`, `description` | `id`, `name` Wajib | Identitas kontraktor | `teduh_landscape`, `Teduh Landscape Studio` |
| `city`, `province`, `address`, `latitude`, `longitude` | `city` Wajib | Lokasi & koordinat jarak | `Jakarta Selatan`, `DKI Jakarta`, `-6.2607`, `106.8132` |
| `phone`, `whatsapp`, `email`, `instagram`, `website` | Tidak | Kontak (`whatsapp` format `628...`) | `628119000101` |
| `services` | Tidak | Pisahkan `\|`: `design`, `installation`, `maintenance`, `hardscape`, `irrigation`, `vertical_garden` | `design\|installation\|hardscape` |
| `styles` | Tidak | Pisahkan `\|` (sama dengan `plants.styles`) | `tropical\|minimalist\|modern` |
| `min_budget_idr`, `max_budget_idr` | Tidak | Angka bulat (Rupiah) | `15000000`, `150000000` |
| `years_experience`, `project_count` | Tidak | Angka bulat | `8`, `92` |
| `rating`, `review_count` | Tidak | `0.0`–`5.0` dan jumlah ulasan | `4.9`, `54` |
| `image_url`, `portfolio_urls` | Tidak | URL atau nama file di `contractors/images/` (`portfolio_urls` pisah `\|`) | `teduh.jpg` |
| `is_active` | Tidak | `true` \| `false` | `true` |

---

## 4. Tempat Menaruh Model ML NLP On-Device (TensorFlow Lite)

Sesuai pilihan arsitektur, model NLP yang dilatih di Python/Google Colab diekspor ke **TensorFlow Lite (`.tflite`)** dan dijalankan langsung di Android untuk mengekstrak `extractedKeyPoints` dari narasi bebas user.

1. **Letakkan file model hasil training di folder:**
   ```text
   app/src/main/assets/ml/
   ├── garden_nlp.tflite    <-- Model TFLite hasil ekspor Python/Colab
   ├── vocab.txt            <-- Kosakata tokenizer (jika pakai WordPiece/Tokenizer)
   └── labels.json          <-- Mapping indeks output -> label (location, sunlight, style, maintenance, size, traits)
   ```
2. **Aktifkan dependensi TFLite** di `app/build.gradle.kts`:
   ```kotlin
   implementation("org.tensorflow:tensorflow-lite:2.16.1")
   ```
3. **Isi fungsi `runTfliteModel()`** di [NarrativeKeyPointExtractor.kt](file:///d:/project/Project_MobileApps/app/src/main/java/com/example/mobileapp/data/mlkit/NarrativeKeyPointExtractor.kt).
   - Selama file `garden_nlp.tflite` belum diletakkan, kelas ini **otomatis menggunakan fallback rule-based (Indonesia & Inggris)** sehingga seluruh alur aplikasi sudah bisa dijalankan end-to-end hari ini.

---

## 5. Skema Database PostgreSQL (Supabase Rindawn)

Back End Ktor terhubung 100% langsung ke database **Supabase Rindawn** yang sudah berisi seluruh dataset master (175 tanaman + foto Supabase Storage, 44 toko tanaman, 889 relasi stok, 19 kontraktor, dan 10 gaya taman).

- **Tabel utama (sudah ada di Supabase, tidak ditimpa oleh Back End):**
  - Master dataset: `tanaman` (175), `penjual` (44), `tanaman_penjual` (889), `kontraktor` (19), `gaya` (10), `dataset_version`
  - Operasional user: `users`, `profil_pengguna` (profil taman JSONB + tier + kuota harian), `desain_tersimpan`, `klik_kontak`, `langganan_simulasi`, `percakapan_ai`, `pesan_ai`
- **Tabel pendukung (dibuat otomatis secara aman lewat `CREATE TABLE IF NOT EXISTS` di [DatabaseFactory.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/db/DatabaseFactory.kt)):**
  - `refresh_tokens` (rotasi refresh token JWT)
  - `user_selected_plants` (pilihan tombol `+` di `PlantRecommendationsScreen`, mereferensi `tanaman.plant_id`)
- Mapping Exposed ORM ada di [Tables.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/db/Tables.kt) dan [CatalogRepository.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/catalog/CatalogRepository.kt).

---

## 6. Daftar Endpoint REST API & Integrasi Front End

| Layar Android | Endpoint Back End | Keterangan |
|---|---|---|
| `SignInScreen` | `POST /api/v1/auth/login`, `POST /api/v1/auth/google` | Autentikasi email/password & Google ID Token, mengembalikan JWT `accessToken` + `refreshToken` |
| `RegisterScreen` | `POST /api/v1/auth/register` | Daftar akun baru (hash BCrypt cost 12) |
| (Token refresh) | `POST /api/v1/auth/refresh`, `POST /api/v1/auth/logout` | Rotasi & pencabutan refresh token |
| `GardenPreferencesScreen` | `GET / PUT /api/v1/users/me/garden-profile` | Simpan 5 preferensi taman opsional (location, size, sunlight, atmosphere, maintenance, city) |
| `HomeScreen` | `GET /api/v1/ai/quota` | Ambil sisa kuota AI harian (default 12 token, reset 00:00 WIB) |
| `HomeScreen` | `POST /api/v1/gardens/generate` | Terima narasi + mood + `extractedKeyPoints` (TFLite) + foto opsional -> hitung tanaman terbaik -> panggil **Gemini API** -> simpan & kembalikan hasil desain |
| `GardenResultsScreen` | `GET /api/v1/gardens/latest`, `POST/DELETE /api/v1/gardens/{id}/save` | Tampilkan desain terbaru (hero image dari Gemini via Coil `AsyncImage`) & tombol Save |
| `PlantRecommendationsScreen` | `GET /api/v1/plants/recommendations?category=...` | Daftar tanaman dengan `% MATCH` & jumlah per kategori |
| `PlantRecommendationsScreen` | `POST/DELETE /api/v1/gardens/current/plants/{plantId}` | Tambah/hapus tanaman pilihan (`+`/`✓`) sebelum klik **Generate My Garden** |
| `PartnerRecommendationsScreen` | `GET /api/v1/partners/recommendations` | Rekomendasi kontraktor & toko tanaman terdekat yang cocok gaya & stoknya |
| `PartnerRecommendationsScreen` | `POST /api/v1/partners/{type}/{id}/contact` | Catat lead di DB & kembalikan deep link WhatsApp (`https://wa.me/...`) |
| `ProfileScreen` | `GET /api/v1/users/me`, `GET /api/v1/users/me/garden-profile`, `GET /api/v1/gardens/saved`, `GET /api/v1/gardens/current/plants`, `GET /api/v1/ai/quota`, `POST /api/v1/auth/logout` | Menampilkan nama, email, foto profil Google, statistik *Saved Designs*, *My Plants*, *AI Tokens Left*, tag preferensi taman, serta tombol Sign Out |
| (Healthcheck) | `GET /health` | Cek status server & apakah `GEMINI_API_KEY` sudah aktif |

---

## 7. Cara Menjalankan Proyek (Local Development)

### A. Menjalankan Database PostgreSQL (Supabase / Lokal / Docker)
- **Cara 1 — Supabase Free Plan (Sedang Dipakai):**
  1. Buka dashboard Supabase -> tombol **Connect** -> pilih **Session pooler** (port `5432`, mendukung IPv4 + Flyway + Exposed ORM).
  2. Isi di `backend/.env`:
     ```env
     DB_URL=jdbc:postgresql://<host-session-pooler>:5432/postgres?sslmode=require
     DB_USER=postgres.<project-ref>
     DB_PASSWORD=<password-database>
     DB_POOL_SIZE=5
     ```
  3. Tidak perlu membuat tabel manual — Flyway otomatis membuat seluruh tabel saat server pertama kali dijalankan.
- **Cara 2 — Docker:** Masuk ke folder `backend/` lalu jalankan `docker compose up -d`.
- **Cara 3 — PostgreSQL Lokal:** Install PostgreSQL 16, buat database `rindawn`, lalu sesuaikan `DB_*` di `backend/.env`.

### B. Konfigurasi & Menjalankan Back End Ktor
1. Salin `backend/.env.example` menjadi `backend/.env`.
2. Isi `JWT_SECRET` (minimal 32 karakter acak), kredensial database, `GOOGLE_CLIENT_ID`, dan `GEMINI_API_KEY`.
3. Jalankan skrip siap pakai dari Terminal Android Studio (root proyek):
   ```cmd
   # Import / perbarui 3 dataset CSV ke database lalu keluar
   backend\start.bat seed

   # Jalankan server Ktor di port 8080 (otomatis migrasi Flyway + seed CSV)
   backend\start.bat
   ```
4. Cek di browser: `http://localhost:8080/health` -> harus tampil `{"status":"ok","geminiEnabled":true}`.

### C. Menghubungkan Aplikasi Android ke Back End (Kompatibel di Semua Wi-Fi)
- Baik **HP Android Fisik (USB / Wireless Debugging)** maupun **Android Emulator** sudah memakai alamat tetap **`http://127.0.0.1:8080/`** (`API_BASE_URL` di [gradle.properties](file:///d:/project/Project_MobileApps/gradle.properties) dan `PUBLIC_BASE_URL=http://127.0.0.1:8080` di `backend/.env`).
- [backend/start.bat](file:///d:/project/Project_MobileApps/backend/start.bat) dan [app/build.gradle.kts](file:///d:/project/Project_MobileApps/app/build.gradle.kts) otomatis menjalankan `adb reverse tcp:8080 tcp:8080` ke semua perangkat yang tersambung setiap kali server dinyalakan atau tombol **Run (`▶`)** ditekan — jadi **tidak perlu mengganti IP lagi** meskipun berpindah-pindah Wi-Fi.
- *(Opsional untuk rilis publik / tanpa kabel & tanpa ADB: cukup deploy `backend/` ke VPS/Railway/Render lalu arahkan `API_BASE_URL` ke domain HTTPS server tersebut.)*

---

## 8. Konfigurasi Login Google (Android Credential Manager + Back End)

Alur **Continue with Google** sudah terpasang penuh di Android ([GoogleSignInHelper.kt](file:///d:/project/Project_MobileApps/app/src/main/java/com/example/mobileapp/core/auth/GoogleSignInHelper.kt), `SignInScreen`, `RegisterScreen`) dan di Back End ([GoogleTokenVerifier.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/auth/GoogleTokenVerifier.kt), `POST /api/v1/auth/google`).

### Langkah Aktivasi di Google Cloud Console:
1. Buka **Google Cloud Console** -> **APIs & Services** -> **OAuth consent screen** (pilih *External*, tambahkan email kamu sebagai *Test user*).
2. Masuk ke **Credentials** -> **+ Create Credentials** -> **OAuth client ID**, lalu buat **2 Client ID**:
   - **Client ID #1 — Tipe `Android`:**
     - Package name: `com.example.mobileapp`
     - SHA-1 certificate fingerprint (debug keystore laptop ini):
       `34:97:D6:55:4B:C8:EB:38:D2:AE:E9:B2:57:D7:3A:CB:48:59:CC:F3`
   - **Client ID #2 — Tipe `Web application`:**
     - Salin **Client ID**-nya (berakhiran `.apps.googleusercontent.com`).
3. **Tempel Web Client ID yang SAMA di 2 tempat:**
   - **Android (`gradle.properties` di root proyek, atau `~/.gradle/gradle.properties`):**
     ```properties
     GOOGLE_WEB_CLIENT_ID=1234567890-xxxx.apps.googleusercontent.com
     ```
   - **Back End (`backend/.env`):**
     ```env
     GOOGLE_CLIENT_ID=1234567890-xxxx.apps.googleusercontent.com
     ```
4. Rebuild aplikasi Android dan restart server Back End. Pastikan Emulator/HP sudah login ke akun Google dan memakai image **Google Play / Google APIs**.

---

## 9. Catatan Generate Foto AI & Halaman Loading (Handover ke FE)

- **Halaman Loading Sementara:** [GeneratingGardenOverlay.kt](file:///d:/project/Project_MobileApps/app/src/main/java/com/example/mobileapp/ui/components/GeneratingGardenOverlay.kt) otomatis tampil *full-screen* saat `isGenerating == true` di [HomeScreen.kt](file:///d:/project/Project_MobileApps/app/src/main/java/com/example/mobileapp/ui/screens/home/HomeScreen.kt) dan [PlantRecommendationsScreen.kt](file:///d:/project/Project_MobileApps/app/src/main/java/com/example/mobileapp/ui/screens/plants/PlantRecommendationsScreen.kt). Tim Front End cukup mengganti desain visual di dalam composable tersebut tanpa mengubah logika ViewModel/Repository.
- **Upload Foto Taman (`PickVisualMedia`):** Tombol foto di composer `HomeScreen` sudah aktif untuk memilih gambar dari galeri HP (otomatis dikompres ke JPEG maks 1024px dan dikirim sebagai `imageBase64` ke Back End).
- **Timeout Jaringan:** Timeout HTTP di Back End ([Application.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/Application.kt)) dan Android ([NetworkModule.kt](file:///d:/project/Project_MobileApps/app/src/main/java/com/example/mobileapp/core/network/NetworkModule.kt)) disetel **90 detik** untuk mengakomodasi proses render gambar AI.
- **Healthcheck Provider:** Akses `http://localhost:8080/health` untuk mengecek provider aktif: `{"status":"ok","imageProvider":"cloudflare","imageEnabled":true}`.
