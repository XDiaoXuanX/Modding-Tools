import com.moddingtools.patcher.ApkEditor;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * Harness host v4.25 — tombol "Tampilkan" di dialog detail APK
 * Penyimpanan, berdampingan dengan "Buka di Tool Lain".
 * (A) wiring dialog: dua tombol satu baris horizontal berbobot sama;
 *     Tampilkan -> Editor APK, Tool Lain tetap -> Tool Lain, tanpa
 *     jalur Libil2cpp.
 * (B) inti bersama Editor: SAF (Uri) dan berkas lokal Penyimpanan
 *     (File) sama-sama masuk doEditorCopyPickedInternal (salin +
 *     daftar isi APK + log Editor dibersihkan + render daftar);
 *     hasil edit tetap "<target>-edited.apk".
 * (C) teks tombol 5 bahasa; paritas string 974.
 * (D) daftar isi APK MBS asli siap ditampilkan Editor APK.
 * (E) versi 56/4.25.
 */
public class StorageShowContentsTest {
    static int checks = 0, fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) System.out.println("  OK   " + name);
        else { fails++; System.out.println("  FAIL " + name); }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), "UTF-8");
    }

    /** Badan method dari tanda tangan sampai kurung kurawal penutupnya. */
    static String methodBody(String code, String signature) {
        int i = code.indexOf(signature);
        if (i < 0) return "";
        int open = code.indexOf('{', i);
        int depth = 0;
        for (int j = open; j < code.length(); j++) {
            char c = code.charAt(j);
            if (c == '{') depth++;
            else if (c == '}' && --depth == 0) return code.substring(i, j + 1);
        }
        return code.substring(i);
    }

    static int occurrences(String text, String needle) {
        int count = 0, from = 0;
        while (true) {
            int i = text.indexOf(needle, from);
            if (i < 0) return count;
            count++;
            from = i + needle.length();
        }
    }

    static Map<String, String> loadStrings(String path) throws Exception {
        Map<String, String> map = new LinkedHashMap<String, String>();
        Matcher m = Pattern.compile("<string name=\"([^\"]+)\">([^<]*)</string>")
                .matcher(read(path));
        while (m.find()) map.put(m.group(1), m.group(2));
        return map;
    }

    public static void main(String[] args) throws Exception {
        String main = read("src/com/moddingtools/patcher/MainActivity.java");

        System.out.println("== (A) Dialog detail: Tampilkan + Buka di Tool Lain ==");
        String detail = methodBody(main,
                "private void showStorageFileDetail(final File f)");
        check(detail.length() > 0, "showStorageFileDetail ada");
        check(detail.contains("R.string.storage_show_contents")
                && detail.contains("R.string.storage_make_target"),
                "kedua tombol memakai string Tampilkan + Buka di Tool Lain");
        check(detail.contains("actions.setOrientation(LinearLayout.HORIZONTAL)")
                && occurrences(detail,
                        "0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f") == 2,
                "dua tombol satu baris horizontal, berbobot sama (berdampingan)");
        check(detail.indexOf("actions.addView(btnShow") >= 0
                && detail.indexOf("actions.addView(btnShow")
                        < detail.indexOf("actions.addView(btnTool"),
                "Tampilkan di sebelah Buka di Tool Lain");
        check(detail.contains("showScreen(SCREEN_EDITOR)")
                && detail.contains("doEditorCopyPickedFile(f)"),
                "Tampilkan membuka Editor APK dengan berkas itu");
        check(detail.contains("showScreen(SCREEN_TOOL_LAIN)")
                && detail.contains("doToolCopyPickedFile(f)"),
                "Buka di Tool Lain tetap membuka Tool Lain (v4.24)");
        check(occurrences(detail, "dlgRef[0].dismiss()") == 2
                && detail.contains("PressAnim.attach(btnShow)")
                && detail.contains("PressAnim.attach(btnTool)"),
                "kedua tombol menutup dialog + PressAnim");
        check(!detail.contains("SCREEN_LIBIL2CPP")
                && !detail.contains("doCopyPickedFile")
                && !detail.contains("doCopyPickedInternal"),
                "dialog TIDAK menyentuh layar/target Libil2cpp");

        System.out.println("== (B) Inti bersama Editor SAF + berkas lokal ==");
        String uri = methodBody(main, "private void doEditorCopyPicked(Uri uri)");
        check(uri.contains("doEditorCopyPickedInternal(name, in)"),
                "pilihan SAF Editor masuk inti bersama");
        String file = methodBody(main,
                "private void doEditorCopyPickedFile(File file)");
        check(file.contains("new FileInputStream(file)")
                && file.contains("doEditorCopyPickedInternal(file.getName(), in)"),
                "berkas Penyimpanan masuk inti bersama yang sama");
        String internal = methodBody(main,
                "private void doEditorCopyPickedInternal(String name, InputStream in)");
        check(internal.contains("clearLog(LOG_EDITOR)"),
                "log Editor dibersihkan saat APK baru dipilih");
        check(internal.contains("\"editor-picked-\" + name")
                && internal.contains("editorPickedFile = dst")
                && internal.contains("editorEntries = ApkEditor.listEntries(dst)"),
                "APK disalin + daftar file di dalamnya dimuat");
        check(internal.contains("setText(tvEditorTarget")
                && internal.contains("R.string.editor_file_count")
                && internal.contains("renderEditorFiles()"),
                "target + jumlah file tampil, daftar dirender");
        check(!internal.contains("targetApkFile")
                && !internal.contains("pickedTargetFile")
                && !internal.contains("clearLog(LOG_LIBIL2CPP)"),
                "target + log Libil2cpp tidak disentuh jalur ini");
        String apply = methodBody(main,
                "private void applyEditorReplacement(String entryName, byte[] newBytes,");
        check(apply.contains("\"-edited.apk\"")
                && apply.contains("SaveLocation.PendingSave.KIND_TOOL_OUTPUT"),
                "alur hasil edit tetap <target>-edited.apk");

        System.out.println("== (C) Teks 5 bahasa ==");
        Map<String, String> id = loadStrings("res/values/strings.xml");
        Map<String, String> en = loadStrings("res/values-en/strings.xml");
        Map<String, String> ja = loadStrings("res/values-ja/strings.xml");
        Map<String, String> fr = loadStrings("res/values-fr/strings.xml");
        Map<String, String> jv = loadStrings("res/values-jv/strings.xml");
        check(id.size() == 974 && id.keySet().equals(en.keySet())
                && id.keySet().equals(ja.keySet())
                && id.keySet().equals(fr.keySet())
                && id.keySet().equals(jv.keySet()),
                "string paritas 5 bahasa, total 974 (865 v4.24 + 1 Tampilkan)");
        check("Tampilkan".equals(id.get("storage_show_contents")),
                "tombol id: Tampilkan");
        check("Show".equals(en.get("storage_show_contents")),
                "tombol en: Show");
        check("表示".equals(ja.get("storage_show_contents")),
                "tombol ja: 表示");
        check("Afficher".equals(fr.get("storage_show_contents")),
                "tombol fr: Afficher");
        check("Tampilna".equals(jv.get("storage_show_contents")),
                "tombol jv: Tampilna");

        System.out.println("== (D) Isi APK MBS asli siap ditampilkan ==");
        File mbsBase = new File("/home/hatch/workspace/mbs-work/orig/base.apk");
        check(mbsBase.isFile(), "MBS base.apk ada");
        List<ApkEditor.EntryInfo> entries = ApkEditor.listEntries(mbsBase);
        int dex = 0, xml = 0, arsc = 0, other = 0;
        boolean manifest = false, namedSized = true;
        for (ApkEditor.EntryInfo e : entries) {
            if (e.kind == ApkEditor.KIND_DEX) dex++;
            else if (e.kind == ApkEditor.KIND_XML) xml++;
            else if (e.kind == ApkEditor.KIND_ARSC) arsc++;
            else other++;
            if ("AndroidManifest.xml".equals(e.name)
                    && e.kind == ApkEditor.KIND_XML) manifest = true;
            if (e.name == null || e.name.length() == 0 || e.size < 0) {
                namedSized = false;
            }
        }
        check(entries.size() > 100,
                "daftar isi MBS > 100 file (" + entries.size() + ")");
        check(dex == 3 && manifest && arsc == 1 && other > 0,
                "isi terklasifikasi: 3 dex, manifest XML, 1 arsc, sisanya hex");
        check(namedSized, "semua entri punya nama + ukuran untuk daftar");

        System.out.println("== (E) Versi 56/4.25 ==");
        String manifestXml = read("AndroidManifest.xml");
        check(manifestXml.contains("android:versionCode=\"59\"")
                && manifestXml.contains("android:versionName=\"4.28\""),
                "manifest 56/4.25");
        String buildSh = read("build.sh");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk")
                && buildSh.contains("--version-code 59 --version-name 4.28"),
                "build.sh OUT_APK + flag 56/4.25");

        System.out.println("StorageShowContentsTest: " + checks + " cek, "
                + fails + " gagal");
        if (fails > 0) {
            System.out.println("StorageShowContentsTest FAIL");
            System.exit(1);
        }
        System.out.println("StorageShowContentsTest ALL OK (" + checks + " cek)");
    }
}
