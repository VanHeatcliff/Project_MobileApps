# Laporan #03: Rancangan Back End (Ktor), Database (PostgreSQL), Lokasi Dataset & Gemini API

- **Aplikasi:** Rindawn (Garden Planner Mobile App)
- **Tanggal:** 03/12/2026
- **Stack Back End:** Kotlin + Ktor 2.3 + Exposed ORM + Flyway + PostgreSQL 16
- **Stack Front End:** Android (Kotlin + Jetpack Compose + Hilt + Retrofit + Coil + On-Device TFLite)
- **Image Generation:** Google Gemini API (dipanggil dari sisi Back End)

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

## 2. Tempat Menaruh Gemini API Key (WAJIB DIBACA)

Demi keamanan (agar API key tidak bocor di dalam file APK Android dan agar kuota harian 12 token/user dapat dikontrol oleh server), **Gemini API Key diletakkan di Back End, BUKAN di aplikasi Android**.

### Lokasi File:
1. Buka folder `backend/`
2. Salin file [backend/.env.example](file:///d:/project/Project_MobileApps/backend/.env.example) menjadi **`backend/.env`** (file `.env` sudah masuk `.gitignore`, sehingga aman dan tidak akan ikut ter-commit ke Git).
3. Isi variabel berikut di dalam `backend/.env`:

```env
# --- GEMINI API (generate foto desain taman) ---
# Ambil API key di https://aistudio.google.com/apikey lalu tempel di sini.
GEMINI_API_KEY=AIzaSyXXXXXXXXXXXXXXXXXXXXXXXXXXXXXXX
GEMINI_IMAGE_MODEL=gemini-2.5-flash-image
GEMINI_BASE_URL=https://generativelanguage.googleapis.com/v1beta
```

### Cara Kerjanya di Kode:
- Dibaca oleh [AppConfig.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/config/AppConfig.kt) (`AppConfig.GeminiConfig`).
- Dipanggil oleh [GeminiImageClient.kt](file:///d:/project/Project_MobileApps/backend/src/main/kotlin/com/rindawn/backend/gemini/GeminiImageClient.kt) melalui endpoint `POST {GEMINI_BASE_URL}/models/{GEMINI_IMAGE_MODEL}:generateContent` dengan header `x-goog-api-key`.
- Foto hasil generate disimpan ke `backend/storage/generated/<designId>.png` dan dikirim ke Android melalui field `heroImageUrl` (`{PUBLIC_BASE_URL}/static/generated/<designId>.png`).
- **Catatan:** Jika `GEMINI_API_KEY` masih kosong saat pengujian awal, server tetap berjalan normal — desain dan rekomendasi tanaman tetap dihasilkan dengan status `imageStatus = "skipped"`, dan Android menampilkan gambar fallback lokal.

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

## 5. Skema Database PostgreSQL (ERD)

Skema lengkap ditulis dalam migrasi Flyway [V1__init_schema.sql](file:///d:/project/Project_MobileApps/backend/src/main/resources/db/migration/V1__init_schema.sql) dan dijalankan otomatis setiap server start.

```mermaid
erDiagram
    users ||--o{ refresh_tokens : has
    users ||--o| garden_profiles : has
    users ||--o| ai_quotas : has
    users ||--o{ garden_designs : creates
    users ||--o{ user_selected_plants : selects
    users ||--o{ partner_leads : sends

    garden_designs ||--o{ garden_design_plants : includes
    plants ||--o{ garden_design_plants : included_in
    plants ||--o{ user_selected_plants : selected_by

    nurseries ||--o{ nursery_inventory : stocks
    plants ||--o{ nursery_inventory : stocked_at

    garden_designs ||--o{ partner_leads : referenced_in
```

> [!NOTE]
> Jika dataset partner berkembang menjadi ribuan titik, Anda dapat menambahkan ekstensi PostgreSQL **PostGIS** (`CREATE EXTENSION postgis;`) pada migrasi `V2__postgis.sql` untuk indeks spasial `GIST` tanpa mengubah kontrak API.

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
| (Healthcheck) | `GET /health` | Cek status server & apakah `GEMINI_API_KEY` sudah aktif |

---

## 7. Cara Menjalankan Proyek (Local Development)

### A. Menjalankan Database PostgreSQL
- **Cara 1 (Docker):** Masuk ke folder `backend/` lalu jalankan:
  ```powershell
  docker compose up -d
  ```
- **Cara 2 (PostgreSQL lokal tanpa Docker):** Install PostgreSQL 16, lalu buat database `rindawn` dengan user `rindawn` dan password `rindawn` (atau sesuaikan di `backend/.env`).

### B. Konfigurasi & Menjalankan Back End Ktor
1. Salin `backend/.env.example` menjadi `backend/.env`.
2. Isi `JWT_SECRET` (minimal 32 karakter acak) dan `GEMINI_API_KEY`.
3. Jalankan server dari root proyek (menggunakan JDK 21):
   ```powershell
   # Import dataset saja (opsional, karena SEED_ON_START=true otomatis menjalankan ini saat server start)
   cd backend
   gradle seed

   # Jalankan server di port 8080
   gradle run
   ```
4. Cek di browser: `http://localhost:8080/health` -> harus tampil `{"status":"ok","geminiEnabled":true}`.

### C. Menghubungkan Aplikasi Android ke Back End
- **Android Emulator:** Sudah otomatis mengarah ke `http://10.0.2.2:8080/` (`BuildConfig.API_BASE_URL` di [app/build.gradle.kts](file:///d:/project/Project_MobileApps/app/build.gradle.kts)).
- **HP Android Fisik (satu Wi-Fi dengan laptop):**
  1. Cek IP LAN laptop (`ipconfig`), misal `192.168.1.15`.
  2. Ubah `PUBLIC_BASE_URL=http://192.168.1.15:8080` di `backend/.env`.
  3. Tambahkan `API_BASE_URL=http://192.168.1.15:8080/` di `gradle.properties` (root Android) lalu rebuild aplikasi.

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
