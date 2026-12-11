import com.moddingtools.patcher.ApkExtractor;
import com.moddingtools.patcher.SaveLocation;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Harness host untuk perbaikan ekstensi ganda ".apks.apk" v4.7 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni + baca file, tanpa HP):
 *   javac -encoding UTF-8 -d build/test-classes \
 *     src/com/moddingtools/patcher/SaveLocation.java \
 *     src/com/moddingtools/patcher/ApkExtractor.java \
 *     test/ApkExtractorExtensionTest.java
 *   java -cp build/test-classes ApkExtractorExtensionTest
 *
 * Latar (laporan user 2026-12-11 + foto): file hasil APK Extractor bernama
 * "1DM+_20.0.apks.apk" — ekstensinya dobel, seharusnya ".apks" saja.
 * Diagnosis dari kode: applyNamePattern() sudah benar menghasilkan
 * "1DM+_20.0.apks"; yang merusak adalah DocumentsContract.createDocument()
 * dengan MIME "application/vnd.android.package-archive" — provider SAF
 * menambahkan akhiran ".apk" karena nama tidak berakhir ".apk"
 * (".apks" != ".apk"). Terjadi di DUA tempat: saveApkToCustomFolder()
 * (jalur folder kustom SAF) dan cabang SAF saveToModdingGames()
 * (jalur folder default + retry PendingSave KIND_EXTRACT_APK).
 *
 * Yang diuji:
 *  (A) POLA NAMA — applyNamePattern("{AN}_{AV}.apks", 1DM+ 20.0) ->
 *      "1DM+_20.0.apks" (tanpa ".apk" tambahan); pola tanpa .apks tetap
 *      ditambahi ".apks" sekali, bukan dua kali.
 *  (B) PEMILIHAN MIME (SaveLocation.mimeForSave) — ".apks" ->
 *      "application/octet-stream" (provider TIDAK menambahkan akhiran);
 *      ".apk" -> "application/vnd.android.package-archive" (perilaku
 *      simpan mod tidak berubah); case-insensitive; null/kosong dan
 *      nama lain (.idsig/.txt/.zip) -> octet-stream.
 *  (C) STATIS WIRING — kedua call site createDocument untuk simpan
 *      (saveApkToCustomFolder + cabang SAF saveToModdingGames) memakai
 *      SaveLocation.mimeForSave(displayName); TIDAK ADA lagi createDocument
 *      dengan MIME APK hardcode di MainActivity; jalur retry PendingSave
 *      KIND_EXTRACT_APK memanggil saveToModdingGames (jadi ikut perbaikan);
 *      jalur salin file ekstrak (mimeForFileName) sudah octet-stream
 *      untuk .apks; TIDAK ADA "application/zip" untuk .apks di mana pun.
 *  (D) VERSI — AndroidManifest.xml 40/4.9 + flag build.sh 40/4.9.
 */
public class ApkExtractorExtensionTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (!ok) {
            fails++;
            System.out.println("FAIL: " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    /** Jumlah kemunculan substring (non-overlapping). */
    static int count(String src, String sub) {
        int n = 0, i = 0;
        while ((i = src.indexOf(sub, i)) >= 0) {
            n++;
            i += sub.length();
        }
        return n;
    }

    static ApkExtractor.AppEntry entry(String label, String pkg, String ver) {
        return new ApkExtractor.AppEntry(label, pkg, ver, 1,
                "/data/app/" + pkg + "/base.apk", new String[0],
                1000L, 0L, 0L, false);
    }

    public static void main(String[] args) throws Exception {
        String base = "/home/hatch/workspace/il2cpp-patcher-app/";
        String main = read(base + "src/com/moddingtools/patcher/MainActivity.java");
        String saveLoc = read(base + "src/com/moddingtools/patcher/SaveLocation.java");
        String manifest = read(base + "AndroidManifest.xml");
        String buildSh = read(base + "build.sh");

        System.out.println("== (A) Pola nama hasil extract ==");
        ApkExtractor.AppEntry dm = entry("1DM+", "idm.internet.download.manager.plus", "20.0");
        check("1DM+_20.0.apks".equals(
                ApkExtractor.applyNamePattern("{AN}_{AV}.apks", dm)),
                "pola default 1DM+ -> \"1DM+_20.0.apks\" (tanpa .apk tambahan)");
        check(!ApkExtractor.applyNamePattern("{AN}_{AV}.apks", dm).endsWith(".apks.apk"),
                "hasil TIDAK berakhiran \".apks.apk\"");
        check("1DM+_20.0.apks".equals(
                ApkExtractor.applyNamePattern("{AN}_{AV}", dm)),
                "pola tanpa .apks -> tetap ditambahi \".apks\" sekali");
        check("MBS_1.0.9.apks".equals(ApkExtractor.applyNamePattern(
                "{AN}_{AV}.apks", entry("MBS", "com.Locos.MBS", "1.0.9"))),
                "pola default MBS -> \"MBS_1.0.9.apks\"");
        check("WhatsApp_2.26.49.7.apks".equals(ApkExtractor.applyNamePattern(
                "{AN}_{AV}.apks", entry("WhatsApp", "com.whatsapp", "2.26.49.7"))),
                "pola default WhatsApp -> \"WhatsApp_2.26.49.7.apks\"");

        System.out.println("== (B) Pemilihan MIME untuk createDocument ==");
        check("application/octet-stream".equals(
                SaveLocation.mimeForSave("1DM+_20.0.apks")),
                "\".apks\" -> octet-stream (provider tidak tambah akhiran)");
        check("application/octet-stream".equals(
                SaveLocation.mimeForSave("MBS_1.0.9.APKS")),
                "\".APKS\" (kapital) -> octet-stream (case-insensitive)");
        check("application/vnd.android.package-archive".equals(
                SaveLocation.mimeForSave("Mobile_Bus_Simulator_1.0.9-mod.apk")),
                "\".apk\" mod -> MIME APK (perilaku simpan mod tidak berubah)");
        check("application/vnd.android.package-archive".equals(
                SaveLocation.mimeForSave("app.APK")),
                "\".APK\" (kapital) -> MIME APK (case-insensitive)");
        check("application/octet-stream".equals(
                SaveLocation.mimeForSave("signed.apk.idsig")),
                "\".apk.idsig\" -> octet-stream (bukan MIME APK)");
        check("application/octet-stream".equals(
                SaveLocation.mimeForSave("offsets.txt")),
                "\".txt\" -> octet-stream (SAF tidak tambah .apk)");
        check("application/octet-stream".equals(
                SaveLocation.mimeForSave("dump.zip")),
                "\".zip\" -> octet-stream (SAF tidak tambah .apk)");
        check("application/octet-stream".equals(SaveLocation.mimeForSave(null)),
                "null -> octet-stream (tidak crash)");
        check("application/octet-stream".equals(SaveLocation.mimeForSave("")),
                "kosong -> octet-stream");
        check("application/octet-stream".equals(SaveLocation.mimeForSave("app")),
                "tanpa ekstensi -> octet-stream");

        System.out.println("== (C) Statis wiring createDocument ==");
        // Kedua call site simpan memakai mimeForSave(displayName).
        check(count(main, "SaveLocation.mimeForSave(displayName)") == 3,
                "tiga call site createDocument simpan memakai mimeForSave(displayName) (v4.22 +folder Anti-Split)");
        check(main.contains("SaveLocation.mimeForSave(displayName), displayName"),
                "createDocument dipanggil dengan mimeForSave(displayName), displayName");
        // TIDAK ADA lagi MIME APK hardcode di createDocument.
        int apkMimeUses = count(main, "\"application/vnd.android.package-archive\"");
        check(apkMimeUses == 6,
                "MIME APK hardcode tinggal 6 (v4.22 +picker Anti-Split) (semua EXTRA_MIME_TYPES picker, bukan createDocument): "
                        + apkMimeUses);
        check(!main.contains("createDocument(getContentResolver(), parent,\n"
                        + "                \"application/vnd.android.package-archive\""),
                "tidak ada createDocument dengan MIME APK hardcode");
        // Jalur retry PendingSave KIND_EXTRACT_APK lewat saveToModdingGames.
        int retry = main.indexOf("KIND_EXTRACT_APK.equals(p.kind)");
        check(retry >= 0, "retry PendingSave KIND_EXTRACT_APK ada");
        check(retry >= 0 && main.indexOf("saveToModdingGames(", retry) > retry
                        && main.indexOf("saveToModdingGames(", retry) - retry < 600,
                "retry KIND_EXTRACT_APK memanggil saveToModdingGames (ikut perbaikan v4.7)");
        // Jalur salin file ekstrak (Feature 1b) sudah aman untuk .apks.
        check(main.contains("mimeForFileName(name), name"),
                "salin file ekstrak memakai mimeForFileName (default octet-stream)");
        // "application/zip" tidak pernah dipakai untuk .apks.
        check(!saveLoc.contains(".apks") || saveLoc.contains("JANGAN pakai \"application/zip\""),
                "SaveLocation mendokumentasikan larangan application/zip untuk .apks");
        check(count(main, "application/zip") >= 0
                && !main.contains("endsWith(\".apks\")) return \"application/zip\""),
                "tidak ada pemetaan .apks -> application/zip di MainActivity");

        System.out.println("== (D) Versi 40/4.9 ==");
        check(manifest.contains("android:versionCode=\"59\"")
                        && manifest.contains("android:versionName=\"4.28\""),
                "AndroidManifest.xml 40/4.9");
        check(buildSh.contains("--version-code 59 --version-name 4.28"),
                "flag build.sh 40/4.9");

        System.out.println();
        if (fails == 0) {
            System.out.println("ApkExtractorExtensionTest: ALL OK (" + checks + " cek)");
        } else {
            System.out.println("ApkExtractorExtensionTest: " + fails + " FAIL dari " + checks + " cek");
            System.exit(1);
        }
    }
}
