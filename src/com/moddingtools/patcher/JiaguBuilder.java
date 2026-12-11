package com.moddingtools.patcher;

import java.io.File;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Builder Protector "Mode Protect Jiagu" (v4.14) — proteksi APK
 * meniru POLA Jiagu (packer 360): dex asli dienkripsi AES-256-CBC
 * dan diganti stub dex pemuat dengan Application stub
 * {@code com.stub.StubApp} (persis nama yang dikenali deteksi
 * Pembuka Jiagu di Tool Lain v4.12), payload di
 * {@code assets/jiagu/dexN.enc} + {@code assets/jiagu/config.txt},
 * plus {@code lib/<abi>/libjiagu.so} bergaya pemuat native Jiagu
 * untuk tiap ABI yang ada di APK target.
 *
 * BATAS JUJUR: ini implementasi SENDIRI meniru pola Jiagu, BUKAN
 * Jiagu asli (protektor komersial 360) — hasil proteksinya setara
 * FakeDex (fondasi yang sama: FakeDexBuilder). libjiagu.so di sini
 * hanya PENANDA bergaya pemuat native (header ELF minimal per ABI);
 * dekripsi + pemuatan dex asli dilakukan stub Java
 * (prot-jiagu-src/com/stub/StubApp), yang mencoba
 * System.loadLibrary("jiagu") secara best-effort. Kunci AES ada di
 * config (di-XOR 0x5A) — menghambat dekompilasi kasual, bukan
 * analis serius; dex terdekripsi ditulis ke file privat saat
 * runtime (sama seperti FakeDex v2.9).
 */
public final class JiaguBuilder {

    /** Application stub Jiagu (harus sama dengan prot-jiagu-src). */
    public static final String STUB_APPLICATION = "com.stub.StubApp";
    public static final String CONFIG_PATH = "assets/jiagu/config.txt";
    public static final String BLOB_PREFIX = "assets/jiagu/dex"; // + N + ".enc"
    public static final String NATIVE_LIB = "libjiagu.so";

    private JiaguBuilder() {}

    public static FakeDexBuilder.Result build(File sourceApk,
            List<FakeDexBuilder.DexInput> dexes, byte[] stubDexBytes,
            File outApk, ApkRebuilder.ProgressListener listener) throws Exception {
        FakeDexBuilder.Options opts = new FakeDexBuilder.Options();
        opts.label = "Jiagu";
        opts.stubApplication = STUB_APPLICATION;
        opts.configPath = CONFIG_PATH;
        opts.blobPrefix = BLOB_PREFIX;
        Set<String> abis = detectAbis(sourceApk);
        for (String abi : abis) {
            opts.extraEntries.put("lib/" + abi + "/" + NATIVE_LIB,
                    markerElf(abi));
        }
        FakeDexBuilder.Result r = FakeDexBuilder.build(
                sourceApk, dexes, stubDexBytes, outApk, listener, opts);
        r.summary = r.summary + ", stub " + STUB_APPLICATION
                + " + " + NATIVE_LIB + " (" + abis.size() + " ABI: "
                + join(abis) + ")";
        return r;
    }

    /** ABI dari entry lib/<abi>/*.so target; default arm64-v8a. */
    static Set<String> detectAbis(File sourceApk) throws Exception {
        Set<String> abis = new LinkedHashSet<String>();
        List<ApkRebuilder.EntryData> entries =
                ApkRebuilder.readAllEntries(sourceApk);
        for (int i = 0; i < entries.size(); i++) {
            String n = entries.get(i).name;
            if (n.startsWith("lib/") && n.endsWith(".so")) {
                String rest = n.substring(4);
                int slash = rest.indexOf('/');
                if (slash > 0) abis.add(rest.substring(0, slash));
            }
        }
        if (abis.isEmpty()) abis.add("arm64-v8a");
        return abis;
    }

    /**
     * Header ELF shared-object minimal per ABI (penanda bergaya
     * pemuat native — BUKAN kode native sungguhan; lihat batas
     * jujur di atas). e_machine: arm64=183, arm=40, x86=3, x86_64=62.
     */
    static byte[] markerElf(String abi) {
        boolean is64 = abi.contains("64");
        int machine = "arm64-v8a".equals(abi) ? 183
                : "armeabi-v7a".equals(abi) || "armeabi".equals(abi) ? 40
                : "x86_64".equals(abi) ? 62 : 3;
        byte[] elf = new byte[is64 ? 64 : 52];
        elf[0] = 0x7F; elf[1] = 'E'; elf[2] = 'L'; elf[3] = 'F';
        elf[4] = (byte) (is64 ? 2 : 1); // ELFCLASS64 / 32
        elf[5] = 1;                     // little-endian
        elf[6] = 1;                     // EV_CURRENT
        elf[16] = 3;                    // ET_DYN (shared object)
        elf[18] = (byte) (machine & 0xFF);
        elf[19] = (byte) ((machine >> 8) & 0xFF);
        elf[20] = 1;                    // e_version
        return elf;
    }

    private static String join(Set<String> abis) {
        StringBuilder sb = new StringBuilder();
        for (String a : abis) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(a);
        }
        return sb.toString();
    }
}
