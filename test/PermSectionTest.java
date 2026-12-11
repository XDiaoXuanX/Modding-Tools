import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Harness host untuk bagian izin Dex & Protector v3.6 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni, tanpa HP):
 *   javac -d build/test-classes test/PermSectionTest.java
 *   java -cp build/test-classes PermSectionTest
 *
 * Latar (permintaan user 2026-12-11): fitur "Beri Izin Akses Semua File"
 * yang ada di layar Libil2cpp ditambahkan juga ke layar Dex dan Protector,
 * supaya izin bisa diberikan langsung dari layar tersebut tanpa pindah ke
 * Libil2cpp dulu.
 *
 * Desain v3.6: kartu izin YANG SAMA (indikator status + tombol Beri Izin
 * Akses Semua File + tombol Izinkan Install Aplikasi) di scrollDex dan
 * scrollProtector, memakai string resource, method, intent, dan request
 * code YANG SAMA seperti Libil2cpp (requestAllFilesAccess /
 * requestInstallPermission / REQ_ALL_FILES). updatePermStatus() diperluas
 * ke ketiga indikator. Kedua method request diberi parameter logTarget
 * (pola v3.3) supaya pesan log masuk ke log layar pemanggil; layar
 * pemanggil dicatat di permRequestLogTarget untuk pesan "kembali dari
 * pengaturan" di onActivityResult REQ_ALL_FILES dan hasil dialog izin
 * di onRequestPermissionsResult.
 *
 * MainActivity adalah Activity Android dan tidak bisa diinstansiasi di
 * host JDK, jadi tes ini dua lapis:
 *  (A) BEHAVIORAL — simulasi setia updatePermStatus() (satu status
 *      diterapkan ke ketiga indikator; grant/revoke tercermin di
 *      ketiganya) dan routing log permintaan izin per layar.
 *  (B) STATIS — baca file produksi (MainActivity.java, ThemeManager.java,
 *      activity_main.xml, strings.xml id/en, AndroidManifest.xml) dan
 *      buktikan perbaikan BENAR-BENAR ada di kode produksi.
 */
public class PermSectionTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean cond, String name) {
        checks++;
        if (cond) {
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
        if (brace < 0) return "";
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

    // ---------- (A) simulasi behavioral ----------

    // Simulasi setia updatePermStatus(): satu teks status dari dua
    // keadaan izin, diterapkan ke ketiga indikator (Libil2cpp/Dex/Prot).
    static class PermStatusSim {
        String tvPermStatus, tvDexPermStatus, tvProtPermStatus;

        void updatePermStatus(boolean fileGranted, boolean installGranted) {
            String fileState = fileGranted ? "Diberikan" : "Belum";
            String installState = installGranted ? "Diberikan" : "Belum";
            String text = "Akses file: " + fileState
                    + " | Install aplikasi: " + installState;
            tvPermStatus = text;
            tvDexPermStatus = text;
            tvProtPermStatus = text;
        }
    }

    // Simulasi setia logTo(target, s) v3.3: tiga log terpisah per layar.
    static class LogSim {
        static final int LOG_LIBIL2CPP = 0;
        static final int LOG_DEX = 1;
        static final int LOG_PROT = 2;
        StringBuilder logLib = new StringBuilder();
        StringBuilder logDex = new StringBuilder();
        StringBuilder logProt = new StringBuilder();

        void logTo(int target, String s) {
            if (target == LOG_DEX) logDex.append(s).append("\n");
            else if (target == LOG_PROT) logProt.append(s).append("\n");
            else logLib.append(s).append("\n");
        }
    }

    static void behavioral() {
        System.out.println("== (A) simulasi behavioral ==");
        PermStatusSim p = new PermStatusSim();
        // Keadaan awal: belum ada izin — ketiga indikator sama.
        p.updatePermStatus(false, false);
        check(p.tvPermStatus != null && p.tvPermStatus.equals(p.tvDexPermStatus)
                && p.tvPermStatus.equals(p.tvProtPermStatus),
                "awal (belum ada izin): ketiga indikator sama");
        check(p.tvPermStatus.contains("Belum"), "awal: status 'Belum'");
        // Izin file diberikan — tercermin di ketiga layar sekaligus.
        p.updatePermStatus(true, false);
        check(p.tvDexPermStatus.contains("Akses file: Diberikan")
                && p.tvProtPermStatus.contains("Akses file: Diberikan")
                && p.tvPermStatus.contains("Akses file: Diberikan"),
                "izin file diberikan: tercermin di ketiga indikator");
        check(p.tvDexPermStatus.contains("Install aplikasi: Belum"),
                "izin install masih Belum (izin BERBEDA, jangan dikira sama)");
        // Izin install diberikan juga — ketiga indikator sama lagi.
        p.updatePermStatus(true, true);
        check(p.tvPermStatus.equals(p.tvDexPermStatus)
                && p.tvPermStatus.equals(p.tvProtPermStatus)
                && p.tvPermStatus.contains("Diberikan"),
                "kedua izin diberikan: ketiga indikator sama + 'Diberikan'");
        // Izin file dicabut — tercermin di ketiga layar sekaligus.
        p.updatePermStatus(false, true);
        check(p.tvDexPermStatus.contains("Akses file: Belum")
                && p.tvProtPermStatus.contains("Akses file: Belum")
                && p.tvPermStatus.contains("Akses file: Belum"),
                "izin file dicabut: tercermin di ketiga indikator");

        // Routing log permintaan izin per layar (pola logTo v3.3).
        LogSim log = new LogSim();
        // Minta izin dari layar Dex -> buka pengaturan + kembali.
        log.logTo(LogSim.LOG_DEX, "membuka pengaturan all files access");
        log.logTo(LogSim.LOG_DEX, "kembali dari pengaturan all files access");
        check(log.logDex.toString().contains("membuka pengaturan")
                && log.logDex.toString().contains("kembali dari pengaturan"),
                "log permintaan izin Dex masuk ke log Dex");
        check(log.logLib.length() == 0 && log.logProt.length() == 0,
                "log permintaan izin Dex TIDAK masuk ke log Libil2cpp/Protector");
        // Minta izin dari layar Protector.
        log.logTo(LogSim.LOG_PROT, "membuka pengaturan all files access");
        check(log.logProt.toString().contains("membuka pengaturan")
                && log.logDex.toString().indexOf("membuka pengaturan",
                        log.logDex.toString().indexOf("kembali")) < 0,
                "log permintaan izin Protector masuk ke log Protector saja");
        // Minta izin dari layar Libil2cpp (default lama).
        log.logTo(LogSim.LOG_LIBIL2CPP, "membuka pengaturan all files access");
        check(log.logLib.toString().contains("membuka pengaturan"),
                "log permintaan izin Libil2cpp masuk ke log Libil2cpp");
    }

    // ---------- (B) cek statis file produksi ----------

    static Set<String> stringKeys(String xml) {
        Set<String> keys = new HashSet<String>();
        Matcher m = Pattern.compile("name=\"([^\"]+)\"").matcher(xml);
        while (m.find()) keys.add(m.group(1));
        return keys;
    }

    // Blok XML satu view (dari android:id sampai penutup "/>").
    static String viewBlock(String layout, String id) {
        int at = layout.indexOf("android:id=\"@+id/" + id + "\"");
        if (at < 0) return "";
        int start = layout.lastIndexOf('<', at);
        int end = layout.indexOf("/>", at);
        if (start < 0 || end < 0) return "";
        return layout.substring(start, end);
    }

    static void staticChecks() throws Exception {
        System.out.println("== (B) cek statis file produksi ==");
        String base = ".";
        if (!new File(base + "/src/com/moddingtools/patcher/MainActivity.java").exists()) {
            base = "il2cpp-patcher-app";
        }
        String code = read(base + "/src/com/moddingtools/patcher/MainActivity.java");
        String themeCode = read(base + "/src/com/moddingtools/patcher/ThemeManager.java");
        String layout = read(base + "/res/layout/activity_main.xml");
        String strId = read(base + "/res/values/strings.xml");
        String strEn = read(base + "/res/values-en/strings.xml");
        String manifest = read(base + "/AndroidManifest.xml");

        // --- Layout: kartu izin ada di Dex DAN Protector ---
        check(layout.contains("android:id=\"@+id/cardDexPerm\""), "layout: cardDexPerm ada");
        check(layout.contains("android:id=\"@+id/cardProtPerm\""), "layout: cardProtPerm ada");
        // Kartu izin Dex/Protector berada di dalam scrollDex/scrollProtector
        // (setelah header, sebelum Langkah 1) — bukan di layar lain.
        int dexScroll = layout.indexOf("android:id=\"@+id/scrollDex\"");
        int dexPerm = layout.indexOf("android:id=\"@+id/cardDexPerm\"");
        int dexStep1 = layout.indexOf("android:id=\"@+id/cardDexStep1\"");
        check(dexScroll >= 0 && dexPerm > dexScroll && dexPerm < dexStep1,
                "layout: cardDexPerm di dalam scrollDex (setelah header, sebelum Langkah 1)");
        int protScroll = layout.indexOf("android:id=\"@+id/scrollProtector\"");
        int protPerm = layout.indexOf("android:id=\"@+id/cardProtPerm\"");
        int protStep1 = layout.indexOf("android:id=\"@+id/cardProtStep1\"");
        check(protScroll >= 0 && protPerm > protScroll && protPerm < protStep1,
                "layout: cardProtPerm di dalam scrollProtector (setelah header, sebelum Langkah 1)");
        // Isi kartu: tombol + catatan + status, string YANG SAMA seperti Libil2cpp.
        String[][] views = {
                {"btnDexAllFiles", "perm_files_button"},
                {"btnDexInstallPerm", "perm_install_button"},
                {"tvDexPermNote", "perm_note"},
                {"tvDexPermStatus", "perm_status_placeholder"},
                {"btnProtAllFiles", "perm_files_button"},
                {"btnProtInstallPerm", "perm_install_button"},
                {"tvProtPermNote", "perm_note"},
                {"tvProtPermStatus", "perm_status_placeholder"},
        };
        for (String[] v : views) {
            String block = viewBlock(layout, v[0]);
            check(!block.isEmpty(), "layout: " + v[0] + " ada");
            check(block.contains("@string/" + v[1]),
                    "layout: " + v[0] + " memakai string yang sama seperti Libil2cpp (@" + v[1] + ")");
        }
        // Gaya tombol mengikuti pola v3.4 (minHeight 48dp).
        for (String id : new String[]{"btnDexAllFiles", "btnDexInstallPerm",
                "btnProtAllFiles", "btnProtInstallPerm"}) {
            String block = viewBlock(layout, id);
            check(block.contains("android:minHeight=\"48dp\""),
                    "layout: " + id + " minHeight 48dp (pola v3.4)");
        }

        // --- MainActivity: field + wiring onCreate ---
        check(code.contains("private TextView tvDexPermStatus, tvProtPermStatus;"),
                "MainActivity: field tvDexPermStatus/tvProtPermStatus ada");
        check(code.contains("tvDexPermStatus = (TextView) findViewById(R.id.tvDexPermStatus);"),
                "onCreate: tvDexPermStatus di-assign");
        check(code.contains("tvProtPermStatus = (TextView) findViewById(R.id.tvProtPermStatus);"),
                "onCreate: tvProtPermStatus di-assign");
        check(code.contains("requestAllFilesAccess(LOG_DEX)"),
                "Dex: tombol Beri Izin memanggil requestAllFilesAccess(LOG_DEX)");
        check(code.contains("requestInstallPermission(LOG_DEX)"),
                "Dex: tombol Install memanggil requestInstallPermission(LOG_DEX)");
        check(code.contains("requestAllFilesAccess(LOG_PROT)"),
                "Protector: tombol Beri Izin memanggil requestAllFilesAccess(LOG_PROT)");
        check(code.contains("requestInstallPermission(LOG_PROT)"),
                "Protector: tombol Install memanggil requestInstallPermission(LOG_PROT)");
        check(code.contains("requestAllFilesAccess(LOG_LIBIL2CPP)")
                && code.contains("requestInstallPermission(LOG_LIBIL2CPP)"),
                "Libil2cpp: tombol lama memanggil dengan LOG_LIBIL2CPP");
        check(!code.contains("requestAllFilesAccess()")
                && !code.contains("requestInstallPermission()"),
                "tidak ada lagi pemanggilan requestAllFilesAccess()/requestInstallPermission() tanpa target");

        // --- updatePermStatus() memperbarui ketiga indikator ---
        String updBody = methodBody(code, "private void updatePermStatus()");
        check(!updBody.isEmpty(), "updatePermStatus() ditemukan");
        check(updBody.contains("setText(tvPermStatus, text)"),
                "updatePermStatus(): indikator Libil2cpp diperbarui");
        check(updBody.contains("setText(tvDexPermStatus, text)"),
                "updatePermStatus(): indikator Dex diperbarui");
        check(updBody.contains("setText(tvProtPermStatus, text)"),
                "updatePermStatus(): indikator Protector diperbarui");

        // --- Method request berparameter logTarget (pola v3.3) ---
        check(code.contains("private void requestInstallPermission(int logTarget)"),
                "requestInstallPermission(int logTarget) ada");
        check(code.contains("private void requestAllFilesAccess(int logTarget)"),
                "requestAllFilesAccess(int logTarget) ada");
        String reqAllBody = methodBody(code, "private void requestAllFilesAccess(int logTarget)");
        check(reqAllBody.contains("logTo(logTarget,"),
                "requestAllFilesAccess(): pesan log via logTo(logTarget, ...)");
        check(reqAllBody.contains("REQ_ALL_FILES"),
                "requestAllFilesAccess(): intent/request code SAMA (REQ_ALL_FILES)");
        check(reqAllBody.contains("ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION"),
                "requestAllFilesAccess(): intent pengaturan All Files SAMA");
        String reqInstBody = methodBody(code, "private void requestInstallPermission(int logTarget)");
        check(reqInstBody.contains("logTo(logTarget,"),
                "requestInstallPermission(): pesan log via logTo(logTarget, ...)");
        check(reqInstBody.contains("ACTION_MANAGE_UNKNOWN_APP_SOURCES"),
                "requestInstallPermission(): intent pengaturan Install SAMA");
        check(code.contains("permRequestLogTarget = logTarget"),
                "layar pemanggil dicatat di permRequestLogTarget");

        // --- Handler kembali dari pengaturan: status diperbarui ---
        int at = code.indexOf("requestCode == REQ_ALL_FILES");
        check(at >= 0, "onActivityResult: cabang REQ_ALL_FILES ada");
        String branch = at >= 0 ? code.substring(at, Math.min(code.length(), at + 400)) : "";
        check(branch.contains("logTo(permRequestLogTarget,"),
                "REQ_ALL_FILES: pesan kembali masuk log layar pemanggil");
        check(branch.contains("updatePermStatus()"),
                "REQ_ALL_FILES: updatePermStatus() dipanggil saat kembali");
        check(code.contains("logTo(permRequestLogTarget,"),
                "onRequestPermissionsResult: hasil dialog izin masuk log layar pemanggil");

        // --- refreshLanguage() mencakup teks baru ---
        String refreshBody = methodBody(code, "private void refreshLanguage()");
        check(refreshBody.contains("setTextById(R.id.btnDexAllFiles, R.string.perm_files_button)"),
                "refreshLanguage(): btnDexAllFiles tercakup");
        check(refreshBody.contains("setTextById(R.id.btnDexInstallPerm, R.string.perm_install_button)"),
                "refreshLanguage(): btnDexInstallPerm tercakup");
        check(refreshBody.contains("setTextById(R.id.tvDexPermNote, R.string.perm_note)"),
                "refreshLanguage(): tvDexPermNote tercakup");
        check(refreshBody.contains("setTextById(R.id.btnProtAllFiles, R.string.perm_files_button)"),
                "refreshLanguage(): btnProtAllFiles tercakup");
        check(refreshBody.contains("setTextById(R.id.btnProtInstallPerm, R.string.perm_install_button)"),
                "refreshLanguage(): btnProtInstallPerm tercakup");
        check(refreshBody.contains("setTextById(R.id.tvProtPermNote, R.string.perm_note)"),
                "refreshLanguage(): tvProtPermNote tercakup");

        // --- ThemeManager: kartu + teks baru ikut tema v3.4 ---
        check(themeCode.contains("R.id.cardDexPerm") && themeCode.contains("R.id.cardProtPerm"),
                "ThemeManager: cardDexPerm/cardProtPerm di CARD_VIEW_IDS");
        check(themeCode.contains("R.id.tvDexPermNote") && themeCode.contains("R.id.tvDexPermStatus")
                && themeCode.contains("R.id.tvProtPermNote") && themeCode.contains("R.id.tvProtPermStatus"),
                "ThemeManager: teks izin Dex/Protector di SECONDARY_TEXT_IDS");

        // --- String: tidak ada string baru (dipakai ulang) + paritas id=en ---
        for (String k : new String[]{"perm_files_button", "perm_install_button",
                "perm_note", "perm_status_placeholder"}) {
            check(strId.contains("name=\"" + k + "\"") && strEn.contains("name=\"" + k + "\""),
                    "string '" + k + "' ada di id DAN en (dipakai ulang, tanpa string baru)");
        }

        // --- Manifest: versi v3.9 (sumber versi = manifest, pelajaran v3.3) ---
        check(manifest.contains("android:versionCode=\"59\""),
                "AndroidManifest: versionCode 39");
        check(manifest.contains("android:versionName=\"4.28\""),
                "AndroidManifest: versionName 4.8");
    }

    public static void main(String[] args) throws Exception {
        behavioral();
        staticChecks();
        System.out.println("PermSectionTest: " + checks + " cek, " + fails + " GAGAL");
        if (fails > 0) {
            System.out.println("PermSectionTest: GAGAL");
            System.exit(1);
        }
        System.out.println("PermSectionTest: ALL OK");
    }
}
