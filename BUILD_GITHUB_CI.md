# Panduan Step-by-Step Build Project di GitHub Actions (`BUILD_GITHUB_CI.md`)

Panduan ini menjelaskan langkah demi langkah untuk mengonfigurasi **GitHub Actions CI/CD** guna membangun APK (Debug & Release) dan Android App Bundle (AAB) untuk proyek **MyExam Student**.

---

## Ringkasan Konfigurasi Proyek

Berdasarkan `app/build.gradle.kts` dan `gradle/wrapper/gradle-wrapper.properties`, proyek ini menggunakan:
- **Gradle**: `9.3.1`
- **Android Gradle Plugin (AGP)**: `9.1.1`
- **Compile / Target SDK**: `36` (`minSdk = 24`)
- **Java Toolchain**: JDK `17` (target bytecode Java `11`)
- **Signing Debug**: `${rootDir}/debug.keystore` (`storePassword = "android"`, `keyAlias = "androiddebugkey"`, `keyPassword = "android"`)
- **Signing Release**: Menggunakan environment variables `KEYSTORE_PATH`, `STORE_PASSWORD`, dan `KEY_PASSWORD` dengan `keyAlias = "upload"`.

---

## Langkah 1: Pastikan Proyek Sudah Di-push ke GitHub

Pastikan seluruh file proyek sudah masuk ke repositori GitHub Anda (termasuk folder `gradle/wrapper/`, `app/`, `build.gradle.kts`, dan `settings.gradle.kts`).

> **Catatan:** File `debug.keystore` dan `.env` memang diabaikan di `.gitignore`, sehingga tidak perlu di-commit ke repositori. File `.env.example` sudah tersedia sebagai fallback untuk Secrets Gradle Plugin.

---

## Langkah 2: Siapkan Keystore & GitHub Secrets (Untuk Build Release)

Jika Anda hanya membutuhkan **Debug APK** untuk pengujian, Anda dapat langsung lanjut ke **Langkah 3** (workflow akan membuat `debug.keystore` otomatis).  
Jika Anda ingin menghasilkan **Release APK / AAB** yang ditandatangani resmi:

1. **Buat upload keystore** di komputer lokal (jika belum punya):
   ```bash
   keytool -genkeypair -v \
     -keystore my-upload-key.jks \
     -keyalg RSA \
     -keysize 2048 \
     -validity 10000 \
     -alias upload
   ```
   *(Pastikan `alias` adalah `upload` sesuai konfigurasi di `app/build.gradle.kts`.)*

2. **Encode file keystore ke Base64**:
   - **Linux / macOS**:
     ```bash
     base64 -w 0 my-upload-key.jks > keystore_base64.txt
     ```
   - **Windows (PowerShell)**:
     ```powershell
     [Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks")) | Set-Content keystore_base64.txt
     ```

3. **Tambahkan Secrets ke Repositori GitHub**:
   Buka repositori GitHub Anda → **Settings** → **Secrets and variables** → **Actions** → **New repository secret**, lalu tambahkan 3 secret berikut:
   - `ANDROID_KEYSTORE_BASE64`: isi dari file `keystore_base64.txt`
   - `STORE_PASSWORD`: password keystore Anda
   - `KEY_PASSWORD`: password key alias `upload` Anda

---

## Langkah 3: Buat File Workflow GitHub Actions

Di repositori GitHub Anda, buat file baru pada path:
`.github/workflows/android-build.yml`

Salin konfigurasi berikut ke dalam file tersebut:

```yaml
name: Build MyExam Student Android

on:
  push:
    branches: [ main, master ]
  pull_request:
    branches: [ main, master ]
  workflow_dispatch:

jobs:
  build:
    name: Build Debug & Release APK/AAB
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Setup Android SDK
        uses: android-actions/setup-android@v3

      - name: Setup Gradle & Cache
        uses: gradle/actions/setup-gradle@v4

      - name: Grant execute permission for gradlew
        run: chmod +x gradlew

      - name: Ensure debug.keystore exists for debugConfig
        run: |
          if [ ! -f debug.keystore ]; then
            keytool -genkeypair -v \
              -keystore debug.keystore \
              -storepass android \
              -alias androiddebugkey \
              -keypass android \
              -keyalg RSA \
              -keysize 2048 \
              -validity 10000 \
              -dname "CN=Android Debug,O=Android,C=US"
          fi

      - name: Build Debug APK
        run: ./gradlew assembleDebug --no-daemon

      - name: Upload Debug APK Artifact
        uses: actions/upload-artifact@v4
        with:
          name: myexam-student-debug-apk
          path: app/build/outputs/apk/debug/*.apk
          if-no-files-found: error

      - name: Decode Release Keystore (if configured)
        if: ${{ secrets.ANDROID_KEYSTORE_BASE64 != '' }}
        run: |
          echo "${{ secrets.ANDROID_KEYSTORE_BASE64 }}" | base64 --decode > my-upload-key.jks

      - name: Build Release APK & AAB (if keystore configured)
        if: ${{ secrets.ANDROID_KEYSTORE_BASE64 != '' }}
        env:
          KEYSTORE_PATH: ${{ github.workspace }}/my-upload-key.jks
          STORE_PASSWORD: ${{ secrets.STORE_PASSWORD }}
          KEY_PASSWORD: ${{ secrets.KEY_PASSWORD }}
        run: ./gradlew assembleRelease bundleRelease --no-daemon

      - name: Upload Release APK & AAB Artifacts
        if: ${{ secrets.ANDROID_KEYSTORE_BASE64 != '' }}
        uses: actions/upload-artifact@v4
        with:
          name: myexam-student-release-outputs
          path: |
            app/build/outputs/apk/release/*.apk
            app/build/outputs/bundle/release/*.aab
          if-no-files-found: error
```

---

## Langkah 4: Jalankan Workflow & Unduh Hasil Build

1. Commit dan push file `.github/workflows/android-build.yml` ke branch `main` (atau `master`):
   ```bash
   git add .github/workflows/android-build.yml
   git commit -m "Add GitHub Actions CI workflow for Android build"
   git push origin main
   ```
2. Buka tab **Actions** di repositori GitHub Anda untuk memantau proses kompilasi.
3. Anda juga dapat memicu build secara manual kapan saja dengan memilih workflow **Build MyExam Student Android** → klik **Run workflow**.
4. Setelah status job menjadi hijau (**Success**), gulir ke bagian **Artifacts** di halaman run tersebut untuk mengunduh:
   - `myexam-student-debug-apk` (`app-debug.apk`)
   - `myexam-student-release-outputs` (`app-release.apk` dan `app-release.aab`, jika secrets release sudah diisi)

---

## Langkah 5: Troubleshooting Umum

- **Error `debug.keystore not found`**: Pastikan step `Ensure debug.keystore exists for debugConfig` tetap ada sebelum `./gradlew assembleDebug`.
- **Error SDK / Platform 36 tidak ditemukan**: Pastikan `android-actions/setup-android@v3` berjalan dan runner memiliki akses jaringan ke Google Maven/Android SDK repository.
- **Error signing release `Keystore was tampered with, or password was incorrect`**: Periksa ulang nilai `STORE_PASSWORD`, `KEY_PASSWORD`, dan pastikan alias di keystore Anda bernama `upload`.
