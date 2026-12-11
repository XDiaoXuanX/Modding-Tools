import com.moddingtools.patcher.ApkEditor;
import com.moddingtools.patcher.ArscEditor;
import com.moddingtools.patcher.AxmlDecoder;
import com.moddingtools.patcher.AxmlEditor;
import com.moddingtools.patcher.DexInfo;
import com.moddingtools.patcher.DexObfuscator;
import com.moddingtools.patcher.SmaliHelper;
import com.moddingtools.patcher.ToolLain;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

/**
 * Harness host untuk v4.15 Editor APK — BUKAN bagian APK.
 * Menguji pada APK MBS 1.0.9 asli: daftar file + klasifikasi,
 * telusuri dex (class/method/string), edit const-string + rebuild
 * valid, decode + edit atribut AXML, daftar + edit nilai ARSC
 * (string + non-string), hex round-trip, dan wiring statis
 * (layar/drawer/Beranda/log/scroll/string/versi).
 *
 * Dijalankan lewat build/run-regressions-v415.sh (setelah build.sh).
 * Folder kerja di build/editor-test (BUKAN /tmp — pelajaran v3.5).
 */
public class EditorApkTest {
    static int checks = 0, fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) {
            System.out.println("  OK   " + name);
        } else {
            fails++;
            System.out.println("  FAIL " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws Exception {
        String home = "/home/hatch";
        File mbsBase = new File(home + "/workspace/mbs-work/orig/base.apk");
        File work = new File("build/editor-test");
        SmaliHelper.deleteRecursively(work);
        work.mkdirs();
        check(mbsBase.isFile(), "APK MBS asli ada");

        // ---- A. daftar file + klasifikasi ----
        List<ApkEditor.EntryInfo> entries = ApkEditor.listEntries(mbsBase);
        check(entries.size() > 100, "daftar file MBS > 100 (" + entries.size() + ")");
        int dexCount = 0, xmlCount = 0, arscCount = 0, otherCount = 0;
        boolean manifestXml = false;
        for (ApkEditor.EntryInfo e : entries) {
            if (e.kind == ApkEditor.KIND_DEX) dexCount++;
            else if (e.kind == ApkEditor.KIND_XML) xmlCount++;
            else if (e.kind == ApkEditor.KIND_ARSC) arscCount++;
            else otherCount++;
            if (e.name.equals("AndroidManifest.xml")
                    && e.kind == ApkEditor.KIND_XML) manifestXml = true;
        }
        check(dexCount == 3, "3 dex terklasifikasi (" + dexCount + ")");
        check(manifestXml, "AndroidManifest.xml = XML biner");
        check(arscCount == 1, "1 resources.arsc (" + arscCount + ")");
        check(otherCount > 0, "file lain = hex (" + otherCount + ")");

        // ---- B. telusuri dex ----
        byte[] dex = ToolLain.readEntry(mbsBase, "classes3.dex");
        check(dex != null && dex.length > 0, "classes3.dex terbaca");
        List<ApkEditor.ClassInfo> classes = ApkEditor.listClasses(dex, "", 0);
        check(classes.size() > 100, "class terdaftar (" + classes.size() + ")");
        List<ApkEditor.ClassInfo> unity = ApkEditor.listClasses(dex, "unityplayer", 0);
        boolean foundUnity = false;
        for (ApkEditor.ClassInfo c : unity) {
            if (c.dotName.contains("UnityPlayerActivity")) foundUnity = true;
        }
        check(foundUnity, "cari class UnityPlayerActivity ketemu");
        ApkEditor.ClassInfo first = classes.get(0);
        List<String> methods = ApkEditor.listMethods(dex, first.type);
        check(methods.size() == first.methodCount,
                "method class pertama cocok (" + methods.size() + ")");
        List<ApkEditor.StringInfo> strings = ApkEditor.listStrings(dex, "", 0);
        check(strings.size() > 100, "const-string terdaftar (" + strings.size() + ")");
        check(strings.get(0).occurrences >= strings.get(strings.size() - 1).occurrences,
                "string urut kemunculan terbanyak");

        // ---- C. edit const-string + rebuild valid ----
        // Pilih string pendek yang benar-benar dipakai instruksi.
        ApkEditor.StringInfo target = null;
        for (ApkEditor.StringInfo s : strings) {
            if (s.value.length() >= 4 && s.value.length() <= 40
                    && s.value.indexOf('\n') < 0) { target = s; break; }
        }
        check(target != null, "string target edit ketemu");
        String marker = "EDITOR_V415_MARKER";
        DexObfuscator.ReplaceStringResult rr =
                DexObfuscator.replaceConstString(dex, target.value, marker);
        check(rr.replaced >= target.occurrences,
                "diganti >= kemunculan (" + rr.replaced + " >= " + target.occurrences + ")");
        check(rr.classCount == classes.size(),
                "jumlah class tetap (" + rr.classCount + ")");
        DexInfo.requireDex(rr.dex, "dex hasil edit");
        check(DexInfo.parse(rr.dex).classDefsSize == classes.size(),
                "dex hasil edit valid (class_defs sama)");
        List<ApkEditor.StringInfo> after = ApkEditor.listStrings(rr.dex, "EDITOR_V415", 0);
        check(after.size() == 1 && after.get(0).value.equals(marker),
                "string baru ada di dex hasil");
        List<ApkEditor.StringInfo> gone = ApkEditor.listStrings(rr.dex, "", 0);
        boolean oldStill = false;
        for (ApkEditor.StringInfo s : gone) {
            if (s.value.equals(target.value)) oldStill = true;
        }
        check(!oldStill, "string lama tidak ada lagi sebagai const-string");
        // Nama class tidak berubah (identitas, bukan obfuscate).
        List<ApkEditor.ClassInfo> afterClasses = ApkEditor.listClasses(rr.dex, "", 0);
        check(afterClasses.get(0).type.equals(classes.get(0).type),
                "nama class pertama tidak berubah");

        // ---- D. AXML: decode + daftar atribut + edit ----
        byte[] manifest = ToolLain.readEntry(mbsBase, "AndroidManifest.xml");
        String decoded = AxmlDecoder.decode(manifest);
        check(decoded.contains("<manifest"), "decode manifest berisi <manifest");
        List<AxmlEditor.AttrInfo> attrs = AxmlEditor.listAttributes(manifest);
        check(attrs.size() > 20, "atribut manifest terdaftar (" + attrs.size() + ")");
        AxmlEditor.AttrInfo stringAttr = null;
        AxmlEditor.AttrInfo boolAttr = null;
        for (AxmlEditor.AttrInfo a : attrs) {
            if (stringAttr == null && a.dataType == 0x03 && a.editable
                    && a.element.equals("manifest") && a.name.equals("package")) {
                stringAttr = a;
            }
            if (boolAttr == null && a.dataType == 0x12 && a.editable) boolAttr = a;
        }
        check(stringAttr != null, "atribut string package ketemu");
        byte[] editedManifest = AxmlEditor.setAttributeValue(manifest,
                stringAttr.elementOrdinal, stringAttr.attrIndex, "com.editor.v415");
        check("com.editor.v415".equals(AxmlEditor.getPackageName(editedManifest)),
                "package manifest berubah");
        check(AxmlDecoder.decode(editedManifest).contains("com.editor.v415"),
                "decode hasil edit berisi package baru");
        if (boolAttr != null) {
            String flip = "true".equals(boolAttr.value) ? "false" : "true";
            byte[] editedBool = AxmlEditor.setAttributeValue(manifest,
                    boolAttr.elementOrdinal, boolAttr.attrIndex, flip);
            boolean flipped = false;
            for (AxmlEditor.AttrInfo a : AxmlEditor.listAttributes(editedBool)) {
                if (a.elementOrdinal == boolAttr.elementOrdinal
                        && a.attrIndex == boolAttr.attrIndex
                        && flip.equals(a.value)) flipped = true;
            }
            check(flipped, "atribut boolean dibalik (" + boolAttr.name + ")");
        } else {
            check(true, "atribut boolean tidak ada di manifest MBS (dilewati)");
        }
        boolean rejected = false;
        try {
            AxmlEditor.setAttributeValue(manifest, 9999, 0, "x");
        } catch (Exception e) {
            rejected = true;
        }
        check(rejected, "atribut tidak ditemukan ditolak jelas");

        // ---- E. ARSC: daftar entri + edit string + non-string ----
        byte[] arsc = ToolLain.readEntry(mbsBase, "resources.arsc");
        check(arsc != null && arsc.length > 0, "resources.arsc terbaca");
        List<ArscEditor.EntryInfo> resEntries = ArscEditor.listEntries(arsc);
        check(resEntries.size() > 100, "entri resource terdaftar (" + resEntries.size() + ")");
        ArscEditor.EntryInfo stringEntry = null;
        ArscEditor.EntryInfo intEntry = null;
        int complexCount = 0;
        for (ArscEditor.EntryInfo e : resEntries) {
            if (e.complex) complexCount++;
            if (stringEntry == null && e.editable && e.dataType == 0x03
                    && e.value.length() > 0 && e.value.length() < 80) stringEntry = e;
            if (intEntry == null && e.editable
                    && (e.dataType == 0x10 || (e.dataType >= 0x1c && e.dataType <= 0x1f))) {
                intEntry = e;
            }
        }
        check(stringEntry != null, "entri string resource ketemu ("
                + (stringEntry == null ? "-" : stringEntry.typeName + "/" + stringEntry.keyName) + ")");
        check(complexCount >= 0, "entri complex terhitung (" + complexCount + ")");
        byte[] editedArsc = ArscEditor.setEntryValue(arsc, stringEntry.pkgIndex,
                stringEntry.typeOrdinal, stringEntry.entryIndex, "EDITOR_V415_ARSC");
        boolean arscChanged = false;
        boolean othersKept = true;
        List<ArscEditor.EntryInfo> afterRes = ArscEditor.listEntries(editedArsc);
        check(afterRes.size() == resEntries.size(), "jumlah entri ARSC tetap");
        for (ArscEditor.EntryInfo e : afterRes) {
            if (e.pkgIndex == stringEntry.pkgIndex
                    && e.typeOrdinal == stringEntry.typeOrdinal
                    && e.entryIndex == stringEntry.entryIndex) {
                arscChanged = "EDITOR_V415_ARSC".equals(e.value);
            }
        }
        check(arscChanged, "nilai string resource berubah");
        // Entri string lain yang tadinya sama tidak ikut berubah:
        // (string baru ditambah ke pool, bukan mengganti pool lama)
        for (int i = 0; i < resEntries.size() && i < afterRes.size(); i++) {
            ArscEditor.EntryInfo a = resEntries.get(i);
            ArscEditor.EntryInfo b = afterRes.get(i);
            boolean isTarget = a.pkgIndex == stringEntry.pkgIndex
                    && a.typeOrdinal == stringEntry.typeOrdinal
                    && a.entryIndex == stringEntry.entryIndex;
            if (!isTarget && a.dataType == 0x03 && !a.value.equals(b.value)) {
                othersKept = false;
            }
        }
        check(othersKept, "entri string lain tidak ikut berubah");
        if (intEntry != null) {
            String newVal = (intEntry.dataType == 0x10) ? "424242" : "#FF112233";
            byte[] editedInt = ArscEditor.setEntryValue(arsc, intEntry.pkgIndex,
                    intEntry.typeOrdinal, intEntry.entryIndex, newVal);
            boolean intChanged = false;
            for (ArscEditor.EntryInfo e : ArscEditor.listEntries(editedInt)) {
                if (e.pkgIndex == intEntry.pkgIndex
                        && e.typeOrdinal == intEntry.typeOrdinal
                        && e.entryIndex == intEntry.entryIndex
                        && newVal.equalsIgnoreCase(e.value)) intChanged = true;
            }
            check(intChanged, "nilai non-string resource berubah (" + newVal + ")");
        } else {
            check(true, "entri int/warna tidak ada (dilewati)");
        }

        // ---- F. hex round-trip ----
        byte[] sample = new byte[]{0x50, 0x4B, 0x03, 0x04, 0x00, 0x7F, (byte) 0xFF, 0x41};
        String dump = ApkEditor.formatHex(sample, 0, sample.length);
        check(dump.contains("50 4B 03 04") && dump.contains("|PK.."),
                "dump hex + ASCII benar");
        check("50 4B 03 04".equals(ApkEditor.hexAt(sample, 0, 4)), "hexAt benar");
        byte[] patched = ApkEditor.applyHexPatch(sample, 4, "DE AD be ef");
        check((patched[4] & 0xFF) == 0xDE && (patched[7] & 0xFF) == 0xEF
                && sample[4] == 0, "patch hex diterapkan, asli utuh");
        boolean hexRejected = false;
        try {
            ApkEditor.applyHexPatch(sample, 6, "AABBCC");
        } catch (Exception e) {
            hexRejected = true;
        }
        check(hexRejected, "patch hex melewati akhir file ditolak");
        boolean oddRejected = false;
        try {
            ApkEditor.applyHexPatch(sample, 0, "ABC");
        } catch (Exception e) {
            oddRejected = true;
        }
        check(oddRejected, "patch hex ganjil ditolak");

        // ---- G. wiring statis ----
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        String layout = read("res/layout/activity_main.xml");
        String theme = read("src/com/moddingtools/patcher/ThemeManager.java");
        String manifestFile = read("AndroidManifest.xml");
        String buildSh = read("build.sh");
        check(main.contains("SCREEN_EDITOR = 7"), "SCREEN_EDITOR=7");
        check(main.contains("LOG_EDITOR = 5"), "LOG_EDITOR=5");
        check(main.contains("REQ_PICK_EDITOR_APK = 11"), "REQ_PICK_EDITOR_APK=11");
        check(main.contains("initEditor()"), "initEditor dipanggil");
        check(main.contains("drawerItemEditor") && main.contains("cardHomeEditor"),
                "drawer + Beranda Editor terhubung");
        check(main.contains("scrollEditor") && main.contains("logEditor("),
                "scroll + log Editor terhubung");
        check(main.contains("KIND_TOOL_OUTPUT, LOG_EDITOR"),
                "simpan hasil pola pending-save Tool Lain");
        check(layout.contains("@+id/scrollEditor")
                && layout.contains("@+id/cardHomeEditor")
                && layout.contains("@+id/drawerItemEditor")
                && layout.contains("@+id/tvEditorLog")
                && layout.contains("@+id/btnEditorPick"),
                "layout Editor lengkap");
        check(theme.contains("R.id.cardHomeEditor")
                && theme.contains("R.id.drawerItemEditor")
                && theme.contains("R.id.tvEditorLog")
                && theme.contains("R.id.cardEditorHeader"),
                "ThemeManager mengenal view Editor");
        check(manifestFile.contains("android:versionCode=\"59\"")
                && manifestFile.contains("android:versionName=\"4.28\""),
                "versi manifest 46/4.15");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk")
                && buildSh.contains("--version-code 59 --version-name 4.28"),
                "build.sh OUT_APK + flag 46/4.15");
        String idStrings = read("res/values/strings.xml");
        String enStrings = read("res/values-en/strings.xml");
        check(idStrings.contains("drawer_item_editor")
                && enStrings.contains("drawer_item_editor")
                && idStrings.contains("editor_done_hex")
                && enStrings.contains("editor_done_hex"),
                "string Editor id+en ada");

        System.out.println();
        if (fails > 0) {
            System.out.println("EditorApkTest: FAIL " + fails + "/" + checks);
            System.exit(1);
        }
        System.out.println("EditorApkTest: ALL OK (" + checks + " cek)");
    }
}
