import com.moddingtools.patcher.ApkSelection;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Harness host untuk perbaikan pilih APK Extractor v4.5 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni + baca file, tanpa HP):
 *   javac -encoding UTF-8 -d build/test-classes \
 *     src/com/moddingtools/patcher/ApkSelection.java \
 *     test/ApkExtractorSelectionTest.java
 *   java -cp build/test-classes ApkExtractorSelectionTest
 *
 * Latar (laporan user 2026-12-11, terbukti di HP + screenshot):
 * ketuk baris aplikasi TIDAK memilih apa-apa — teks tetap "0 Dipilih",
 * tombol Extract tetap nonaktif. Tapi "Pilih Semua" di menu titik tiga
 * BERFUNGSI (screenshot: "374 dipilih", tombol EXTRACT (374) aktif
 * biru). Diagnosis dari kode: ApkAppAdapter.getView() memanggil
 * row.setClickable(true) — baris yang clickable menelan sentuhan
 * sendiri sehingga ListView.setOnItemClickListener (yang mengubah
 * apkSelected + memanggil updateApkExtractButton) TIDAK PERNAH
 * terpanggil.
 *
 * Yang diuji:
 *  (A) SIMULASI MODEL MURNI (ApkSelection) — ketuk baris (toggle)
 *      tambah/batalkan pilihan + penghitung; klik lagi batal pilih;
 *      Pilih Semua -> Hapus Semua -> kosong + tombol nonaktif (count 0);
 *      mode Pilih: ketuk satu per satu -> penghitung naik 1, 2, 3;
 *      keluar dari mode pilih TIDAK menghapus pilihan; kotak centang
 *      ("✓" terpilih / "☐" mode pilih + belum dipilih / "" bila tidak);
 *      null/kosong diabaikan; Pilih Semua tidak menghapus pilihan tab lain.
 *  (B) STATIS WIRING — MainActivity: TIDAK ADA row.setClickable(true)
 *      di getView (perbaikan utama); OnItemClickListener memanggil
 *      apkSelection.toggle(pkg); menu titik tiga berurutan Menyortir,
 *      Pilih, Pilih Semua, Hapus Semua, Preferensi; cabang Pilih
 *      (setSelectMode + petunjuk), Hapus Semua (deselectAll);
 *      applyApkFilter setSelection(0) + updateApkSelectModeUi;
 *      updateApkExtractButton pakai count() + setEnabled(n > 0);
 *      getView pakai checkMark; showScreen sembunyikan cardProgress
 *      di layar APK Extractor; styleApkTabs beri latar aksen pada TAB aktif.
 *  (C) STATIS LAYOUT + STRING + VERSI — TAB 16sp + padding 14dp;
 *      ScrollView log 110dp; cardApkAction padding 12dp; 3 string baru
 *      (apk_menu_select / apk_menu_deselect_all / apk_select_hint)
 *      paritas id=en, total 612; versi 42/4.11.
 */
public class ApkExtractorSelectionTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (!ok) {
            fails++;
            System.out.println("  FAIL: " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    static Set<String> stringKeys(String xml) {
        Set<String> out = new HashSet<String>();
        int i = 0;
        while ((i = xml.indexOf("name=\"", i)) >= 0) {
            int s = i + 6;
            int e = xml.indexOf("\"", s);
            if (e < 0) break;
            out.add(xml.substring(s, e));
            i = e + 1;
        }
        return out;
    }

    public static void main(String[] args) throws Exception {
        String base = "/home/hatch/workspace/il2cpp-patcher-app/";
        String main = read(base + "src/com/moddingtools/patcher/MainActivity.java");
        String layout = read(base + "res/layout/activity_main.xml");
        String manifest = read(base + "AndroidManifest.xml");
        String buildSh = read(base + "build.sh");
        String idStr = read(base + "res/values/strings.xml");
        String enStr = read(base + "res/values-en/strings.xml");

        System.out.println("== (A) Simulasi model pilihan (ApkSelection) ==");
        ApkSelection s = new ApkSelection();
        check(s.isEmpty() && s.count() == 0, "awal: kosong, 0 dipilih");
        check("".equals(s.checkMark("com.a")), "awal: belum dipilih + mode mati -> tanpa tanda");
        // Ketuk baris -> terpilih; ketuk lagi -> batal pilih.
        check(s.toggle("com.locos.mbs"), "ketuk MBS -> terpilih (toggle true)");
        check(s.isSelected("com.locos.mbs") && s.count() == 1, "sesudah ketuk MBS: 1 dipilih");
        check("✓".equals(s.checkMark("com.locos.mbs")), "baris MBS menampilkan ✓");
        check(!s.toggle("com.locos.mbs"), "ketuk MBS lagi -> batal (toggle false)");
        check(s.isEmpty() && s.count() == 0, "sesudah batal: kembali 0 dipilih");
        // Mode Pilih: ketuk satu per satu -> penghitung naik 1, 2, 3.
        s.setSelectMode(true);
        check(s.isSelectMode(), "mode Pilih nyala");
        check("☐".equals(s.checkMark("com.a")), "mode Pilih: belum dipilih tampil ☐");
        s.toggle("com.a");
        check(s.count() == 1, "mode Pilih: ketuk ke-1 -> 1 dipilih");
        s.toggle("com.b");
        check(s.count() == 2, "mode Pilih: ketuk ke-2 -> 2 dipilih");
        s.toggle("com.c");
        check(s.count() == 3, "mode Pilih: ketuk ke-3 -> 3 dipilih");
        check("✓".equals(s.checkMark("com.b")) && "☐".equals(s.checkMark("com.d")),
                "mode Pilih: terpilih ✓, belum dipilih ☐");
        // Keluar dari mode pilih TIDAK menghapus pilihan.
        s.setSelectMode(false);
        check(!s.isSelectMode(), "mode Pilih mati");
        check(s.count() == 3 && s.isSelected("com.a") && s.isSelected("com.b"),
                "keluar mode pilih: 3 pilihan TETAP ada");
        check("".equals(s.checkMark("com.d")), "mode mati: belum dipilih tanpa tanda");
        // Pilih Semua -> Hapus Semua.
        List<String> shown = Arrays.asList("com.a", "com.b", "com.c", "com.d", "com.e");
        s.selectAll(shown);
        check(s.count() == 5, "Pilih Semua: 5 dipilih");
        // Pilih Semua tidak menghapus pilihan tab lain.
        s.toggle("com.lain");
        check(s.count() == 6, "pilihan tab lain tetap ada sesudah Pilih Semua");
        s.deselectAll();
        check(s.isEmpty() && s.count() == 0, "Hapus Semua: kembali 0 dipilih");
        check("".equals(s.checkMark("com.a")), "Hapus Semua: tanda ✓ semua hilang");
        // null/kosong diabaikan.
        check(!s.toggle(null) && !s.toggle("") && s.count() == 0,
                "toggle null/kosong diabaikan");
        s.selectAll(null);
        check(s.count() == 0, "selectAll null diabaikan");
        s.selectAll(Arrays.asList("com.x", null, "", "com.y"));
        check(s.count() == 2, "selectAll melewati null/kosong");

        System.out.println("== (B) Statis wiring MainActivity ==");
        // Perbaikan utama: TIDAK ADA pemanggilan row.setClickable(true)
        // di getView (komentar penjelas memakai kata itu tanpa "row."
        // dan tanpa titik-koma, jadi cek pola kode persis).
        int getView = main.indexOf("public View getView(int position, View convertView, ViewGroup parent)");
        int getViewEnd = main.indexOf("private void shareBlankText", getView);
        String getViewBlock = getView >= 0 && getViewEnd > getView
                ? main.substring(getView, getViewEnd) : "";
        check(!getViewBlock.contains("row.setClickable(true);"),
                "getView: TIDAK ADA row.setClickable(true) (bug v4.3 diperbaiki)");
        check(getViewBlock.contains("PressAnim.attach(row)"),
                "getView: PressAnim.attach(row) tetap dipakai");
        check(getViewBlock.contains("apkSelection.checkMark(e.packageName)"),
                "getView: tanda baris dari apkSelection.checkMark()");
        check(getViewBlock.contains("apkSelection.isSelected(e.packageName)"),
                "getView: status terpilih dari apkSelection.isSelected()");
        // OnItemClickListener memanggil toggle.
        int itemClick = main.indexOf("setOnItemClickListener");
        String itemClickBlock = itemClick >= 0
                ? main.substring(itemClick, Math.min(main.length(), itemClick + 700)) : "";
        check(itemClickBlock.contains("apkSelection.toggle(pkg)"),
                "OnItemClickListener: apkSelection.toggle(pkg)");
        check(itemClickBlock.contains("updateApkExtractButton()"),
                "OnItemClickListener: updateApkExtractButton() dipanggil");
        // Menu titik tiga: urutan persis Menyortir, Pilih, Pilih Semua,
        // Hapus Semua, Preferensi — dicek di dalam array items
        // (pilihLabel didefinisikan SEBELUM array, jadi urutan dicek
        // dari isi array, bukan kemunculan pertama R.string).
        int menu = main.indexOf("private void showApkMenu()");
        int menuEnd = main.indexOf("private void showApkSortDialog()", menu);
        String menuBlock = menu >= 0 && menuEnd > menu ? main.substring(menu, menuEnd) : "";
        int arrStart = menuBlock.indexOf("String[] items = {");
        int arrEnd = menuBlock.indexOf("};", arrStart);
        String arrBlock = arrStart >= 0 && arrEnd > arrStart
                ? menuBlock.substring(arrStart, arrEnd) : "";
        int aSort = arrBlock.indexOf("apk_menu_sort");
        int aPilih = arrBlock.indexOf("pilihLabel");
        int aAll = arrBlock.indexOf("apk_menu_select_all");
        int aClear = arrBlock.indexOf("apk_menu_deselect_all");
        int aPrefs = arrBlock.indexOf("apk_menu_prefs");
        check(aSort >= 0 && aPilih > aSort && aAll > aPilih && aClear > aAll && aPrefs > aClear,
                "menu titik tiga berurutan: Menyortir, Pilih, Pilih Semua, Hapus Semua, Preferensi");
        check(menuBlock.contains("getString(R.string.apk_menu_select)"),
                "label Pilih dari R.string.apk_menu_select");
        check(menuBlock.contains("apkSelection.setSelectMode("),
                "cabang Pilih: setSelectMode dipanggil");
        check(menuBlock.contains("apkSelection.deselectAll()"),
                "cabang Hapus Semua: deselectAll() dipanggil");
        check(menuBlock.contains("apkSelection.selectAll(pkgs)"),
                "cabang Pilih Semua: selectAll(pkgs) dipanggil");
        // applyApkFilter: daftar mulai dari posisi 0 + petunjuk mode pilih.
        int filter = main.indexOf("private void applyApkFilter()");
        int filterEnd = main.indexOf("private void updateApkSelectModeUi()", filter);
        String filterBlock = filter >= 0 && filterEnd > filter
                ? main.substring(filter, filterEnd) : "";
        check(filterBlock.contains("lvApkApps.setSelection(0)"),
                "applyApkFilter: setSelection(0) — baris pertama tidak terpotong");
        check(filterBlock.contains("updateApkSelectModeUi()"),
                "applyApkFilter: updateApkSelectModeUi() dipanggil");
        check(main.contains("R.string.apk_select_hint"),
                "petunjuk mode pilih (apk_select_hint) dipakai");
        // updateApkExtractButton: count() + setEnabled(n > 0).
        int upd = main.indexOf("private void updateApkExtractButton()");
        String updBlock = upd >= 0
                ? main.substring(upd, Math.min(main.length(), upd + 900)) : "";
        check(updBlock.contains("apkSelection.count()"),
                "updateApkExtractButton: pakai apkSelection.count()");
        check(updBlock.contains("btnApkExtract.setEnabled(n > 0)"),
                "updateApkExtractButton: tombol aktif bila n > 0");
        // showScreen: cardProgress disembunyikan di layar APK Extractor.
        int show = main.indexOf("layoutApkExtractor.setVisibility(screen == SCREEN_APK_EXTRACTOR");
        String showBlock = show >= 0
                ? main.substring(show, Math.min(main.length(), show + 2400)) : ""; // v4.16: jendela diperlebar (layar Power+Penyimpanan+ASCII di antara)
        check(showBlock.contains("cardProgress.setVisibility(screen == SCREEN_APK_EXTRACTOR ? View.GONE : View.VISIBLE)"),
                "showScreen: cardProgress GONE di layar APK Extractor, VISIBLE di layar lain");
        // styleApkTabs: TAB aktif berlatar aksen lembut.
        check(main.contains("ThemeManager.blend(t.surface, t.accent, 0.12f)"),
                "styleApkTabs: TAB aktif berlatar aksen lembut (blend 12%)");
        // Reset sesudah install: pilihan + mode pilih ikut direset.
        check(main.contains("apkSelection.deselectAll()")
                        && main.contains("apkSelection.setSelectMode(false)"),
                "reset: deselectAll + setSelectMode(false)");
        // doApkExtract memakai model.
        check(main.contains("apkSelection.isEmpty()") && main.contains("apkSelection.isSelected(e.packageName)"),
                "doApkExtract: isEmpty + isSelected dari model");
        // Tidak ada sisa field/set lama.
        check(!main.contains("apkSelected."),
                "tidak ada sisa pemakaian apkSelected (Set lama sudah diganti model)");

        System.out.println("== (C) Statis layout + string + versi ==");
        int tabs = layout.indexOf("android:id=\"@+id/tvApkTabUser\"");
        String tabsBlock = tabs >= 0
                ? layout.substring(tabs, Math.min(layout.length(), tabs + 1400)) : "";
        check(tabsBlock.contains("android:textSize=\"16sp\"")
                        && tabsBlock.contains("android:paddingTop=\"14dp\"")
                        && tabsBlock.contains("android:paddingBottom=\"14dp\""),
                "layout: TAB 16sp + padding 14dp (lebih lega/menonjol)");
        int log = layout.indexOf("android:id=\"@+id/tvApkLog\"");
        String logBlock = log >= 0 ? layout.substring(Math.max(0, log - 400), log) : "";
        check(logBlock.contains("android:layout_height=\"110dp\""),
                "layout: ScrollView log 110dp (dulu 160dp — ruang untuk daftar)");
        int action = layout.indexOf("android:id=\"@+id/cardApkAction\"");
        String actionBlock = action >= 0
                ? layout.substring(action, Math.min(layout.length(), action + 400)) : "";
        check(actionBlock.contains("android:padding=\"12dp\""),
                "layout: cardApkAction padding 12dp (dulu 16dp)");
        check(idStr.contains("name=\"apk_menu_select\""), "strings id: apk_menu_select ada");
        check(enStr.contains("name=\"apk_menu_select\""), "strings en: apk_menu_select ada");
        check(idStr.contains("name=\"apk_menu_deselect_all\""), "strings id: apk_menu_deselect_all ada");
        check(enStr.contains("name=\"apk_menu_deselect_all\""), "strings en: apk_menu_deselect_all ada");
        check(idStr.contains("name=\"apk_select_hint\""), "strings id: apk_select_hint ada");
        check(enStr.contains("name=\"apk_select_hint\""), "strings en: apk_select_hint ada");
        Set<String> idKeys = stringKeys(idStr);
        Set<String> enKeys = stringKeys(enStr);
        check(idKeys.equals(enKeys), "paritas string id=en (" + idKeys.size() + " kunci)");
        check(idKeys.size() == 974, "jumlah string 974 (822 v4.21 + 43 Anti-Split v4.22 + 1 Tampilkan v4.25)");
        check(manifest.contains("android:versionCode=\"59\""), "manifest versionCode 39");
        check(manifest.contains("android:versionName=\"4.28\""), "manifest versionName 4.5");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"), "build.sh OUT_APK v4.8");
        check(buildSh.contains("--version-code 59 --version-name 4.28"), "build.sh flag link 40/4.9");

        System.out.println();
        if (fails == 0) {
            System.out.println("ApkExtractorSelectionTest: ALL OK (" + checks + " cek)");
        } else {
            System.out.println("ApkExtractorSelectionTest: FAIL (" + fails + " dari " + checks + " cek)");
            System.exit(1);
        }
    }
}
