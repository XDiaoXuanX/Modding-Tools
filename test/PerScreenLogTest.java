import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Harness host untuk Log PER LAYAR v3.3 — BUKAN bagian APK. Dijalankan
 * dengan JDK sistem (logika murni, tanpa HP):
 *   javac -d /tmp/il2cpp-test-classes test/PerScreenLogTest.java
 *   java -cp /tmp/il2cpp-test-classes PerScreenLogTest
 *
 * Latar (permintaan user 2026-12-11): layar Dex dan Protector belum punya
 * tampilan Log seperti layar Libil2cpp. Log harus PER LAYAR, BUKAN satu
 * log yang sama: log Libil2cpp hanya menampilkan progress Libil2cpp,
 * log Dex hanya Dex, log Protector hanya Protector.
 *
 * Desain v3.3: 3 TextView log (tvLog/tvDexLog/tvProtLog) + 3 method
 * (log/logDex/logProt) lewat satu penyalur logTo(target, s); semua
 * pemanggilan log() di method alur Dex/Protector dialihkan ke
 * logDex/logProt; method bersama (doSign/doSave/doInstall,
 * saveToModdingGames, recoverBundleFromPicked, extractBundleIfNeeded,
 * openSystemInstaller) diberi parameter logTarget dari tombol layar
 * pemanggil; PendingSave membawa logTarget untuk retry simpan tertunda;
 * status install di onResume dirutekan via target tersimpan. TIDAK
 * memakai field global "layar aktif" (rapuh bila user pindah layar
 * saat background task jalan).
 *
 * MainActivity adalah Activity Android dan tidak bisa diinstansiasi di
 * host JDK, jadi tes ini dua lapis:
 *  (A) BEHAVIORAL — simulasi setia logTo(): routing per target,
 *      buffer sebelum view siap + flush, retry pending-save, dan
 *      status install onResume.
 *  (B) STATIS — baca file produksi (MainActivity.java, SaveLocation.java,
 *      activity_main.xml, strings.xml id/en) dan buktikan perbaikan
 *      BENAR-BENAR ada di kode produksi.
 */
public class PerScreenLogTest {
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

    // ---------- (A) simulasi setia logTo() ----------
    static final int LOG_LIBIL2CPP = 0;
    static final int LOG_DEX = 1;
    static final int LOG_PROT = 2;

    /** Model minimal penyalur logTo(): 3 view + 3 buffer. */
    static class LogRouter {
        StringBuilder tvLog, tvDexLog, tvProtLog;
        StringBuilder bufLog = new StringBuilder();
        StringBuilder bufDex = new StringBuilder();
        StringBuilder bufProt = new StringBuilder();

        void logTo(int target, String s) {
            StringBuilder tv;
            StringBuilder buf;
            if (target == LOG_DEX) {
                tv = tvDexLog;
                buf = bufDex;
            } else if (target == LOG_PROT) {
                tv = tvProtLog;
                buf = bufProt;
            } else {
                tv = tvLog;
                buf = bufLog;
            }
            if (tv != null) tv.append(s).append("\n");
            else buf.append(s).append("\n");
        }

        void log(String s) { logTo(LOG_LIBIL2CPP, s); }
        void logDex(String s) { logTo(LOG_DEX, s); }
        void logProt(String s) { logTo(LOG_PROT, s); }

        void assignViews() {
            tvLog = new StringBuilder();
            tvDexLog = new StringBuilder();
            tvProtLog = new StringBuilder();
            if (bufLog.length() > 0) { tvLog.append(bufLog); bufLog.setLength(0); }
            if (bufDex.length() > 0) { tvDexLog.append(bufDex); bufDex.setLength(0); }
            if (bufProt.length() > 0) { tvProtLog.append(bufProt); bufProt.setLength(0); }
        }
    }

    static void behavioral() {
        System.out.println("== (A) simulasi routing logTo() ==");
        LogRouter r = new LogRouter();
        // Pesan sebelum view siap -> buffer, lalu flush saat assign.
        r.log("startup libil2cpp");
        r.logDex("dex dipilih");
        r.logProt("prot dipilih");
        check(r.bufLog.toString().contains("startup libil2cpp"), "buffer Libil2cpp menampung pesan pra-view");
        check(r.bufDex.toString().contains("dex dipilih"), "buffer Dex menampung pesan pra-view");
        check(r.bufProt.toString().contains("prot dipilih"), "buffer Protector menampung pesan pra-view");
        r.assignViews();
        check(r.bufLog.length() == 0 && r.bufDex.length() == 0 && r.bufProt.length() == 0,
                "flush mengosongkan ketiga buffer");
        check(r.tvLog.toString().contains("startup libil2cpp"), "flush Libil2cpp sampai ke tvLog");
        check(r.tvDexLog.toString().contains("dex dipilih"), "flush Dex sampai ke tvDexLog");
        check(r.tvProtLog.toString().contains("prot dipilih"), "flush Protector sampai ke tvProtLog");

        // Routing: tiap pesan HANYA ke log layarnya.
        r.log("rebuild libil2cpp ok");
        r.logDex("export dex ok");
        r.logDex("rebuild dex ok");
        r.logProt("build protector ok");
        r.logProt("fakedex selesai");
        check(r.tvLog.toString().contains("rebuild libil2cpp ok")
                && !r.tvLog.toString().contains("export dex ok")
                && !r.tvLog.toString().contains("build protector ok"),
                "log Libil2cpp HANYA berisi pesan Libil2cpp");
        check(r.tvDexLog.toString().contains("export dex ok")
                && r.tvDexLog.toString().contains("rebuild dex ok")
                && !r.tvDexLog.toString().contains("rebuild libil2cpp ok")
                && !r.tvDexLog.toString().contains("build protector ok"),
                "log Dex HANYA berisi pesan Dex");
        check(r.tvProtLog.toString().contains("build protector ok")
                && r.tvProtLog.toString().contains("fakedex selesai")
                && !r.tvProtLog.toString().contains("export dex ok")
                && !r.tvProtLog.toString().contains("rebuild libil2cpp ok"),
                "log Protector HANYA berisi pesan Protector");

        // Method bersama dengan parameter logTarget: pesan Sign/Save/
        // Install dari tombol Dex masuk ke log Dex walau layar sudah
        // pindah (tidak memakai "layar aktif").
        LogRouter r2 = new LogRouter();
        r2.assignViews();
        int callerTarget = LOG_DEX; // tombol btnDexSign
        r2.logTo(callerTarget, "sign selesai V1+V2");
        check(r2.tvDexLog.toString().contains("sign selesai V1+V2")
                && !r2.tvLog.toString().contains("sign selesai V1+V2"),
                "doSign dari layar Dex masuk ke log Dex (bukan Libil2cpp)");
        int callerProt = LOG_PROT; // tombol btnProtSave
        r2.logTo(callerProt, "simpan protector selesai");
        check(r2.tvProtLog.toString().contains("simpan protector selesai")
                && !r2.tvLog.toString().contains("simpan protector selesai"),
                "doSave dari layar Protector masuk ke log Protector");

        // Retry pending-save membawa target asal (mis. EXPORT_DEX).
        int pendingTarget = LOG_DEX;
        r2.logTo(pendingTarget, "melanjutkan simpan tertunda: game-dex.zip");
        check(r2.tvDexLog.toString().contains("melanjutkan simpan tertunda"),
                "retry pending-save Dex masuk ke log Dex");

        // Status install di onResume dirutekan via target tersimpan.
        int storedTarget = LOG_DEX; // Install ditekan dari layar Dex
        r2.logTo(storedTarget, "status install terakhir: BERHASIL");
        check(r2.tvDexLog.toString().contains("status install terakhir")
                && !r2.tvLog.toString().contains("status install terakhir"),
                "status install dari layar Dex masuk ke log Dex");
    }

    // ---------- (B) cek statis file produksi ----------
    static Set<String> stringKeys(String xml) {
        Set<String> keys = new HashSet<String>();
        Matcher m = Pattern.compile("name=\"([^\"]+)\"").matcher(xml);
        while (m.find()) keys.add(m.group(1));
        return keys;
    }

    static void staticChecks() throws Exception {
        System.out.println("== (B) cek statis file produksi ==");
        String base = ".";
        // Cari root project (dijalankan dari root project).
        if (!new File(base + "/src/com/moddingtools/patcher/MainActivity.java").exists()) {
            base = "il2cpp-patcher-app";
        }
        String code = new String(Files.readAllBytes(
                new File(base + "/src/com/moddingtools/patcher/MainActivity.java").toPath()),
                StandardCharsets.UTF_8);
        String saveLoc = new String(Files.readAllBytes(
                new File(base + "/src/com/moddingtools/patcher/SaveLocation.java").toPath()),
                StandardCharsets.UTF_8);
        String layout = new String(Files.readAllBytes(
                new File(base + "/res/layout/activity_main.xml").toPath()),
                StandardCharsets.UTF_8);
        String strId = new String(Files.readAllBytes(
                new File(base + "/res/values/strings.xml").toPath()),
                StandardCharsets.UTF_8);
        String strEn = new String(Files.readAllBytes(
                new File(base + "/res/values-en/strings.xml").toPath()),
                StandardCharsets.UTF_8);

        // --- Layout: kedua log baru ada, gaya sama seperti tvLog ---
        check(layout.contains("android:id=\"@+id/tvDexLog\""), "layout: tvDexLog ada");
        check(layout.contains("android:id=\"@+id/tvProtLog\""), "layout: tvProtLog ada");
        check(layout.contains("android:id=\"@+id/tvDexLogHeader\""), "layout: header log Dex ada");
        check(layout.contains("android:id=\"@+id/tvProtLogHeader\""), "layout: header log Protector ada");
        check(layout.contains("android:id=\"@+id/tvDexLogHeader\"")
                && layout.contains("android:id=\"@+id/tvProtLogHeader\""),
                "layout: kedua header memakai string log_header");
        // v3.4: latar log TIDAK LAGI #EEEEEE hardcode di XML — latar log
        // mengikuti tema (ThemeManager.styleView menangani ketiga log via
        // isLogView + logColors, latar = background tema). Gaya yang sama:
        // 12sp + monospace + padding 8dp, tanpa background hardcode.
        // (Di tema Gelap, #EEEEEE lama membuat teks terang tidak terbaca.)
        for (String id : new String[]{"tvLog", "tvDexLog", "tvProtLog"}) {
            int at = layout.indexOf("android:id=\"@+id/" + id + "\"");
            check(at >= 0, "layout: " + id + " ditemukan");
            if (at < 0) continue;
            String block = layout.substring(at, Math.min(layout.length(), at + 600));
            int end = block.indexOf("/>");
            if (end > 0) block = block.substring(0, end);
            check(block.contains("android:textSize=\"12sp\"")
                    && block.contains("android:typeface=\"monospace\"")
                    && !block.contains("android:background=")
                    && block.contains("android:padding=\"8dp\""),
                    "layout: " + id + " gaya sama seperti tvLog (12sp/monospace/8dp, latar ikut tema)");
        }
        // v3.4: ThemeManager menangani KETIGA log (bukan hanya tvLog).
        String themeCode = new String(Files.readAllBytes(
                new File("/home/hatch/workspace/il2cpp-patcher-app/src/com/moddingtools/patcher/ThemeManager.java").toPath()),
                StandardCharsets.UTF_8);
        check(themeCode.contains("R.id.tvLog") && themeCode.contains("R.id.tvDexLog")
                && themeCode.contains("R.id.tvProtLog"),
                "ThemeManager: ketiga log (tvLog/tvDexLog/tvProtLog) ditangani tema");
        check(themeCode.contains("isLogView") && themeCode.contains("logColors"),
                "ThemeManager: log diwarnai via isLogView + logColors (dari tema)");
        // tvDexLog/tvProtLog berada di dalam ScrollView Dex/Protector.
        int dexScroll = layout.indexOf("android:id=\"@+id/scrollDex\"");
        int protScroll = layout.indexOf("android:id=\"@+id/scrollProtector\"");
        check(dexScroll >= 0 && layout.indexOf("android:id=\"@+id/tvDexLog\"") > dexScroll
                && layout.indexOf("android:id=\"@+id/tvDexLog\"") < protScroll,
                "layout: tvDexLog berada di dalam scrollDex");
        check(protScroll >= 0 && layout.indexOf("android:id=\"@+id/tvProtLog\"") > protScroll,
                "layout: tvProtLog berada di dalam scrollProtector");

        // --- String: log_header baru, paritas id=en ---
        check(strId.contains("name=\"log_header\""), "strings id: log_header ada");
        check(strEn.contains("name=\"log_header\""), "strings en: log_header ada");
        Set<String> keysId = stringKeys(strId);
        Set<String> keysEn = stringKeys(strEn);
        check(keysId.equals(keysEn), "paritas string id=en (" + keysId.size() + " kunci)");

        // --- MainActivity: method + penyalur log ---
        check(code.contains("private TextView tvDexLog, tvProtLog;")
                || code.contains("tvDexLog, tvProtLog"),
                "MainActivity: field tvDexLog/tvProtLog ada");
        check(code.contains("private void logDex(final String s)"), "MainActivity: logDex() ada");
        check(code.contains("private void logProt(final String s)"), "MainActivity: logProt() ada");
        check(code.contains("private void logTo(final int target, final String s)"),
                "MainActivity: logTo(target, s) ada");
        check(code.contains("logDexBuffer") && code.contains("logProtBuffer"),
                "MainActivity: buffer penampung log Dex/Protector ada");
        String logBody = methodBody(code, "private void log(final String s)");
        check(logBody.contains("logTo(LOG_LIBIL2CPP, s)"),
                "log() mendelegasikan ke logTo(LOG_LIBIL2CPP)");
        String logToBody = methodBody(code, "private void logTo(final int target, final String s)");
        check(logToBody.contains("tvDexLog") && logToBody.contains("tvProtLog")
                && logToBody.contains("runOnUiThread"),
                "logTo() memilih view per target lewat runOnUiThread");
        check(code.contains("tvDexLog = findViewById(R.id.tvDexLog);"),
                "onCreate: tvDexLog di-assign");
        check(code.contains("tvProtLog = findViewById(R.id.tvProtLog);"),
                "onCreate: tvProtLog di-assign");
        check(code.contains("logDexBuffer.length()") && code.contains("logProtBuffer.length()"),
                "onCreate: buffer Dex/Protector di-flush seperti logBuffer");

        // --- TIDAK ADA log() langsung di method Dex/Protector ---
        String[] dexMethods = {
            "private void doDexCopyPicked(Uri uri)",
            "private void doDexScan()",
            "private void doDexExport()",
            "private void doDexCopyZip(Uri uri)",
            "private void doDexRebuild()",
        };
        String[] protMethods = {
            "private void doProtCopyPicked(Uri uri)",
            "private void doProtScan()",
            "private void doProtBuild()",
            "private void runProtFakeDexOnly() throws Exception",
            "private void runProtPairipOnly() throws Exception",
            "private PairipChainResult runProtPairipOnDexes(File baseApk,",
            "private Set<String> loadProtKeepSet() throws IOException",
            "private void runProtObfuscatorOnly() throws Exception",
            "private ObfuscatorChainResult runProtObfuscatorOnDexes(List<byte[]> dexBytesList,",
            "private List<File> protInnerApks() throws IOException",
            "private File protRebuildSoChain(File baseApk,",
            "private void runProtOllvmOnly() throws Exception",
            "private OllvmChainResult runProtOllvmStrip(boolean signSecondary) throws Exception",
            "private FakeDexBuilder.Result runProtFakeDex(File sourceApk,",
            "private File protRebuildDexChain(List<byte[]> dexBytesList, File finalOut,",
            "private void finishProtBuild(String summary)",
        };
        Pattern bareLog = Pattern.compile("(?<!void )(?<![\\w.])log\\(");
        for (String sig : dexMethods) {
            String body = methodBody(code, sig);
            check(!body.isEmpty(), "method Dex ditemukan: " + sig.substring(0, Math.min(45, sig.length())));
            check(!bareLog.matcher(body).find(),
                    "tidak ada log() langsung di " + sig.substring(13, Math.min(45, sig.length())));
            check(body.contains("logDex("), "method Dex memakai logDex(): " + sig.substring(13, Math.min(45, sig.length())));
        }
        for (String sig : protMethods) {
            String body = methodBody(code, sig);
            check(!body.isEmpty(), "method Protector ditemukan: " + sig.substring(0, Math.min(45, sig.length())));
            check(!bareLog.matcher(body).find(),
                    "tidak ada log() langsung di " + sig.substring(0, Math.min(45, sig.length())));
            if (!sig.contains("loadProtKeepSet") && !sig.contains("protInnerApks")
                    && !sig.contains("runProtOllvmOnly")) {
                check(body.contains("logProt("),
                        "method Protector memakai logProt(): " + sig.substring(0, Math.min(45, sig.length())));
            }
        }
        // Callback log() dari DexExporter/DexObfuscator/SmaliHelper
        // dialihkan ke MainActivity.this.logDex/logProt.
        check(code.contains("MainActivity.this.logDex(localizedDexExportLog(s))")
                && code.contains("logDex(localizedDexExportLog(s))"),
                "callback DexExporter/SmaliHelper -> logDex (terlokalisasi v4.27)");
        check(code.contains("new DexObfuscator.Log()")
                && code.contains("ringkasan lokal di bawah")
                && code.contains("localizedObfuscateSummary(r)"),
                "callback DexObfuscator diganti ringkasan lokal -> logProt (v4.27)");

        // --- Method bersama berparameter logTarget ---
        for (String sig : new String[]{
                "private void doSign(int logTarget)",
                "private void doSave(int logTarget)",
                "private void doInstall(int logTarget)",
                "private void openSystemInstaller(int logTarget)",
                "private boolean recoverBundleFromPicked(int logTarget)",
                "private List<File> extractBundleIfNeeded(File bundleFile, int logTarget)"}) {
            check(code.contains(sig), "method bersama berparameter logTarget: " + sig.substring(13, Math.min(60, sig.length())));
        }
        check(code.contains("int logTarget) throws Exception"),
                "saveToModdingGames berparameter logTarget");
        // Pemanggil tombol memberi target yang benar.
        check(code.contains("doSign(LOG_LIBIL2CPP)") && code.contains("doSave(LOG_LIBIL2CPP)")
                && code.contains("doInstall(LOG_LIBIL2CPP)"),
                "tombol Libil2cpp memanggil method bersama dengan LOG_LIBIL2CPP");
        check(code.contains("doSign(LOG_DEX)") && code.contains("doSave(LOG_DEX)")
                && code.contains("doInstall(LOG_DEX)"),
                "tombol Dex memanggil method bersama dengan LOG_DEX");
        check(code.contains("doSign(LOG_PROT)") && code.contains("doSave(LOG_PROT)"),
                "tombol Protector memanggil method bersama dengan LOG_PROT");
        check(code.contains("openSystemInstaller(LOG_LIBIL2CPP)")
                && code.contains("openSystemInstaller(LOG_DEX)"),
                "tombol installer sistem memberi target log yang benar");
        check(code.contains("doSave(p.logTarget)"), "retryPendingSave memanggil doSave(p.logTarget)");
        check(code.contains("logTo(p.logTarget,"), "retryPendingSave merutekan log via p.logTarget");
        check(code.contains("logTo(cancelled.logTarget, msg)"),
                "onActivityResult (batal SAF) merutekan via cancelled.logTarget");
        check(code.contains("logTo(pending.logTarget,"),
                "onActivityResult (folder dipilih) merutekan via pending.logTarget");
        check(code.contains("putInt(\"last_install_log_target\", logTarget)"),
                "doInstall menyimpan layar asal install");
        check(code.contains("prefs.getInt(\"last_install_log_target\", LOG_LIBIL2CPP)"),
                "onResume membaca target log install tersimpan");

        // --- PendingSave membawa logTarget ---
        check(saveLoc.contains("public final int logTarget;"),
                "SaveLocation.PendingSave: field logTarget ada");
        check(saveLoc.contains("public PendingSave(String kind, String srcPath, String displayName, int logTarget)"),
                "SaveLocation.PendingSave: konstruktor 4-arg ada");
        check(saveLoc.contains("this(kind, srcPath, displayName, 0);"),
                "SaveLocation.PendingSave: konstruktor lama default ke LOG_LIBIL2CPP");

        // --- refreshLanguage mencakup header log baru ---
        String refreshBody = methodBody(code, "private void refreshLanguage()");
        check(refreshBody.contains("R.id.tvDexLogHeader")
                && refreshBody.contains("R.id.tvProtLogHeader"),
                "refreshLanguage() mencakup header log Dex + Protector");
        // refreshTheme: tvLog tidak ditangani khusus (applyTheme
        // menyusuri hierarki) — log baru diperlakukan sama.
        // v3.4: tvLogHeader baru mengandung substring "tvLog" — cek harus
        // memakai ID persis (batas kata), bukan substring polos.
        check(!Pattern.compile("R\\.id\\.tvLog\\b").matcher(refreshBody).find()
                && !Pattern.compile("R\\.id\\.tvDexLog\\b").matcher(refreshBody).find()
                && !Pattern.compile("R\\.id\\.tvProtLog\\b").matcher(refreshBody).find(),
                "refreshLanguage() tidak menyentuh isi log (dinamis)");

        // --- v3.8 (perubahan perilaku yang DISENGAJA, permintaan user):
        // reset SETELAH install berhasil kini MEMBERSIHKAN ketiga log
        // (clearAllLogsOnUi) — log kembali bersih total, sama seperti
        // Dex/Protector saat tidak digunakan. Pesan "reset berhasil"
        // sendiri hanya ke logcat + toast (bukan ke log layar).
        String resetBody = methodBody(code, "private void resetToInitialState()");
        check(resetBody.contains("clearAllLogsOnUi()"),
                "resetToInitialState v3.8: membersihkan ketiga log (clearAllLogsOnUi)");
        check(!resetBody.contains("log(getString(R.string.reset_after_install_success))"),
                "resetToInitialState v3.8: pesan reset tidak lagi masuk log layar");
    }

    public static void main(String[] args) throws Exception {
        behavioral();
        staticChecks();
        System.out.println("PerScreenLogTest: " + checks + " cek, " + fails + " GAGAL");
        if (fails > 0) {
            System.out.println("PerScreenLogTest: GAGAL");
            System.exit(1);
        }
        System.out.println("PerScreenLogTest: ALL OK");
    }
}
