# Prompt AI Coding: Pembuatan Vercel Serverless `myexam-urlandkey` (`MYEXAM_URLANDKEYS.md`)

Salin seluruh prompt di bawah garis pemisah ini dan berikan kepada AI Coding Assistant (misalnya Cursor, Windsurf, Copilot, atau Gemini) untuk membangun proyek **Vercel Serverless** (`myexam-urlandkey`) yang menyediakan endpoint JSON daftar `access_key` dan `url` server sekolah untuk aplikasi **MyExam Student**.

---

```markdown
# ROLE & GOAL
Bertindaklah sebagai Senior Full-Stack & Serverless Engineer (Node.js / TypeScript, Vercel Serverless Functions). Bangun proyek Vercel Serverless ringan, cepat, dan siap deploy bernama **`myexam-urlandkey`** yang berfungsi sebagai direktori pemetaan **Kode Akses Sekolah (`access_key`)** ke **URL Server Mandiri (`url`)** untuk klien Android **MyExam Student**.

---

# 1. KONTRAK ENDPOINT WAJIB (KOMPATIBEL DENGAN `MyExam Student`)

Aplikasi Android `MyExam Student` akan melakukan request HTTP `GET` ke URL:
`https://<domain-vercel-anda>.vercel.app/api/views?keys=`

### A. `GET /api/views`
- **Query Parameter**:
  - `keys` (opsional / bisa bernilai kosong `""` seperti `?keys=`):
    - Jika `keys` kosong atau tidak dikirim: kembalikan **seluruh daftar** entri sekolah yang aktif (`active !== false`) dalam bentuk JSON Array.
    - Jika `keys` diisi (contoh: `?keys=MYX-8K4P2M9Q`): lakukan pencocokan case-insensitive (`trim().toUpperCase()`), lalu kembalikan entri yang cocok (atau tetap kembalikan array berisi 1 item yang cocok agar kompatibel dengan parser array maupun object; jika tidak ditemukan kembalikan `404` dengan `{ "error": "Kode akses tidak ditemukan." }`).
- **Format Respons Sukses (`200 OK`, `Content-Type: application/json`)**:
  ```json
  [
    {
      "access_key": "MYX-8K4P2M9Q",
      "url": "https://exam.sman1nusantara.sch.id",
      "school_name": "SMA Negeri 1 Nusantara",
      "active": true
    },
    {
      "access_key": "MYX-9B2C7D4E",
      "url": "https://ujian.smkn2merdeka.sch.id",
      "school_name": "SMK Negeri 2 Merdeka",
      "active": true
    }
  ]
  ```
- **Catatan Penting Kompatibilitas Klien Android**:
  - Field `access_key` dan `url` **WAJIB** selalu ada pada setiap item JSON.
  - Gunakan URL lengkap berawalan `https://` tanpa trailing slash yang merusak path.
  - Aktifkan header CORS (`Access-Control-Allow-Origin: *`, `Access-Control-Allow-Methods: GET, POST, DELETE, OPTIONS`, `Access-Control-Allow-Headers: Content-Type, Authorization`) dan `Cache-Control: no-store, max-age=0` agar perubahan kode akses langsung terbaca oleh siswa.

---

# 2. ENDPOINT MANAJEMEN DATA (OPSIONAL / ADMIN)

Jika penyimpanan menggunakan database eksternal (seperti **Upstash Redis / Vercel KV** atau **Supabase / Edge Config**), sediakan juga endpoint manajemen berikut yang diproteksi dengan header `Authorization: Bearer <ADMIN_API_SECRET>`:

1. `POST /api/views`
   - Body JSON: `{ "access_key": "MYX-8K4P2M9Q", "url": "https://...", "school_name": "SMA Negeri 1 Nusantara", "active": true }`
   - Validasi:
     - `access_key` tidak boleh kosong (otomatis `trim().toUpperCase()`).
     - `url` harus berupa URL HTTP/HTTPS yang valid (`new URL(url)`).
   - Simpan atau perbarui (upsert) berdasarkan `access_key`.
   - Respons `201` / `200`: mengembalikan item yang disimpan.

2. `DELETE /api/views?keys=MYX-8K4P2M9Q`
   - Menghapus atau menonaktifkan entri berdasarkan `access_key`.

---

# 3. STRATEGI PENYIMPANAN JSON (DUA MODE FLEKSIBEL)

Implementasikan modul storage (`lib/store.ts`) dengan arsitektur adapter agar langsung berjalan tanpa konfigurasi rumit, sekaligus siap produksi:
1. **Mode Produksi Dinamis (Jika Env Var Redis/KV Tersedia)**:
   - Jika `KV_REST_API_URL` & `KV_REST_API_TOKEN` (Vercel KV / Upstash Redis) tersedia di environment variable Vercel, baca dan tulis daftar JSON langsung ke Redis key `myexam:access_keys`.
2. **Mode File JSON Statis (Fallback Default Tanpa Database)**:
   - Jika env var KV tidak diatur, baca data dari file lokal `data/keys.json` yang di-bundle bersama proyek (menggunakan `path.join(process.cwd(), 'data', 'keys.json')` serta pastikan `vercel.json` menyertakan file tersebut di `includeFiles`).
   - Dengan cara ini, admin sekolah cukup mengedit `data/keys.json` lalu push ke GitHub untuk memperbarui daftar `access_key` dan `url` server di Vercel secara otomatis.

---

# 4. STRUKTUR PROYEK VERCEL SERVERLESS YANG DIHARAPKAN

Buat proyek lengkap dengan struktur berikut:
- `package.json` (script `dev`, `build`, `typecheck`, dependency `@vercel/node`, `typescript`, dan opsional `@upstash/redis`)
- `tsconfig.json`
- `vercel.json` (konfigurasi fungsi `/api/**` dan `includeFiles: "data/**"`)
- `.env.example` (berisi placeholder `ADMIN_API_SECRET=`, `KV_REST_API_URL=`, `KV_REST_API_TOKEN=`)
- `data/keys.json` (contoh file JSON berisi minimal 2 sekolah sample yang valid)
- `lib/store.ts` (logika pembacaan JSON file / Redis KV serta normalisasi `access_key` & validasi `url`)
- `api/views.ts` (handler serverless untuk `GET`, `POST`, `DELETE`, `OPTIONS`)
- `api/health.ts` (handler `GET /api/health` mengembalikan `{ "status": "ok", "service": "myexam-urlandkey" }`)
- `README.md` (instruksi cara deploy ke Vercel dan contoh curl untuk `GET /api/views?keys=`)

---

# 5. ATURAN KUALITAS & KEAMANAN
- Gunakan TypeScript strict mode tanpa `any`.
- Jangan hardcode secret admin di dalam kode sumber; selalu ambil dari `process.env.ADMIN_API_SECRET` dengan perbandingan aman (`crypto.timingSafeEqual`).
- Pastikan handler `api/views.ts` menangani error JSON parsing (`400 Bad Request`) dan method yang tidak didukung (`405 Method Not Allowed`) dengan bersih.
- Verifikasi bahwa `GET /api/views?keys=` mengembalikan status `200` dengan array JSON berisi field `"access_key"` dan `"url"` yang langsung dapat dibaca oleh aplikasi Android `MyExam Student`.
```
