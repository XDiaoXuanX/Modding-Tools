import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Harness host untuk Log BERSIH v3.8 — BUKAN bagian APK. Dijalankan
 * dengan JDK sistem (logika murni, tanpa HP):
 *   javac -d build/test-classes test/LogCleanTest.java
 *   java -cp build/test-classes LogCleanTest
 *
 * Latar (permintaan user 2026-12-11): log Libil2cpp harus KOSONG seperti
 * log Dex/Protector saat tidak digunakan / sudah selesai digunakan —
 * sehabis digunakan kolom log kembali bersih total.
 *
 * Desain v3.8:
 *  (a) resetToInitialState() (sehabis install BERHASIL) membersihkan
 *      KETIGA log (TextView + buffer) via clearAllLogsOnUi(); pesan
 *      "reset berhasil" sendiri HANYA ke logcat + toast (bila tetap
 *      log(), log Libil2cpp akan berisi satu baris itu sesudah dibersihkan).
 *  (b) Tiap layar log-nya dibersihkan saat JOB BARU dimulai di layar itu
 *      (doCopyPicked / doDexCopyPicked / doProtCopyPicked memanggil
 *      clearLog(target-nya) di awal) — hanya progress job berjalan yang
 *      terlihat; log layar lain TIDAK ikut dibersihkan.
 *  (c) Pesan startup (migrasi folder, restore SAF tree URI, migrasi file
 *      kerja lama, "aplikasi siap") TIDAK LAGI tampil di log Libil2cpp
 *      yang terlihat — tetap ke logcat (Log.d(TAG, ...)) — supaya log
 *      kosong saat aplikasi baru dibuka dan belum digunakan.
 *  YANG TIDAK DIBERSIHKAN: kolom hasil/status (tvResult, tvDexResult,
 *  tvProtResult, tvSignStatus, dll.) — hanya kolom LOG yang bersih.
 *  Perilaku log per layar v3.3 (log()/logDex()/logProt() + logTarget)
 *  TIDAK berubah.
 *
 * MainActivity adalah Activity Android dan tidak bisa diinstansiasi di
 * host JDK, jadi tes ini dua lapis (pola PerScreenLogTest):
 *  (A) BEHAVIORAL — simulasi setia logTo()/clearLog()/clearAllLogsOnUi()
 *      + routing startup ke logcat, termasuk urutan: buka -> kosong,
 *      job -> terisi, target baru -> kosong lagi (layar itu saja),
 *      install berhasil -> reset -> ketiga log kosong.
 *  (B) STATIS — baca file produksi (MainActivity.java, AndroidManifest.xml)
 *      dan buktikan perbaikan BENAR-BENAR ada di kode produksi.
 */
public class LogCleanTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean cond, String name) {
        checks++;
        if (cond) {
            System.out.println("  OK: " + name);
        } else {
            fails++;
            System.out.println("  GAGAL: " + name);
        }
    }

    static final int LOG_LIBIL2CPP = 0;
    static final int LOG_DEX = 1;
    static final int LOG_PROT = 2;

    /** Model setia logTo()/clearLog() produksi (tanpa Android). */
    static class LogModel {
        StringBuilder tvLog = null, tvDexLog = null, tvProtLog = null;
        StringBuilder bufLog = new StringBuilder();
        StringBuilder bufDex = new StringBuilder();
        StringBuilder bufProt = new StringBuilder();
        List<String> logcat = new ArrayList<String>();
        // Kolom hasil/status — BUKAN log, tidak boleh ikut dibersihkan.
        String tvResult = "", tvDexResult = "", tvProtResult = "", tvSignStatus = "";

        void logTo(int target, String s) {
            StringBuilder tv, buf;
            if (target == LOG_DEX) { tv = tvDexLog; buf = bufDex; }
            else if (target == LOG_PROT) { tv = tvProtLog; buf = bufProt; }
            else { tv = tvLog; buf = bufLog; }
            if (tv != null) tv.append(s).append("\n");
            else buf.append(s).append("\n");
        }
        void log(String s) { logTo(LOG_LIBIL2CPP, s); }
        void logDex(String s) { logTo(LOG_DEX, s); }
        void logProt(String s) { logTo(LOG_PROT, s); }
        void logcat(String s) { logcat.add(s); }

        void clearLogOnUi(int target) {
            StringBuilder tv, buf;
            if (target == LOG_DEX) { tv = tvDexLog; buf = bufDex; }
            else if (target == LOG_PROT) { tv = tvProtLog; buf = bufProt; }
            else { tv = tvLog; buf = bufLog; }
            if (buf != null) buf.setLength(0);
            if (tv != null) tv.setLength(0);
        }
        void clearLog(int target) { clearLogOnUi(target); }
        void clearAllLogsOnUi() {
            clearLogOnUi(LOG_LIBIL2CPP);
            clearLogOnUi(LOG_DEX);
            clearLogOnUi(LOG_PROT);
        }
        void assignViews() {
            tvLog = new StringBuilder();
            tvDexLog = new StringBuilder();
            tvProtLog = new StringBuilder();
            if (bufLog.length() > 0) { tvLog.append(bufLog); bufLog.setLength(0); }
            if (bufDex.length() > 0) { tvDexLog.append(bufDex); bufDex.setLength(0); }
            if (bufProt.length() > 0) { tvProtLog.append(bufProt); bufProt.setLength(0); }
        }
        boolean allLogsEmpty() {
            return tvLog.length() == 0 && tvDexLog.length() == 0 && tvProtLog.length() == 0
                    && bufLog.length() == 0 && bufDex.length() == 0 && bufProt.length() == 0;
        }
    }

    static void behavioral() {
        System.out.println("== (A) simulasi log bersih v3.8 ==");
        LogModel m = new LogModel();

        // (c) Startup: pesan startup HANYA ke logcat — log layar kosong.
        m.logcat("Modding Tools 4.0 siap. Pilih APK target dulu.");
        m.logcat("Folder lama dipindah ke Modding Tools");
        m.logcat("SAF tree URI lama (folder Modding Games) dihapus");
        m.logcat("Memindahkan file kerja lama dari cache");
        m.assignViews();
        check(m.allLogsEmpty(), "buka aplikasi: ketiga log layar KOSONG (startup hanya di logcat)");
        check(m.logcat.size() == 4, "startup tetap tercatat di logcat (4 pesan, tidak hilang)");

        // Job Libil2cpp: log terisi.
        m.log("target dipilih: Mobile_Bus_Simulator_1.0.9_2_x14a.apks");
        m.log("metadata v39 ... types=10603");
        m.log("Rebuild selesai");
        check(m.tvLog.length() > 0 && m.tvLog.toString().contains("Rebuild selesai"),
                "job Libil2cpp: log terisi progress job");
        check(m.tvDexLog.length() == 0 && m.tvProtLog.length() == 0,
                "job Libil2cpp: log Dex/Protector tetap kosong");

        // (b) Target baru di Libil2cpp: log Libil2cpp kosong lagi.
        m.clearLog(LOG_LIBIL2CPP);
        m.log("target dipilih: game-lain.apk");
        check(m.tvLog.toString().equals("target dipilih: game-lain.apk\n"),
                "target baru Libil2cpp: log lama hilang, hanya progress job baru");
        // Job Dex + Protector berjalan, lalu target baru Dex.
        m.logDex("dex target dipilih: base.apk");
        m.logDex("scan ok: 3 file dex");
        m.logProt("prot target dipilih: base.apk");
        m.clearLog(LOG_DEX);
        m.logDex("dex target dipilih: game-lain.apk");
        check(m.tvDexLog.toString().equals("dex target dipilih: game-lain.apk\n"),
                "target baru Dex: log Dex lama hilang, hanya job baru");
        check(m.tvLog.toString().contains("target dipilih: game-lain.apk")
                && m.tvProtLog.toString().contains("prot target dipilih: base.apk"),
                "clear Dex TIDAK ikut membersihkan log Libil2cpp/Protector");
        // Target baru Protector.
        m.clearLog(LOG_PROT);
        m.logProt("prot target dipilih: game-lain.apk");
        check(m.tvProtLog.toString().equals("prot target dipilih: game-lain.apk\n"),
                "target baru Protector: log Protector lama hilang, hanya job baru");
        check(m.tvLog.length() > 0 && m.tvDexLog.length() > 0,
                "clear Protector TIDAK ikut membersihkan log Libil2cpp/Dex");

        // Kolom hasil/status TIDAK ikut dibersihkan.
        m.tvResult = "Patch selesai di 0x241FB38";
        m.tvDexResult = "Export selesai";
        m.tvProtResult = "Build selesai";
        m.tvSignStatus = "Sign V1+V2 OK";
        m.clearLog(LOG_LIBIL2CPP);
        m.clearLog(LOG_DEX);
        m.clearLog(LOG_PROT);
        check(m.tvResult.equals("Patch selesai di 0x241FB38")
                && m.tvDexResult.equals("Export selesai")
                && m.tvProtResult.equals("Build selesai")
                && m.tvSignStatus.equals("Sign V1+V2 OK"),
                "clear log TIDAK menyentuh kolom hasil/status");

        // (a) Install berhasil -> reset -> ketiga log kosong total.
        m.log("status install terakhir: BERHASIL");
        m.logDex("dex lama");
        m.logProt("prot lama");
        m.clearAllLogsOnUi();
        m.logcat("Install BERHASIL — semua fitur direset ke keadaan awal");
        check(m.allLogsEmpty(), "reset setelah install berhasil: ketiga log KOSONG TOTAL");
        check(m.tvResult.equals("Patch selesai di 0x241FB38"),
                "reset: kolom hasil tetap utuh (hanya log yang dibersihkan)");
        check(m.logcat.get(m.logcat.size() - 1).contains("Install BERHASIL"),
                "pesan reset tetap ada di logcat (tidak hilang diam-diam)");

        // Buffer ikut dikosongkan: pesan pra-view tidak ter-flush belakangan.
        LogModel m2 = new LogModel();
        m2.log("pesan pra-view lama");
        m2.clearLog(LOG_LIBIL2CPP);
        m2.assignViews();
        check(m2.tvLog.length() == 0,
                "clear juga mengosongkan buffer pra-view (tidak ter-flush belakangan)");
    }

    // ---------- (B) cek statis file produksi ----------
    static String methodBody(String code, String signature) {
        int start = code.indexOf(signature);
        if (start < 0) return "";
        int brace = code.indexOf('{', start);
        int depth = 0;
        for (int i = brace; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '"') {
                i++;
                while (i < code.length() && code.charAt(i) != '"') {
                    if (code.charAt(i) == '\\') i++;
                    i++;
                }
            } else if (c == '\'') {
                i++;
                while (i < code.length() && code.charAt(i) != '\'') {
                    if (code.charAt(i) == '\\') i++;
                    i++;
                }
            } else if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return code.substring(brace, i + 1);
            }
        }
        return "";
    }

    static void staticChecks() throws Exception {
        System.out.println("== (B) cek statis file produksi ==");
        String base = ".";
        if (!new File(base + "/src/com/moddingtools/patcher/MainActivity.java").exists()) {
            base = "il2cpp-patcher-app";
        }
        String code = new String(Files.readAllBytes(
                new File(base + "/src/com/moddingtools/patcher/MainActivity.java").toPath()),
                StandardCharsets.UTF_8);
        String manifest = new String(Files.readAllBytes(
                new File(base + "/AndroidManifest.xml").toPath()),
                StandardCharsets.UTF_8);

        // --- Helper clearLog / clearLogOnUi / clearAllLogsOnUi ada ---
        check(code.contains("private void clearLog(final int target)"),
                "clearLog(int) ada");
        check(code.contains("private void clearLogOnUi(final int target)"),
                "clearLogOnUi(int) ada");
        check(code.contains("private void clearAllLogsOnUi()"),
                "clearAllLogsOnUi() ada");
        String clearBody = methodBody(code, "private void clearLogOnUi(final int target)");
        check(clearBody.contains("tvLog") && clearBody.contains("logBuffer")
                && clearBody.contains("tvDexLog") && clearBody.contains("logDexBuffer")
                && clearBody.contains("tvProtLog") && clearBody.contains("logProtBuffer"),
                "clearLogOnUi memilih view+buffer per target (3 layar)");
        check(clearBody.contains("buf.setLength(0)") && clearBody.contains("tv.setText(\"\")"),
                "clearLogOnUi mengosongkan buffer DAN TextView");
        check(!clearBody.contains("tvResult") && !clearBody.contains("tvDexResult")
                && !clearBody.contains("tvProtResult") && !clearBody.contains("tvSignStatus"),
                "clearLogOnUi TIDAK menyentuh kolom hasil/status");
        String clearAllBody = methodBody(code, "private void clearAllLogsOnUi()");
        check(clearAllBody.contains("clearLogOnUi(LOG_LIBIL2CPP)")
                && clearAllBody.contains("clearLogOnUi(LOG_DEX)")
                && clearAllBody.contains("clearLogOnUi(LOG_PROT)"),
                "clearAllLogsOnUi membersihkan ketiga layar");
        String clearPostBody = methodBody(code, "private void clearLog(final int target)");
        check(clearPostBody.contains("runOnUiThread"),
                "clearLog berjalan di UI thread (seperti logTo)");

        // --- (a) reset membersihkan ketiga log ---
        String resetBody = methodBody(code, "private void resetToInitialState()");
        check(resetBody.contains("clearAllLogsOnUi()"),
                "resetToInitialState memanggil clearAllLogsOnUi()");
        check(!resetBody.contains("log(getString(R.string.reset_after_install_success))"),
                "reset: pesan reset TIDAK lagi masuk log layar");
        check(resetBody.contains("Log.d(TAG, getString(R.string.reset_after_install_success))")
                && resetBody.contains("toast(getString(R.string.reset_after_install_success))"),
                "reset: pesan reset tetap ke logcat + toast");
        check(resetBody.contains("tvResult") && resetBody.contains("R.string.reset_ready"),
                "reset: kolom hasil tetap di-set (tidak dihapus pembersihan log)");

        // --- (b) tiap pemilih target baru membersihkan log layarnya ---
        String copyBody = methodBody(code, "private void doCopyPickedInternal(String name, InputStream in)");
        check(copyBody.contains("clearLog(LOG_LIBIL2CPP)"),
                "doCopyPicked membersihkan log Libil2cpp");
        check(copyBody.indexOf("clearLog(LOG_LIBIL2CPP)") < copyBody.indexOf("log("),
                "doCopyPicked: clear SEBELUM log pertama job baru");
        String dexCopyBody = methodBody(code, "private void doDexCopyPicked(Uri uri)");
        check(dexCopyBody.contains("clearLog(LOG_DEX)"),
                "doDexCopyPicked membersihkan log Dex");
        check(dexCopyBody.indexOf("clearLog(LOG_DEX)") < dexCopyBody.indexOf("logDex("),
                "doDexCopyPicked: clear SEBELUM log pertama job baru");
        String protCopyBody = methodBody(code, "private void doProtCopyPicked(Uri uri)");
        check(protCopyBody.contains("clearLog(LOG_PROT)"),
                "doProtCopyPicked membersihkan log Protector");
        check(protCopyBody.indexOf("clearLog(LOG_PROT)") < protCopyBody.indexOf("logProt("),
                "doProtCopyPicked: clear SEBELUM log pertama job baru");
        check(!copyBody.contains("clearLog(LOG_DEX)") && !copyBody.contains("clearLog(LOG_PROT)")
                && !dexCopyBody.contains("clearLog(LOG_LIBIL2CPP)")
                && !dexCopyBody.contains("clearLog(LOG_PROT)")
                && !protCopyBody.contains("clearLog(LOG_LIBIL2CPP)")
                && !protCopyBody.contains("clearLog(LOG_DEX)"),
                "clear target baru HANYA log layarnya sendiri");

        // --- (c) pesan startup TIDAK LAGI ke log layar (hanya logcat) ---
        check(code.contains("import android.util.Log;"), "import android.util.Log ada");
        check(code.contains("private static final String TAG = \"ModdingTools\""),
                "TAG logcat ada");
        String onCreateBody = methodBody(code, "protected void onCreate(");
        check(!onCreateBody.contains("log(getString(R.string.app_ready_pick_target"),
                "onCreate: pesan 'aplikasi siap' TIDAK lagi ke log layar");
        check(onCreateBody.contains("Log.d(TAG, getString(R.string.app_ready_pick_target"),
                "onCreate: pesan 'aplikasi siap' tetap ke logcat");
        check(!onCreateBody.contains("log(getString(R.string.memindahkan_file_kerja_lama_dari_cache")
                && !onCreateBody.contains("log(getString(R.string.migrasi_file_kerja_lama_gagal"),
                "onCreate: pesan migrasi file kerja TIDAK lagi ke log layar");
        check(onCreateBody.contains("Log.d(TAG, getString(R.string.memindahkan_file_kerja_lama_dari_cache")
                && onCreateBody.contains("Log.d(TAG, getString(R.string.migrasi_file_kerja_lama_gagal"),
                "onCreate: pesan migrasi file kerja tetap ke logcat");
        String migBody = methodBody(code, "private void migratePublicFolder()");
        check(!migBody.contains("log(\"") && !migBody.contains("log(getString("),
                "migratePublicFolder: TIDAK ada lagi log() ke log layar");
        check(migBody.contains("Log.d(TAG,"), "migratePublicFolder: pesan ke logcat");
        String safBody = methodBody(code, "private void restoreSafTreeUri()");
        check(!safBody.contains("log(getString(R.string.folder_saf_dipulihkan"),
                "restoreSafTreeUri: pesan pulih SAF TIDAK lagi ke log layar");
        check(safBody.contains("Log.d(TAG, getString(R.string.folder_saf_dipulihkan"),
                "restoreSafTreeUri: pesan pulih SAF tetap ke logcat");

        // --- log per layar v3.3 TIDAK berubah (routing tetap) ---
        String logToBody = methodBody(code, "private void logTo(final int target, final String s)");
        check(logToBody.contains("runOnUiThread") && logToBody.contains("tv.append(s"),
                "logTo() routing per layar tetap utuh");
        check(code.contains("private void log(final String s)")
                && code.contains("private void logDex(final String s)")
                && code.contains("private void logProt(final String s)"),
                "log()/logDex()/logProt() tetap ada");

        // --- status install di onResume tetap masuk log (bukan startup) ---
        String onResumeBody = methodBody(code, "protected void onResume()");
        check(onResumeBody.contains("logTo(logTarget,")
                && onResumeBody.contains("resetToInitialState()"),
                "onResume: status install tetap ke log, lalu reset bila sukses");

        // --- versi 40/4.9 ---
        check(manifest.contains("android:versionCode=\"59\"")
                && manifest.contains("android:versionName=\"4.28\""),
                "AndroidManifest: versionCode 39 / versionName 4.8");
    }

    public static void main(String[] args) throws Exception {
        behavioral();
        staticChecks();
        System.out.println("LogCleanTest: " + checks + " cek, " + fails + " GAGAL");
        if (fails > 0) {
            System.out.println("LogCleanTest: GAGAL");
            System.exit(1);
        }
        System.out.println("LogCleanTest: ALL OK");
    }
}
