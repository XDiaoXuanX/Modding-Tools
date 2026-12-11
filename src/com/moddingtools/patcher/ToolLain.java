package com.moddingtools.patcher;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Tool Lain (v4.12) — menu "Lainnya" 19 tool untuk APK di
 * Penyimpanan Internal/SDCard, meniru menu More MP-Manager 1.1.2
 * (urutan TERBUKTI dari ApkMoreMenuOrder.DEFAULT_ORDER di APK
 * referensi — lihat PATCH_NOTES.md § v4.12).
 *
 * Implementasi MILIK SENDIRI dari komponen yang sudah ada
 * (ApkSigner, ApkRebuilder, AxmlEditor, ArscEditor, SmaliHelper,
 * DexObfuscator, Il2CppMetadataParser, Patcher) + edit teks smali
 * untuk injeksi Toast / hapus Toast. Kode MP-Manager (GPL-3.0)
 * TIDAK disalin — yang diambil hanya urutan menu, nama/ID tool,
 * string, dan cara kerja tiap tool.
 *
 * Class ini murni Java (tanpa API Android) supaya bisa diuji di host.
 * Semua operasi file memakai File; MainActivity yang mengatur
 * SAF/prefs/dialog/sign/save.
 */
public final class ToolLain {

    private ToolLain() {}

    // ---- 19 tool, URUTAN PERSIS MP-Manager (DEFAULT_ORDER) ----

    public static final String T_SIGN = "sign";
    public static final String T_OPT = "opt";
    public static final String T_DECOMPILE = "decompile";
    public static final String T_REFACTOR = "refactor";
    public static final String T_PROTECT = "protect";
    public static final String T_CLONE = "clone";
    public static final String T_ADD_TOAST = "add_toast";
    public static final String T_REMOVE_TOASTS = "remove_toasts";
    public static final String T_REMOVE_SIG = "remove_sig";
    public static final String T_SIG_HEALTH = "sig_health";
    public static final String T_MANIFEST_TOGGLES = "manifest_toggles";
    public static final String T_PERMISSIONS = "permissions";
    public static final String T_NPATCH = "npatch";
    public static final String T_MULTIPLEX = "multiplex";
    public static final String T_IL2CPP = "il2cpp";
    public static final String T_PATCH_LIBS = "patch_libs";
    public static final String T_FLUTTER = "flutter";
    public static final String T_FRIDA = "frida";
    public static final String T_JIAGU = "jiagu";

    /** Urutan tampil di sheet "Lainnya" — JANGAN diubah (meniru MP-Manager). */
    public static final String[] TOOL_IDS = {
            T_SIGN, T_OPT, T_DECOMPILE, T_REFACTOR, T_PROTECT, T_CLONE,
            T_ADD_TOAST, T_REMOVE_TOASTS, T_REMOVE_SIG, T_SIG_HEALTH,
            T_MANIFEST_TOGGLES, T_PERMISSIONS, T_NPATCH, T_MULTIPLEX,
            T_IL2CPP, T_PATCH_LIBS, T_FLUTTER, T_FRIDA, T_JIAGU};

    /** Key SharedPreferences untuk ID tool yang disembunyikan (meniru MP-Manager). */
    public static final String PREF_HIDDEN_IDS = "apk_more_menu_hidden_ids";

    /** Key string resource untuk nama tool ("tool_" + id). */
    public static String toolStringKey(String toolId) {
        return "tool_" + toolId;
    }

    /** True bila id adalah salah satu dari 19 tool. */
    public static boolean isKnownTool(String toolId) {
        if (toolId == null) return false;
        for (String id : TOOL_IDS) {
            if (id.equals(toolId)) return true;
        }
        return false;
    }

    /** ID tool yang terlihat (19 dikurangi yang disembunyikan user). */
    public static List<String> visibleTools(Set<String> hiddenIds) {
        List<String> out = new ArrayList<String>();
        for (String id : TOOL_IDS) {
            if (hiddenIds == null || !hiddenIds.contains(id)) out.add(id);
        }
        return out;
    }

    /** Toggle sembunyi/tampil satu tool — mengembalikan set BARU. */
    public static Set<String> toggleHidden(Set<String> hiddenIds, String toolId) {
        Set<String> out = new HashSet<String>();
        if (hiddenIds != null) out.addAll(hiddenIds);
        if (out.contains(toolId)) out.remove(toolId);
        else out.add(toolId);
        return out;
    }

    // ---- info APK ----

    /** Ringkasan APK terpilih — dipakai logika nonaktif + tiap tool. */
    public static class ApkInfo {
        public String fileName = "";
        public long size;
        public String packageName = "";
        public String launcherActivity = "";
        public List<String> entries = new ArrayList<String>();
        public List<String> dexEntries = new ArrayList<String>();
        public List<String> soEntries = new ArrayList<String>();
        public boolean hasIl2cpp;
        public boolean hasFlutter;
        public boolean hasNativeLibs;
        public boolean isJiagu;
        public String jiaguReason = "";
    }

    /** Baca daftar entry + deteksi IL2CPP/Flutter/native/Jiagu. */
    public static ApkInfo inspect(File apk) throws IOException {
        if (apk == null || !apk.isFile()) {
            throw new IOException("File APK tidak ditemukan");
        }
        ApkInfo info = new ApkInfo();
        info.fileName = apk.getName();
        info.size = apk.length();
        ZipFile zf = new ZipFile(apk);
        byte[] manifestBytes = null;
        try {
            Enumeration<? extends ZipEntry> e = zf.entries();
            while (e.hasMoreElements()) {
                ZipEntry ze = e.nextElement();
                String n = ze.getName();
                info.entries.add(n);
                String lower = n.toLowerCase();
                if (lower.endsWith(".dex")) info.dexEntries.add(n);
                if (lower.endsWith(".so")) info.soEntries.add(n);
                if (n.endsWith("libil2cpp.so") || n.endsWith("global-metadata.dat")) {
                    info.hasIl2cpp = true;
                }
                if (n.endsWith("libflutter.so") || n.endsWith("libapp.so")) {
                    info.hasFlutter = true;
                }
            }
            ZipEntry me = zf.getEntry("AndroidManifest.xml");
            if (me != null) {
                manifestBytes = ZipUtil.readAll(zf.getInputStream(me));
            }
        } finally {
            zf.close();
        }
        info.hasNativeLibs = !info.soEntries.isEmpty();
        if (manifestBytes != null) {
            try {
                info.packageName = AxmlEditor.getPackageName(manifestBytes);
            } catch (Exception ignored) {
            }
            try {
                info.launcherActivity = AxmlEditor.getLauncherActivity(manifestBytes);
            } catch (Exception ignored) {
            }
            try {
                String appClass = AxmlEditor.getApplicationName(manifestBytes);
                if ("com.stub.StubApp".equals(appClass)) {
                    info.isJiagu = true;
                    info.jiaguReason = "Application = com.stub.StubApp";
                }
            } catch (Exception ignored) {
            }
        }
        if (!info.isJiagu) {
            for (String so : info.soEntries) {
                if (so.toLowerCase().contains("libjiagu")) {
                    info.isJiagu = true;
                    info.jiaguReason = "ditemukan " + so;
                    break;
                }
            }
        }
        return info;
    }

    /**
     * True bila tool bisa dipakai untuk APK ini — tool yang tidak
     * berlaku tampil NONAKTIF (abu-abu) seperti di foto MP-Manager:
     * il2cpp hanya untuk game Unity IL2CPP, flutter hanya untuk
     * aplikasi Flutter, patch_libs hanya bila ada .so, jiagu hanya
     * bila APK terdeteksi diproteksi Jiagu.
     */
    public static boolean isEnabled(String toolId, ApkInfo info) {
        if (toolId == null || info == null) return false;
        if (T_IL2CPP.equals(toolId)) return info.hasIl2cpp;
        if (T_FLUTTER.equals(toolId)) return info.hasFlutter;
        if (T_PATCH_LIBS.equals(toolId)) return info.hasNativeLibs;
        if (T_JIAGU.equals(toolId)) return info.isJiagu;
        return true;
    }

    // ---- Hapus tanda tangan (remove_sig) ----

    /** Hasil strip META-INF. */
    public static class StripResult {
        public List<ApkRebuilder.EntryData> entries = new ArrayList<ApkRebuilder.EntryData>();
        public int removed;
        public List<String> removedNames = new ArrayList<String>();
    }

    /** Buang semua entry META-INF/* (tanda tangan V1) dari daftar entry. */
    public static StripResult stripSignature(List<ApkRebuilder.EntryData> entries) {
        StripResult r = new StripResult();
        if (entries == null) return r;
        for (ApkRebuilder.EntryData ed : entries) {
            if (ed.name.startsWith("META-INF/")) {
                r.removed++;
                r.removedNames.add(ed.name);
            } else {
                r.entries.add(ed);
            }
        }
        return r;
    }

    // ---- Kesehatan tanda tangan (sig_health) ----

    /** Status tanda tangan APK. */
    public static class SigHealth {
        public boolean hasV1;
        public boolean hasSigningBlock; // blok V2/V3
        public List<String> metaInfFiles = new ArrayList<String>();
        public boolean isSigned() { return hasV1 || hasSigningBlock; }
    }

    /**
     * Cek tanda tangan: V1 = file .SF + .RSA/.DSA/.EC di META-INF;
     * V2/V3 = "APK Sig Block 42" tepat sebelum central directory.
     */
    public static SigHealth signatureHealth(File apk) throws IOException {
        SigHealth h = new SigHealth();
        ZipFile zf = new ZipFile(apk);
        try {
            Enumeration<? extends ZipEntry> e = zf.entries();
            boolean hasSf = false;
            boolean hasSigFile = false;
            while (e.hasMoreElements()) {
                ZipEntry ze = e.nextElement();
                String n = ze.getName();
                if (!n.startsWith("META-INF/")) continue;
                h.metaInfFiles.add(n);
                String lower = n.toLowerCase();
                if (lower.endsWith(".sf")) hasSf = true;
                if (lower.endsWith(".rsa") || lower.endsWith(".dsa")
                        || lower.endsWith(".ec")) hasSigFile = true;
            }
            h.hasV1 = hasSf && hasSigFile;
        } finally {
            zf.close();
        }
        h.hasSigningBlock = hasApkSigningBlock(apk);
        return h;
    }

    /** True bila "APK Sig Block 42" ada tepat sebelum central directory. */
    static boolean hasApkSigningBlock(File apk) throws IOException {
        byte[] magic = "APK Sig Block 42".getBytes(StandardCharsets.UTF_8);
        FileInputStream in = new FileInputStream(apk);
        try {
            long len = apk.length();
            if (len < 32) return false;
            // Cari EOCD (0x06054b50) di 64KB terakhir.
            int tailLen = (int) Math.min(len, 65557);
            byte[] tail = new byte[tailLen];
            in.getChannel().position(len - tailLen);
            int read = 0;
            while (read < tailLen) {
                int n = in.read(tail, read, tailLen - read);
                if (n < 0) break;
                read += n;
            }
            long cdOffset = -1;
            for (int i = tailLen - 22; i >= 0; i--) {
                if (tail[i] == 0x50 && tail[i + 1] == 0x4b && tail[i + 2] == 0x05
                        && tail[i + 3] == 0x06) {
                    cdOffset = getIntLE(tail, i + 16) & 0xFFFFFFFFL;
                    break;
                }
            }
            if (cdOffset < 24 || cdOffset > len) return false;
            // 16 byte magic berakhir tepat di cdOffset.
            byte[] buf = new byte[16];
            in.getChannel().position(cdOffset - 16);
            int r = 0;
            while (r < 16) {
                int n = in.read(buf, r, 16 - r);
                if (n < 0) break;
                r += n;
            }
            if (r < 16) return false;
            for (int i = 0; i < 16; i++) {
                if (buf[i] != magic[i]) return false;
            }
            return true;
        } finally {
            in.close();
        }
    }

    // ---- Multiplex (deduplikasi) ----

    /** Hasil dedupe entry ZIP. */
    public static class DedupeResult {
        public List<ApkRebuilder.EntryData> entries = new ArrayList<ApkRebuilder.EntryData>();
        public int removed;
        public List<String> removedNames = new ArrayList<String>();
    }

    /** Buang entry duplikat (nama sama — simpan kemunculan pertama). */
    public static DedupeResult dedupeEntries(List<ApkRebuilder.EntryData> entries) {
        DedupeResult r = new DedupeResult();
        Set<String> seen = new HashSet<String>();
        if (entries == null) return r;
        for (ApkRebuilder.EntryData ed : entries) {
            if (!seen.add(ed.name)) {
                r.removed++;
                r.removedNames.add(ed.name);
            } else {
                r.entries.add(ed);
            }
        }
        return r;
    }

    // ---- Optimalkan APK (opt) ----

    /** Hasil optimize. */
    public static class OptimizeResult {
        public int entries;
        public int storedAligned;
        public long inSize;
        public long outSize;
    }

    /**
     * Optimalkan APK: tulis ulang ZIP lewat ApkRebuilder.writeApk —
     * entry STORED di-align 4 byte (zipalign), entry DEFLATED
     * dikompres ulang. Tanda tangan lama TIDAK dipertahankan
     * (pemanggil harus sign ulang bila perlu).
     */
    public static OptimizeResult optimizeApk(File in, File out) throws IOException {
        List<ApkRebuilder.EntryData> entries = ApkRebuilder.readAllEntries(in);
        OptimizeResult r = new OptimizeResult();
        r.entries = entries.size();
        r.inSize = in.length();
        for (ApkRebuilder.EntryData ed : entries) {
            if (ed.method == 0) r.storedAligned++;
        }
        ApkRebuilder.writeApk(out, entries);
        r.outSize = out.length();
        return r;
    }

    // ---- Rebuild dengan penggantian entry ----

    /**
     * Tulis ulang APK dengan beberapa entry diganti isinya.
     * META-INF/* SELALU dibuang (tanda tangan lama tidak berlaku
     * lagi setelah isi berubah — pemanggil harus sign ulang).
     */
    public static void rebuildWithReplacements(File originalApk,
            Map<String, byte[]> replacements, File outApk) throws IOException {
        List<ApkRebuilder.EntryData> entries = ApkRebuilder.readAllEntries(originalApk);
        List<ApkRebuilder.EntryData> kept = new ArrayList<ApkRebuilder.EntryData>();
        Set<String> replaced = new HashSet<String>();
        for (ApkRebuilder.EntryData ed : entries) {
            if (ed.name.startsWith("META-INF/")) continue;
            byte[] repl = (replacements == null) ? null : replacements.get(ed.name);
            if (repl != null) {
                ApkRebuilder.EntryData ne = new ApkRebuilder.EntryData();
                ne.name = ed.name;
                ne.method = ed.method;
                ne.time = ed.time;
                ne.data = repl;
                kept.add(ne);
                replaced.add(ed.name);
            } else {
                kept.add(ed);
            }
        }
        if (replacements != null) {
            for (Map.Entry<String, byte[]> e : replacements.entrySet()) {
                if (replaced.contains(e.getKey())) continue;
                ApkRebuilder.EntryData ne = new ApkRebuilder.EntryData();
                ne.name = e.getKey();
                ne.method = 8; // DEFLATED untuk entry baru
                ne.time = System.currentTimeMillis();
                ne.data = e.getValue();
                kept.add(ne);
            }
        }
        ApkRebuilder.writeApk(outApk, kept);
    }

    /** Baca satu entry APK sebagai byte (null bila tidak ada). */
    public static byte[] readEntry(File apk, String entryName) throws IOException {
        ZipFile zf = new ZipFile(apk);
        try {
            ZipEntry ze = zf.getEntry(entryName);
            if (ze == null) return null;
            return ZipUtil.readAll(zf.getInputStream(ze));
        } finally {
            zf.close();
        }
    }

    // ---- Hapus semua toast (remove_toasts) — edit teks smali ----

    /** Hasil hapus Toast dari smali. */
    public static class RemoveToastsResult {
        public int filesChanged;
        public int invokesRemoved;
        public int makeTextNulled;
    }

    /**
     * Hapus semua pemanggilan Toast dari SEMUA file .smali di folder
     * (hasil SmaliHelper.disassembleDex). Aturan per invoke
     * {@code Landroid/widget/Toast;->...}:
     *  - diikuti move-result(-object) vX -> invoke diganti
     *    {@code const/4 vX, 0x0} (register hasil jadi null yang valid
     *    bagi verifier) dan baris move-result dihapus;
     *  - tidak diikuti move-result -> baris invoke dihapus saja.
     *  - &lt;init&gt; (new-instance + konstruktor) DIBIARKAN — objek
     *    dibuat tapi tidak pernah ditampilkan, jadi tidak ada efek
     *    samping dan tidak ada risiko crash.
     * Jumlah code unit TIDAK berubah (smali dirakit ulang dari teks),
     * jadi label/branch tetap benar. Mengembalikan jumlah perubahan.
     */
    public static RemoveToastsResult removeToastsInSmaliDir(File smaliDir)
            throws IOException {
        RemoveToastsResult r = new RemoveToastsResult();
        List<File> files = new ArrayList<File>();
        collectSmaliFiles(smaliDir, files);
        for (File f : files) {
            List<String> lines = readLines(f);
            List<String> out = new ArrayList<String>(lines.size());
            boolean changed = false;
            Set<Integer> skip = new HashSet<Integer>();
            for (int i = 0; i < lines.size(); i++) {
                if (skip.contains(i)) continue;
                String line = lines.get(i);
                String t = line.trim();
                if (t.startsWith("invoke-") && t.contains("Landroid/widget/Toast;->")) {
                    int arrow = t.indexOf("->");
                    int paren = t.indexOf('(', arrow);
                    String method = (arrow >= 0 && paren > arrow)
                            ? t.substring(arrow + 2, paren) : "";
                    if ("<init>".equals(method)) {
                        out.add(line);
                        continue;
                    }
                    // Cari move-result di baris instruksi berikutnya
                    // (lewati baris kosong + direktif .line).
                    int j = i + 1;
                    String moveReg = null;
                    while (j < lines.size()) {
                        String tj = lines.get(j).trim();
                        if (tj.length() == 0 || tj.startsWith(".")) { j++; continue; }
                        if (tj.startsWith("move-result-object ")
                                || tj.startsWith("move-result ")) {
                            String[] parts = tj.split("\\s+");
                            if (parts.length >= 2) moveReg = parts[1];
                        }
                        break;
                    }
                    if (moveReg != null) {
                        out.add("    const/4 " + moveReg + ", 0x0");
                        skip.add(j);
                        if ("makeText".equals(method)) r.makeTextNulled++;
                    }
                    // Tanpa move-result: baris invoke dibuang begitu saja.
                    r.invokesRemoved++;
                    changed = true;
                } else {
                    out.add(line);
                }
            }
            if (changed) {
                writeLines(f, out);
                r.filesChanged++;
            }
        }
        return r;
    }

    private static void collectSmaliFiles(File dir, List<File> out) {
        if (dir == null || !dir.isDirectory()) return;
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            if (k.isDirectory()) collectSmaliFiles(k, out);
            else if (k.getName().toLowerCase().endsWith(".smali")) out.add(k);
        }
    }

    // ---- Tambah Toast / Dialog + Frida — injeksi hook smali ----

    /** Descriptor class helper Toast (ditulis sebagai file .smali). */
    public static final String TOAST_HELPER_TYPE =
            "Lcom/moddingtools/toollain/ToastShow;";
    /** Method helper Toast yang dipanggil dari onCreate launcher. */
    public static final String TOAST_HELPER_METHOD = "show";
    /** Descriptor class helper pemuat native library (Frida Gadget). */
    public static final String NATIVE_LOAD_TYPE =
            "Lcom/moddingtools/toollain/NativeLoad;";
    /** Method helper pemuat native library. */
    public static final String NATIVE_LOAD_METHOD = "load";
    /** Key meta-data manifest untuk pesan Toast/Dialog. */
    public static final String META_TOAST_MSG = "com.moddingtools.toollain.TOAST_MSG";
    /** Key meta-data manifest untuk jenis (toast/dialog). */
    public static final String META_TOAST_KIND = "com.moddingtools.toollain.TOAST_KIND";
    public static final String TOAST_KIND_TOAST = "toast";
    public static final String TOAST_KIND_DIALOG = "dialog";

    /** Isi file ToastShow.smali (helper yang dibaca meta-data lalu tampilkan Toast/Dialog). */
    public static final String TOAST_SHOW_SMALI =
            ".class public Lcom/moddingtools/toollain/ToastShow;\n"
            + ".super Ljava/lang/Object;\n"
            + ".source \"ToastShow.java\"\n"
            + "\n"
            + ".method public static show(Landroid/content/Context;)V\n"
            + "    .locals 5\n"
            + "    .param p0, \"ctx\"    # Landroid/content/Context;\n"
            + "\n"
            + "    const-string v0, \"\"\n"
            + "    const-string v1, \"toast\"\n"
            + "\n"
            + "    :try_start_meta\n"
            + "    invoke-virtual {p0}, Landroid/content/Context;->getPackageManager()Landroid/content/pm/PackageManager;\n"
            + "    move-result-object v2\n"
            + "\n"
            + "    invoke-virtual {p0}, Landroid/content/Context;->getPackageName()Ljava/lang/String;\n"
            + "    move-result-object v3\n"
            + "\n"
            + "    const/16 v4, 0x80\n"
            + "    invoke-virtual {v2, v3, v4}, Landroid/content/pm/PackageManager;->getApplicationInfo(Ljava/lang/String;I)Landroid/content/pm/ApplicationInfo;\n"
            + "    move-result-object v2\n"
            + "\n"
            + "    iget-object v2, v2, Landroid/content/pm/ApplicationInfo;->metaData:Landroid/os/Bundle;\n"
            + "    if-eqz v2, :cond_nometa\n"
            + "\n"
            + "    const-string v3, \"com.moddingtools.toollain.TOAST_MSG\"\n"
            + "    invoke-virtual {v2, v3}, Landroid/os/Bundle;->getString(Ljava/lang/String;)Ljava/lang/String;\n"
            + "    move-result-object v3\n"
            + "    if-eqz v3, :cond_nomsg\n"
            + "    move-object v0, v3\n"
            + "    :cond_nomsg\n"
            + "\n"
            + "    const-string v3, \"com.moddingtools.toollain.TOAST_KIND\"\n"
            + "    invoke-virtual {v2, v3}, Landroid/os/Bundle;->getString(Ljava/lang/String;)Ljava/lang/String;\n"
            + "    move-result-object v3\n"
            + "    if-eqz v3, :cond_nometa\n"
            + "    move-object v1, v3\n"
            + "    :cond_nometa\n"
            + "    :try_end_meta\n"
            + "    .catch Ljava/lang/Exception; {:try_start_meta .. :try_end_meta} :catch_meta\n"
            + "    :catch_meta\n"
            + "\n"
            + "    if-eqz v0, :return\n"
            + "    invoke-virtual {v0}, Ljava/lang/String;->length()I\n"
            + "    move-result v2\n"
            + "    if-nez v2, :cond_show\n"
            + "    :return\n"
            + "    return-void\n"
            + "\n"
            + "    :cond_show\n"
            + "    const-string v2, \"dialog\"\n"
            + "    invoke-virtual {v2, v1}, Ljava/lang/String;->equals(Ljava/lang/Object;)Z\n"
            + "    move-result v2\n"
            + "    if-nez v2, :cond_toast\n"
            + "\n"
            + "    :try_start_dlg\n"
            + "    new-instance v1, Landroid/app/AlertDialog$Builder;\n"
            + "    invoke-direct {v1, p0}, Landroid/app/AlertDialog$Builder;-><init>(Landroid/content/Context;)V\n"
            + "    invoke-virtual {v1, v0}, Landroid/app/AlertDialog$Builder;->setMessage(Ljava/lang/CharSequence;)Landroid/app/AlertDialog$Builder;\n"
            + "    move-result-object v1\n"
            + "    const-string v2, \"OK\"\n"
            + "    const/4 v3, 0x0\n"
            + "    invoke-virtual {v1, v2, v3}, Landroid/app/AlertDialog$Builder;->setPositiveButton(Ljava/lang/CharSequence;Landroid/content/DialogInterface$OnClickListener;)Landroid/app/AlertDialog$Builder;\n"
            + "    move-result-object v1\n"
            + "    invoke-virtual {v1}, Landroid/app/AlertDialog$Builder;->show()Landroid/app/AlertDialog;\n"
            + "    :try_end_dlg\n"
            + "    return-void\n"
            + "    .catch Ljava/lang/Exception; {:try_start_dlg .. :try_end_dlg} :catch_dlg\n"
            + "    :catch_dlg\n"
            + "\n"
            + "    :cond_toast\n"
            + "    const/4 v1, 0x1\n"
            + "    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;\n"
            + "    move-result-object v0\n"
            + "    invoke-virtual {v0}, Landroid/widget/Toast;->show()V\n"
            + "    return-void\n"
            + ".end method\n";

    /** Isi file NativeLoad.smali (helper pemuat libfrida-gadget.so). */
    public static final String NATIVE_LOAD_SMALI =
            ".class public Lcom/moddingtools/toollain/NativeLoad;\n"
            + ".super Ljava/lang/Object;\n"
            + ".source \"NativeLoad.java\"\n"
            + "\n"
            + ".method public static load(Landroid/content/Context;)V\n"
            + "    .locals 1\n"
            + "    .param p0, \"ctx\"    # Landroid/content/Context;\n"
            + "\n"
            + "    :try_start_0\n"
            + "    const-string v0, \"frida-gadget\"\n"
            + "    invoke-static {v0}, Ljava/lang/System;->loadLibrary(Ljava/lang/String;)V\n"
            + "    :try_end_0\n"
            + "    .catch Ljava/lang/UnsatisfiedLinkError; {:try_start_0 .. :try_end_0} :catch_0\n"
            + "    .catch Ljava/lang/Exception; {:try_start_0 .. :try_end_0} :catch_0\n"
            + "    :catch_0\n"
            + "    return-void\n"
            + ".end method\n";

    /**
     * Tulis file smali helper ke folder smali (di bawah
     * com/moddingtools/toollain/). kind: "toast" atau "frida".
     */
    public static File writeHelperSmali(File smaliDir, String kind) throws IOException {
        if (smaliDir == null) throw new IOException("Folder smali null");
        File dir = new File(smaliDir, "com/moddingtools/toollain");
        dir.mkdirs();
        File out;
        String content;
        if ("frida".equals(kind)) {
            out = new File(dir, "NativeLoad.smali");
            content = NATIVE_LOAD_SMALI;
        } else {
            out = new File(dir, "ToastShow.smali");
            content = TOAST_SHOW_SMALI;
        }
        java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
        try {
            fos.write(content.getBytes(StandardCharsets.UTF_8));
        } finally {
            fos.close();
        }
        return out;
    }

    /**
     * Cari file .smali untuk satu class (descriptor "Lcom/foo/Bar;")
     * di folder smali — dicocokkan dari baris ".class" (bukan dari
     * path, supaya tahan terhadap nama file baksmali yang unik).
     */
    public static File findLauncherSmali(File smaliDir, String launcherDescriptor)
            throws IOException {
        if (smaliDir == null || launcherDescriptor == null) return null;
        List<File> files = new ArrayList<File>();
        collectSmaliFiles(smaliDir, files);
        for (File f : files) {
            List<String> lines = readLines(f);
            for (String line : lines) {
                String t = line.trim();
                if (t.startsWith(".class ") && t.contains(launcherDescriptor)) {
                    return f;
                }
                if (t.startsWith(".method")) break; // class tidak cocok, lanjut file berikut
            }
        }
        return null;
    }

    /**
     * Sisipkan invoke-static hook sebagai instruksi PERTAMA method
     * onCreate(Bundle) di file smali launcher (tepat sesudah baris
     * .locals/.registers). Hook hanya memakai p0 (this) — tidak butuh
     * register baru, seperti pola PairipInjector. Idempotent: bila
     * hook sudah ada, tidak disisipkan lagi (return false).
     */
    public static boolean injectHookIntoSmali(File smaliFile, String hookType,
            String hookMethod) throws IOException {
        if (smaliFile == null || !smaliFile.isFile()) {
            throw new IOException("File smali launcher tidak ditemukan");
        }
        List<String> lines = readLines(smaliFile);
        String invoke = "    invoke-static {p0}, " + hookType + "->" + hookMethod
                + "(Landroid/content/Context;)V";
        int methodAt = -1;
        for (int i = 0; i < lines.size(); i++) {
            String t = lines.get(i).trim();
            if (t.startsWith(".method") && t.contains("onCreate(Landroid/os/Bundle;)V")) {
                methodAt = i;
                break;
            }
        }
        if (methodAt < 0) {
            throw new IOException("onCreate(Bundle) tidak ditemukan di smali launcher");
        }
        int localsAt = -1;
        for (int i = methodAt + 1; i < lines.size(); i++) {
            String t = lines.get(i).trim();
            if (t.startsWith(".locals") || t.startsWith(".registers")) {
                localsAt = i;
                break;
            }
            if (t.startsWith(".end method")) break;
            if (t.contains(invoke.trim())) return false; // hook sudah ada
        }
        if (localsAt < 0) {
            throw new IOException("onCreate launcher tanpa .locals — tidak bisa di-hook");
        }
        // Hook sudah ada tepat sesudah .locals?
        for (int i = localsAt + 1; i < lines.size(); i++) {
            String t = lines.get(i).trim();
            if (t.length() == 0 || t.startsWith(".") || t.startsWith("#")) continue;
            if (t.equals(invoke.trim())) return false;
            break;
        }
        List<String> out = new ArrayList<String>(lines.size() + 1);
        for (int i = 0; i < lines.size(); i++) {
            out.add(lines.get(i));
            if (i == localsAt) out.add(invoke);
        }
        writeLines(smaliFile, out);
        return true;
    }

    // ---- Dekompilasi (decompile) ----

    /** Hasil decompile APK ke folder. */
    public static class DecompileResult {
        public int dexCount;
        public int smaliFiles;
        public int files;
    }

    /**
     * Decode APK ke folder: tiap classes*.dex -> smali di
     * smali/&lt;nama-dex&gt;/ (baksmali), AndroidManifest.xml ->
     * teks XML yang bisa dibaca, sisanya disalin apa adanya
     * (resources.arsc, res/, assets/, lib/, META-INF/).
     * Implementasi sendiri — BUKAN REAndroid APKEditor asli.
     */
    public static DecompileResult decompileApk(File apk, File outDir) throws IOException {
        if (apk == null || !apk.isFile()) throw new IOException("File APK tidak ditemukan");
        if (outDir == null) throw new IOException("Folder output null");
        outDir.mkdirs();
        DecompileResult r = new DecompileResult();
        List<ApkRebuilder.EntryData> entries = ApkRebuilder.readAllEntries(apk);
        File smaliRoot = new File(outDir, "smali");
        for (ApkRebuilder.EntryData ed : entries) {
            String name = ed.name;
            if (name.endsWith(".dex") && name.indexOf('/') < 0) {
                String base = name.substring(0, name.length() - 4);
                File dir = new File(smaliRoot, base);
                SmaliHelper.DisassembleResult dr =
                        SmaliHelper.disassembleDex(ed.data, dir, null);
                r.dexCount++;
                r.smaliFiles += dr.smaliFiles;
                r.files += dr.smaliFiles;
            } else if ("AndroidManifest.xml".equals(name)) {
                File out = new File(outDir, "AndroidManifest.xml");
                String text;
                try {
                    text = AxmlDecoder.decode(ed.data);
                } catch (Exception e) {
                    text = null;
                }
                if (text != null) {
                    ZipUtil.writeFile(out, text.getBytes(StandardCharsets.UTF_8));
                } else {
                    ZipUtil.writeFile(out, ed.data);
                }
                r.files++;
            } else {
                File out = new File(outDir, name);
                ZipUtil.writeFile(out, ed.data);
                r.files++;
            }
        }
        return r;
    }

    // ---- Alat Flutter (flutter) ----

    /** Info Flutter dari daftar entry APK. */
    public static class FlutterInfo {
        public boolean isFlutter;
        public String libAppEntry = "";
        public String libFlutterEntry = "";
    }

    /** Cari libapp.so (kode Dart) + libflutter.so (engine) di APK. */
    public static FlutterInfo flutterInfo(ApkInfo info) {
        FlutterInfo f = new FlutterInfo();
        if (info == null) return f;
        f.isFlutter = info.hasFlutter;
        for (String n : info.soEntries) {
            if (n.endsWith("libapp.so") && f.libAppEntry.length() == 0) {
                f.libAppEntry = n;
            }
            if (n.endsWith("libflutter.so") && f.libFlutterEntry.length() == 0) {
                f.libFlutterEntry = n;
            }
        }
        return f;
    }

    // ---- Pembuka Jiagu (jiagu) — best-effort ----

    /** Info deteksi Jiagu + kandidat payload. */
    public static class JiaguInfo {
        public boolean isJiagu;
        public String reason = "";
        public List<String> payloadCandidates = new ArrayList<String>();
    }

    /**
     * Deteksi Jiagu (Application com.stub.StubApp / libjiagu) +
     * kandidat file payload (entry bernama jiagu/stub, atau file
     * .dat/.bin/.enc di assets/). Payload Jiagu TERENKRIPSI dan
     * hanya bisa dibuka runtime Jiagu sendiri — tool ini TIDAK
     * bisa mengembalikan dex aslinya; yang dilakukan hanya
     * mendeteksi + menyalin kandidat payload apa adanya.
     */
    public static JiaguInfo jiaguInfo(ApkInfo info) {
        JiaguInfo j = new JiaguInfo();
        if (info == null) return j;
        j.isJiagu = info.isJiagu;
        j.reason = info.jiaguReason;
        for (String n : info.entries) {
            String lower = n.toLowerCase();
            if (lower.contains("jiagu") || lower.contains("stub")) {
                j.payloadCandidates.add(n);
            } else if (n.startsWith("assets/")
                    && (lower.endsWith(".dat") || lower.endsWith(".bin")
                            || lower.endsWith(".enc"))) {
                j.payloadCandidates.add(n);
            }
        }
        return j;
    }

    // ---- helper baca/tulis teks ----

    /**
     * Zip satu folder secara rekursif (nama entry relatif terhadap
     * folder). Mengembalikan jumlah file yang masuk ZIP. Dipakai hasil
     * Dekompilasi + payload Jiagu supaya bisa disimpan sebagai satu file.
     */
    public static int zipDirectory(File dir, File outZip) throws IOException {
        if (dir == null || !dir.isDirectory()) {
            throw new IOException("Folder tidak ditemukan: "
                    + (dir == null ? "-" : dir.getAbsolutePath()));
        }
        List<File> files = new ArrayList<File>();
        collectFiles(dir, files);
        java.util.zip.ZipOutputStream zos = new java.util.zip.ZipOutputStream(
                new java.io.BufferedOutputStream(new java.io.FileOutputStream(outZip)));
        try {
            String base = dir.getAbsolutePath();
            for (File f : files) {
                String rel = f.getAbsolutePath().substring(base.length());
                if (rel.startsWith("/") || rel.startsWith("\\")) rel = rel.substring(1);
                rel = rel.replace('\\', '/');
                zos.putNextEntry(new java.util.zip.ZipEntry(rel));
                zos.write(ZipUtil.readFile(f));
                zos.closeEntry();
            }
        } finally {
            zos.close();
        }
        return files.size();
    }

    private static void collectFiles(File dir, List<File> out) {
        File[] kids = dir.listFiles();
        if (kids == null) return;
        for (File k : kids) {
            if (k.isDirectory()) collectFiles(k, out);
            else out.add(k);
        }
    }

    static List<String> readLines(File f) throws IOException {
        byte[] data = ZipUtil.readFile(f);
        String text = new String(data, StandardCharsets.UTF_8);
        List<String> out = new ArrayList<String>();
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                String line = text.substring(start, i);
                if (line.endsWith("\r")) line = line.substring(0, line.length() - 1);
                out.add(line);
                start = i + 1;
            }
        }
        if (start < text.length()) out.add(text.substring(start));
        return out;
    }

    static void writeLines(File f, List<String> lines) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (String line : lines) sb.append(line).append('\n');
        ZipUtil.writeFile(f, sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    // ---- akses little-endian ----

    static int getIntLE(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8)
                | ((d[p + 2] & 0xFF) << 16) | ((d[p + 3] & 0xFF) << 24);
    }
}
