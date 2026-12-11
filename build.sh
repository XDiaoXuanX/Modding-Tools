#!/bin/bash
# Build Modding Tools — IL2CPP Patcher v4.2 (tanpa Gradle)
# Pola: aapt2 compile+link -> javac -cp android.jar (+libs smali) -> R8
#        (shrink + obfuscate + optimize, proguard-rules.pro) -> dex ASLI
#        dienkripsi AES-256-CBC jadi assets/dex.enc -> fake dex (stub
#        Application + bootstrap + class umpan) di-d8 jadi classes.dex
#        -> aapt add fake dex + dex.enc -> zipalign -> apksigner sign
#        (keystore khusus aplikasi ini)
# Jalankan dari folder project:  bash build.sh
set -e
cd "$(dirname "$0")"

# d8/apksigner/R8 memanggil `java` dari PATH — pastikan JDK tools ada di PATH.
export PATH="$HOME/workspace/tools/jdk17/jdk-17.0.21.1+2/bin:/usr/bin:$PATH"

# Utamakan JAVA_HOME (di-set setup-java di GitHub Actions) supaya tidak
# kena java sistem runner yang versinya bisa lebih baru dari yang didukung R8.
if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/java" ]; then
  JAVA="$JAVA_HOME/bin/java"; JAVAC="$JAVA_HOME/bin/javac"
else
  JAVA="$(command -v java || true)"; JAVAC="$(command -v javac || true)"
fi
# Di VM lokal java* tidak selalu ada di PATH — fallback ke JDK Temurin di tools/.
if [ -z "$JAVA" ] || [ ! -x "$JAVA" ]; then JAVA=~/workspace/tools/jdk17/jdk-17.0.21.1+2/bin/java; fi
if [ -z "$JAVAC" ] || [ ! -x "$JAVAC" ]; then JAVAC=~/workspace/tools/jdk17/jdk-17.0.21.1+2/bin/javac; fi
ANDROID_JAR=~/workspace/tools/android-34/android.jar
BT=~/workspace/tools/bt/android-14
AAPT2=$BT/aapt2
D8=$BT/d8
# v2.4: R8 8.3.37 (diunduh dari Google Maven, maven.google.com/com/android/tools/r8)
# — dipakai sebagai class utama (Main-Class di MANIFEST r8.jar sudah usang,
# jadi panggil com.android.tools.r8.R8 langsung, BUKAN `java -jar`).
R8_JAR=~/workspace/tools/r8/r8.jar
ZIPALIGN=$BT/zipalign
APKSIGNER=$BT/apksigner
KEYSTORE=patcher.keystore

# v1.8: generate BuildInfo.java setiap build (tanggal/waktu zona Asia/Jakarta,
# versi dibaca dari AndroidManifest.xml). Jangan edit file hasil generate manual.
OUT_APK="${OUT_APK:-Modding_Tools_IL2CPP_Patcher_v4.32.apk}"
echo "== [0/7] generate BuildInfo.java (v4.12) =="
python3 - <<'PYEOF2'
import re
from datetime import datetime, timezone, timedelta
man = open('AndroidManifest.xml', encoding='utf-8').read()
vc = re.search(r'android:versionCode="(\d+)"', man).group(1)
vn = re.search(r'android:versionName="([^"]+)"', man).group(1)
wib = timezone(timedelta(hours=7))
now = datetime.now(wib)
months = ["Januari","Februari","Maret","April","Mei","Juni","Juli",
          "Agustus","September","Oktober","November","Desember"]
date = "%d %s %d" % (now.day, months[now.month - 1], now.year)
time = "%02d:%02d WIB" % (now.hour, now.minute)
# v4.9: epoch ms (WIB) — About memformat tanggal saat runtime dengan
# locale bahasa aktif, jadi 'Desember' (id) / 'December' (en) mengikuti
# bahasa yang dipilih. BUILD_DATE/BUILD_TIME lama tetap sebagai fallback.
millis = int(now.timestamp() * 1000)
code = ('package com.moddingtools.patcher;\n'
        '/** Konstanta build — DIGENERATE OTOMATIS oleh build.sh setiap build (v1.7). Jangan edit manual. */\n'
        'public final class BuildInfo {\n'
        '    public static final String BUILD_DATE = "%s";\n'
        '    public static final String BUILD_TIME = "%s";\n'
        '    public static final long BUILD_TIME_MILLIS = %dL;\n'
        '    public static final String BUILD_VERSION_NAME = "%s";\n'
        '    public static final int BUILD_VERSION_CODE = %s;\n'
        '    private BuildInfo() {}\n'
        '}\n') % (date, time, millis, vn, vc)
open('src/com/moddingtools/patcher/BuildInfo.java', 'w', encoding='utf-8').write(code)
print("BuildInfo: %s %s (%d) v%s (%s)" % (date, time, millis, vn, vc))
PYEOF2

BUILD=build
mkdir -p $BUILD/gen $BUILD/obj $BUILD/dex

echo "== [1/7] aapt2 compile resources =="
$AAPT2 compile --dir res -o $BUILD/res.zip

echo "== [2/7] aapt2 link (manifest + resources, hasilkan R.java) =="
$AAPT2 link -I "$ANDROID_JAR" --manifest AndroidManifest.xml \
  --java $BUILD/gen -o $BUILD/app-unsigned.apk \
  --min-sdk-version 24 --target-sdk-version 34 \
  --version-code 63 --version-name 4.32 \
  $BUILD/res.zip

# v2.2 bagian 2: library smali/baksmali/dexlib2 (+ guava, antlr-runtime,
# stringtemplate, jsr305, jcommander, util) di libs/ — HANYA classpath
# compile + input d8, BUKAN file di APK.
LIB_CP=""
for j in libs/*.jar; do LIB_CP="$LIB_CP:$PWD/$j"; done
LIB_CP="${LIB_CP#:}"

echo "== [3/7] javac (Java murni, tanpa Kotlin) =="
find src -name "*.java" > $BUILD/sources.txt
echo "$BUILD/gen/com/moddingtools/patcher/R.java" >> $BUILD/sources.txt
$JAVAC -encoding UTF-8 -nowarn -source 17 -target 17 -cp "$ANDROID_JAR:$LIB_CP" -d $BUILD/obj @$BUILD/sources.txt

echo "== [4/7] R8 (shrink + obfuscate + optimize, class -> dex ASLI) =="
# v2.4: d8 diganti R8 — lapis proteksi utama. R8 membaca class aplikasi +
# libs/*.jar, membuang kode tak terjangkau, lalu meng-obfuscate nama
# class/method/field com.moddingtools.patcher.* (lihat proguard-rules.pro:
# komponen manifest + org.jf.** di-keep utuh). Hasil: dex ASLI di
# $BUILD/dex-real/classes.dex + mapping.txt untuk debug. Dex asli ini
# TIDAK masuk APK apa adanya — dienkripsi dulu di langkah [4b].
# Bila R8 gagal, build BERHENTI di sini.
rm -rf $BUILD/dex-real
mkdir -p $BUILD/dex-real
$JAVA -cp "$R8_JAR" com.android.tools.r8.R8 --release \
  --output $BUILD/dex-real --lib "$ANDROID_JAR" --min-api 24 \
  --pg-conf proguard-rules.pro --pg-map-output $BUILD/mapping.txt \
  $BUILD/obj/com/moddingtools/patcher/*.class libs/*.jar
ls -lh $BUILD/dex-real/classes.dex

echo "== [4b/7] enkripsi dex asli -> assets/dex.enc + generate DexKey.java =="
# v2.4: dex asli dienkripsi AES-256-CBC dengan kunci + IV acak per-build.
# File hasil: dex.enc = IV (16 byte) + ciphertext. Kunci TIDAK ditulis
# polos — DexKey.java berisi byte kunci yang di-XOR 0x5A (obfuscation
# ringan; jujur di PATCH_NOTES: ini hanya menghambat dekompilasi kasual).
python3 - <<'PYEOF3'
import os, subprocess
key = os.urandom(32)
iv = os.urandom(16)
subprocess.run(['openssl', 'enc', '-aes-256-cbc', '-K', key.hex(), '-iv', iv.hex(),
                '-in', 'build/dex-real/classes.dex', '-out', 'build/dex-enc-body.bin'],
               check=True)
blob = iv + open('build/dex-enc-body.bin', 'rb').read()
open('build/dex.enc', 'wb').write(blob)
obf = ', '.join(str(b ^ 0x5A) for b in key)
code = ('package com.moddingtools.patcher;\n'
        '/** Kunci AES dex.enc — DIGENERATE OTOMATIS oleh build.sh setiap build. Jangan edit manual. */\n'
        'final class DexKey {\n'
        '    private static final int[] K = {%s};\n'
        '    static byte[] getKey() {\n'
        '        byte[] k = new byte[K.length];\n'
        '        for (int i = 0; i < K.length; i++) k[i] = (byte) (K[i] ^ 0x5A);\n'
        '        return k;\n'
        '    }\n'
        '    private DexKey() {}\n'
        '}\n') % obf
open('stub-src/com/moddingtools/patcher/DexKey.java', 'w', encoding='utf-8').write(code)
print("dex.enc: %d byte (IV 16 + ciphertext %d)" % (len(blob), len(blob) - 16))
PYEOF3

echo "== [4c/7] fake dex: javac stub + d8 (bootstrap + class umpan) =="
# Fake dex berisi StubApplication + DexBootstrap/DexInjector + class umpan
# (FakePatcher dkk.) — TIDAK berisi satu pun class/logika asli. Dex inilah
# yang terlihat sebagai classes.dex di APK final.
rm -rf $BUILD/stub-obj $BUILD/dex-fake
mkdir -p $BUILD/stub-obj $BUILD/dex-fake
find stub-src -name "*.java" > $BUILD/stub-sources.txt
$JAVAC -encoding UTF-8 -nowarn -source 17 -target 17 -cp "$ANDROID_JAR" -d $BUILD/stub-obj @$BUILD/stub-sources.txt
$D8 --output $BUILD/dex-fake --lib "$ANDROID_JAR" --min-api 24 \
  $BUILD/stub-obj/com/moddingtools/patcher/*.class
ls -lh $BUILD/dex-fake/classes.dex

echo "== [4d/7] fake dex Protector: javac prot-stub + d8 -> assets/fd-stub.dex =="
# v2.9: stub FakeDex (FdApplication/FdBootstrap/FdInjector, package
# com.moddingtools.protector.fakedex) dikompilasi SEKALI di sini dan
# disimpan sebagai asset fd-stub.dex — FakeDexBuilder memakainya
# untuk SEMUA target (tidak ada compiler di HP; data per-target
# — kunci + nama Application asli — dibaca stub runtime dari
# assets/fakedex/config.txt).
rm -rf $BUILD/fd-stub-obj $BUILD/fd-stub-dex
mkdir -p $BUILD/fd-stub-obj $BUILD/fd-stub-dex
find prot-stub-src -name "*.java" > $BUILD/fd-stub-sources.txt
$JAVAC -encoding UTF-8 -nowarn -source 17 -target 17 -cp "$ANDROID_JAR" -d $BUILD/fd-stub-obj @$BUILD/fd-stub-sources.txt
$D8 --output $BUILD/fd-stub-dex --lib "$ANDROID_JAR" --min-api 24 \
  $BUILD/fd-stub-obj/com/moddingtools/protector/fakedex/*.class
cp $BUILD/fd-stub-dex/classes.dex $BUILD/fd-stub.dex
ls -lh $BUILD/fd-stub.dex

echo "== [4e/7] stub Pairip: javac prot-pairip + d8 -> assets/pairip-stub.dex =="
# v3.0: class cek signature PairipCheck (package
# com.moddingtools.protector.pairip) dikompilasi SEKALI di sini dan
# disimpan sebagai asset pairip-stub.dex — PairipInjector memakainya
# untuk SEMUA target (tidak ada compiler di HP; sidik jari yang
# diharapkan DIGANTI di dex ini saat Build, sebelum disuntik ke dex
# target).
rm -rf $BUILD/pairip-stub-obj $BUILD/pairip-stub-dex
mkdir -p $BUILD/pairip-stub-obj $BUILD/pairip-stub-dex
find prot-pairip-src -name "*.java" > $BUILD/pairip-stub-sources.txt
$JAVAC -encoding UTF-8 -nowarn -source 17 -target 17 -cp "$ANDROID_JAR" -d $BUILD/pairip-stub-obj @$BUILD/pairip-stub-sources.txt
$D8 --output $BUILD/pairip-stub-dex --lib "$ANDROID_JAR" --min-api 24 \
  $BUILD/pairip-stub-obj/com/moddingtools/protector/pairip/*.class
cp $BUILD/pairip-stub-dex/classes.dex $BUILD/pairip-stub.dex
ls -lh $BUILD/pairip-stub.dex

echo "== [4f/7] stub Obfuscator: javac prot-obfuscator + d8 -> assets/obf-stub.dex =="
# v3.1: class helper dekripsi string StrDec (package
# com.moddingtools.protector.obfuscator) — dikompilasi SEKALI saat build
# aplikasi, disimpan sebagai asset obf-stub.dex — StringObfuscator
# memakainya saat Build di HP (kunci XOR diganti per-build).
rm -rf $BUILD/obf-stub-obj $BUILD/obf-stub-dex
mkdir -p $BUILD/obf-stub-obj $BUILD/obf-stub-dex
find prot-obfuscator-src -name "*.java" > $BUILD/obf-stub-sources.txt
$JAVAC -encoding UTF-8 -nowarn -source 17 -target 17 -cp "$ANDROID_JAR" -d $BUILD/obf-stub-obj @$BUILD/obf-stub-sources.txt
$D8 --output $BUILD/obf-stub-dex --lib "$ANDROID_JAR" --min-api 24 \
  $BUILD/obf-stub-obj/com/moddingtools/protector/obfuscator/*.class
cp $BUILD/obf-stub-dex/classes.dex $BUILD/obf-stub.dex
ls -lh $BUILD/obf-stub.dex

echo "== [4g/7] stub Jiagu: javac prot-jiagu + d8 -> assets/jiagu-stub.dex =="
# v4.14: stub Mode Protect Jiagu (com.stub.StubApp/StubBootstrap/
# StubInjector) dikompilasi SEKALI di sini, disimpan sebagai asset
# jiagu-stub.dex — JiaguBuilder memakainya untuk SEMUA target
# (data per-target dibaca stub runtime dari assets/jiagu/config.txt).
rm -rf $BUILD/jiagu-stub-obj $BUILD/jiagu-stub-dex
mkdir -p $BUILD/jiagu-stub-obj $BUILD/jiagu-stub-dex
find prot-jiagu-src -name "*.java" > $BUILD/jiagu-stub-sources.txt
$JAVAC -encoding UTF-8 -nowarn -source 17 -target 17 -cp "$ANDROID_JAR" -d $BUILD/jiagu-stub-obj @$BUILD/jiagu-stub-sources.txt
$D8 --output $BUILD/jiagu-stub-dex --lib "$ANDROID_JAR" --min-api 24 \
  $BUILD/jiagu-stub-obj/com/stub/*.class
cp $BUILD/jiagu-stub-dex/classes.dex $BUILD/jiagu-stub.dex
ls -lh $BUILD/jiagu-stub.dex

echo "== [5/7] aapt add fake classes.dex + assets/dex.enc + assets/fd-stub.dex + assets/pairip-stub.dex + assets/obf-stub.dex + assets/jiagu-stub.dex + assets/effects/*.wav =="
cp $BUILD/app-unsigned.apk $BUILD/app-dex.apk
# aapt menyimpan nama file sesuai path relatif — staging di build/final
# supaya entry-nya bernama 'classes.dex' dan 'assets/dex.enc'.
rm -rf $BUILD/final
mkdir -p $BUILD/final/assets/effects
cp $BUILD/dex-fake/classes*.dex $BUILD/final/
cp $BUILD/dex.enc $BUILD/final/assets/dex.enc
cp $BUILD/fd-stub.dex $BUILD/final/assets/fd-stub.dex
cp $BUILD/pairip-stub.dex $BUILD/final/assets/pairip-stub.dex
cp $BUILD/obf-stub.dex $BUILD/final/assets/obf-stub.dex
cp $BUILD/jiagu-stub.dex $BUILD/final/assets/jiagu-stub.dex
# v4.2: loop suara efek (WAV sintesis host, assets/effects/).
cp assets/effects/*.wav $BUILD/final/assets/effects/
(cd $BUILD/final && $BT/aapt add ../app-dex.apk classes*.dex assets/dex.enc assets/fd-stub.dex assets/pairip-stub.dex assets/obf-stub.dex assets/jiagu-stub.dex assets/effects/snow.wav assets/effects/sakura.wav assets/effects/blood.wav assets/effects/water.wav assets/effects/firework.wav assets/effects/thunder.wav)
# v4.2: `aapt add` MENGOMPRES .wav — padahal EffectSound memakai
# AssetFileDescriptor openFd, yang HANYA bisa membuka entry STORED
# (tanpa kompresi). Ubah keenam WAV jadi STORED di APK (entry lain
# dibiarkan apa adanya), SEBELUM zipalign + sign.
python3 - <<'PYEOF4'
import shutil, zipfile
src = 'build/app-dex.apk'
dst = 'build/app-dex-stored.apk'
zin = zipfile.ZipFile(src)
zout = zipfile.ZipFile(dst, 'w', zipfile.ZIP_DEFLATED)
for item in zin.infolist():
    data = zin.read(item.filename)
    if item.filename.startswith('assets/effects/'):
        zout.writestr(item, data, compress_type=zipfile.ZIP_STORED)
    else:
        zout.writestr(item, data, compress_type=item.compress_type)
zout.close()
zin.close()
shutil.move(dst, src)
print("WAV efek diubah ke STORED (openFd)")
PYEOF4

echo "== [6/7] zipalign =="
$ZIPALIGN -f 4 $BUILD/app-dex.apk $BUILD/app-aligned.apk

echo "== [7/7] apksigner sign (keystore patcher.keystore) =="
if [ ! -f "$KEYSTORE" ]; then
  echo "Keystore belum ada — membuat patcher.keystore baru (RSA 2048, 10 tahun)."
  keytool -genkeypair -keystore "$KEYSTORE" -alias patcher -keyalg RSA -keysize 2048 \
    -validity 3650 -storepass "${KEYSTORE_PASSWORD:-moddingtools}" -keypass "${KEYSTORE_PASSWORD:-moddingtools}" \
    -dname "CN=Modding Tools, O=Modding Tools, C=ID"
fi
$APKSIGNER sign --ks "$KEYSTORE" --ks-pass "pass:${KEYSTORE_PASSWORD:-moddingtools}" \
  --key-pass "pass:${KEYSTORE_PASSWORD:-moddingtools}" --ks-key-alias patcher \
  --v1-signing-enabled true --v2-signing-enabled true \
  --out "$OUT_APK" $BUILD/app-aligned.apk

echo ""
echo "== SELESAI =="
ls -lh "$OUT_APK"
$APKSIGNER verify --verbose "$OUT_APK"
md5sum "$OUT_APK"
sha256sum "$OUT_APK"
