import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Harness host untuk perbaikan 2 bug layar Protector v2.7 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni, tanpa HP):
 *   javac -d /tmp/il2cpp-test-classes test/ProtectorThreadTest.java
 *   java -cp /tmp/il2cpp-test-classes ProtectorThreadTest
 *
 * Latar (laporan HP user 2026-12-11 + screenshot v2.7):
 *  (1) Tekan "PILIH TARGET APK/APKS/APKM/XAPK" langsung muncul Toast
 *      "Gagal: Only the original thread that created a view hierarchy
 *      can touch its views." dan target tidak pernah ter-scan.
 *  (2) Mode Protect tidak bisa diubah dari R8 ke FakeDex — selalu
 *      kembali jadi R8.
 *
 * Penyebab PASTI (review kode): onActivityResult menjalankan
 * doProtCopyPicked() lewat runBg = background thread. Di dalamnya ada
 * SATU sentuhan View langsung yang tidak dibungkus:
 * `if (spProtMode != null) spProtMode.setSelection(0);` — semua
 * sentuhan View lain di method itu sudah memakai helper aman
 * (setEnabledOnUi / setText). Spinner.setSelection dari background
 * thread melempar CalledFromWrongThreadException SETELAH sempat
 * mengubah mSelectedPosition jadi 0 — jadi (a) exception ditangkap
 * catch method itu -> Toast "Gagal: ..." dan method berhenti SEBELUM
 * doProtScan() dipanggil (bug 1), dan (b) pilihan FakeDex user
 * diam-diam kembali ke R8 (bug 2). Reset mode ke R8 saat target baru
 * dipilih itu MEMANG disengaja — yang salah hanya CARANYA (langsung
 * dari background thread), bukan resetnya.
 *
 * MainActivity adalah Activity Android dan tidak bisa diinstansiasi di
 * host JDK, jadi tes ini dua lapis:
 *  (A) BEHAVIORAL — simulasi setia perilaku Spinner Android
 *      (setSelection mengubah posisi DULU lalu melempar bila bukan UI
 *      thread) + pola setSelectionOnUi produksi (posting ke UI thread)
 *      + listener OnItemSelected yang menjaga protModePosition:
 *      pola LAMA melempar + merusak posisi + menggagalkan scan;
 *      pola BARU tidak melempar + scan jalan + mode FakeDex bertahan
 *      sampai Build + reset ke R8 untuk target baru tetap terjadi.
 *  (B) STATIS — baca file produksi MainActivity.java dan buktikan
 *      perbaikan BENAR-BENAR ada di kode produksi: helper
 *      setSelectionOnUi ada dan memakai runOnUiThread; doProtCopyPicked
 *      memakai helper itu dan TIDAK ADA lagi spProtMode.setSelection
 *      langsung; doProtBuild tidak membaca Spinner langsung; listener
 *      OnItemSelected menjaga protModePosition; audit 3 method
 *      Protector (doProtCopyPicked/doProtScan/doProtBuild) bebas dari
 *      sentuhan View langsung.
 */
public class ProtectorThreadTest {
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

    // --- (A) Simulasi setia perilaku Spinner Android + pola produksi ---
    // CalledFromWrongThreadException Android: dilempar setSelection saat
    // bukan UI thread — TAPI mSelectedPosition sudah diubah duluan
    // (setSelectionInt mengubah posisi lalu requestLayout() yang melempar).
    static class WrongThreadException extends RuntimeException {
        WrongThreadException(String m) { super(m); }
    }

    // Stand-in Spinner: hanya perilaku yang dipakai pola produksi.
    static class FakeSpinner {
        int selectedPosition = -1;
        FakeListener listener;

        // == pola Spinner.setSelection Android ==
        void setSelection(int position, boolean onUiThread) {
            selectedPosition = position; // diubah DULU ...
            if (listener != null) listener.onItemSelected(position);
            if (!onUiThread) {
                // ... baru requestLayout() melempar di sini.
                throw new WrongThreadException(
                        "Only the original thread that created a view hierarchy can touch its views.");
            }
        }

        int getSelectedItemPosition() { return selectedPosition; }
    }

    interface FakeListener { void onItemSelected(int position); }

    // Stand-in Activity: pola runOnUiThread + helper produksi.
    static class SimulatedActivity {
        final FakeSpinner spProtMode = new FakeSpinner();
        int protModePosition = 0;
        boolean scanCalled = false;

        SimulatedActivity() {
            // == pola onCreate v2.8: listener menjaga protModePosition ==
            spProtMode.listener = new FakeListener() {
                @Override public void onItemSelected(int position) {
                    protModePosition = position;
                }
            };
        }

        // == pola setSelectionOnUi produksi (v2.8): posting ke UI thread ==
        void setSelectionOnUi(final FakeSpinner sp, final int position) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    if (sp != null) sp.setSelection(position, true);
                }
            });
        }

        // runOnUiThread: Runnable SELALU jalan di UI thread.
        void runOnUiThread(Runnable r) { r.run(); }

        // == pola doProtCopyPicked LAMA (v2.7, buggy): setSelection langsung ==
        void doProtCopyPickedOld() {
            try {
                protModePosition = 0;
                if (spProtMode != null) spProtMode.setSelection(0, false);
                scanCalled = true; // == doProtScan() ==
            } catch (Exception e) {
                // == catch method itu: Toast "Gagal: ..." ==
                throw new RuntimeException("Gagal: " + e.getMessage());
            }
        }

        // == pola doProtCopyPicked BARU (v2.8): lewat helper UI thread ==
        void doProtCopyPickedNew() {
            try {
                protModePosition = 0;
                setSelectionOnUi(spProtMode, 0);
                scanCalled = true; // == doProtScan() ==
            } catch (Exception e) {
                throw new RuntimeException("Gagal: " + e.getMessage());
            }
        }

        // == pola doProtBuild v2.8: baca field, bukan Spinner ==
        int doProtBuildMode() { return protModePosition; }
    }

    // --- (B) Util cek statis ---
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

    public static void main(String[] args) throws Exception {
        System.out.println("== (A) Simulasi bug v2.7 vs perbaikan v2.8 ==");

        // 1) Pola LAMA: setSelection langsung dari background thread.
        SimulatedActivity old = new SimulatedActivity();
        old.spProtMode.selectedPosition = 1; // user sudah pilih FakeDex
        old.protModePosition = 1;
        boolean threw = false;
        try {
            old.doProtCopyPickedOld();
        } catch (RuntimeException e) {
            threw = e.getMessage().contains("Only the original thread");
        }
        check(threw, "pola LAMA: setSelection langsung dari bg thread melempar CalledFromWrongThreadException");
        check(old.spProtMode.selectedPosition == 0,
                "pola LAMA: posisi Spinner sudah berubah jadi 0 (R8) SEBELUM melempar — ini bug mode kembali ke R8");
        check(!old.scanCalled,
                "pola LAMA: doProtScan() TIDAK pernah dipanggil (catch menghentikan method) — ini bug target tidak ter-scan");

        // 2) Pola BARU: setSelectionOnUi dari background thread.
        SimulatedActivity nw = new SimulatedActivity();
        nw.spProtMode.selectedPosition = 1; // user sudah pilih FakeDex
        nw.protModePosition = 1;
        try {
            nw.doProtCopyPickedNew();
            check(true, "pola BARU: setSelectionOnUi dari bg thread TIDAK melempar");
        } catch (Throwable t) {
            check(false, "pola BARU: setSelectionOnUi dari bg thread TIDAK melempar — malah: " + t);
        }
        check(nw.scanCalled, "pola BARU: doProtScan() dipanggil (target ter-scan)");
        check(nw.spProtMode.selectedPosition == 0,
                "pola BARU: reset mode ke R8 untuk target baru TETAP terjadi (desain dipertahankan)");
        check(nw.protModePosition == 0,
                "pola BARU: listener ikut me-reset protModePosition ke 0");

        // 3) Mode bertahan: user pilih FakeDex SETELAH pilih target.
        SimulatedActivity m = new SimulatedActivity();
        m.doProtCopyPickedNew(); // target baru -> reset ke R8
        check(m.doProtBuildMode() == 0, "setelah pilih target baru, mode = R8 (0)");
        m.spProtMode.setSelection(1, true); // user pilih FakeDex di UI thread
        check(m.protModePosition == 1, "pilih FakeDex -> protModePosition = 1 (listener UI thread)");
        check(m.doProtBuildMode() == 1,
                "doProtBuild membaca mode FakeDex (1) dari field — TIDAK kembali ke R8");
        m.spProtMode.setSelection(2, true); // user pilih Pairip
        check(m.doProtBuildMode() == 2, "pilih Pairip -> doProtBuild membaca 2");

        System.out.println("== (B) Cek statis kode produksi MainActivity.java ==");
        File src = new File("/home/hatch/workspace/il2cpp-patcher-app/src/com/moddingtools/patcher/MainActivity.java");
        String code = new String(Files.readAllBytes(src.toPath()), StandardCharsets.UTF_8);

        // Helper setSelectionOnUi ada dan memakai runOnUiThread.
        int helper = code.indexOf("private void setSelectionOnUi(final Spinner sp, final int position)");
        check(helper > 0, "helper setSelectionOnUi(Spinner, int) ada");
        if (helper > 0) {
            String hb = methodBody(code, "private void setSelectionOnUi(final Spinner sp, final int position)");
            check(hb.contains("runOnUiThread"), "setSelectionOnUi memakai runOnUiThread");
            check(hb.contains("sp.setSelection(position)"), "setSelectionOnUi memanggil sp.setSelection(position)");
            check(hb.contains("if (sp != null)"), "setSelectionOnUi null-safe");
        }

        // doProtCopyPicked memakai helper, tanpa setSelection langsung.
        String copyBody = methodBody(code, "private void doProtCopyPicked(Uri uri)");
        check(!copyBody.isEmpty(), "method doProtCopyPicked ditemukan");
        check(copyBody.contains("setSelectionOnUi(spProtMode, 0)"),
                "doProtCopyPicked memakai setSelectionOnUi(spProtMode, 0)");
        check(!copyBody.contains("spProtMode.setSelection("),
                "doProtCopyPicked TIDAK ADA lagi spProtMode.setSelection langsung");
        check(copyBody.contains("protModePosition = 0;"),
                "doProtCopyPicked MASIH me-reset protModePosition = 0 untuk target baru (desain dipertahankan)");
        check(copyBody.contains("doProtScan();"),
                "doProtCopyPicked tetap memanggil doProtScan() (tidak terpotong exception)");

        // doProtBuild tidak membaca Spinner langsung.
        String buildBody = methodBody(code, "private void doProtBuild()");
        check(!buildBody.isEmpty(), "method doProtBuild ditemukan");
        check(!buildBody.contains("spProtMode.getSelectedItemPosition()"),
                "doProtBuild TIDAK membaca spProtMode.getSelectedItemPosition() langsung");
        check(buildBody.contains("protModePosition ==") || buildBody.contains("protModePosition !="),
                "doProtBuild memakai field protModePosition");

        // Listener OnItemSelected menjaga protModePosition.
        int lis = code.indexOf("spProtMode.setOnItemSelectedListener");
        check(lis > 0, "spProtMode.setOnItemSelectedListener ada (onCreate)");
        if (lis > 0) {
            String lb = code.substring(lis, Math.min(code.length(), lis + 500));
            check(lb.contains("protModePosition = position"),
                    "listener mengisi protModePosition = position");
        }

        // Audit 3 method Protector: bebas sentuhan View langsung.
        // Sentuhan langsung = receiver View (tv/btn/sp/pb/et/scroll + nama
        // field View) diikuti .setSelection/.setText/.setEnabled/.setAdapter/
        // .setProgress/.setVisibility/.append — helper aman (setText(,
        // setEnabledOnUi(, setSelectionOnUi(, showStepProgress, dst.) tidak
        // punya receiver dan tidak ikut tercocok.
        Pattern direct = Pattern.compile(
                "(tv\\w+|btn\\w+|sp\\w+|pb\\w+|et\\w+|scroll\\w+)\\s*\\.\\s*"
                + "(setSelection|setText|setEnabled|setAdapter|setProgress|setVisibility|append)\\s*\\(");
        for (String sig : new String[]{
                "private void doProtCopyPicked(Uri uri)",
                "private void doProtScan()",
                "private void doProtBuild()"}) {
            String body = methodBody(code, sig);
            Matcher mm = direct.matcher(body);
            StringBuilder found = new StringBuilder();
            while (mm.find()) found.append(mm.group()).append(" ");
            check(found.length() == 0,
                    "audit " + sig + ": tidak ada sentuhan View langsung"
                    + (found.length() > 0 ? " — ditemukan: " + found : ""));
        }

        System.out.println();
        System.out.println("ProtectorThreadTest: " + checks + " checks, " + fails + " FAIL");
        if (fails > 0) System.exit(1);
        System.out.println("ProtectorThreadTest: ALL OK");
    }
}
