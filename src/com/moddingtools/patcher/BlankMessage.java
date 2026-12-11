package com.moddingtools.patcher;

/**
 * Logika murni Blank Message v3.9 — Java murni, bisa diuji di host
 * (tanpa HP, tanpa Activity). Dipakai MainActivity untuk layar
 * "Blank Message" (foto referensi 1000719878_3_yjtx.jpg).
 *
 * Kartu 1 — pesan kosong: user memasukkan panjang 1..1000, aplikasi
 * membuat teks tak terlihat sepanjang itu dari karakter U+2800
 * (BRAILLE PATTERN BLANK — tidak terlihat di WhatsApp/chat, tapi
 * dihitung sebagai karakter) lalu dibagikan lewat share intent atau
 * disalin ke clipboard.
 *
 * Kartu 2 — Text Multiplier: pesan diulang sebanyak count (1..1000),
 * tiap ulangan dipisah baris baru, lalu dibagikan/disalin sama.
 *
 * Batas 1000 di kedua kartu supaya teks hasil tidak membekukan
 * aplikasi (1000 x pesan panjang masih wajar untuk share intent).
 */
public final class BlankMessage {

    /** Karakter blank tak terlihat yang dipakai untuk pesan kosong. */
    public static final char BLANK_CHAR = '\u2800';

    /** Panjang pesan kosong yang diizinkan: 1..1000 (sesuai foto). */
    public static final int MIN_LENGTH = 1;
    public static final int MAX_LENGTH = 1000;

    /** Jumlah pengulangan Text Multiplier yang diizinkan: 1..1000. */
    public static final int MIN_COUNT = 1;
    public static final int MAX_COUNT = 1000;

    private BlankMessage() {}

    /** Panjang valid bila 1..1000. */
    public static boolean isValidLength(int n) {
        return n >= MIN_LENGTH && n <= MAX_LENGTH;
    }

    /** Jumlah pengulangan valid bila 1..1000. */
    public static boolean isValidCount(int n) {
        return n >= MIN_COUNT && n <= MAX_COUNT;
    }

    /**
     * Parse teks input panjang jadi Integer, atau null bila tidak valid:
     * kosong, bukan angka (termasuk desimal), atau di luar 1..1000.
     * Spasi di ujung diabaikan. Angka yang overflow int juga null.
     */
    public static Integer parseLength(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.length() == 0) return null;
        try {
            int n = Integer.parseInt(t);
            return isValidLength(n) ? Integer.valueOf(n) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Parse teks input jumlah pengulangan — aturan sama seperti parseLength. */
    public static Integer parseCount(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (t.length() == 0) return null;
        try {
            int n = Integer.parseInt(t);
            return isValidCount(n) ? Integer.valueOf(n) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Buat teks kosong tak terlihat sepanjang {@code length} dari
     * U+2800. Lempar IllegalArgumentException bila panjang tidak valid.
     */
    public static String makeBlank(int length) {
        if (!isValidLength(length)) {
            throw new IllegalArgumentException(
                    "blank length must be " + MIN_LENGTH + ".." + MAX_LENGTH);
        }
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) sb.append(BLANK_CHAR);
        return sb.toString();
    }

    /**
     * Ulangi {@code message} sebanyak {@code count} kali, tiap ulangan
     * dipisah baris baru. Return null bila pesan kosong (hanya spasi
     * juga dianggap kosong) atau count tidak valid.
     */
    public static String multiply(String message, int count) {
        if (message == null || message.trim().length() == 0) return null;
        if (!isValidCount(count)) return null;
        StringBuilder sb = new StringBuilder(message.length() * count + count);
        for (int i = 0; i < count; i++) {
            if (i > 0) sb.append('\n');
            sb.append(message);
        }
        return sb.toString();
    }

    /** Tombol Send kartu 1 aktif hanya bila panjang input valid 1..1000. */
    public static boolean canSendBlank(String lengthText) {
        return parseLength(lengthText) != null;
    }

    /**
     * Tombol Send kartu 2 aktif hanya bila pesan terisi (bukan kosong /
     * hanya spasi) DAN jumlah input valid 1..1000.
     */
    public static boolean canSendMultiplier(String message, String countText) {
        return message != null && message.trim().length() > 0
                && parseCount(countText) != null;
    }
}
