import com.moddingtools.patcher.StorageBrowser;
import com.moddingtools.patcher.StorageStats;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * Harness host untuk v4.20 menu Penyimpanan — BUKAN bagian APK.
 * (A) logika murni StorageBrowser: format ukuran ala MT Manager
 *     (G/M/K/B), persen StatFs, deteksi Kartu SD, path dari
 *     document-id SAF, favorit tambah/hapus/encode/decode, urutan
 *     penjelajah (folder dulu), navigasi Nav, deteksi berkas APK.
 * (B) wiring statis: layout (drawer/Beranda/layar), MainActivity
 *     (SCREEN_STORAGE/init/refresh/showScreen/scroll/back/target),
 *     ThemeManager, string 5 bahasa, versi 51/4.20.
 */
public class StorageTest {
    static int checks = 0, fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) System.out.println("  OK   " + name);
        else { fails++; System.out.println("  FAIL " + name); }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), "UTF-8");
    }

    static Map<String, String> loadStrings(String path) throws Exception {
        Map<String, String> map = new LinkedHashMap<String, String>();
        Matcher m = Pattern.compile("<string name=\"([^\"]+)\">([^<]*)</string>")
                .matcher(read(path));
        while (m.find()) map.put(m.group(1), m.group(2));
        return map;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== (A) Logika murni StorageBrowser ==");
        // Format ukuran ala foto MT Manager (2 desimal, G/M/K/B).
        check("4.78G".equals(StorageBrowser.formatSizeMt(
                (long) (4.78 * StorageStats.GIB))), "format 4.78G (foto Direktori Akar)");
        check("169.35M".equals(StorageBrowser.formatSizeMt(
                (long) (169.35 * StorageStats.MIB))), "format 169.35M (foto)");
        check("102.81G".equals(StorageBrowser.formatSizeMt(
                (long) (102.81 * StorageStats.GIB))), "format 102.81G (foto internal)");
        check("512.00K".equals(StorageBrowser.formatSizeMt(512 * StorageStats.KIB)),
                "format 512.00K");
        check("123B".equals(StorageBrowser.formatSizeMt(123)), "format 123B");
        check("0B".equals(StorageBrowser.formatSizeMt(0)), "format 0B");
        check("1.00G".equals(StorageBrowser.formatSizeMt(StorageStats.GIB)),
                "tepat 1GiB -> 1.00G");
        // Persen StatFs (contoh foto: 96/94/97).
        check(StorageBrowser.percentUsed(100, 4) == 96, "persen 96 (foto akar)");
        check(StorageBrowser.percentUsed(100, 6) == 94, "persen 94 (foto internal)");
        check(StorageBrowser.percentUsed(100, 3) == 97, "persen 97 (foto SD)");
        check(StorageBrowser.percentUsed(0, 0) == 0, "total 0 -> persen 0");
        check(StorageBrowser.percentUsed(100, 200) == 0, "tersedia>total -> 0");
        check(StorageBrowser.percentUsed(100, 0) == 100, "penuh -> 100");
        // Deteksi Kartu SD dari getExternalFilesDirs.
        String internal = "/storage/emulated/0";
        check(StorageBrowser.sdCardRoot(null, internal) == null, "SD: daftar null");
        check(StorageBrowser.sdCardRoot(new String[]{
                "/storage/emulated/0/Android/data/com.x/files"}, internal) == null,
                "SD: hanya internal -> tidak terpasang");
        check("/storage/1234-5678".equals(StorageBrowser.sdCardRoot(new String[]{
                "/storage/emulated/0/Android/data/com.x/files",
                "/storage/1234-5678/Android/data/com.x/files"}, internal)),
                "SD: volume kedua terdeteksi");
        check(StorageBrowser.sdCardRoot(new String[]{null,
                "/storage/emulated/0/Android/data/com.x/files"}, internal) == null,
                "SD: entri null dilewati");
        // Nama tampil + path SAF.
        check("Download".equals(StorageBrowser.displayNameForPath(
                "/storage/emulated/0/Download")), "nama folder dari path");
        check("Download".equals(StorageBrowser.displayNameForPath(
                "/storage/emulated/0/Download/")), "nama folder (slash akhir)");
        check("/storage/emulated/0/Download/X".equals(
                StorageBrowser.treeIdToPath("primary:Download/X")), "SAF primary -> path");
        check("/storage/emulated/0".equals(
                StorageBrowser.treeIdToPath("primary:")), "SAF primary akar");
        check("/storage/1234-5678/Folder".equals(
                StorageBrowser.treeIdToPath("1234-5678:Folder")), "SAF SD -> path");
        check(StorageBrowser.treeIdToPath("tanpatitikdua") == null, "SAF id rusak -> null");
        check(StorageBrowser.treeIdToPath(null) == null, "SAF null -> null");
        // Favorit tambah/hapus/encode/decode.
        List<String> favs = new ArrayList<String>();
        check(StorageBrowser.addFavourite(favs, "/storage/emulated/0/Download"),
                "favorit: tambah pertama");
        check(!StorageBrowser.addFavourite(favs, "/storage/emulated/0/Download"),
                "favorit: duplikat ditolak");
        check(StorageBrowser.addFavourite(favs, "/storage/1234-5678/Musik"),
                "favorit: tambah kedua");
        String enc = StorageBrowser.encodeFavourites(favs);
        List<String> dec = StorageBrowser.decodeFavourites(enc);
        check(dec.equals(favs), "favorit: encode/decode round-trip");
        check(StorageBrowser.decodeFavourites("").isEmpty(), "favorit: decode kosong");
        check(StorageBrowser.decodeFavourites("/a\n\n/a\n/b\n").size() == 2,
                "favorit: decode buang kosong+duplikat");
        check(StorageBrowser.removeFavourite(favs, "/storage/emulated/0/Download")
                && favs.size() == 1, "favorit: hapus");
        check(!StorageBrowser.removeFavourite(favs, "/tidak/ada"),
                "favorit: hapus yang tidak ada -> false");
        // Deteksi berkas APK.
        check(StorageBrowser.isApkFile("game.apk"), "apk terdeteksi");
        check(StorageBrowser.isApkFile("game.APKS"), "apks huruf besar terdeteksi");
        check(StorageBrowser.isApkFile("game.xapk"), "xapk terdeteksi");
        check(!StorageBrowser.isApkFile("game.zip"), "zip bukan target");
        check(!StorageBrowser.isApkFile("apk"), "tanpa titik bukan target");
        check(!StorageBrowser.isApkFile(null), "null bukan target");
        // Penjelajah: urutan folder dulu + navigasi.
        File tmp = Files.createTempDirectory("storage-test").toFile();
        try {
            new File(tmp, "zeta.txt").createNewFile();
            new File(tmp, "Alpha").mkdirs();
            new File(tmp, "beta.apk").createNewFile();
            new File(tmp, "gamma").mkdirs();
            List<File> entries = StorageBrowser.listEntries(tmp);
            check(entries.size() == 4, "penjelajah: 4 entri");
            check(entries.get(0).getName().equals("Alpha")
                    && entries.get(1).getName().equals("gamma")
                    && entries.get(2).getName().equals("beta.apk")
                    && entries.get(3).getName().equals("zeta.txt"),
                    "penjelajah: folder dulu, lalu berkas alfabetis");
            check(StorageBrowser.listEntries(new File(tmp, "tidak-ada")).isEmpty(),
                    "penjelajah: folder tidak ada -> kosong (bukan crash)");
            check(StorageBrowser.listEntries(null).isEmpty(),
                    "penjelajah: null -> kosong");
        } finally {
            for (File f : tmp.listFiles()) f.delete();
            tmp.delete();
        }
        check("/a".equals(StorageBrowser.parentPath("/a/b")), "induk /a/b -> /a");
        check("/".equals(StorageBrowser.parentPath("/a")), "induk /a -> /");
        check(StorageBrowser.parentPath("/") == null, "induk / -> null");
        StorageBrowser.Nav nav = new StorageBrowser.Nav("/storage/emulated/0");
        check(nav.atRoot() && !nav.back(), "nav: di akar back=false");
        nav.enter("Download");
        check("/storage/emulated/0/Download".equals(nav.currentPath), "nav: masuk");
        nav.enter("Sub");
        check(nav.back() && "/storage/emulated/0/Download".equals(nav.currentPath),
                "nav: naik satu");
        check(nav.back() && nav.atRoot(), "nav: kembali ke akar");
        check(!nav.back(), "nav: tidak naik melewati akar");
        StorageBrowser.Nav rootNav = new StorageBrowser.Nav("/");
        rootNav.enter("system");
        check("/system".equals(rootNav.currentPath), "nav akar /: masuk /system");
        check(rootNav.back() && "/".equals(rootNav.currentPath), "nav akar /: kembali");

        System.out.println("== (B) Wiring statis ==");
        String layout = read("res/layout/activity_main.xml");
        for (String id : new String[]{"cardHomeStorage", "tvHomeStorageTitle",
                "tvHomeStorageDesc", "scrollStorage", "layoutStorageHome",
                "cardStorageHeader", "tvStorageTitle", "tvStorageInstructions",
                "layoutStorageLocations", "btnStorageAddFav", "cardStorageLimits",
                "tvStorageLimits", "layoutStorageBrowser", "cardStorageBrowser",
                "tvStorageBrowserPath", "tvStorageBrowserCount", "btnStorageBack",
                "layoutStorageFiles", "tvStorageBrowserEmpty", "drawerItemStorage"}) {
            check(layout.contains("android:id=\"@+id/" + id + "\""),
                    "layout ada: " + id);
        }
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        check(main.contains("SCREEN_STORAGE = 9"), "MainActivity: SCREEN_STORAGE=9");
        check(main.contains("initStorage()"), "MainActivity: initStorage dipanggil");
        check(main.contains("refreshStorageLocations()")
                && main.contains("refreshStorageBrowser()"),
                "MainActivity: refresh lokasi + penjelajah");
        check(main.contains("StorageBrowser.sdCardRoot")
                && main.contains("getExternalFilesDirs"),
                "MainActivity: deteksi SD via getExternalFilesDirs");
        check(main.contains("new StatFs(") && main.contains("storageUsage"),
                "MainActivity: statistik StatFs");
        check(main.contains("REQ_STORAGE_FAV")
                && main.contains("ACTION_OPEN_DOCUMENT_TREE"),
                "MainActivity: pemilih folder favorit SAF");
        check(main.contains("storage_make_target")
                && main.contains("doToolCopyPickedFile(f)")
                && !main.contains("doCopyPickedFile(f)"),
                "MainActivity: APK penjelajah dibuka di Tool Lain (v4.24)");
        check(main.contains("drawerItemStorage")
                && main.contains("cardHomeStorage"),
                "MainActivity: listener drawer + Beranda");
        String theme = read("src/com/moddingtools/patcher/ThemeManager.java");
        check(theme.contains("R.id.cardHomeStorage")
                && theme.contains("R.id.drawerItemStorage")
                && theme.contains("R.id.cardStorageHeader")
                && theme.contains("R.id.tvHomeStorageDesc"),
                "ThemeManager: kartu/baris/drawer/deskripsi Penyimpanan");
        String manifest = read("AndroidManifest.xml");
        check(manifest.contains("android:versionCode=\"59\"")
                && manifest.contains("android:versionName=\"4.28\""),
                "manifest 51/4.20");
        String buildSh = read("build.sh");
        check(buildSh.contains("--version-code 59 --version-name 4.28")
                && buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"),
                "build.sh flag + OUT_APK v4.20");

        Map<String, String> id = loadStrings("res/values/strings.xml");
        Map<String, String> en = loadStrings("res/values-en/strings.xml");
        Map<String, String> ja = loadStrings("res/values-ja/strings.xml");
        Map<String, String> fr = loadStrings("res/values-fr/strings.xml");
        Map<String, String> jv = loadStrings("res/values-jv/strings.xml");
        check(id.size() == 974 && id.keySet().equals(en.keySet())
                && id.keySet().equals(ja.keySet())
                && id.keySet().equals(fr.keySet())
                && id.keySet().equals(jv.keySet()),
                "string paritas 5 bahasa, total 974 (822 v4.21 + 43 Anti-Split v4.22 + 1 Tampilkan v4.25)");
        for (String k : new String[]{"drawer_item_storage", "home_item_storage_title",
                "home_item_storage_desc", "storage_top_title", "storage_screen_title",
                "storage_instructions", "storage_root", "storage_internal",
                "storage_sd_card", "storage_sd_not_installed", "storage_favourites",
                "storage_add_favourite", "storage_used_available", "storage_back",
                "storage_empty_folder", "storage_detail_size", "storage_detail_path",
                "storage_detail_modified", "storage_make_target", "storage_fav_added",
                "storage_fav_removed", "storage_fav_exists", "storage_fav_invalid",
                "storage_limits", "storage_remove_fav", "storage_browser_count"}) {
            check(id.containsKey(k) && en.containsKey(k) && ja.containsKey(k)
                    && fr.containsKey(k) && jv.containsKey(k),
                    "string ada 5 bahasa: " + k);
        }
        check(id.get("storage_used_available").contains("digunakan")
                && en.get("storage_used_available").contains("used"),
                "teks pemakaian diterjemahkan id/en");
        check(id.get("storage_limits").contains("tanpa root")
                && en.get("storage_limits").contains("non-rooted"),
                "batas jujur ada di UI id/en");

        System.out.println("StorageTest: " + checks + " cek, " + fails + " gagal");
        if (fails > 0) { System.out.println("StorageTest FAIL"); System.exit(1); }
        System.out.println("StorageTest ALL OK (" + checks + " cek)");
    }
}
