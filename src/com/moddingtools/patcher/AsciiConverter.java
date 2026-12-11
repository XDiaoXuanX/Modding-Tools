package com.moddingtools.patcher;

import java.io.UnsupportedEncodingException;

/**
 * v4.21: logika murni ASCII Converter — konversi dua arah antara
 * TEXT / ASCII / BIN / OCT / HEX / BASE64. TANPA dependensi Android
 * supaya bisa diuji di host (AsciiConverterTest).
 *
 * Semantik: semua kode dihitung per BYTE UTF-8 teks. Untuk teks
 * ASCII murni itu sama persis dengan kode karakternya ("Hi" ->
 * ASCII "72 105", BIN "01001000 01101001", OCT "110 151",
 * HEX "48 69", BASE64 "SGk="). Untuk teks non-ASCII (mis. "é")
 * byte UTF-8-nya yang dikodekan (195 169) sehingga keenam kolom
 * selalu konsisten dan round-trip. Byte hasil decode yang bukan
 * UTF-8 valid tampil sebagai U+FFFD di kolom TEXT (batas jujur).
 *
 * Format kode: token dipisah spasi (koma juga diterima sebagai
 * pemisah). BIN token 1-8 digit 0/1, OCT 1-3 digit 0-7, HEX 1-2
 * digit heksa, ASCII desimal; semua nilai wajib 0-255. BASE64
 * standar dengan padding "=" (spasi diabaikan saat decode).
 * Masukan kosong/spasi saja = valid, semua kolom kosong.
 * Masukan tidak valid -> convertAll mengembalikan null (UI
 * melewatkan konversi + toast, kolom lain TIDAK diubah).
 */
public final class AsciiConverter {

    public static final int FIELD_TEXT = 0;
    public static final int FIELD_ASCII = 1;
    public static final int FIELD_BIN = 2;
    public static final int FIELD_OCT = 3;
    public static final int FIELD_HEX = 4;
    public static final int FIELD_BASE64 = 5;
    public static final int FIELD_COUNT = 6;

    /** Label baris (nama teknis, sama di semua bahasa). */
    public static final String[] LABELS = {
            "TEXT", "ASCII", "BIN", "OCT", "HEX", "BASE64"};

    /** Hint kolom (nama teknis dari foto referensi). */
    public static final String[] HINTS = {
            "TEXT", "ASCII CODE", "BINARY CODE",
            "OCTAL CODE", "HEXADECIMAL CODE", "BASE64 CODE"};

    private AsciiConverter() {
    }

    /**
     * Konversi isi satu kolom menjadi keenam kolom.
     * @return array 6 nilai (kolom sumber = masukan apa adanya),
     *         atau null bila masukan tidak valid untuk kolom itu.
     */
    public static String[] convertAll(int field, String input) {
        if (input == null) input = "";
        byte[] bytes;
        if (field == FIELD_TEXT) {
            bytes = utf8Bytes(input);
        } else if (input.trim().length() == 0) {
            bytes = new byte[0];
        } else if (field == FIELD_BASE64) {
            bytes = base64Decode(input);
            if (bytes == null) return null;
        } else {
            bytes = parseCodes(field, input);
            if (bytes == null) return null;
        }
        String[] out = new String[FIELD_COUNT];
        out[FIELD_TEXT] = utf8String(bytes);
        out[FIELD_ASCII] = formatCodes(bytes, 10, 0);
        out[FIELD_BIN] = formatCodes(bytes, 2, 8);
        out[FIELD_OCT] = formatCodes(bytes, 8, 0);
        out[FIELD_HEX] = formatCodes(bytes, 16, 2);
        out[FIELD_BASE64] = base64Encode(bytes);
        out[field] = input; // kolom sumber tidak ditulis ulang
        return out;
    }

    /** true bila masukan valid untuk kolom itu (kosong = valid). */
    public static boolean isValid(int field, String input) {
        return convertAll(field, input) != null;
    }

    // ---------- byte <-> teks UTF-8 ----------

    static byte[] utf8Bytes(String s) {
        try {
            return s.getBytes("UTF-8");
        } catch (UnsupportedEncodingException e) {
            return new byte[0]; // tidak mungkin: UTF-8 wajib ada
        }
    }

    static String utf8String(byte[] b) {
        try {
            return new String(b, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            return "";
        }
    }

    // ---------- kode angka (ASCII/BIN/OCT/HEX) ----------

    static String formatCodes(byte[] bytes, int radix, int padWidth) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < bytes.length; i++) {
            if (i > 0) sb.append(' ');
            String tok = Integer.toString(bytes[i] & 0xFF, radix);
            if (radix == 16) tok = tok.toUpperCase();
            for (int p = tok.length(); p < padWidth; p++) sb.append('0');
            sb.append(tok);
        }
        return sb.toString();
    }

    /** Parse token kode; null bila ada token tidak valid / > 255. */
    static byte[] parseCodes(int field, String input) {
        int radix = field == FIELD_BIN ? 2
                : field == FIELD_OCT ? 8
                : field == FIELD_HEX ? 16 : 10;
        int maxLen = field == FIELD_BIN ? 8
                : field == FIELD_OCT ? 3
                : field == FIELD_HEX ? 2 : 3;
        String[] tokens = input.trim().split("[\\s,]+");
        byte[] out = new byte[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            String tok = tokens[i];
            if (tok.length() == 0 || tok.length() > maxLen) return null;
            int v;
            try {
                v = Integer.parseInt(tok, radix);
            } catch (NumberFormatException e) {
                return null;
            }
            if (v < 0 || v > 255) return null;
            out[i] = (byte) v;
        }
        return out;
    }

    // ---------- Base64 (murni, tanpa android.util.Base64) ----------

    private static final char[] B64 =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
                    .toCharArray();

    static String base64Encode(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < b.length; i += 3) {
            int n = Math.min(3, b.length - i);
            int v = (b[i] & 0xFF) << 16;
            if (n > 1) v |= (b[i + 1] & 0xFF) << 8;
            if (n > 2) v |= b[i + 2] & 0xFF;
            sb.append(B64[(v >> 18) & 63]);
            sb.append(B64[(v >> 12) & 63]);
            sb.append(n > 1 ? B64[(v >> 6) & 63] : '=');
            sb.append(n > 2 ? B64[v & 63] : '=');
        }
        return sb.toString();
    }

    /** Decode Base64; spasi diabaikan. null bila tidak valid. */
    static byte[] base64Decode(String input) {
        String s = input.replaceAll("\\s+", "");
        if (s.length() == 0) return new byte[0];
        if (s.length() % 4 != 0) return null;
        int pad = 0;
        if (s.endsWith("==")) pad = 2;
        else if (s.endsWith("=")) pad = 1;
        byte[] out = new byte[s.length() / 4 * 3 - pad];
        int oi = 0;
        for (int i = 0; i < s.length(); i += 4) {
            int v = 0;
            for (int j = 0; j < 4; j++) {
                char c = s.charAt(i + j);
                int d;
                if (c == '=') {
                    // "=" hanya boleh di posisi padding grup terakhir.
                    if (i + 4 != s.length() || j < 4 - pad) return null;
                    d = 0;
                } else {
                    d = b64Value(c);
                    if (d < 0) return null;
                }
                v = (v << 6) | d;
            }
            if (oi < out.length) out[oi++] = (byte) (v >> 16);
            if (oi < out.length) out[oi++] = (byte) (v >> 8);
            if (oi < out.length) out[oi++] = (byte) v;
        }
        return out;
    }

    private static int b64Value(char c) {
        if (c >= 'A' && c <= 'Z') return c - 'A';
        if (c >= 'a' && c <= 'z') return c - 'a' + 26;
        if (c >= '0' && c <= '9') return c - '0' + 52;
        if (c == '+') return 62;
        if (c == '/') return 63;
        return -1;
    }
}
