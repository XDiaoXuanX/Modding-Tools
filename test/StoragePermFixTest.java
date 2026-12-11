import com.moddingtools.patcher.StorageBrowser;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/** Host test v4.26: Storage files + permission sections. */
public class StoragePermFixTest {
    static int checks, fails;
    static void check(boolean c, String n) {
        checks++; System.out.println((c ? "  OK: " : "  FAIL: ") + n);
        if (!c) fails++;
    }
    static String read(String p) throws Exception {
        return new String(Files.readAllBytes(new File(p).toPath()), StandardCharsets.UTF_8);
    }
    static boolean has(List<File> fs, String name) {
        for (File f : fs) if (f.getName().equals(name)) return true;
        return false;
    }
    public static void main(String[] args) throws Exception {
        File base = new File("build/storage-perm-test");
        delete(base); base.mkdirs();
        new File(base, "game.apk").createNewFile();
        new File(base, "bundle.apks").createNewFile();
        new File(base, "catatan.txt").createNewFile();
        new File(base, ".tersembunyi").createNewFile();
        File sub = new File(base, "Sub"); sub.mkdirs();
        new File(sub, "dalam.apk").createNewFile();
        StorageBrowser.Listing l = StorageBrowser.listListing(base);
        check(l.state == StorageBrowser.LIST_OK, "folder terbaca = LIST_OK");
        check(has(l.entries, "game.apk") && has(l.entries, "bundle.apks")
                && has(l.entries, "catatan.txt") && has(l.entries, ".tersembunyi"),
                ".apk/.apks/file lain/tersembunyi semua muncul");
        check(l.entries.get(0).isDirectory(), "folder tetap di dulu");
        check(has(StorageBrowser.listListing(sub).entries, "dalam.apk"),
                "subfolder: .apk di dalam muncul");
        File empty = new File(base, "Kosong"); empty.mkdirs();
        check(StorageBrowser.listListing(empty).state == StorageBrowser.LIST_EMPTY,
                "folder kosong = LIST_EMPTY");
        check(StorageBrowser.listListing(new File(base, "tidak-ada")).state
                == StorageBrowser.LIST_NO_ACCESS,
                "folder tak terbaca/tidak ada = LIST_NO_ACCESS (beda dari kosong)");
        check(StorageBrowser.listListing(new File(base, "game.apk")).state
                == StorageBrowser.LIST_NO_ACCESS, "berkas bukan folder = NO_ACCESS");

        // Reproduksi batas lama: >500 folder membuat .apk terpotong.
        File many = new File(base, "Banyak"); many.mkdirs();
        for (int i = 0; i < 620; i++) new File(many, String.format("f%03d", i)).mkdirs();
        new File(many, "target.apk").createNewFile();
        List<File> all = StorageBrowser.listListing(many).entries;
        check(all.size() == 621 && !has(all.subList(0, 500), "target.apk"),
                "reproduksi: 500 pertama semua folder, .apk terpotong cara lama");
        List<File> vis = StorageBrowser.visibleEntries(all, 1000);
        check(vis.size() == 621 && has(vis, "target.apk"),
                "visibleEntries 1000: .apk muncul");
        List<File> visSmall = StorageBrowser.visibleEntries(all, 100);
        check(visSmall.size() == 100 && has(visSmall, "target.apk"),
                "visibleEntries kecil pun berbagi jatah: .apk tetap muncul");

        String code = read("src/com/moddingtools/patcher/MainActivity.java");
        String layout = read("res/layout/activity_main.xml");
        String theme = read("src/com/moddingtools/patcher/ThemeManager.java");
        String[] prefixes = {"Tool", "Editor", "Apk", "Storage", "Anti"};
        for (String p : prefixes) {
            check(layout.contains("@+id/card" + p + "Perm")
                    && layout.contains("@+id/btn" + p + "AllFiles")
                    && layout.contains("@+id/btn" + p + "InstallPerm")
                    && layout.contains("@+id/tv" + p + "PermStatus"),
                    "layout bagian izin: " + p);
            check(code.contains("R.id.btn" + p + "AllFiles")
                    && code.contains("R.id.tv" + p + "PermStatus"),
                    "wiring bagian izin: " + p);
            check(theme.contains("R.id.card" + p + "Perm")
                    && theme.contains("R.id.tv" + p + "PermStatus"),
                    "tema bagian izin: " + p);
        }
        check(code.contains("btnTransferAllFiles")
                && code.contains("tvTransferPermStatus")
                && code.contains("requestAllFilesAccess(LOG_LIBIL2CPP)"),
                "dialog Transfer Cepat: bagian izin + status");
        // Layar tanpa kebutuhan berkas tidak diberi bagian izin.
        check(!layout.contains("cardBlankPerm") && !layout.contains("cardPowerPerm")
                && !layout.contains("cardAsciiPerm") && !layout.contains("cardHomePerm"),
                "Blank/Power/ASCII/Beranda tanpa bagian izin (tidak membutuhkan)");
        check(code.contains("storageNeedsAllFiles(storageNav.currentPath)")
                && code.contains("R.string.storage_permission_needed")
                && code.contains("R.string.storage_no_access")
                && code.contains("StorageBrowser.visibleEntries(entries, 1000)"),
                "browser: pesan izin/no-access + visibleEntries");
        check(code.contains("refreshStorageLocations();\n        if (storageNav != null) refreshStorageBrowser();"),
                "onResume: Penyimpanan dibaca ulang sesudah izin");
        for (String d : new String[]{"values", "values-en", "values-ja", "values-fr", "values-jv"}) {
            String s = read("res/" + d + "/strings.xml");
            check(s.contains("storage_no_access") && s.contains("storage_permission_needed")
                    && s.contains("storage_browser_count_truncated"),
                    "string baru 5 bahasa: " + d);
        }
        String man = read("AndroidManifest.xml");
        String build = read("build.sh");
        check(man.contains("android:versionCode=\"59\"")
                && man.contains("android:versionName=\"4.28\""), "manifest 57/4.26");
        check(build.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk")
                && build.contains("--version-code 59 --version-name 4.28"),
                "build.sh OUT_APK + flag 57/4.26");
        System.out.println("StoragePermFixTest: " + checks + " checks, " + fails + " FAIL");
        if (fails > 0) System.exit(1);
        System.out.println("StoragePermFixTest: ALL OK");
    }
    static void delete(File f) {
        if (f.isDirectory()) { File[] k = f.listFiles(); if (k != null) for (File c : k) delete(c); }
        f.delete();
    }
}
