import com.moddingtools.patcher.ApkExtractor;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Harness host untuk APK Extractor v4.3 — BUKAN bagian APK. Dijalankan
 * dengan JDK sistem (logika murni, tanpa HP):
 *   javac -d build/test-classes src/com/moddingtools/patcher/ApkExtractor.java test/ApkExtractorTest.java
 *   java -cp build/test-classes ApkExtractorTest
 *
 * Latar (permintaan user 2026-12-11 + 3 foto referensi
 * 1000719885_5_9xqu.jpg / 1000719887_6_hvdj.jpg / 1000719889_7_m3gc.jpg):
 * layar "Aplikasi Terinstal" — dua TAB (APLIKASI PENGGUNA / APLIKASI
 * SISTEM), tiap baris: ikon asli + nama tebal + versi/ukuran base +
 * "SPLIT+<ukuran>" bila ada split + nama package; ketuk = pilih
 * (multi-select); cari; menu titik tiga (Menyortir / Pilih Semua /
 * Preferensi); dialog Preferensi (jalur penyimpanan — default folder
 * "Modding Tools", pola nama {AN}_{AV}.apks, toggle verifikasi tanda
 * tangan default MATI); tombol Extract -> satu file .apks (ZIP base +
 * split) TANPA sign ulang (keputusan user: tanda tangan asli Play
 * Store dipertahankan supaya .apks bisa menimpa aplikasi aslinya);
 * log per layar di paling bawah.
 *
 * MainActivity adalah Activity Android dan tidak bisa diinstansiasi di
 * host JDK, jadi tes ini dua lapis (pola BlankMessageTest):
 *  (A) LOGIKA MURNI — ApkExtractor: pengelompokan sistem/pengguna,
 *      format ukuran foto, baris info, sortir, cari, pola nama,
 *      packaging .apks (byte APK hasil SAMA dengan aslinya),
 *      verifikasi tanda tangan (OK / NO_SIGNATURE / DIGEST_MISMATCH).
 *  (B) STATIS — baca file produksi dan buktikan APK Extractor
 *      BENAR-BENAR ada di kode produksi: layar + drawer + baris
 *      Beranda + string baru (paritas id=en, 581) + refreshLanguage +
 *      refreshTheme + log per layar + manifest QUERY_ALL_PACKAGES +
 *      versi 40/4.9 + TANPA langkah Sign di layar ini.
 */
public class ApkExtractorTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) {
            System.out.println("  OK: " + name);
        } else {
            fails++;
            System.out.println("  FAIL: " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }

    static String methodBody(String code, String signature) {
        int start = code.indexOf(signature);
        if (start < 0) return "";
        int brace = code.indexOf('{', start);
        int depth = 0;
        for (int i = brace; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return code.substring(brace, i + 1);
            }
        }
        return "";
    }

    static String elementBlock(String layout, String tag, String id) {
        Pattern p = Pattern.compile("<" + tag + "\\b[^>]*?android:id=\"@\\+id/" + id + "\"[^>]*?/>");
        Matcher m = p.matcher(layout);
        return m.find() ? m.group(0) : "";
    }

    static String openTagBlock(String layout, String tag, String id) {
        int idIdx = layout.indexOf("android:id=\"@+id/" + id + "\"");
        if (idIdx < 0) return "";
        int tagStart = layout.lastIndexOf("<" + tag, idIdx);
        if (tagStart < 0) return "";
        int tagEnd = layout.indexOf(">", idIdx);
        if (tagEnd < 0) return "";
        return layout.substring(tagStart, tagEnd + 1);
    }

    static Set<String> stringKeys(String xml) {
        Set<String> keys = new HashSet<String>();
        Matcher km = Pattern.compile("<string name=\"(\\w+)\"").matcher(xml);
        while (km.find()) keys.add(km.group(1));
        return keys;
    }

    static String stringValue(String xml, String key) {
        Matcher m = Pattern.compile("<string name=\"" + key + "\">([^<]*)</string>").matcher(xml);
        return m.find() ? m.group(1) : null;
    }

    static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int r;
        while ((r = in.read(buf)) > 0) bos.write(buf, 0, r);
        return bos.toByteArray();
    }

    static byte[] readZipEntry(File zip, String entryName) throws Exception {
        ZipFile zf = new ZipFile(zip);
        try {
            ZipEntry ze = zf.getEntry(entryName);
            if (ze == null) return null;
            return readAll(zf.getInputStream(ze));
        } finally {
            zf.close();
        }
    }

    static void writeFile(File f, byte[] data) throws Exception {
        File parent = f.getParentFile();
        if (parent != null) parent.mkdirs();
        FileOutputStream out = new FileOutputStream(f);
        try {
            out.write(data);
        } finally {
            out.close();
        }
    }

    static ApkExtractor.AppEntry entry(String label, String pkg, String ver, long vc,
                                       long base, long split, long date, boolean sys) {
        return new ApkExtractor.AppEntry(label, pkg, ver, vc,
                "/fake/" + pkg + "/base.apk",
                split > 0 ? new String[]{"/fake/" + pkg + "/split_config.arm64_v8a.apk"} : new String[0],
                base, split, date, sys);
    }

    public static void main(String[] args) throws Exception {
        String base = "/home/hatch/workspace/il2cpp-patcher-app/";
        String mainCode = read(base + "src/com/moddingtools/patcher/MainActivity.java");
        String themeCode = read(base + "src/com/moddingtools/patcher/ThemeManager.java");
        String extractorCode = read(base + "src/com/moddingtools/patcher/ApkExtractor.java");
        String layout = read(base + "res/layout/activity_main.xml");
        String idStr = read(base + "res/values/strings.xml");
        String enStr = read(base + "res/values-en/strings.xml");
        String manifest = read(base + "AndroidManifest.xml");
        String buildSh = read(base + "build.sh");
        File work = new File(base + "build/apkext-test");
        work.mkdirs();

        System.out.println("== (A1) Pengelompokan sistem/pengguna (FLAG_SYSTEM) ==");
        check(ApkExtractor.isSystemApp(ApkExtractor.FLAG_SYSTEM), "FLAG_SYSTEM saja -> sistem");
        check(ApkExtractor.isSystemApp(ApkExtractor.FLAG_SYSTEM | ApkExtractor.FLAG_UPDATED_SYSTEM_APP),
                "FLAG_SYSTEM + FLAG_UPDATED_SYSTEM_APP -> tetap sistem (sistem diperbarui)");
        check(!ApkExtractor.isSystemApp(0), "flags 0 -> pengguna");
        check(!ApkExtractor.isSystemApp(ApkExtractor.FLAG_UPDATED_SYSTEM_APP),
                "hanya FLAG_UPDATED_SYSTEM_APP (tanpa FLAG_SYSTEM) -> pengguna");
        check(ApkExtractor.FLAG_SYSTEM == 1, "FLAG_SYSTEM == 1 (nilai ApplicationInfo.FLAG_SYSTEM)");
        check(ApkExtractor.FLAG_UPDATED_SYSTEM_APP == 0x80, "FLAG_UPDATED_SYSTEM_APP == 0x80");

        System.out.println("== (A2) Format ukuran seperti foto ==");
        check("73.66M".equals(ApkExtractor.formatSize((long) (73.66 * 1024 * 1024))),
                "73.66M (MBS base di foto)");
        check("25.15M".equals(ApkExtractor.formatSize((long) (25.15 * 1024 * 1024))),
                "25.15M (MBS split di foto)");
        check("332.38K".equals(ApkExtractor.formatSize((long) (332.38 * 1024))),
                "332.38K (split WhatsApp di foto)");
        check("4.78G".equals(ApkExtractor.formatSize((long) (4.78 * 1024 * 1024 * 1024))),
                "4.78G (Direktori Akar di foto Penyimpanan)");
        check("117.29M".equals(ApkExtractor.formatSize((long) (117.29 * 1024 * 1024))),
                "117.29M (WhatsApp base di foto)");
        check("0B".equals(ApkExtractor.formatSize(0)), "0 byte -> 0B");
        check("512B".equals(ApkExtractor.formatSize(512)), "512 byte -> 512B");
        check("1.00K".equals(ApkExtractor.formatSize(1024)), "1024 byte -> 1.00K");
        check("1.00G".equals(ApkExtractor.formatSize(1024L * 1024 * 1024)), "1 GiB -> 1.00G");

        System.out.println("== (A3) Baris info kartu (versi + ukuran + SPLIT+) ==");
        ApkExtractor.AppEntry mbs = entry("Mobile Bus Simulator", "com.Locos.MBS", "1.0.9", 30,
                (long) (73.66 * 1024 * 1024), (long) (25.15 * 1024 * 1024), 1700000000000L, false);
        check("1.0.9 73.66M SPLIT+25.15M".equals(ApkExtractor.rowInfoLine(mbs)),
                "MBS: \"1.0.9 73.66M SPLIT+25.15M\" (seperti foto)");
        ApkExtractor.AppEntry wa = entry("WhatsApp", "com.whatsapp", "2.26.49.7", 1234,
                (long) (117.29 * 1024 * 1024), (long) (332.38 * 1024), 1700000000000L, false);
        check("2.26.49.7 117.29M SPLIT+332.38K".equals(ApkExtractor.rowInfoLine(wa)),
                "WhatsApp: \"2.26.49.7 117.29M SPLIT+332.38K\" (seperti foto)");
        ApkExtractor.AppEntry plain = entry("Kalkulator", "com.calc", "1.0", 1,
                5 * 1024 * 1024, 0, 1700000000000L, false);
        check("1.0 5.00M".equals(ApkExtractor.rowInfoLine(plain)),
                "tanpa split: tanpa SPLIT+ (\"1.0 5.00M\")");
        check(mbs.hasSplits() && !plain.hasSplits(), "hasSplits() benar");
        check(mbs.totalSize() == mbs.baseApkSize + mbs.splitApkSize, "totalSize = base + split");

        System.out.println("== (A4) Sortir (nama / ukuran / tanggal) ==");
        List<ApkExtractor.AppEntry> apps = new ArrayList<ApkExtractor.AppEntry>();
        apps.add(entry("Zebra", "com.z", "1.0", 1, 10 * 1024 * 1024, 0, 1000L, false));
        apps.add(entry("apel", "com.a", "1.0", 1, 50 * 1024 * 1024, 0, 3000L, false));
        apps.add(entry("Mangga", "com.m", "1.0", 1, 30 * 1024 * 1024, 0, 2000L, false));
        List<ApkExtractor.AppEntry> byName = ApkExtractor.sortApps(apps, ApkExtractor.SORT_NAME);
        check(byName.get(0).label.equals("apel") && byName.get(1).label.equals("Mangga")
                        && byName.get(2).label.equals("Zebra"),
                "sortir nama A-Z (case-insensitive)");
        List<ApkExtractor.AppEntry> bySize = ApkExtractor.sortApps(apps, ApkExtractor.SORT_SIZE);
        check(bySize.get(0).label.equals("apel") && bySize.get(2).label.equals("Zebra"),
                "sortir ukuran terbesar dulu");
        List<ApkExtractor.AppEntry> byDate = ApkExtractor.sortApps(apps, ApkExtractor.SORT_DATE);
        check(byDate.get(0).label.equals("apel") && byDate.get(2).label.equals("Zebra"),
                "sortir tanggal terbaru dulu");
        check(apps.get(0).label.equals("Zebra"), "sortApps tidak mengubah daftar asli");

        System.out.println("== (A5) Cari (filter nama/package) ==");
        List<ApkExtractor.AppEntry> found = ApkExtractor.filterApps(apps, "mang");
        check(found.size() == 1 && found.get(0).label.equals("Mangga"), "cari \"mang\" -> Mangga");
        found = ApkExtractor.filterApps(apps, "COM.A");
        check(found.size() == 1 && found.get(0).packageName.equals("com.a"),
                "cari \"COM.A\" -> com.a (case-insensitive, package)");
        found = ApkExtractor.filterApps(apps, "");
        check(found.size() == 3, "query kosong -> semua");
        found = ApkExtractor.filterApps(apps, "tidakada");
        check(found.isEmpty(), "query tidak cocok -> kosong");
        found = ApkExtractor.filterApps(apps, null);
        check(found.size() == 3, "query null -> semua");

        System.out.println("== (A6) Pola nama {AN}/{AP}/{AV}/{AC} ==");
        check("Mobile_Bus_Simulator_1.0.9.apks".equals(
                ApkExtractor.applyNamePattern("{AN}_{AV}.apks", mbs)),
                "pola default {AN}_{AV}.apks");
        check("com.Locos.MBS_30.apks".equals(
                ApkExtractor.applyNamePattern("{AP}_{AC}.apks", mbs)),
                "pola {AP}_{AC}.apks");
        check("Mobile_Bus_Simulator_1.0.9.apks".equals(
                ApkExtractor.applyNamePattern("", mbs)),
                "pola kosong -> default");
        check("Mobile_Bus_Simulator_1.0.9.apks".equals(
                ApkExtractor.applyNamePattern(null, mbs)),
                "pola null -> default");
        check("Mobile_Bus_Simulator.apks".equals(
                ApkExtractor.applyNamePattern("{AN}", mbs)),
                "pola tanpa .apks -> akhiran .apks ditambahkan");
        ApkExtractor.AppEntry weird = entry("Game: A/B? C", "com.x", "1.0", 1,
                100, 0, 0L, false);
        check("Game__A_B__C_1.0.apks".equals(
                ApkExtractor.applyNamePattern("{AN}_{AV}.apks", weird)),
                "karakter ilegal nama file (: / ? + spasi) disanitasi jadi _");
        check("app_1.0.apks".equals(
                ApkExtractor.applyNamePattern("{AN}_{AV}.apks",
                        entry("", "com.x", "1.0", 1, 100, 0, 0L, false))),
                "label kosong -> \"app\"");
        check(ApkExtractor.DEFAULT_NAME_PATTERN.equals("{AN}_{AV}.apks"),
                "DEFAULT_NAME_PATTERN = {AN}_{AV}.apks");

        System.out.println("== (A7) Base64 murni (dipakai cek digest tanda tangan) ==");
        byte[] sample = new byte[]{(byte) 0xDE, (byte) 0xAD, (byte) 0xBE, (byte) 0xEF, 0x00, 0x01, 0x02};
        check(ApkExtractor.base64Encode(sample).equals(Base64.getEncoder().encodeToString(sample)),
                "base64Encode == java.util.Base64 (7 byte, ada padding)");
        check(ApkExtractor.base64Encode(new byte[0]).equals(""), "base64Encode kosong -> \"\"");
        check(ApkExtractor.base64Encode("Hi".getBytes(StandardCharsets.UTF_8)).equals("SGk="),
                "base64Encode \"Hi\" -> SGk=");

        System.out.println("== (B) Packaging .apks TANPA sign ulang (byte SAMA dengan aslinya) ==");
        File fakeBase = new File(work, "base.apk");
        File fakeSplit = new File(work, "split_config.arm64_v8a.apk");
        byte[] baseBytes = "FAKE-BASE-APK-CONTENT-0123456789".getBytes(StandardCharsets.UTF_8);
        byte[] splitBytes = new byte[5000];
        for (int i = 0; i < splitBytes.length; i++) splitBytes[i] = (byte) (i % 251);
        writeFile(fakeBase, baseBytes);
        writeFile(fakeSplit, splitBytes);
        File outApks = new File(work, "Mobile_Bus_Simulator_1.0.9.apks");
        List<File> parts = Arrays.asList(fakeBase, fakeSplit);
        ApkExtractor.buildApks(parts, outApks);
        check(outApks.isFile() && outApks.length() > 0, ".apks hasil build ada + tidak kosong");
        check(Arrays.equals(readZipEntry(outApks, "base.apk"), baseBytes),
                "entry base.apk: byte SAMA PERSIS dengan APK asli (tanpa sign ulang)");
        check(Arrays.equals(readZipEntry(outApks, "split_config.arm64_v8a.apk"), splitBytes),
                "entry split: byte SAMA PERSIS dengan APK asli");
        // Satu APK saja (tanpa split) + nama entry ganda.
        File outSingle = new File(work, "single.apks");
        ApkExtractor.buildApks(Arrays.asList(fakeBase), outSingle);
        check(Arrays.equals(readZipEntry(outSingle, "base.apk"), baseBytes),
                ".apks satu APK (tanpa split) tetap byte-identik");
        File dupA = new File(work, "dup1/base.apk");
        File dupB = new File(work, "dup2/base.apk");
        writeFile(dupA, "AAA".getBytes(StandardCharsets.UTF_8));
        writeFile(dupB, "BBBB".getBytes(StandardCharsets.UTF_8));
        File outDup = new File(work, "dup.apks");
        ApkExtractor.buildApks(Arrays.asList(dupA, dupB), outDup);
        check(Arrays.equals(readZipEntry(outDup, "base.apk"), "AAA".getBytes(StandardCharsets.UTF_8))
                        && Arrays.equals(readZipEntry(outDup, "base-2.apk"), "BBBB".getBytes(StandardCharsets.UTF_8)),
                "nama entry ganda -> entry kedua jadi base-2.apk (tidak tertimpa)");
        boolean emptyFailed = false;
        try {
            ApkExtractor.buildApks(new ArrayList<File>(), new File(work, "empty.apks"));
        } catch (Exception e) {
            emptyFailed = true;
        }
        check(emptyFailed, "buildApks daftar kosong -> exception (bukan file kosong)");
        boolean missingFailed = false;
        try {
            ApkExtractor.buildApks(Arrays.asList(new File(work, "tidak-ada.apk")), new File(work, "x.apks"));
        } catch (Exception e) {
            missingFailed = true;
        }
        check(missingFailed, "buildApks APK hilang -> exception");
        check(!extractorCode.contains("ApkSigner") && !extractorCode.contains("doSign")
                        && !extractorCode.contains("signApk"),
                "ApkExtractor: TIDAK ada pemanggilan sign (tanpa sign ulang)");

        System.out.println("== (C) Verifikasi tanda tangan (toggle Preferensi) ==");
        // APK sintetis BERTANDA TANGAN: MANIFEST.MF berisi digest SHA-256
        // tiap entry + file .SF di META-INF.
        byte[] manBytes = "MANIFEST-BYTES-ANDROID".getBytes(StandardCharsets.UTF_8);
        byte[] dexBytes = "DEX-BYTES-CLASSES".getBytes(StandardCharsets.UTF_8);
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        String manDigest = Base64.getEncoder().encodeToString(md.digest(manBytes));
        md.reset();
        String dexDigest = Base64.getEncoder().encodeToString(md.digest(dexBytes));
        String manifestText = "Manifest-Version: 1.0\r\nCreated-By: ApkExtractorTest\r\n\r\n"
                + "Name: AndroidManifest.xml\r\nSHA-256-Digest: " + manDigest + "\r\n\r\n"
                + "Name: classes.dex\r\nSHA-256-Digest: " + dexDigest + "\r\n";
        File signedApk = new File(work, "signed.apk");
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(signedApk));
        zos.putNextEntry(new ZipEntry("AndroidManifest.xml"));
        zos.write(manBytes);
        zos.closeEntry();
        zos.putNextEntry(new ZipEntry("classes.dex"));
        zos.write(dexBytes);
        zos.closeEntry();
        zos.putNextEntry(new ZipEntry("META-INF/MANIFEST.MF"));
        zos.write(manifestText.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
        zos.putNextEntry(new ZipEntry("META-INF/CERT.SF"));
        zos.write("Signature-Version: 1.0\r\n".getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
        zos.close();
        ApkExtractor.SignatureResult r = ApkExtractor.verifyApkSignature(signedApk);
        check(r.ok && "OK".equals(r.status), "APK bertanda tangan valid -> OK (" + r.detail + ")");
        // APK dirusak: isi classes.dex diubah, manifest tetap -> DIGEST_MISMATCH.
        File tamperedApk = new File(work, "tampered.apk");
        zos = new ZipOutputStream(new FileOutputStream(tamperedApk));
        zos.putNextEntry(new ZipEntry("AndroidManifest.xml"));
        zos.write(manBytes);
        zos.closeEntry();
        zos.putNextEntry(new ZipEntry("classes.dex"));
        zos.write("DEX-BYTES-DIRUSAK".getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
        zos.putNextEntry(new ZipEntry("META-INF/MANIFEST.MF"));
        zos.write(manifestText.getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
        zos.putNextEntry(new ZipEntry("META-INF/CERT.SF"));
        zos.write("Signature-Version: 1.0\r\n".getBytes(StandardCharsets.UTF_8));
        zos.closeEntry();
        zos.close();
        r = ApkExtractor.verifyApkSignature(tamperedApk);
        check(!r.ok && "DIGEST_MISMATCH".equals(r.status), "APK dirusak -> DIGEST_MISMATCH");
        // APK tanpa META-INF -> NO_SIGNATURE.
        File unsignedApk = new File(work, "unsigned.apk");
        zos = new ZipOutputStream(new FileOutputStream(unsignedApk));
        zos.putNextEntry(new ZipEntry("AndroidManifest.xml"));
        zos.write(manBytes);
        zos.closeEntry();
        zos.close();
        r = ApkExtractor.verifyApkSignature(unsignedApk);
        check(!r.ok && "NO_SIGNATURE".equals(r.status), "APK tanpa META-INF -> NO_SIGNATURE");
        // Bukan ZIP -> NOT_A_ZIP.
        File notZip = new File(work, "notzip.apk");
        writeFile(notZip, "bukan zip sama sekali".getBytes(StandardCharsets.UTF_8));
        r = ApkExtractor.verifyApkSignature(notZip);
        check(!r.ok && "NOT_A_ZIP".equals(r.status), "file bukan ZIP -> NOT_A_ZIP");

        System.out.println("== (D1) Layout: layar + drawer + Beranda + komponen ==");
        check(layout.contains("android:id=\"@+id/layoutApkExtractor\""),
                "layout: root layar layoutApkExtractor ada");
        check(layout.contains("android:id=\"@+id/drawerItemApkExtractor\""),
                "layout: drawerItemApkExtractor ada");
        int drBlank = layout.indexOf("android:id=\"@+id/drawerItemBlankMessage\"");
        int drApk = layout.indexOf("android:id=\"@+id/drawerItemApkExtractor\"");
        int drDiv2 = layout.indexOf("android:id=\"@+id/drawerDivider2\"");
        check(drBlank > 0 && drApk > drBlank && drDiv2 > drApk,
                "drawer: APK Extractor setelah Blank Message, sebelum divider2 (kelompok fitur)");
        check(layout.contains("android:id=\"@+id/cardHomeApkExtractor\""),
                "layout: cardHomeApkExtractor ada di Beranda");
        int homeBlank = layout.indexOf("android:id=\"@+id/cardHomeBlankMessage\"");
        int homeApk = layout.indexOf("android:id=\"@+id/cardHomeApkExtractor\"");
        check(homeBlank > 0 && homeApk > homeBlank,
                "Beranda: baris APK Extractor setelah Blank Message");
        String homeCardBlock = openTagBlock(layout, "LinearLayout", "cardHomeApkExtractor");
        check(homeCardBlock.contains("android:clickable=\"true\"")
                        && homeCardBlock.contains("android:padding=\"16dp\""),
                "Beranda: kartu APK Extractor bisa diketuk + padding 16dp (selaras v4.0)");
        check(layout.contains("android:id=\"@+id/tvApkBack\"")
                        && layout.contains("android:id=\"@+id/tvApkTitle\"")
                        && layout.contains("android:id=\"@+id/tvApkSearchIcon\"")
                        && layout.contains("android:id=\"@+id/tvApkMenuIcon\""),
                "layout: top bar dalam layar (kembali + judul + cari + titik tiga) ada");
        check(layout.contains("android:id=\"@+id/tvApkTabUser\"")
                        && layout.contains("android:id=\"@+id/tvApkTabSystem\""),
                "layout: dua TAB (APLIKASI PENGGUNA / APLIKASI SISTEM) ada");
        check(layout.contains("android:id=\"@+id/etApkSearch\"")
                        && layout.contains("android:id=\"@+id/lvApkApps\""),
                "layout: kolom cari + ListView daftar aplikasi ada");
        String btnBlock = elementBlock(layout, "Button", "btnApkExtract");
        check(!btnBlock.isEmpty() && btnBlock.contains("android:minHeight=\"48dp\"")
                        && btnBlock.contains("android:text=\"@string/apk_extract\""),
                "layout: tombol Extract minHeight 48dp + string apk_extract");
        check(layout.contains("android:id=\"@+id/tvApkLog\"")
                        && layout.contains("android:id=\"@+id/tvApkLogHeader\""),
                "layout: log per layar (tvApkLog + header) ada");
        // Log PALING BAWAH layar: tvApkLog setelah btnApkExtract di file layout.
        int btnIdx = layout.indexOf("android:id=\"@+id/btnApkExtract\"");
        int logIdx = layout.indexOf("android:id=\"@+id/tvApkLog\"");
        check(btnIdx > 0 && logIdx > btnIdx, "layout: log di PALING BAWAH (setelah tombol Extract)");
        check(!layout.contains("btnApkSign"), "layout: TIDAK ADA tombol Sign di layar ini");
        Matcher hbm = Pattern.compile("android:background=\"(#[0-9A-Fa-f]+)\"").matcher(layout);
        boolean hardBgOk = true;
        while (hbm.find()) {
            // #80000000 = overlay drawer (sudah ada sejak v1.7, diizinkan).
            if (!"#80000000".equalsIgnoreCase(hbm.group(1))) hardBgOk = false;
        }
        check(hardBgOk, "layout: tidak ada background hardcode baru (kecuali overlay #80000000)");

        System.out.println("== (D2) MainActivity: layar + log per layar + muat background ==");
        check(mainCode.contains("SCREEN_APK_EXTRACTOR = 5"), "MainActivity: SCREEN_APK_EXTRACTOR = 5");
        check(mainCode.contains("LOG_APK = 3"), "MainActivity: LOG_APK = 3");
        check(mainCode.contains("private void logApk(final String s)"), "MainActivity: logApk() ada");
        String logToBody = methodBody(mainCode, "private void logTo(final int target, final String s)");
        check(logToBody.contains("LOG_APK") && logToBody.contains("tvApkLog")
                        && logToBody.contains("logApkBuffer"),
                "logTo(): cabang LOG_APK -> tvApkLog/logApkBuffer");
        String clearBody = methodBody(mainCode, "private void clearLogOnUi(final int target)");
        check(clearBody.contains("LOG_APK"), "clearLogOnUi(): cabang LOG_APK ada");
        check(methodBody(mainCode, "private void clearAllLogsOnUi()").contains("LOG_APK"),
                "clearAllLogsOnUi(): log APK ikut dibersihkan (reset)");
        String extractBody = methodBody(mainCode, "private void doApkExtract()");
        check(!extractBody.isEmpty(), "MainActivity: doApkExtract() ada");
        check(extractBody.contains("clearLog(LOG_APK)"),
                "doApkExtract(): log dibersihkan saat job baru dimulai (pola v3.8)");
        check(extractBody.contains("ApkExtractor.buildApks"),
                "doApkExtract(): memakai ApkExtractor.buildApks");
        check(!extractBody.contains("doSign") && !extractBody.contains("ApkSigner"),
                "doApkExtract(): TIDAK ada langkah Sign (keputusan user)");
        check(extractBody.contains("KIND_EXTRACT_APK"),
                "doApkExtract(): simpan via saveToModdingGames + KIND_EXTRACT_APK (retry SAF)");
        String loadBody = methodBody(mainCode, "private void loadApkApps()");
        check(!loadBody.isEmpty() && loadBody.contains("runBg(")
                        && loadBody.contains("getInstalledApplications"),
                "loadApkApps(): PackageManager di background thread (runBg)");
        check(loadBody.contains("runOnUiThread"), "loadApkApps(): hasil diposting ke UI thread");
        check(loadBody.contains("ApkExtractor.isSystemApp"), "loadApkApps(): isSystemApp untuk tab");
        check(mainCode.contains("showScreen(SCREEN_APK_EXTRACTOR)"),
                "MainActivity: drawer + Beranda membuka SCREEN_APK_EXTRACTOR");
        String showBody = methodBody(mainCode, "private void showScreen(final int screen)");
        check(showBody.contains("layoutApkExtractor") && showBody.contains("loadApkApps()"),
                "showScreen(): visibilitas layoutApkExtractor + muat malas (lazy)");
        check(showBody.contains("apk_top_title"), "showScreen(): judul top bar APK Extractor");
        String retryBody = methodBody(mainCode, "private void retryPendingSave(SaveLocation.PendingSave p)");
        check(retryBody.contains("KIND_EXTRACT_APK"), "retryPendingSave(): cabang KIND_EXTRACT_APK ada");
        check(mainCode.contains("REQ_PICK_APK_FOLDER"), "MainActivity: REQ_PICK_APK_FOLDER ada");
        check(mainCode.contains("private void initApkExtractor()"), "MainActivity: initApkExtractor() ada");
        check(mainCode.contains("private void showApkPrefsDialog()"), "MainActivity: showApkPrefsDialog() ada");
        String prefsBody = methodBody(mainCode, "private void showApkPrefsDialog()");
        check(prefsBody.contains("PREF_NAME_PATTERN") && prefsBody.contains("PREF_VERIFY_SIGNATURE")
                        && prefsBody.contains("PREF_SAVE_FOLDER_URI"),
                "Preferensi: pola nama + toggle verifikasi + jalur folder (3 prefs)");
        check(prefsBody.contains("ACTION_OPEN_DOCUMENT_TREE"),
                "Preferensi: pilih folder via ACTION_OPEN_DOCUMENT_TREE");
        check(mainCode.contains("private void styleApkTabs()"), "MainActivity: styleApkTabs() ada");
        check(methodBody(mainCode, "private void updateDrawerActiveItem()")
                        .contains("drawerItemApkExtractor"),
                "updateDrawerActiveItem(): penanda aktif APK Extractor");
        String homeViewsBody = methodBody(mainCode, "private void styleHomeViews()");
        check(homeViewsBody.contains("cardHomeApkExtractor")
                        && homeViewsBody.contains("tvHomeApkExtractorTitle")
                        && homeViewsBody.contains("tvHomeApkExtractorDesc"),
                "styleHomeViews(): baris APK Extractor ikut tema (pengaman v3.7)");

        System.out.println("== (D3) ThemeManager: array ID mencakup view baru ==");
        check(methodBody(themeCode, "private static final int[] HOME_ROW_IDS").contains("cardHomeApkExtractor"),
                "HOME_ROW_IDS: cardHomeApkExtractor ada");
        String cards = methodBody(themeCode, "private static final int[] CARD_VIEW_IDS");
        check(cards.contains("cardApkAction") && cards.contains("cardApkLog"),
                "CARD_VIEW_IDS: cardApkAction + cardApkLog ada");
        check(methodBody(themeCode, "private static final int[] SECONDARY_TEXT_IDS")
                        .contains("tvHomeApkExtractorDesc"),
                "SECONDARY_TEXT_IDS: tvHomeApkExtractorDesc ada");
        check(methodBody(themeCode, "private static final int[] LOG_VIEW_IDS").contains("tvApkLog"),
                "LOG_VIEW_IDS: tvApkLog ada");
        check(methodBody(themeCode, "public static final int[] DRAWER_ITEM_IDS")
                        .contains("drawerItemApkExtractor"),
                "DRAWER_ITEM_IDS: drawerItemApkExtractor ada");
        check(methodBody(themeCode, "public static final int[] DRAWER_SCREEN_ITEM_IDS")
                        .contains("drawerItemApkExtractor"),
                "DRAWER_SCREEN_ITEM_IDS: drawerItemApkExtractor ada");

        System.out.println("== (D4) String baru: paritas id=en + refreshLanguage + refreshTheme ==");
        Set<String> idKeys = stringKeys(idStr);
        Set<String> enKeys = stringKeys(enStr);
        check(idKeys.equals(enKeys), "paritas string id == en (tidak ada kunci hilang)");
        check(idKeys.size() == 974, "jumlah string 974 (822 v4.21 + 43 Anti-Split v4.22 + 1 Tampilkan v4.25)");
        String[] newKeys = {"drawer_item_apk_extractor", "home_item_apk_title", "home_item_apk_desc",
                "apk_top_title", "apk_screen_title", "apk_tab_user", "apk_tab_system",
                "apk_search_hint", "apk_loading", "apk_loaded", "apk_selected", "apk_extract",
                "apk_no_apps", "apk_no_selection", "apk_menu_sort", "apk_menu_sort_name",
                "apk_menu_sort_size", "apk_menu_sort_date", "apk_menu_select_all", "apk_menu_prefs",
                "apk_prefs_title", "apk_prefs_folder", "apk_prefs_pick_folder", "apk_prefs_pattern",
                "apk_prefs_pattern_legend", "apk_prefs_other", "apk_prefs_verify",
                "apk_prefs_cancel", "apk_prefs_ok", "apk_extract_mulai", "apk_extract_app",
                "apk_extract_ok", "apk_extract_gagal", "apk_extract_selesai", "apk_verify_ok",
                "apk_verify_gagal", "apk_verify_dilewati", "apk_folder_dipilih", "apk_gagal_muat",
                "apk_folder_kustom_gagal", "apk_extract_tersimpan", "apk_extract_gagal_simpan"};
        check(newKeys.length == 42, "42 string baru v4.3 (dihitung)");
        boolean allNew = true;
        for (String k : newKeys) {
            String idVal = stringValue(idStr, k);
            String enVal = stringValue(enStr, k);
            if (idVal == null || idVal.trim().isEmpty() || enVal == null || enVal.trim().isEmpty()) {
                allNew = false;
                System.out.println("       string baru hilang/kosong: " + k);
            }
        }
        check(allNew, "42 string baru: ada id+en, isi tidak kosong");
        String refBody = methodBody(mainCode, "private void refreshLanguage()");
        String[] refIds = {"drawerItemApkExtractor", "tvHomeApkExtractorTitle", "tvHomeApkExtractorDesc",
                "tvApkTitle", "tvApkTabUser", "tvApkTabSystem", "etApkSearch",
                "btnApkExtract", "tvApkLogHeader"};
        boolean refOk = true;
        for (String id : refIds) {
            if (!refBody.contains("R.id." + id)) {
                refOk = false;
                System.out.println("       refreshLanguage tidak mencakup: " + id);
            }
        }
        check(refOk, "refreshLanguage mencakup SEMUA teks statis baru APK Extractor");
        String themeRefresh = methodBody(mainCode, "private void refreshTheme()");
        check(themeRefresh.contains("styleApkTabs()"), "refreshTheme(): memanggil styleApkTabs()");

        System.out.println("== (D5) Manifest + build.sh: izin + versi 40/4.9 ==");
        check(manifest.contains("android.permission.QUERY_ALL_PACKAGES"),
                "manifest: izin QUERY_ALL_PACKAGES ada");
        check(manifest.contains("android:versionCode=\"59\""), "manifest versionCode 39");
        check(manifest.contains("android:versionName=\"4.28\""), "manifest versionName 4.3");
        check(manifest.contains("package=\"com.moddingtools.patcher\""), "manifest package tetap");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"), "build.sh OUT_APK v4.8");
        check(buildSh.contains("--version-code 59 --version-name 4.28"), "build.sh flag link 40/4.9");

        System.out.println();
        System.out.println("ApkExtractorTest: " + checks + " checks, " + fails + " FAIL");
        if (fails > 0) System.exit(1);
        System.out.println("ApkExtractorTest: ALL OK");
    }
}
