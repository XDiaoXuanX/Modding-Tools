# ProGuard/R8 rules — Modding Tools IL2CPP Patcher v2.4
# Dipakai build.sh langkah R8 (mode release: shrink + obfuscate + optimize).
# Prinsip: obfuscate HANYA kode aplikasi sendiri; library smali/baksmali/
# dexlib2 (org.jf.**) DIKEEP utuh supaya Dex Patches tidak rusak.
# Komponen manifest HARUS keep karena Android menginstansiasi mereka
# berdasarkan nama class (MainActivity, InstallReceiver, ModFileProvider).

# --- Komponen manifest (diinstansiasi sistem dari nama class) ---
-keep public class com.moddingtools.patcher.MtApplication { *; }
-keep public class com.moddingtools.patcher.MainActivity { *; }
-keep public class com.moddingtools.patcher.InstallReceiver { *; }
-keep public class com.moddingtools.patcher.UpdateScheduleReceiver { *; }
-keep public class com.moddingtools.patcher.ModFileProvider { *; }
-keep public class com.moddingtools.patcher.PowerAccessibilityService { *; }
-keep public class com.moddingtools.patcher.TransferService { *; }
# Custom view di layout activity_main.xml — diinstansiasi LayoutInflater
# dari nama class di XML. TANPA keep ini R8 mengganti namanya (v4.28-v4.31:
# SplashLoadingView -> j.n2) dan setContentView crash ClassNotFoundException
# saat aplikasi dibuka (laporan Fun 2026-12-11, diperbaiki v4.32).
-keep public class com.moddingtools.patcher.SplashLoadingView { *; }
# v4.45: TigerLoadingView juga custom view di XML (bar unduhan update).
-keep public class com.moddingtools.patcher.TigerLoadingView { *; }

# --- Library smali/baksmali/dexlib2: JANGAN diobfuscate / di-shrink ---
# Dipakai Dex Patches (SmaliHelper -> Smali.assemble, Baksmali.disassembleDexFile,
# DexFileFactory.loadDexFile). Library besar; keep utuh = aman.
-keep class org.jf.** { *; }

# --- Atribut yang berguna untuk debug / stack trace ---
-keepattributes *Annotation*, Signature, Exceptions, InnerClasses,
    EnclosingMethod, SourceFile, LineNumberTable

# --- Enum ---
-keepclassmembers enum * { *; }

# --- Jangan gagal karena class yang hilang di library pihak ketiga ---
-dontwarn **
# Guava (Android) + ANTLR 3 + jsr305 dipakai dexlib2/smali; biarkan R8
# membuang bagian yang tidak terjangkau dari entry point yang di-keep.
# Bila DexExportTest/SmaliRoundTripTest gagal setelah R8, tambahkan keep
# untuk package yang hilang di sini.

# v4.50: OfflineAnimalView custom view di XML (hewan menangis offline).
-keep public class com.moddingtools.patcher.OfflineAnimalView { *; }

# v4.70 proteksi standar/transparan: obfuscation nama R8 AKTIF lagi
# (termasuk kode indeks So Editor/INDEX), shrink+optimize tetap.
# Dex tetap classes.dex biasa terbaca pemindai; tanpa dex.enc/fake dex/
# injeksi dex runtime (pola packer pemicu heuristik VirusTotal).
# Komponen manifest + custom view XML di-keep di atas supaya tidak crash.

# v4.72: JNI libkx — nama class/method native harus utuh.
-keep class com.moddingtools.patcher.Kx { native <methods>; }
