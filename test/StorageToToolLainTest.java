import com.moddingtools.patcher.ToolLain;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * Harness host v4.24 — tombol APK di penjelajah Penyimpanan kini
 * mengarahkan ke menu Tool Lain (Other Tools), bukan layar Libil2cpp.
 * (A) wiring: dialog detail -> SCREEN_TOOL_LAIN + doToolCopyPickedFile,
 *     tanpa jalur target Libil2cpp.
 * (B) inti bersama: SAF (Uri) dan berkas lokal (File) sama-sama masuk
 *     doToolCopyPickedInternal (salin + inspeksi + log dibersihkan +
 *     tombol Buka Menu Lainnya aktif); target Libil2cpp tidak disentuh.
 * (C) teks tombol + instruksi 5 bahasa menyebut Tool Lain; paritas 974.
 * (D) inspeksi APK MBS asli siap untuk sheet Lainnya.
 * (E) versi 56/4.25.
 */
public class StorageToToolLainTest {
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

    static Map<String, String> loadStrings(String path) throws Exception {
        Map<String, String> map = new LinkedHashMap<String, String>();
        Matcher m = Pattern.compile("<string name=\"([^\"]+)\">([^<]*)</string>")
                .matcher(read(path));
        while (m.find()) map.put(m.group(1), m.group(2));
        return map;
    }

    public static void main(String[] args) throws Exception {
        String main = read("src/com/moddingtools/patcher/MainActivity.java");

        System.out.println("== (A) Dialog detail Penyimpanan -> Tool Lain ==");
        String detail = methodBody(main,
                "private void showStorageFileDetail(final File f)");
        check(detail.length() > 0, "showStorageFileDetail ada");
        check(detail.contains("R.string.storage_make_target"),
                "tombol storage_make_target tetap dipakai");
        check(detail.contains("showScreen(SCREEN_TOOL_LAIN)"),
                "tombol membuka layar Tool Lain");
        check(detail.contains("doToolCopyPickedFile(f)"),
                "tombol menyerahkan berkas ke alur Tool Lain");
        check(!detail.contains("SCREEN_LIBIL2CPP"),
                "tombol TIDAK lagi membuka layar Libil2cpp");
        check(!detail.contains("doCopyPickedFile")
                && !detail.contains("doCopyPickedInternal"),
                "tombol TIDAK lagi mengisi target Libil2cpp");
        check(!main.contains("private void doCopyPickedFile(File file)"),
                "jalur lama doCopyPickedFile (Libil2cpp dari Penyimpanan) dihapus");

        System.out.println("== (B) Inti bersama SAF + berkas lokal ==");
        String uri = methodBody(main, "private void doToolCopyPicked(Uri uri)");
        check(uri.contains("doToolCopyPickedInternal(name, in)"),
                "pilihan SAF Tool Lain masuk inti bersama");
        String file = methodBody(main,
                "private void doToolCopyPickedFile(File file)");
        check(file.contains("new FileInputStream(file)")
                && file.contains("doToolCopyPickedInternal(file.getName(), in)"),
                "berkas Penyimpanan masuk inti bersama yang sama");
        String internal = methodBody(main,
                "private void doToolCopyPickedInternal(String name, InputStream in)");
        check(internal.contains("clearLog(LOG_TOOLLAIN)"),
                "log Tool Lain dibersihkan saat APK baru dipilih");
        check(internal.contains("toolPickedFile = dst")
                && internal.contains("toolApkInfo = ToolLain.inspect(dst)"),
                "APK disalin + diinspeksi (dex/.so/IL2CPP/Flutter/Jiagu)");
        check(internal.contains("setText(tvToolResult, \"\")")
                && internal.contains("setEnabledOnUi(btnToolOpenMenu, true)"),
                "hasil lama dikosongkan + Buka Menu Lainnya aktif");
        check(internal.contains("logToolLain("),
                "inspeksi tercatat di log Tool Lain");
        check(!internal.contains("targetApkFile")
                && !internal.contains("pickedTargetFile")
                && !internal.contains("clearLog(LOG_LIBIL2CPP)"),
                "target + log Libil2cpp tidak disentuh jalur ini");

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
                "string paritas 5 bahasa, total 974 (865 v4.24 + 1 Tampilkan v4.25)");
        check("Buka di Tool Lain".equals(id.get("storage_make_target")),
                "tombol id: Buka di Tool Lain");
        check("Open in Other Tools".equals(en.get("storage_make_target")),
                "tombol en: Open in Other Tools");
        check("その他のツールで開く".equals(ja.get("storage_make_target")),
                "tombol ja menyebut その他のツール");
        check("Ouvrir dans Autres outils".equals(fr.get("storage_make_target")),
                "tombol fr: Ouvrir dans Autres outils");
        check("Bukak ing Tool Liyane".equals(jv.get("storage_make_target")),
                "tombol jv: Bukak ing Tool Liyane");
        check(id.get("storage_instructions").contains("Tool Lain")
                && en.get("storage_instructions").contains("Other Tools")
                && ja.get("storage_instructions").contains("その他のツール")
                && fr.get("storage_instructions").contains("Autres outils")
                && jv.get("storage_instructions").contains("Tool Liyane"),
                "instruksi Penyimpanan 5 bahasa menyebut tujuan Tool Lain");

        System.out.println("== (D) Inspeksi MBS asli siap sheet Lainnya ==");
        String home = "/home/hatch";
        File mbsBase = new File(home + "/workspace/mbs-work/orig/base.apk");
        check(mbsBase.isFile(), "MBS base.apk ada");
        ToolLain.ApkInfo info = ToolLain.inspect(mbsBase);
        check(info.dexEntries.size() == 3, "MBS base: 3 dex terinspeksi");
        check(info.hasIl2cpp && !info.hasFlutter && !info.isJiagu,
                "MBS base: IL2CPP ya, Flutter/Jiagu tidak");
        check("com.Locos.MBS".equals(info.packageName)
                && info.launcherActivity != null
                && info.launcherActivity.length() > 0,
                "MBS base: package + launcher terinspeksi");
        check(ToolLain.isEnabled(ToolLain.T_SIGN, info)
                && ToolLain.isEnabled(ToolLain.T_IL2CPP, info)
                && !ToolLain.isEnabled(ToolLain.T_FLUTTER, info),
                "sheet Lainnya: tool aktif/abu-abu sesuai inspeksi");

        System.out.println("== (E) Versi 56/4.25 ==");
        String manifest = read("AndroidManifest.xml");
        check(manifest.contains("android:versionCode=\"59\"")
                && manifest.contains("android:versionName=\"4.28\""),
                "manifest 56/4.25");
        String buildSh = read("build.sh");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk")
                && buildSh.contains("--version-code 59 --version-name 4.28"),
                "build.sh OUT_APK + flag 56/4.25");

        System.out.println("StorageToToolLainTest: " + checks + " cek, "
                + fails + " gagal");
        if (fails > 0) {
            System.out.println("StorageToToolLainTest FAIL");
            System.exit(1);
        }
        System.out.println("StorageToToolLainTest ALL OK (" + checks + " cek)");
    }
}
