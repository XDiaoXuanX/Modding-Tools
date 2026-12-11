import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Harness host untuk perbaikan crash startup v2.6 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni, tanpa HP):
 *   javac -d /tmp/il2cpp-test-classes test/StartupCrashTest.java
 *   java -cp /tmp/il2cpp-test-classes StartupCrashTest
 *
 * Latar: v2.6 crash/force close saat dibuka di HP user (v2.4 & v2.5 BISA
 * dibuka, jadi bootstrap fake dex + cek signature tidak bersalah).
 * Penyebab PASTI: onCreate memanggil migratePublicFolder() SEBELUM
 * tvLog di-assign; migratePublicFolder memanggil log() bila folder lama
 * "Modding Games" ada; log() memakai runOnUiThread + tvLog.append TANPA
 * null check — runOnUiThread mengeksekusi langsung bila sudah di UI
 * thread -> NPE saat tvLog null; catch di migratePublicFolder memanggil
 * log() lagi tanpa pelindung -> NPE kedua tak tertangkap -> force close.
 *
 * MainActivity adalah Activity Android dan tidak bisa diinstansiasi di
 * host JDK, jadi tes ini dua lapis:
 *  (A) BEHAVIORAL — simulasi setia urutan onCreate dengan stand-in
 *      TextView, memakai POLA YANG SAMA PERSIS dengan log() produksi
 *      (null check + StringBuilder buffer + flush saat tvLog di-assign):
 *      log() saat tvLog null TIDAK boleh throw dan pesan masuk buffer;
 *      setelah tvLog di-assign + flush, pesan muncul di tvLog; log()
 *      setelah itu menulis langsung ke tvLog; log() di dalam catch
 *      (pola migratePublicFolder baru) juga tidak boleh throw.
 *  (B) STATIS — baca file produksi MainActivity.java dan buktikan
 *      perbaikan BENAR-BENAR ada di kode produksi: log() mengandung
 *      null check tvLog, field logBuffer ada, flush ada setelah
 *      tvLog di-assign, pemanggilan migratePublicFolder() di onCreate
 *      terjadi SETELAH tvLog di-assign, dan catch migratePublicFolder
 *      dibungkus try/catch.
 */
public class StartupCrashTest {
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

    // --- (A) Simulasi setia pola log() produksi ---
    // Stand-in TextView: hanya append() yang dipakai log() produksi.
    static class FakeTextView {
        final StringBuilder text = new StringBuilder();
        void append(String s) { text.append(s); }
    }

    // Salinan setia pola produksi: field tvLog + logBuffer + log() + flush.
    // (MainActivity asli tidak bisa jalan di host JDK — lihat javadoc di atas.)
    static class SimulatedActivity {
        FakeTextView tvLog; // null sampai "findViewById" di onCreate
        StringBuilder logBuffer = new StringBuilder();

        // == pola log() produksi (MainActivity.java) ==
        void log(final String s) {
            // runOnUiThread mengeksekusi langsung bila sudah di UI thread,
            // jadi baris di bawah berjalan sinkron seperti di onCreate.
            if (tvLog != null) {
                tvLog.append(s + "\n");
            } else {
                logBuffer.append(s).append("\n");
            }
        }

        // == pola flush produksi (di onCreate, setelah tvLog di-assign) ==
        void onCreateAssignTvLog() {
            tvLog = new FakeTextView();
            if (tvLog != null && logBuffer.length() > 0) {
                tvLog.append(logBuffer.toString());
                logBuffer.setLength(0);
            }
        }

        // == pola migratePublicFolder() baru: catch dibungkus try/catch ==
        void migrateWithProtectedCatch(boolean throwInside) {
            try {
                if (throwInside) throw new RuntimeException("simulasi gagal");
                log("Folder lama dipindah ke Modding Tools");
            } catch (Exception e) {
                try {
                    log("Migrasi folder gagal: " + e.getMessage());
                } catch (Throwable ignored) {}
            }
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== (A) Simulasi urutan onCreate v2.6 (tvLog null) ==");

        // 1) Skenario crash v2.6: log() dipanggil SEBELUM tvLog di-assign
        //    (migratePublicFolder menemukan folder lama "Modding Games").
        SimulatedActivity a = new SimulatedActivity();
        try {
            a.log("Folder lama dipindah ke Modding Tools");
            check(true, "log() saat tvLog null TIDAK throw (dulu: NPE)");
        } catch (Throwable t) {
            check(false, "log() saat tvLog null TIDAK throw (dulu: NPE) — malah: " + t);
        }
        check(a.logBuffer.toString().contains("Folder lama dipindah ke Modding Tools"),
                "pesan masuk buffer saat tvLog null (tidak hilang)");
        check(a.tvLog == null, "tvLog masih null sebelum di-assign");

        // 2) NPE kedua v2.6: log() di dalam catch migratePublicFolder
        //    saat tvLog masih null — dulu tidak tertangkap -> force close.
        try {
            a.migrateWithProtectedCatch(true);
            check(true, "log() di dalam catch saat tvLog null TIDAK throw");
        } catch (Throwable t) {
            check(false, "log() di dalam catch saat tvLog null TIDAK throw — malah: " + t);
        }
        check(a.logBuffer.toString().contains("Migrasi folder gagal"),
                "pesan catch masuk buffer saat tvLog null");

        // 3) onCreate lanjut: tvLog di-assign + flush -> pesan muncul.
        a.onCreateAssignTvLog();
        check(a.tvLog != null, "tvLog ter-assign di onCreate");
        check(a.tvLog.text.toString().contains("Folder lama dipindah ke Modding Tools"),
                "flush: pesan migrasi muncul di tvLog");
        check(a.tvLog.text.toString().contains("Migrasi folder gagal"),
                "flush: pesan catch muncul di tvLog");
        check(a.logBuffer.length() == 0, "buffer kosong setelah flush");

        // 4) log() setelah tvLog siap menulis langsung (bukan ke buffer).
        a.log("Siap — pilih APK target.");
        check(a.tvLog.text.toString().contains("Siap — pilih APK target."),
                "log() setelah tvLog siap menulis langsung ke tvLog");
        check(a.logBuffer.length() == 0, "buffer tetap kosong setelah log() normal");

        // 5) Skenario HP user tanpa folder lama: tidak ada log() awal pun
        //    harus aman — onCreate tanpa pesan buffer tetap jalan.
        SimulatedActivity b = new SimulatedActivity();
        b.onCreateAssignTvLog();
        b.log("Modding Tools 2.7 siap.");
        check(b.tvLog.text.toString().contains("Modding Tools 2.7 siap."),
                "alur tanpa folder lama tetap jalan normal");

        // 6) Banyak pesan sebelum tvLog siap: urutan terjaga.
        SimulatedActivity c = new SimulatedActivity();
        c.log("pesan-1");
        c.log("pesan-2");
        c.log("pesan-3");
        c.onCreateAssignTvLog();
        String t = c.tvLog.text.toString();
        check(t.indexOf("pesan-1") < t.indexOf("pesan-2")
                && t.indexOf("pesan-2") < t.indexOf("pesan-3"),
                "urutan pesan buffer terjaga setelah flush");

        System.out.println("== (B) Cek statis kode produksi MainActivity.java ==");
        File src = new File("/home/hatch/workspace/il2cpp-patcher-app/src/com/moddingtools/patcher/MainActivity.java");
        String code = new String(Files.readAllBytes(src.toPath()), StandardCharsets.UTF_8);

        // log() mengandung null check tvLog
        int logStart = code.indexOf("private void log(final String s)");
        int logEnd = code.indexOf("private void setText", logStart);
        String logBody = code.substring(logStart, logEnd);
        check(logBody.contains("if (tvLog != null)"),
                "log() mengandung null check tvLog");
        check(logBody.contains("logBuffer.append"),
                "log() menulis ke logBuffer bila tvLog null");

        // field logBuffer ada
        check(code.contains("private StringBuilder logBuffer = new StringBuilder();"),
                "field logBuffer ada");

        // flush ada setelah tvLog di-assign
        int tvLogAssign = code.indexOf("tvLog = findViewById(R.id.tvLog);");
        int flush = code.indexOf("logBuffer.setLength(0)", tvLogAssign);
        check(tvLogAssign > 0 && flush > tvLogAssign,
                "flush buffer ada setelah tvLog di-assign di onCreate");

        // migratePublicFolder() di onCreate dipanggil SETELAH tvLog di-assign
        int onCreate = code.indexOf("protected void onCreate(");
        int migrateCall = code.indexOf("migratePublicFolder();", onCreate);
        check(migrateCall > tvLogAssign,
                "migratePublicFolder() di onCreate dipanggil SETELAH tvLog di-assign");
        int restoreCall = code.indexOf("restoreSafTreeUri();", onCreate);
        check(restoreCall > tvLogAssign,
                "restoreSafTreeUri() di onCreate dipanggil SETELAH tvLog di-assign");

        // catch migratePublicFolder dibungkus try/catch
        int migStart = code.indexOf("private void migratePublicFolder()");
        int migEnd = code.indexOf("private void restoreSafTreeUri()", migStart);
        String migBody = code.substring(migStart, migEnd);
        check(migBody.contains("catch (Throwable ignored)"),
                "catch migratePublicFolder dibungkus try/catch (tidak ada log() tanpa pelindung)");

        // tidak ada lagi pemanggilan migratePublicFolder() sebelum tvLog
        int firstMigrateCall = code.indexOf("migratePublicFolder();", onCreate);
        check(firstMigrateCall == migrateCall && migrateCall > tvLogAssign,
                "tidak ada pemanggilan migratePublicFolder() lain sebelum tvLog");

        System.out.println("StartupCrashTest: " + (checks - fails) + "/" + checks + " cek OK");
        if (fails > 0) throw new RuntimeException("FAIL: " + fails + " cek gagal");
        System.out.println("StartupCrashTest: ALL OK");
    }
}
