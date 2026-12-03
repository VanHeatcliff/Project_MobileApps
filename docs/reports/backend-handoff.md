# Catatan Handover untuk Tim Back End

Dokumen ini merangkum kebutuhan API, struktur data, dan titik integrasi dari sisi aplikasi Android (**Rindawn / Garden Planner**) agar tim Back End dapat langsung merancang dan membangun endpoint tanpa kebingungan.

---

## 1. Status Integrasi Saat Ini di Aplikasi

- Networking layer sudah disiapkan menggunakan **Retrofit + OkHttp + Kotlinx Serialization** (`app/build.gradle.kts`, `core/network/NetworkModule.kt`).
- `BuildConfig.LLM_BASE_URL` saat ini masih placeholder (`https://api.example.com/`).
- `data/remote/api/LlmApiService.kt` masih kosong dan siap diisi interface endpoint setelah kontrak API disepakati.
- Semua data di UI saat ini masih bersifat **lokal / dummy** (`SignInViewModel`, `RegisterViewModel`, `GardenPreferencesViewModel`, `HomeViewModel`, `GardenResultsViewModel`, `PlantRecommendationsViewModel`, `PartnerRecommendationsViewModel`, dan `ProfileViewModel`).

---

## 2. Endpoint yang Dibutuhkan (Prioritas Awal)

### A. Autentikasi (`SignInScreen`)
Saat ini `SignInViewModel.submit()` hanya memvalidasi format email (`^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$`) dan memastikan password tidak kosong.

**Kebutuhan Endpoint:**
1. **`POST /api/v1/auth/login`**
   - **Request Body:**
     ```json
     {
       "email": "user@example.com",
       "password": "string"
     }
     ```
   - **Response Sukses (`200 OK`):**
     ```json
     {
       "accessToken": "jwt-or-bearer-token",
       "refreshToken": "optional-refresh-token",
       "user": {
         "id": "uuid",
         "email": "user@example.com",
         "name": "string"
       }
     }
     ```
   - **Response Gagal (`401 Unauthorized` / `422 Unprocessable Entity`):**
     ```json
     {
       "code": "INVALID_CREDENTIALS",
       "message": "Email atau kata sandi salah."
     }
     ```
2. **`POST /api/v1/auth/register`** (dari `RegisterScreen`)
   - **Request Body:**
     ```json
     {
       "fullName": "Alex Rivera",
       "email": "user@example.com",
       "password": "string"
     }
     ```
   - **Response Sukses (`201 Created` / `200 OK`):** Format sama dengan `/auth/login` (`accessToken`, `refreshToken`, `user`).
3. **`POST /api/v1/auth/google`** (tombol **Continue with Google** di `SignInScreen` & `RegisterScreen`)
   - **Request Body:**
     ```json
     {
       "idToken": "google-oauth-id-token-dari-credential-manager"
     }
     ```
   - **Tugas Back End:** Verifikasi `idToken` ke Google OAuth2 / tokeninfo, buat akun otomatis jika email belum terdaftar, lalu kembalikan `accessToken`, `refreshToken`, dan objek `user`.
4. **Endpoint Pendukung (Menunggu desain UI):**
   - `POST /api/v1/auth/forgot-password` (untuk tombol **Forgot password?**)

---

### B. Garden Profile / Preferences (`GardenPreferencesScreen`)
Halaman opsional setelah Sign In (`Shape your sanctuary`). Semua field bersifat **opsional** (`nullable`) karena pengguna dapat membatalkan pilihan atau menekan **Skip optional questions**.

**Kebutuhan Endpoint:**
- **`PUT /api/v1/users/me/garden-profile`** (Header: `Authorization: Bearer <accessToken>`)
  - **Request Body:**
    ```json
    {
      "location": "indoor",
      "size": "medium",
      "customSizeText": null,
      "sunlight": "full_sun",
      "atmosphere": "minimalist",
      "maintenance": "low"
    }
    ```
  - **Nilai Enum yang Dikirim FE:**
    - `location`: `"indoor"` | `"outdoor"` | `null`
    - `size`: `"small"` | `"medium"` | `"large"` | `"custom"` | `null`
    - `customSizeText`: String bebas (maks 60 karakter) jika `size == "custom"`, selain itu `null`
    - `sunlight`: `"full_sun"` | `"partial_shade"` | `"full_shade"` | `null`
    - `atmosphere`: `"tropical"` | `"minimalist"` | `"elegant"` | `"natural"` | `null`
    - `maintenance`: `"low"` | `"medium"` | `"high"` | `null`
  - **Response (`200 OK`):** Mengembalikan objek profil taman yang tersimpan agar bisa dipakai sebagai konteks tambahan saat generate AI di `HomeScreen`.

---

### C. Kuota Token AI (`HomeScreen` — AI Garden Designer)
Di `HomeViewModel.kt`, aplikasi menampilkan badge **`12 AI Tokens left`** di header. Tombol kirim (`Send garden note`) hanya aktif jika `description.isNotBlank() && quotaRemaining > 0`.

**Kebutuhan Endpoint:**
- **`GET /api/v1/ai/quota`** (Header: `Authorization: Bearer <accessToken>`)
  - **Response (`200 OK`):**
    ```json
    {
      "quotaRemaining": 12,
      "quotaTotal": 12,
      "resetAt": "2026-12-03T00:00:00Z"
    }
    ```

---

### D. Generate Desain Taman & Ekstraksi Narasi ML Kit (`HomeScreen` — AI Garden Designer)
Di halaman **AI Garden Designer**, pengguna menuliskan narasi bebas tentang taman impiannya (atau memilih chip mood `"Start with a mood"` dan/atau mengunggah foto taman).

> **Catatan Penting ML Kit untuk Tim Back End:**
> Pada halaman ini, di sisi aplikasi akan ada **ML Kit** yang dipakai untuk mengubah narasi bebas dari user menjadi **beberapa poin penting terstruktur** (*key points*), yang berfungsi sebagai **panduan ML Kit / sistem rekomendasi dalam memilih tanaman apa yang cocok untuk tamannya**.
> Oleh karena itu, endpoint Back End perlu siap menerima **narasi mentah** sekaligus **poin-poin penting hasil ekstraksi ML Kit** (misalnya kondisi cahaya, ukuran/lokasi, gaya/mood, dan preferensi tanaman/perawatan) agar Back End dapat mencocokkan katalog tanaman & menghasilkan rekomendasi desain yang akurat.

**Input yang dikirim dari Front End:**
- `description`: String wajib, maksimal **300 karakter** (`DESCRIPTION_MAX_LENGTH = 300`).
- `mood`: String **opsional** (`null` jika user tidak memilih chip mood). Nilai saat ini:
  - `"minimalist"` (Minimalist Garden)
  - `"tropical"` (Tropical Garden)
  - `"japanese"` (Japanese Garden)
  - `"cottage"` (Cottage Garden)
  - `"modern"` (Modern Garden)
- `extractedKeyPoints`: Objek/daftar poin penting hasil pemrosesan **ML Kit** dari narasi user (opsional/akan diisi saat modul ML Kit diaktifkan).
- `photoUrl` / `imageBase64` (opsional): Jika user menekan tombol **Upload garden photo**.

**Kebutuhan Endpoint:**
- **`POST /api/v1/gardens/generate`** (Header: `Authorization: Bearer <accessToken>`)
  - **Request Body:**
    ```json
    {
      "description": "A lush tropical garden with broad-leaf ferns, palms, and vibrant foliage for a bright patio.",
      "mood": "tropical",
      "extractedKeyPoints": {
        "environment": "outdoor_patio",
        "sunlight": "bright_indirect",
        "theme": "tropical",
        "plantTraits": ["broad-leaf", "ferns", "palms", "vibrant foliage"]
      }
    }
    ```
  - **Response (`200 OK`) — dipakai langsung oleh `GardenResultsScreen`:**
    ```json
    {
      "designId": "uuid",
      "title": "Serene Courtyard Sanctuary",
      "subtitle": "A tranquil, layered shade garden designed for quiet morning coffee and effortless seasonal beauty.",
      "heroImageUrl": "https://cdn.example.com/gardens/uuid.jpg",
      "tags": {
        "style": "Japanese Zen",
        "light": "Part Shade",
        "maintenance": "Low Maintenance"
      },
      "plants": [
        {
          "order": "01",
          "name": "Japanese Maple",
          "description": "Sculptural focal tree with airy, dappled canopy.",
          "lightLabel": "Part Shade",
          "waterLabel": "Moderate",
          "imageUrl": "https://cdn.example.com/plants/japanese-maple.jpg"
        }
      ],
      "quotaRemaining": 11,
      "quotaTotal": 12
    }
    ```
  - **Endpoint Simpan Desain (`Save to My Garden`):**
    - `POST /api/v1/gardens/{designId}/save` (atau `DELETE` untuk batal simpan) dengan header `Authorization: Bearer <accessToken>`.
  - **Endpoint Riwayat Desain (Tab `History` / `GardenResultsScreen`):**
    - `GET /api/v1/gardens/history` (Header: `Authorization: Bearer <accessToken>`) — mengembalikan daftar desain yang pernah dibuat/disimpan user untuk ditampilkan pada tab **History**.
  - **Response jika kuota habis (`429 Too Many Requests` / `403 Forbidden`):**
    ```json
    {
      "code": "QUOTA_EXCEEDED",
      "message": "Token AI Anda sudah habis."
    }
    ```

---

### E. Rekomendasi Tanaman / Plant Matching (`PlantRecommendationsScreen`)
Halaman **Curated for Your Garden** menampilkan daftar tanaman hasil pencocokan ML Kit & profil taman user, dengan filter kategori (`all`, `trees`, `shrubs`, `groundcover`) dan tombol tambah tanaman ke taman (`+`).

**Kebutuhan Endpoint:**
- **`GET /api/v1/plants/recommendations?category=all`** (Header: `Authorization: Bearer <accessToken>`)
  - **Response (`200 OK`):**
    ```json
    {
      "profileSummary": "Zone 7b dappled shade & loamy soil",
      "counts": { "all": 16, "trees": 4, "shrubs": 6, "groundcover": 6 },
      "plants": [
        {
          "id": "japanese_maple",
          "matchPercent": 98,
          "name": "Japanese Maple",
          "description": "Thrives in dappled morning sun & sheltered...",
          "category": "trees",
          "lightLabel": "Part Shade",
          "waterLabel": "Moderate",
          "careLabel": "Easy",
          "imageUrl": "https://cdn.example.com/plants/japanese-maple.jpg"
        }
      ]
    }
    ```
- **`POST /api/v1/gardens/current/plants/{plantId}`** (dan `DELETE` untuk hapus) — menyimpan/menghapus tanaman yang dipilih user sebelum menekan **Generate My Garden**.

---

### F. Rekomendasi Partner / Kontraktor & Nursery (`PartnerRecommendationsScreen`)
Halaman **Partner Recommendations** menampilkan kontraktor taman dan supplier tanaman lokal yang relevan dengan desain serta lokasi user.

**Kebutuhan Endpoint:**
- **`GET /api/v1/partners/recommendations`** (Query opsional: `location`, `designId`; Header: `Authorization: Bearer <accessToken>`)
  - **Response (`200 OK`):**
    ```json
    {
      "totalPartners": 4,
      "contractors": [
        {
          "id": "verdant",
          "name": "Verdant Landscapes Studio",
          "location": "Portland, OR",
          "description": "Native planting, natural stone pathways, and quiet courtyard sanctuaries.",
          "rating": "4.9",
          "reviewCount": 48,
          "imageUrl": "https://cdn.example.com/partners/verdant.jpg"
        }
      ],
      "suppliers": [
        {
          "id": "moss_meadow",
          "name": "Moss & Meadow Nursery",
          "stockBadge": "140+ species in stock",
          "rating": "4.9",
          "subtitle": "Eugene, OR • Woodland ferns, moss, & shade perennials",
          "imageUrl": "https://cdn.example.com/partners/moss-meadow.jpg"
        }
      ]
    }
    ```
- **`POST /api/v1/partners/{partnerId}/contact`** (opsional, atau deep link WhatsApp/email dari profil partner).

---

### G. Profile & Pengaturan Akun (`ProfileScreen`)
Halaman **Profile** (tab paling kanan di floating navbar) menampilkan ringkasan akun, statistik taman, ringkasan `Garden Preferences`, toggle **Care Reminders**, serta tombol **Sign Out**.

**Kebutuhan Endpoint:**
- **`GET /api/v1/users/me/profile`** (Header: `Authorization: Bearer <accessToken>`)
  - **Response (`200 OK`):**
    ```json
    {
      "fullName": "Alex Rivera",
      "email": "alex.rivera@rindawn.app",
      "savedDesignsCount": 3,
      "myPlantsCount": 8,
      "aiTokensLeft": 12,
      "profileTags": ["Indoor", "Medium", "Full Sun", "Minimalist"],
      "careRemindersEnabled": true
    }
    ```
- **`PATCH /api/v1/users/me/settings`** (Header: `Authorization: Bearer <accessToken>`)
  - **Request Body:** `{ "careRemindersEnabled": true }`
- **`POST /api/v1/auth/logout`** (Header: `Authorization: Bearer <accessToken>`) — mencabut session/refresh token saat user menekan **Sign Out**.

---

## 3. Catatan Penting untuk Tim Back End

1. **Welcome Screen (`00 Welcome Screen`) tidak membutuhkan API**, murni halaman onboarding statis sebelum masuk ke alur login.
2. **Keamanan API Key LLM**: API key penyedia LLM (Gemini/OpenAI/dll.) sebaiknya disimpan dan dipanggil **di sisi server Back End**, bukan langsung dari aplikasi Android, agar kuota harian per-user bisa dikontrol aman dan API key tidak terekspos di APK.
3. **Konsistensi Format Error**: Mohon gunakan struktur JSON error yang seragam (`code` dan `message` dalam Bahasa Indonesia atau kode standar yang bisa dipetakan ke string resource Android).
4. **Cakupan Navigasi 5 Tab Saat Ini**:
   - Seluruh 5 tab utama pada floating navbar (**Plants**, **History**, **Designer**, **Partners**, **Profile**) beserta alur auth (**Welcome**, **Sign In**, **Register**, **Google OAuth**) dan **Garden Preferences** sudah memiliki UI lengkap di Android.
   - Halaman turunan yang masih menunggu desain/endpoint lanjutan: **Forgot Password**, detail profil/kontak partner, dan **Help & Support**.
