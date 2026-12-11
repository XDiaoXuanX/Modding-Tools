package com.moddingtools.patcher;

import java.io.File;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Builder Protector FakeDex (bagian 2) — murni Java, tanpa dependensi
 * Android (bisa diuji di host JDK).
 *
 * Masukan: APK sumber target + daftar .dex-nya + fake dex stub
 * (classes.dex kecil hasil compile prot-stub-src, dibaca dari asset
 * aplikasi sendiri). Keluaran: APK baru berisi:
 *  - AndroidManifest.xml hasil edit AxmlEditor
 *    (android:name application -> FdApplication);
 *  - classes.dex = fake dex stub (satu-satunya dex yang terlihat);
 *  - assets/fakedex/dexN.enc = tiap dex asli, terenkripsi AES-256-CBC
 *    (format SAMA seperti dex.enc v2.4: 16 byte pertama = IV, sisanya
 *    ciphertext; kunci + IV acak per build);
 *  - assets/fakedex/config.txt = kunci (hex, di-XOR 0x5A seperti
 *    DexKey v2.4) + nama Application asli + jumlah dex.
 *
 * Semua .dex asli DIHAPUS dari APK — tidak ada satu pun byte dex
 * asli yang tersisa di luar blob terenkripsi. Signature lama
 * (META-INF/*) dibuang seperti rebuild biasa.
 *
 * BATAS: APK sumber HARUS berisi manifest DAN semua .dex-nya dalam
 * satu file yang sama (kasus umum: base.apk seperti MBS). Bila
 * .dex ada di split sementara manifest di base, build DITOLAK
 * dengan jelas — FakeDex butuh keduanya di APK yang sama karena
 * hanya satu APK yang dihasilkan.
 */
public final class FakeDexBuilder {

    /** Nama Application stub FakeDex (harus sama dengan prot-stub-src). */
    public static final String STUB_APPLICATION =
            "com.moddingtools.protector.fakedex.FdApplication";

    public static final String CONFIG_PATH = "assets/fakedex/config.txt";
    public static final String BLOB_PREFIX = "assets/fakedex/dex"; // + N + ".enc"

    /** Satu dex masukan (path entry di APK + byte-nya). */
    public static class DexInput {
        public String entryPath; // mis. "classes.dex"
        public byte[] bytes;

        public DexInput(String entryPath, byte[] bytes) {
            this.entryPath = entryPath;
            this.bytes = bytes;
        }
    }

    public static class Result {
        public int dexCount;
        public String originalAppClass = "";
        public boolean hadAppName;
        public long outSize;
        public long totalDexBytes;
        public String summary = "";
    }

    /** v4.14: parameter gaya stub (FakeDex vs Jiagu). */
    public static class Options {
        public String label = "FakeDex";
        public String stubApplication = STUB_APPLICATION;
        public String configPath = CONFIG_PATH;
        public String blobPrefix = BLOB_PREFIX;
        /** Entry tambahan (nama -> byte), mis. libjiagu.so penanda. */
        public java.util.LinkedHashMap<String, byte[]> extraEntries =
                new java.util.LinkedHashMap<String, byte[]>();
    }

    private FakeDexBuilder() {}

    /**
     * Build APK FakeDex.
     *
     * @param sourceApk   APK target yang berisi manifest + semua .dex
     * @param dexes       semua .dex target (harus mencakup SEMUA entry
     *                    .dex di sourceApk — yang tertinggal akan
     *                    menggagalkan build daripada hilang diam-diam)
     * @param stubDexBytes fake dex stub (classes.dex kecil)
     * @param outApk      file APK hasil
     * @param listener    progres (boleh null)
     */
    public static Result build(File sourceApk, List<DexInput> dexes,
            byte[] stubDexBytes, File outApk,
            ApkRebuilder.ProgressListener listener) throws Exception {
        return build(sourceApk, dexes, stubDexBytes, outApk, listener, new Options());
    }

    public static Result build(File sourceApk, List<DexInput> dexes,
            byte[] stubDexBytes, File outApk,
            ApkRebuilder.ProgressListener listener, Options opts) throws Exception {
        if (opts == null) opts = new Options();
        if (sourceApk == null || !sourceApk.isFile()) {
            throw new IOException("APK sumber " + opts.label + " tidak ditemukan: "
                    + (sourceApk == null ? "-" : sourceApk.getName()));
        }
        if (dexes == null || dexes.isEmpty()) {
            throw new IOException(opts.label + ": tidak ada .dex untuk dienkripsi");
        }
        if (stubDexBytes == null || stubDexBytes.length < 4
                || stubDexBytes[0] != 'd' || stubDexBytes[1] != 'e'
                || stubDexBytes[2] != 'x' || stubDexBytes[3] != '\n') {
            throw new IOException(opts.label + ": stub dex tidak valid (bukan dex)");
        }
        for (int i = 0; i < dexes.size(); i++) {
            DexInfo.requireDex(dexes.get(i).bytes, dexes.get(i).entryPath);
        }

        // 1. Manifest -> stub Application (dapatkan nama Application asli).
        byte[] manifestBytes = DexExporter.readEntryBytes(sourceApk, "AndroidManifest.xml");
        AxmlEditor.Result edited =
                AxmlEditor.setApplicationName(manifestBytes, opts.stubApplication);

        // 2. Kunci AES acak per build + enkripsi tiap dex (IV acak per dex).
        SecureRandom random = new SecureRandom();
        byte[] key = new byte[32];
        random.nextBytes(key);
        List<byte[]> blobs = new ArrayList<byte[]>(dexes.size());
        long totalDexBytes = 0;
        for (int i = 0; i < dexes.size(); i++) {
            byte[] iv = new byte[16];
            random.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
            c.init(Cipher.ENCRYPT_MODE,
                    new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
            byte[] ct = c.doFinal(dexes.get(i).bytes);
            byte[] blob = new byte[16 + ct.length];
            System.arraycopy(iv, 0, blob, 0, 16);
            System.arraycopy(ct, 0, blob, 16, ct.length);
            blobs.add(blob);
            totalDexBytes += dexes.get(i).bytes.length;
            if (listener != null) listener.onProgress(i + 1, dexes.size() * 2L);
        }

        // 3. Config untuk stub (kunci di-XOR 0x5A, pola DexKey v2.4).
        StringBuilder cfg = new StringBuilder();
        cfg.append("key=").append(ZipUtil.toHex(xor(key))).append("\n");
        cfg.append("app=").append(edited.originalAppClass).append("\n");
        cfg.append("count=").append(dexes.size()).append("\n");
        byte[] configBytes = cfg.toString().getBytes("UTF-8");

        // 4. Rakit APK hasil: salin semua entry, ganti manifest, hapus
        //    SEMUA .dex asli, tambah classes.dex stub + blob + config.
        List<ApkRebuilder.EntryData> entries =
                ApkRebuilder.readAllEntries(sourceApk);
        Set<String> dexPaths = new HashSet<String>();
        for (int i = 0; i < dexes.size(); i++) dexPaths.add(dexes.get(i).entryPath);
        // Pengaman: jangan sampai ada .dex di APK yang tidak masuk
        // daftar enkripsi (akan hilang diam-diam bila hanya dihapus).
        for (int i = 0; i < entries.size(); i++) {
            ApkRebuilder.EntryData ed = entries.get(i);
            if (DexExporter.isDexPath(ed.name) && !dexPaths.contains(ed.name)) {
                throw new IOException(opts.label + ": entry .dex '" + ed.name
                        + "' ada di APK tapi tidak masuk daftar enkripsi — dibatalkan");
            }
        }
        List<ApkRebuilder.EntryData> kept = new ArrayList<ApkRebuilder.EntryData>();
        int origDexMethod = 8;
        long origDexTime = -1;
        for (int i = 0; i < entries.size(); i++) {
            ApkRebuilder.EntryData ed = entries.get(i);
            if (ed.name.startsWith("META-INF/")) continue; // signature lama dibuang
            if (dexPaths.contains(ed.name)) {
                if ("classes.dex".equals(ed.name)) {
                    origDexMethod = ed.method;
                    origDexTime = ed.time;
                }
                continue; // dex asli dihapus — diganti blob terenkripsi
            }
            if ("AndroidManifest.xml".equals(ed.name)) {
                ApkRebuilder.EntryData repl = new ApkRebuilder.EntryData();
                repl.name = ed.name;
                repl.method = ed.method;
                repl.time = ed.time;
                repl.data = edited.manifest;
                kept.add(repl);
            } else {
                kept.add(ed);
            }
        }
        // classes.dex stub (pakai method/waktu classes.dex asli bila ada).
        ApkRebuilder.EntryData stub = new ApkRebuilder.EntryData();
        stub.name = "classes.dex";
        stub.method = origDexMethod;
        stub.time = origDexTime;
        stub.data = stubDexBytes;
        kept.add(stub);
        for (int i = 0; i < blobs.size(); i++) {
            ApkRebuilder.EntryData blob = new ApkRebuilder.EntryData();
            blob.name = opts.blobPrefix + i + ".enc";
            blob.method = 8;
            blob.time = origDexTime;
            blob.data = blobs.get(i);
            kept.add(blob);
        }
        ApkRebuilder.EntryData config = new ApkRebuilder.EntryData();
        config.name = opts.configPath;
        config.method = 8;
        config.time = origDexTime;
        config.data = configBytes;
        kept.add(config);
        // v4.14: entry tambahan gaya stub (mis. lib/<abi>/libjiagu.so).
        for (java.util.Map.Entry<String, byte[]> e : opts.extraEntries.entrySet()) {
            for (int i = kept.size() - 1; i >= 0; i--) {
                if (kept.get(i).name.equals(e.getKey())) kept.remove(i);
            }
            ApkRebuilder.EntryData extra = new ApkRebuilder.EntryData();
            extra.name = e.getKey();
            extra.method = 0; // STORED seperti .so pada umumnya
            extra.time = origDexTime;
            extra.data = e.getValue();
            kept.add(extra);
        }

        ApkRebuilder.writeApk(outApk, kept, listener);

        Result r = new Result();
        r.dexCount = dexes.size();
        r.originalAppClass = edited.originalAppClass;
        r.hadAppName = edited.hadName;
        r.totalDexBytes = totalDexBytes;
        r.outSize = outApk.length();
        r.summary = dexes.size() + " dex (" + totalDexBytes + " byte) dienkripsi"
                + (edited.originalAppClass.length() > 0
                        ? ", Application asli: " + edited.originalAppClass
                        : ", tanpa Application sendiri");
        return r;
    }

    /** XOR 0x5A (pola yang sama seperti DexKey v2.4). */
    private static byte[] xor(byte[] in) {
        byte[] out = new byte[in.length];
        for (int i = 0; i < in.length; i++) out[i] = (byte) (in[i] ^ 0x5A);
        return out;
    }

    /** Dekripsi satu blob (IV + ciphertext) — dipakai uji host. */
    public static byte[] decryptBlob(byte[] blob, byte[] key) throws Exception {
        if (blob == null || blob.length < 32) {
            throw new IOException("Blob FakeDex terlalu kecil");
        }
        byte[] iv = new byte[16];
        System.arraycopy(blob, 0, iv, 0, 16);
        byte[] ct = new byte[blob.length - 16];
        System.arraycopy(blob, 16, ct, 0, ct.length);
        Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
        c.init(Cipher.DECRYPT_MODE,
                new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
        return c.doFinal(ct);
    }

    /** Parse config.txt -> map kunci=nilai (dipakai uji host). */
    public static Map<String, String> parseConfig(byte[] configBytes) throws IOException {
        Map<String, String> out = new HashMap<String, String>();
        String cfg = new String(configBytes, "UTF-8");
        int start = 0;
        while (start < cfg.length()) {
            int end = cfg.indexOf('\n', start);
            if (end < 0) end = cfg.length();
            String line = cfg.substring(start, end).trim();
            int eq = line.indexOf('=');
            if (eq > 0) out.put(line.substring(0, eq), line.substring(eq + 1));
            start = end + 1;
        }
        return out;
    }

    /** Kebalikan XOR 0x5A (dipakai uji host). */
    public static byte[] deobfuscateKey(byte[] obf) {
        return xor(obf);
    }

    /** Hex -> byte[] (dipakai uji host). */
    public static byte[] hexToBytes(String hex) throws IOException {
        if (hex == null || (hex.length() & 1) != 0) {
            throw new IOException("Hex tidak valid: " + hex);
        }
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            int hi = Character.digit(hex.charAt(i * 2), 16);
            int lo = Character.digit(hex.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) throw new IOException("Hex tidak valid: " + hex);
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }
}
