package com.moddingtools.patcher;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Logika murni menu "Penyimpanan" (v4.20) — daftar lokasi penyimpanan
 * ala MT Manager + penjelajah berkas sederhana. Tanpa API Android
 * supaya bisa diuji di host: nilai StatFs diisi pemanggil
 * (MainActivity), daftar volume dari getExternalFilesDirs().
 */
public final class StorageBrowser {

    private StorageBrowser() {}

    // ================= format ukuran ala MT Manager =================

    /**
     * Format ukuran seperti foto MT Manager: "4.78G", "102.81G",
     * "169.35M", "512.00K", "123B". Satuan terbesar yang nilainya
     * &gt;= 1, selalu 2 desimal (kecuali byte: bilangan bulat).
     */
    public static String formatSizeMt(long bytes) {
        if (bytes < 0) bytes = 0;
        if (bytes >= StorageStats.GIB) return fmt(bytes, StorageStats.GIB, "G");
        if (bytes >= StorageStats.MIB) return fmt(bytes, StorageStats.MIB, "M");
        if (bytes >= StorageStats.KIB) return fmt(bytes, StorageStats.KIB, "K");
        return bytes + "B";
    }

    private static String fmt(long bytes, long unit, String suffix) {
        return String.format(Locale.US, "%.2f%s",
                (double) bytes / (double) unit, suffix);
    }

    /** Persen terpakai 0..100 dari total + tersedia (StatFs). */
    public static int percentUsed(long totalBytes, long availableBytes) {
        if (totalBytes <= 0) return 0;
        long used = totalBytes - Math.max(0, availableBytes);
        if (used < 0) used = 0;
        int p = (int) (used * 100 / totalBytes);
        if (p < 0) return 0;
        if (p > 100) return 100;
        return p;
    }

    // ================= deteksi lokasi =================

    /**
     * Akar Kartu SD dari daftar path app-specific getExternalFilesDirs():
     * volume pertama yang BUKAN penyimpanan internal. Null bila tidak
     * ada kartu terpasang (baris Kartu SD tampil "Tidak terpasang").
     */
    public static String sdCardRoot(String[] externalFilesPaths, String internalRoot) {
        if (externalFilesPaths == null) return null;
        for (String p : externalFilesPaths) {
            if (p == null) continue;
            String root = StorageStats.volumeRoot(p);
            if (root == null || root.length() == 0) continue;
            if (internalRoot != null && StorageStats.sameVolume(root, internalRoot)) continue;
            return root;
        }
        return null;
    }

    /** Nama tampil folder dari path ("/storage/emulated/0/Download" -> "Download"). */
    public static String displayNameForPath(String path) {
        if (path == null || path.length() == 0) return "";
        String p = path;
        while (p.length() > 1 && p.endsWith("/")) p = p.substring(0, p.length() - 1);
        int i = p.lastIndexOf('/');
        if (i < 0) return p;
        if (i == p.length() - 1) return p;
        return p.substring(i + 1);
    }

    /**
     * Path dari document-id tree SAF: "primary:Download/X" ->
     * "/storage/emulated/0/Download/X"; "XXXX-XXXX:Folder" ->
     * "/storage/XXXX-XXXX/Folder". Null bila bentuknya tidak dikenal.
     */
    public static String treeIdToPath(String treeDocumentId) {
        if (treeDocumentId == null) return null;
        int colon = treeDocumentId.indexOf(':');
        if (colon < 0) return null;
        String volume = treeDocumentId.substring(0, colon);
        String rel = treeDocumentId.substring(colon + 1);
        String root;
        if ("primary".equalsIgnoreCase(volume)) {
            root = "/storage/emulated/0";
        } else if (volume.length() > 0 && volume.indexOf('/') < 0) {
            root = "/storage/" + volume;
        } else {
            return null;
        }
        if (rel.length() == 0) return root;
        return root + "/" + rel;
    }

    // ================= folder favorit =================

    /** Encode daftar favorit untuk prefs (satu path per baris). */
    public static String encodeFavourites(List<String> paths) {
        StringBuilder sb = new StringBuilder();
        if (paths != null) {
            for (String p : paths) {
                if (p == null || p.length() == 0) continue;
                if (sb.length() > 0) sb.append('\n');
                sb.append(p);
            }
        }
        return sb.toString();
    }

    /** Decode favorit dari prefs (baris kosong + duplikat dibuang). */
    public static List<String> decodeFavourites(String encoded) {
        List<String> out = new ArrayList<String>();
        if (encoded == null) return out;
        for (String line : encoded.split("\n")) {
            String p = line.trim();
            if (p.length() == 0) continue;
            if (!out.contains(p)) out.add(p);
        }
        return out;
    }

    /** Tambah favorit; false bila sudah ada (tidak diduplikat). */
    public static boolean addFavourite(List<String> paths, String path) {
        if (paths == null || path == null || path.length() == 0) return false;
        if (paths.contains(path)) return false;
        paths.add(path);
        return true;
    }

    /** Hapus favorit; false bila tidak ada di daftar. */
    public static boolean removeFavourite(List<String> paths, String path) {
        if (paths == null || path == null) return false;
        return paths.remove(path);
    }

    // ================= penjelajah berkas =================

    /** true bila nama berkas APK/APKS/XAPK (boleh jadi target patch). */
    public static boolean isApkFile(String name) {
        if (name == null) return false;
        String n = name.toLowerCase(Locale.US);
        return n.endsWith(".apk") || n.endsWith(".apks") || n.endsWith(".xapk");
    }

    public static final int LIST_OK = 0;
    public static final int LIST_EMPTY = 1;
    public static final int LIST_NO_ACCESS = 2;

    /** Hasil membaca folder: entri + keadaan akses (v4.26). */
    public static final class Listing {
        public final List<File> entries;
        public final int state;
        Listing(List<File> entries, int state) {
            this.entries = entries;
            this.state = state;
        }
    }

    private static void sortEntries(List<File> out) {
        java.util.Collections.sort(out, new Comparator<File>() {
            @Override public int compare(File a, File b) {
                boolean ad = a.isDirectory();
                boolean bd = b.isDirectory();
                if (ad != bd) return ad ? -1 : 1;
                return a.getName().compareToIgnoreCase(b.getName());
            }
        });
    }

    /**
     * Isi folder terurut: folder dulu, lalu berkas; masing-masing
     * alfabetis. v4.26: folder kosong DIBEDAKAN dari folder yang
     * tidak bisa dibaca (listFiles() null — biasanya izin akses
     * semua file belum diberikan / folder sistem tanpa root),
     * supaya UI tidak lagi menampilkan keduanya sebagai "kosong".
     * Tidak ada filter ekstensi/nama tersembunyi: .apk dan berkas
     * lain selalu ikut.
     */
    public static Listing listListing(File dir) {
        List<File> out = new ArrayList<File>();
        if (dir == null || !dir.isDirectory()) {
            return new Listing(out, LIST_NO_ACCESS);
        }
        File[] kids = null;
        try {
            kids = dir.listFiles();
        } catch (Exception ignored) {
        }
        if (kids == null) return new Listing(out, LIST_NO_ACCESS);
        out.addAll(Arrays.asList(kids));
        sortEntries(out);
        return new Listing(out, out.isEmpty() ? LIST_EMPTY : LIST_OK);
    }

    public static List<File> listEntries(File dir) {
        return listListing(dir).entries;
    }

    /**
     * Entri yang ditampilkan UI (maks limit baris). v4.26: batas
     * lama 500 entri pertama sesudah folder-di-dulu bisa MEMBUANG
     * semua berkas (termasuk .apk) di folder berisi >500 subfolder.
     * Sekarang jatah dibagi folder/berkas dan sisa jatah dipakai
     * kelompok lain, jadi berkas tetap muncul.
     */
    public static List<File> visibleEntries(List<File> entries, int limit) {
        List<File> out = new ArrayList<File>();
        if (entries == null || limit <= 0) return out;
        if (entries.size() <= limit) {
            out.addAll(entries);
            return out;
        }
        List<File> dirs = new ArrayList<File>();
        List<File> files = new ArrayList<File>();
        for (File f : entries) {
            if (f.isDirectory()) dirs.add(f); else files.add(f);
        }
        int dirTake = Math.min(dirs.size(), limit / 2);
        int fileTake = Math.min(files.size(), limit - dirTake);
        dirTake = Math.min(dirs.size(), limit - fileTake);
        out.addAll(dirs.subList(0, dirTake));
        out.addAll(files.subList(0, fileTake));
        sortEntries(out);
        return out;
    }

    /** Path induk ("/a/b" -> "/a", "/a" -> "/", "/" -> null). */
    public static String parentPath(String path) {
        if (path == null || path.length() == 0 || "/".equals(path)) return null;
        String p = path;
        while (p.length() > 1 && p.endsWith("/")) p = p.substring(0, p.length() - 1);
        int i = p.lastIndexOf('/');
        if (i <= 0) return "/";
        return p.substring(0, i);
    }

    /**
     * Navigasi penjelajah: akar lokasi + folder saat ini. back()
     * naik satu tingkat; di akar mengembalikan false (pemanggil
     * kembali ke daftar lokasi).
     */
    public static final class Nav {
        public final String rootPath;
        public String currentPath;

        public Nav(String rootPath) {
            this.rootPath = rootPath;
            this.currentPath = rootPath;
        }

        public boolean atRoot() {
            return currentPath != null && currentPath.equals(rootPath);
        }

        /** Masuk subfolder (nama saja, bukan path). */
        public void enter(String childName) {
            if (childName == null || childName.length() == 0) return;
            if ("/".equals(currentPath)) {
                currentPath = "/" + childName;
            } else {
                currentPath = currentPath + "/" + childName;
            }
        }

        /** Naik satu tingkat; false bila sudah di akar lokasi. */
        public boolean back() {
            if (atRoot()) return false;
            String parent = parentPath(currentPath);
            if (parent == null) return false;
            // Jangan naik melewati akar lokasi.
            if (rootPath != null && !parent.equals(rootPath)
                    && !parent.startsWith(rootPath.endsWith("/")
                            ? rootPath : rootPath + "/")) {
                currentPath = rootPath;
                return true;
            }
            currentPath = parent;
            return true;
        }
    }
}
