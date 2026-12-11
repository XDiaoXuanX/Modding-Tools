# Modding Tools — IL2CPP Patcher

Aplikasi Android untuk modding game/aplikasi: patch offset fitur di `libil2cpp.so` + `global-metadata.dat`, editor DEX/APK/XML, protector (R8, FakeDex, Pairip buatan sendiri, Obfuscator, OLLVM strip, Smob, Jiagu), Tool Lain, Editor APK, APK Extractor, Anti-Split, Transfer Cepat, Penyimpanan, dan lainnya.

- Package: `com.moddingtools.patcher`
- Bahasa antarmuka: Indonesia, English, 日本語, Français, Basa Jawa
- Murni Java, tanpa AndroidX. Build manual (tanpa Gradle): lihat `build.sh`
- Riwayat perubahan lengkap: `PATCH_NOTES.md`
- Pembuat: XFunX

## Catatan build

- Butuh Android SDK build-tools + `android.jar`, R8, dan JDK 17 (jalur diatur di `build.sh`).
- Pustaka di `libs/` (dexlib2/baksmali/smali dan kawan-kawan) diperlukan saat build.
- Keystore tanda tangan tidak disertakan. `build.sh` membuat keystore baru bila belum ada; kata sandinya diambil dari variabel lingkungan `KEYSTORE_PASSWORD`.
- `DexKey.java` dan `BuildInfo.java` dibuat otomatis oleh `build.sh` setiap build.
