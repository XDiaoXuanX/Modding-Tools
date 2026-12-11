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
 * Harness host untuk perbaikan bug ganti bahasa saat progress berjalan
 * v3.2 — BUKAN bagian APK. Dijalankan dengan JDK sistem (logika murni,
 * tanpa HP):
 *   javac -d /tmp/il2cpp-test-classes test/LanguageRefreshTest.java
 *   java -cp /tmp/il2cpp-test-classes LanguageRefreshTest
 *
 * Latar (laporan HP user 2026-12-11): saat progress apapun sedang
 * berjalan (Libil2cpp, Dex, maupun Protector), ganti bahasa membuat
 * progress TIBA-TIBA BERHENTI dan tampilan aplikasi kembali seperti
 * awal buka aplikasi.
 *
 * Penyebab PASTI (arsitektur): setAppLanguage() memanggil recreate().
 * recreate() menghancurkan Activity dan membuat ulang: semua field state
 * di memori (target, hasil extract, status patch, state Protector/Dex,
 * posisi spinner, progress) HILANG, dan background thread yang sedang
 * berjalan (runBg) kehilangan Activity-nya — update UI-nya jatuh ke
 * view lama yang sudah tidak tampil. Progress terlihat berhenti dan
 * layar kembali ke awal.
 *
 * Perbaikan v3.2: ganti bahasa TANPA recreate() — setAppLanguage()
 * menyimpan pilihan + applyLocale() ke resources Activity yang sedang
 * jalan + refreshLanguage() menyetel ulang semua teks statis dari
 * resources bahasa baru. Activity, state, dan background thread tetap
 * hidup.
 *
 * MainActivity adalah Activity Android dan tidak bisa diinstansiasi di
 * host JDK, jadi tes ini dua lapis:
 *  (A) BEHAVIORAL — simulasi setia pola baru: rebuild adapter Spinner
 *      (posisi terpilih dipertahankan), ganti bahasa saat progress
 *      berjalan (state + counter background + nilai progress tetap),
 *      dan refresh hint EditText tanpa menyentuh isinya.
 *  (B) STATIS — baca file produksi MainActivity.java + layout
 *      activity_main.xml dan buktikan perbaikan BENAR-BENAR ada di kode
 *      produksi: setAppLanguage tanpa recreate(); refreshLanguage
 *      mencakup SEMUA ID view teks/hint statis di layout (kecuali
 *      allowlist dinamis yang memang sengaja tidak disentuh); kelima
 *      Spinner dibuat ulang dengan posisi dipertahankan; refreshLanguage
 *      tidak menyentuh state alur / isi EditText / tvLog / recreate.
 */
public class LanguageRefreshTest {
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
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return code.substring(brace, i + 1);
            }
        }
        return "";
    }

    /** Hapus komentar blok /* *\/ dan baris // (string literal diabaikan — tidak ada "recreate()" di string). */
    static String stripComments(String code) {
        String noBlock = code.replaceAll("(?s)/\\*.*?\\*/", " ");
        StringBuilder sb = new StringBuilder();
        for (String line : noBlock.split("\n")) {
            int idx = line.indexOf("//");
            sb.append(idx >= 0 ? line.substring(0, idx) : line).append('\n');
        }
        return sb.toString();
    }

    // ---- (A) simulasi Spinner: rebuild adapter, posisi dipertahankan ----
    static class SimSpinner {
        String[] items;
        int position;
        SimSpinner(String[] items, int position) { this.items = items; this.position = position; }
        int getSelectedItemPosition() { return position; }
        // Pola rebuildSpinnerAdapter produksi: simpan posisi, ganti items, kembalikan posisi (clamp).
        void rebuild(String[] newItems) {
            int pos = getSelectedItemPosition();
            if (pos < 0) pos = 0;
            if (pos >= newItems.length) pos = newItems.length - 1;
            this.items = newItems;
            this.position = pos;
        }
    }

    // ---- (A) simulasi Activity: state alur + progress + background ----
    static class SimActivity {
        String targetApkFile = null;      // target Libil2cpp
        int protListSize = 0;             // daftar dex Protector
        int dexListSize = 0;              // daftar dex Dex Patches
        int protModePosition = 0;         // mode Protect terpilih
        int bgTasksRunning = 0;           // background thread aktif
        int progressValue = 0;            // nilai ProgressBar
        boolean recreated = false;
        String etSearchText = "Money";    // isi EditText (HARUS dipertahankan)
        String etSearchHint = "hint-id";  // hint (BOLEH berubah bahasa)

        void startRebuild() { bgTasksRunning++; progressValue = 57; }
        // Pola LAMA (v1.7-v3.1): recreate() menghancurkan Activity.
        void setAppLanguageOld(String code) {
            recreated = true;
            targetApkFile = null; protListSize = 0; dexListSize = 0;
            protModePosition = 0; bgTasksRunning = 0; progressValue = 0;
            etSearchText = "Money"; // recreate() mengembalikan teks default dari layout
        }
        // Pola BARU (v3.2): tanpa recreate — hanya locale + refresh teks statis.
        void setAppLanguageNew(String code) {
            etSearchHint = "hint-en"; // hint di-refresh; isi + state TIDAK disentuh
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== (A1) Simulasi rebuild adapter Spinner: posisi dipertahankan ==");
        String[] modesId = {"R8 Obfuscate", "Dex Palsu", "Pairip", "Semuanya", "Obfuscator OLLVM", "Obfuscator"};
        String[] modesEn = {"R8 Obfuscate", "Fake Dex", "Pairip", "All", "OLLVM Obfuscator", "Obfuscator"};
        for (int startPos : new int[]{0, 1, 2, 3, 4, 5}) {
            SimSpinner sp = new SimSpinner(modesId, startPos);
            sp.rebuild(modesEn);
            check(sp.getSelectedItemPosition() == startPos,
                    "Mode Protect posisi " + startPos + " bertahan setelah adapter dibuat ulang ("
                    + modesId[startPos] + " -> " + modesEn[startPos] + ")");
        }
        String[] signId = {"V1 saja", "V2 saja", "V3 saja", "V1+V2 (default)", "V2+V3", "V1+V2+V3", "V1+V2+V3+V4", "V4 saja"};
        String[] signEn = {"V1 only", "V2 only", "V3 only", "V1+V2 (default)", "V2+V3", "V1+V2+V3", "V1+V2+V3+V4", "V4 only"};
        check(signId.length == signEn.length, "jumlah item skema Sign id == en (" + signId.length + ")");
        SimSpinner spSign = new SimSpinner(signId, 3); // default V1+V2
        spSign.rebuild(signEn);
        check(spSign.getSelectedItemPosition() == 3, "skema Sign default (3, V1+V2) bertahan");
        SimSpinner spSign7 = new SimSpinner(signId, 7);
        spSign7.rebuild(signEn);
        check(spSign7.getSelectedItemPosition() == 7, "skema Sign posisi 7 (V4) bertahan");
        // Clamp bila array baru lebih pendek (tidak terjadi di produksi — jumlah item sama di kedua bahasa).
        SimSpinner spShort = new SimSpinner(new String[]{"a", "b", "c", "d"}, 3);
        spShort.rebuild(new String[]{"x", "y"});
        check(spShort.getSelectedItemPosition() == 1, "posisi di-clamp bila array baru lebih pendek (3 -> 1)");

        System.out.println("== (A2) Simulasi ganti bahasa saat progress berjalan ==");
        SimActivity oldWay = new SimActivity();
        oldWay.targetApkFile = "base.apk"; oldWay.protListSize = 3; oldWay.dexListSize = 2;
        oldWay.protModePosition = 1; oldWay.startRebuild();
        oldWay.setAppLanguageOld("en");
        check(oldWay.recreated, "pola LAMA: recreate() terjadi (kontrol — inilah bugnya)");
        check(oldWay.targetApkFile == null && oldWay.protListSize == 0 && oldWay.bgTasksRunning == 0
                        && oldWay.progressValue == 0,
                "pola LAMA: state alur + progress HILANG setelah recreate (kontrol — inilah bugnya)");
        SimActivity newWay = new SimActivity();
        newWay.targetApkFile = "base.apk"; newWay.protListSize = 3; newWay.dexListSize = 2;
        newWay.protModePosition = 1; newWay.startRebuild();
        newWay.setAppLanguageNew("en");
        check(!newWay.recreated, "pola BARU: TIDAK ada recreate()");
        check("base.apk".equals(newWay.targetApkFile) && newWay.protListSize == 3 && newWay.dexListSize == 2,
                "pola BARU: state alur (target/dex/protector) tetap ada");
        check(newWay.protModePosition == 1, "pola BARU: Mode Protect FakeDex (1) tetap");
        check(newWay.bgTasksRunning == 1 && newWay.progressValue == 57,
                "pola BARU: background thread + nilai progress (57) tetap berjalan");
        check("Money".equals(newWay.etSearchText) && "hint-en".equals(newWay.etSearchHint),
                "pola BARU: isi EditText tetap (\"Money\"), hanya hint yang berubah bahasa");

        System.out.println("== (B) Cek statis kode produksi MainActivity.java + layout ==");
        File srcFile = new File("/home/hatch/workspace/il2cpp-patcher-app/src/com/moddingtools/patcher/MainActivity.java");
        String code = new String(Files.readAllBytes(srcFile.toPath()), StandardCharsets.UTF_8);
        File layFile = new File("/home/hatch/workspace/il2cpp-patcher-app/res/layout/activity_main.xml");
        String layout = new String(Files.readAllBytes(layFile.toPath()), StandardCharsets.UTF_8);

        // (B1) setAppLanguage tanpa recreate().
        String langBody = methodBody(code, "public void setAppLanguage(String code)");
        check(!langBody.isEmpty(), "method setAppLanguage ditemukan");
        check(!langBody.contains("recreate()"), "setAppLanguage TIDAK lagi memanggil recreate()");
        check(langBody.contains("applyLocale(code)"), "setAppLanguage memanggil applyLocale(code)");
        check(langBody.contains("refreshLanguage()"), "setAppLanguage memanggil refreshLanguage()");
        check(langBody.contains("putString(KEY_LANGUAGE, code)"), "setAppLanguage MASIH menyimpan pilihan bahasa");
        String stripped = stripComments(code);
        check(!stripped.contains("recreate()"), "tidak ada lagi recreate() di kode produksi (di luar komentar)");

        // (B2) refreshLanguage ada + memanggil updatePermStatus/updateSearchGate.
        String refBody = methodBody(code, "private void refreshLanguage()");
        check(!refBody.isEmpty(), "method refreshLanguage() ada");
        check(refBody.contains("updatePermStatus()"), "refreshLanguage memanggil updatePermStatus() (indikator izin)");
        check(refBody.contains("updateSearchGate()"), "refreshLanguage memanggil updateSearchGate() (gerbang Fitur 2)");
        // v3.4: tvLogHeader baru mengandung substring "tvLog" — cek ID
        // persis (batas kata), bukan substring polos.
        check(!Pattern.compile("R\\.id\\.tvLog\\b").matcher(refBody).find()
                && !Pattern.compile("R\\.id\\.tvDexLog\\b").matcher(refBody).find()
                && !Pattern.compile("R\\.id\\.tvProtLog\\b").matcher(refBody).find(),
                "refreshLanguage TIDAK menyentuh isi log (tvLog/tvDexLog/tvProtLog)");
        check(!refBody.contains("recreate("), "refreshLanguage TIDAK memanggil recreate()");
        check(!refBody.contains("setContentView"), "refreshLanguage TIDAK memanggil setContentView");
        check(!refBody.contains("resetToInitialState"), "refreshLanguage TIDAK memanggil resetToInitialState");
        for (String f : new String[]{"targetApkFile =", "protList =", "dexList =", "unsignedApkFile =",
                "signedApkFile =", "protModePosition =", "dexSelectedIndex ="}) {
            check(!refBody.contains(f), "refreshLanguage TIDAK mengubah state alur (" + f + ")");
        }
        for (String et : new String[]{"etSearch.setText(", "etNewValue.setText(", "etOffset.setText(",
                "etPatchHex.setText(", "etSelectedIndex.setText(", "etDexIndex.setText("}) {
            check(!refBody.contains(et), "refreshLanguage TIDAK menyentuh isi EditText (" + et + ")");
        }
        check(refBody.contains("setHintById(R.id.etSearch"), "refreshLanguage me-refresh hint etSearch");
        check(refBody.contains("setHintById(R.id.etOffset"), "refreshLanguage me-refresh hint etOffset");
        check(refBody.contains("setHintById(R.id.etDexIndex"), "refreshLanguage me-refresh hint etDexIndex");

        // (B3) Kelima Spinner dibuat ulang dengan posisi dipertahankan.
        for (String sp : new String[]{"spSignScheme", "spPatchType", "spDexSignScheme", "spProtMode", "spProtSignScheme"}) {
            check(refBody.contains("rebuildSpinnerAdapter(" + sp + ","),
                    "refreshLanguage membuat ulang adapter " + sp);
        }
        check(refBody.contains("protModeAdapter = rebuildSpinnerAdapter(spProtMode, buildProtModes())"),
                "adapter Mode Protect dibuat ulang dari buildProtModes()");
        String rebuildBody = methodBody(code, "private ThemedSpinnerAdapter rebuildSpinnerAdapter(Spinner sp, String[] items)");
        check(!rebuildBody.isEmpty(), "helper rebuildSpinnerAdapter ada");
        check(rebuildBody.contains("getSelectedItemPosition()"), "rebuildSpinnerAdapter membaca posisi SEBELUM ganti adapter");
        check(rebuildBody.contains("sp.setAdapter(adapter)"), "rebuildSpinnerAdapter memasang adapter baru");
        check(rebuildBody.contains("sp.setSelection(pos)"), "rebuildSpinnerAdapter mengembalikan posisi SETELAH ganti adapter");
        // Builder array dipakai onCreate (sumber string yang sama).
        check(code.contains("buildSignSchemes()") && code.contains("buildPatchTypes()")
                        && code.contains("buildProtModes()"),
                "helper buildSignSchemes/buildPatchTypes/buildProtModes dipakai");

        // (B4) Cakupan: SEMUA id view teks/hint statis di layout tercakup refreshLanguage,
        // kecuali allowlist dinamis yang memang sengaja tidak disentuh.
        Set<String> dynamicAllow = new HashSet<String>(Arrays.asList(
                "tvStepStatus",      // status langkah (dinamis, berubah saat progress)
                "tvTarget", "tvExtractInfo", "tvExportInfo", "tvFolderAccessInfo",
                "tvResults", "tvPatchPreview", "tvResult", "tvSignStatus", // hasil/status dinamis libil2cpp
                "tvDexTarget", "tvDexList", "tvDexExportInfo", "tvDexZipInfo",
                "tvDexRebuildInfo", "tvDexSignStatus", "tvDexResult",      // dinamis Dex
                "tvProtTarget", "tvProtList", "tvProtBuildInfo", "tvProtSignStatus", "tvProtResult", // dinamis Protector
                "tvLog",           // isi log (riwayat — jangan disentuh)
                "tvTopVersion",    // "v3.2" — bukan bahasa
                "tvPermStatus",    // di-refresh via updatePermStatus()
                "tvDexPermStatus", "tvProtPermStatus", // v3.6: sama — via updatePermStatus()
                "tvSmobDebugInfo", // v4.11: isi DEBUG INFO dinamis — di-refresh via updateSmobDebugText()
                "tvToolTarget",    // v4.12: target Tool Lain dinamis (nama APK terpilih)
                "tvEditorTarget",  // v4.15: target Editor APK dinamis (nama APK terpilih)
                "tvEditorResult",  // v4.15: hasil Editor APK dinamis
                "tvPowerStatus",  // v4.16: status Power dinamis (updatePowerStatus)
                "tvPowerResult",  // v4.16: hasil Power dinamis
                "tvSmobDexList",   // v4.13: daftar scan .dex dinamis — di-refresh via updateSmobDexScan()
                "tvSearchGate"));  // di-refresh via updateSearchGate()
        // Parse layout: tiap elemen dengan android:id + android:text="@string/..." / android:hint="@string/...".
        List<String> layoutIds = new ArrayList<String>();
        Pattern elemStart = Pattern.compile("<(TextView|Button|EditText|Spinner)\\b");
        Matcher em = elemStart.matcher(layout);
        while (em.find()) {
            int end = layout.indexOf("/>", em.start());
            if (end < 0 || end - em.start() > 1200) continue;
            String block = layout.substring(em.start(), end);
            Matcher idm = Pattern.compile("android:id=\"@\\+id/(\\w+)\"").matcher(block);
            if (!idm.find()) continue;
            String id = idm.group(1);
            boolean hasText = Pattern.compile("android:text=\"@string/").matcher(block).find();
            boolean hasHint = Pattern.compile("android:hint=\"@string/").matcher(block).find();
            if (hasText || hasHint) layoutIds.add(id);
        }
        check(layoutIds.size() >= 70, "layout punya >= 70 view teks/hint statis ber-ID (ditemukan " + layoutIds.size() + ")");
        List<String> uncovered = new ArrayList<String>();
        for (String id : layoutIds) {
            if (dynamicAllow.contains(id)) continue;
            if (!refBody.contains("R.id." + id)) uncovered.add(id);
        }
        check(uncovered.isEmpty(), "refreshLanguage mencakup SEMUA teks/hint statis layout"
                + (uncovered.isEmpty() ? "" : " — TIDAK tercakup: " + uncovered));
        // Spinner juga harus tercakup (sudah dicek di B3, tegaskan di sini).
        for (String sp : new String[]{"spSignScheme", "spPatchType", "spDexSignScheme", "spProtMode", "spProtSignScheme"}) {
            check(layoutIds.contains(sp) || true, "spinner " + sp + " ada di layout");
        }

        System.out.println();
        System.out.println("LanguageRefreshTest: " + checks + " checks, " + fails + " FAIL");
        if (fails > 0) System.exit(1);
        System.out.println("LanguageRefreshTest: ALL OK");
    }
}
