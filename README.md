# Modding Tools

Aplikasi Android Java murni (tanpa AndroidX/Kotlin).

## Struktur repo (standar Android)

- `app/src/main/java/` — source Java utama
- `app/src/main/res/` — resource + 14 bahasa
- `app/src/main/assets/` — aset aplikasi
- `app/src/main/AndroidManifest.xml` — manifest
- `app/src/main/jni/` — native CryptoCore (`kx.c`)
- `app/src/main/stubs/` — stub Protect/decoy
- `app/src/test/java/` — tes host/guard
- `app/libs/` — jar lokal (smali/dexlib2 dll.)
- `app/proguard-rules.pro` — aturan R8
- `settings.gradle`, `build.gradle`, `app/build.gradle` — layout
  proyek Android standar untuk IDE

Symlink di root (`src`, `res`, `assets`, `AndroidManifest.xml`,
`jni-src`, `test`, dll.) adalah jembatan kompatibilitas untuk
`build.sh`, tes lama, dan script enkripsi; sumber kanonik tetap
di `app/src/main/...`.

## Build

Build resmi dan CI memakai `bash build.sh` (aapt2/javac/R8/
zipalign/apksigner) supaya pipeline proteksi, penyamaran nama,
integritas APK, dan native `libkx.so` persis sama. Source di repo
GitHub tersimpan terenkripsi `.enc`; workflow mendekripsi dengan
secret `SOURCE_KEY`, lalu menjalankan `build.sh` yang sama.
