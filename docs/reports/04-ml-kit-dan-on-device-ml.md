# Laporan #04: Spesifikasi ML Kit & On-Device ML (Rindawn)

- **Tanggal:** 03/12/2026
- **Aplikasi:** Rindawn (Garden Planner Mobile App)
- **Lokasi Implementasi Android:** `app/src/main/java/com/example/mobileapp/data/mlkit/`

---

## 1. Tujuan Penggunaan ML di Sisi Perangkat (On-Device)

Pada alur **AI Garden Designer (`HomeScreen`)**, pengguna dapat menuliskan narasi bebas tentang taman impiannya (maksimal 300 karakter), memilih *mood*, dan mengunggah foto taman. Untuk membantu Back End mencocokkan katalog tanaman secara akurat, aplikasi memproses input tersebut di perangkat (*on-device*) menjadi data terstruktur (`extractedKeyPoints`) sebelum dikirim ke `POST /api/v1/gardens/generate`.

---

## 2. Daftar ML Kit & Model ML yang Digunakan

| Komponen / Library | Status Saat Ini | Fungsi di Aplikasi Rindawn | Halaman Terkait |
|---|---|---|---|
| **On-Device NLP (TensorFlow Lite `garden_nlp.tflite`)** | **Siap Pakai (Fallback Rules Aktif)** | Mengubah narasi bebas user (ID/EN) menjadi poin terstruktur: `location`, `sunlight`, `style`, `maintenance`, `size`, dan `plantTraits`. | `HomeScreen` (AI Garden Designer) |
| **ML Kit Text Recognition (`19.0.1`)** | **Terpasang di Gradle** | Membaca teks dari foto (OCR), misalnya jika user memotret catatan desain, sketsa bertulisan, atau label pot/tanaman. | `HomeScreen` (Upload garden photo — opsional) |
| **ML Kit Image Labeling / Custom Vision** *(Opsional)* | **Rencana Pengembangan** | Mengenali objek/kondisi awal dari foto taman (mis. `indoor`, `patio`, `fern`, `shade`) untuk memperkaya `extractedKeyPoints` selain mengirim `imageBase64` ke Gemini API. | `HomeScreen` (Upload garden photo) |

> [!NOTE]
> **Mengapa ekstraksi narasi memakai TensorFlow Lite (bukan ML Kit)?**
> Google ML Kit di Android tidak menyediakan model *Natural Language Understanding* untuk mengekstrak atribut taman (`sunlight`, `maintenance`, `style`, `plantTraits`) dari kalimat bebas. Oleh karena itu, ekstraksi narasi memakai model NLP kustom yang dilatih di Python/Colab lalu diekspor ke **TensorFlow Lite (`.tflite`)** agar tetap berjalan *on-device* di Android.

---

## 3. Alur Kerja On-Device ML ke Back End

```mermaid
flowchart LR
    Input["Narasi Bebas User<br/>(HomeScreen)"] --> Extractor["NarrativeKeyPointExtractor<br/>(On-Device)"]
    Extractor -->|"Ada garden_nlp.tflite"| TFLite["TFLite Interpreter<br/>(source: 'tflite')"]
    Extractor -->|"Belum ada .tflite"| Rules["Rule-Based Keywords ID/EN<br/>(source: 'rules')"]
    TFLite --> KP["extractedKeyPoints JSON"]
    Rules --> KP
    KP --> API["POST /api/v1/gardens/generate<br/>(Ktor Back End)"]
    API --> Rec["PlantRecommender<br/>(Hitung % MATCH)"]
    API --> Gemini["GeminiImageClient<br/>(Generate Foto Taman)"]
```

### Struktur Output `extractedKeyPoints`
Data yang dihasilkan oleh [NarrativeKeyPointExtractor.kt](file:///d:/project/Project_MobileApps/app/src/main/java/com/example/mobileapp/data/mlkit/NarrativeKeyPointExtractor.kt) dan dikirim ke Back End:

```json
{
  "location": "indoor",
  "sunlight": "partial_shade",
  "style": "tropical",
  "maintenance": "low",
  "size": "small",
  "plantTraits": ["broad_leaf", "air_purifying"],
  "confidence": 0.75,
  "source": "rules"
}
```

---

## 4. Lokasi File & Konfigurasi di Proyek

1. **Kelas Ekstraktor:**
   - [NarrativeKeyPointExtractor.kt](file:///d:/project/Project_MobileApps/app/src/main/java/com/example/mobileapp/data/mlkit/NarrativeKeyPointExtractor.kt) — Sudah terhubung ke [RindawnRepository.kt](file:///d:/project/Project_MobileApps/app/src/main/java/com/example/mobileapp/data/repository/RindawnRepository.kt) saat user menekan tombol kirim desain.
2. **Folder Aset Model TFLite (Menyusul):**
   - `app/src/main/assets/ml/garden_nlp.tflite`
   - `app/src/main/assets/ml/vocab.txt`
   - `app/src/main/assets/ml/labels.json`
3. **Dependensi Gradle:**
   - **ML Kit Text Recognition** sudah terdaftar di [libs.versions.toml](file:///d:/project/Project_MobileApps/gradle/libs.versions.toml#L16) (`mlkitTextRecognition = "19.0.1"`) dan [app/build.gradle.kts](file:///d:/project/Project_MobileApps/app/build.gradle.kts) (`libs.mlkit.text.recognition`).
   - **TensorFlow Lite** (`implementation("org.tensorflow:tensorflow-lite:2.16.1")`) ditambahkan ke `app/build.gradle.kts` saat model `garden_nlp.tflite` sudah siap dipasang di `runTfliteModel()`.

---

## 5. Yang Belum Dikerjakan (Menyusul)
- Melatih model NLP di Python/Colab dan mengekspornya ke `app/src/main/assets/ml/garden_nlp.tflite`, lalu mengisi fungsi `runTfliteModel()` di [NarrativeKeyPointExtractor.kt](file:///d:/project/Project_MobileApps/app/src/main/java/com/example/mobileapp/data/mlkit/NarrativeKeyPointExtractor.kt).
- *(Opsional)* Menjalankan **ML Kit Text Recognition / Image Labeling** pada foto yang dipilih lewat tombol **Upload garden photo** di [HomeScreen.kt](file:///d:/project/Project_MobileApps/app/src/main/java/com/example/mobileapp/ui/screens/home/HomeScreen.kt) (saat ini pemilihan foto galeri via `PickVisualMedia` & pengiriman `imageBase64` ke Gemini API sudah aktif).
