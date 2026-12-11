package com.moddingtools.protector.obfuscator;

import java.nio.charset.StandardCharsets;

/**
 * Dekripsi string runtime untuk Protector mode Obfuscator (bagian 4, v3.1).
 *
 * Class ini dikompilasi SEKALI saat build aplikasi (build.sh langkah 4f,
 * javac + d8) dan disimpan sebagai asset obf-stub.dex. StringObfuscator
 * (di HP, saat Build) memuat class ini, MENGGANTI placeholder KEY di
 * bawah dengan kunci XOR acak per-build, lalu menyuntikkannya ke tiap
 * .dex target yang string-nya dienkripsi, dan mengganti tiap instruksi
 * const-string yang layak dengan:
 *   const-string vX, "<hex>"
 *   invoke-static {vX}, StrDec.d(String)String
 *   move-result-object vX
 * sehingga nilai string ASLI kembali tersedia saat runtime, persis
 * sebelum dipakai kode target.
 *
 * Enkripsi (host, StringObfuscator.encrypt): byte UTF-8 string asli
 * di-XOR dengan 4 byte kunci (little-endian, berulang), lalu di-hex.
 * Dekripsi di sini adalah kebalikannya. Hex dipakai supaya string
 * hasil SELALU aman di string pool dex (hanya [0-9a-f], tidak ada
 * karakter yang bisa merusak encoding MUTF-8).
 *
 * BATAS JUJUR: ini obfuscation ringan — kunci ada di dalam APK hasil
 * (field KEY di bawah), jadi analis serius bisa mendekripsi string.
 * Tujuannya menghambat pembacaan string kasual (mis. URL, nama class,
 * pesan) dari dex, BUKAN enkripsi yang tak bisa dipecahkan.
 */
public final class StrDec {

    /**
     * Placeholder — DIGANTI saat Build oleh StringObfuscator dengan
     * kunci XOR acak per-build (int bukan 0). Field ini SENGAJA bukan
     * final supaya javac/d8 TIDAK meng-inline nilainya ke method d()
     * (field dibaca lewat sget saat runtime). Bila placeholder ini
     * masih ada di APK hasil, berarti injeksi gagal dan build HARUS
     * dibatalkan (StringObfuscator menegaskan penggantian terjadi;
     * jangan ubah nilai ini manual). Nilai awal 0x4F424653 = "OBFS".
     */
    public static int KEY = 0x4F424653;

    /** Dekripsi string hasil StringObfuscator.encrypt (hex -> string asli). */
    public static String d(String hex) {
        if (hex == null) return null;
        byte[] data = fromHex(hex);
        byte[] key = keyBytes();
        for (int i = 0; i < data.length; i++) {
            data[i] ^= key[i & 3];
        }
        return new String(data, StandardCharsets.UTF_8);
    }

    /** 4 byte kunci (little-endian, urutan sama seperti encrypt). */
    static byte[] keyBytes() {
        int k = KEY;
        return new byte[]{(byte) k, (byte) (k >> 8), (byte) (k >> 16), (byte) (k >> 24)};
    }

    /** Hex (huruf kecil/besar) -> byte. Karakter bukan hex dianggap 0. */
    static byte[] fromHex(String hex) {
        int n = hex.length() / 2;
        byte[] out = new byte[n];
        for (int i = 0; i < n; i++) {
            out[i] = (byte) ((hexVal(hex.charAt(i * 2)) << 4)
                    | hexVal(hex.charAt(i * 2 + 1)));
        }
        return out;
    }

    static int hexVal(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        if (c >= 'a' && c <= 'f') return c - 'a' + 10;
        if (c >= 'A' && c <= 'F') return c - 'A' + 10;
        return 0;
    }

    private StrDec() {}
}
