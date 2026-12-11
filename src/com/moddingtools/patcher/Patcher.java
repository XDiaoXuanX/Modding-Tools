package com.moddingtools.patcher;

/**
 * Generator patch ARM64 (AArch64, little-endian) untuk getter int.
 *
 * Pola patch getter: ganti isi awal method dengan
 *   MOV W0, #nilai ; RET
 * sehingga getter selalu mengembalikan nilai yang diminta, tanpa
 * membaca field / save data sama sekali.
 *
 * Encoding (terverifikasi vs keystone/capstone di host):
 *   MOVZ Wd, #imm16, LSL #0  = 0x52800000 | (imm16 << 5) | Rd
 *   MOVK Wd, #imm16, LSL #16 = 0x72800000 | (1 << 21) | (imm16 << 5) | Rd
 *   RET                      = 0xD65F03C0
 * Nilai 0..65535  -> MOVZ + RET (8 byte).
 * Nilai 32-bit    -> MOVZ low16 + MOVK high16 + RET (12 byte).
 * Nilai di sini diperlakukan unsigned 32-bit (mask 0xFFFFFFFF).
 *
 * CATATAN: patch ini hanya benar bila offset yang dituju adalah AWAL
 * method getter int ARM64 (4-byte aligned, di segmen executable).
 * Patch TIDAK mengubah field di save data / server.
 */
public final class Patcher {

    public static final int RET = 0xD65F03C0;

    private Patcher() {}

    private static int movzW(int imm16, int hw) {
        return 0x52800000 | (hw << 21) | ((imm16 & 0xFFFF) << 5) | 0;
    }

    private static int movkW(int imm16, int hw) {
        return 0x72800000 | (hw << 21) | ((imm16 & 0xFFFF) << 5) | 0;
    }

    private static byte[] wordsToBytes(int... words) {
        byte[] out = new byte[words.length * 4];
        for (int i = 0; i < words.length; i++) {
            out[i * 4] = (byte) (words[i] & 0xFF);
            out[i * 4 + 1] = (byte) ((words[i] >> 8) & 0xFF);
            out[i * 4 + 2] = (byte) ((words[i] >> 16) & 0xFF);
            out[i * 4 + 3] = (byte) ((words[i] >> 24) & 0xFF);
        }
        return out;
    }

    /** Patch getter int: MOV W0,#value ; RET. value diperlakukan unsigned 32-bit. */
    public static byte[] generateGetterPatch(long value) {
        long v = value & 0xFFFFFFFFL;
        int lo = (int) (v & 0xFFFF);
        int hi = (int) ((v >> 16) & 0xFFFF);
        if (hi == 0) {
            return wordsToBytes(movzW(lo, 0), RET);
        }
        return wordsToBytes(movzW(lo, 0), movkW(hi, 1), RET);
    }

    /** Patch "return 0": MOV W0,#0 ; RET */
    public static byte[] generateReturn0() {
        return wordsToBytes(movzW(0, 0), RET);
    }

    /** Patch "return 1": MOV W0,#1 ; RET */
    public static byte[] generateReturn1() {
        return wordsToBytes(movzW(1, 0), RET);
    }

    /** Hasil applyPatch: byte asli di offset (untuk log / undo manual). */
    public static class ApplyResult {
        public byte[] originalBytes;
        public long fileOffset;
        public int patchLength;
    }

    /**
     * Tulis patch ke dalam salinan byte libil2cpp.so.
     * Validasi: offset >= 0, offset+patch <= panjang file, offset kelipatan 4
     * (instruksi ARM64 4 byte). Melempar IllegalArgumentException bila tidak valid.
     */
    public static ApplyResult applyPatch(byte[] soData, long fileOffset, byte[] patch) {
        if (soData == null) throw new IllegalArgumentException("Data .so kosong");
        if (patch == null || patch.length == 0) throw new IllegalArgumentException("Patch kosong");
        if (fileOffset < 0) throw new IllegalArgumentException("Offset negatif: " + fileOffset);
        if ((fileOffset & 3) != 0) {
            throw new IllegalArgumentException(
                    "Offset harus kelipatan 4 (instruksi ARM64): 0x" + Long.toHexString(fileOffset));
        }
        if (fileOffset + patch.length > soData.length) {
            throw new IllegalArgumentException("Patch melewati akhir file .so");
        }
        ApplyResult r = new ApplyResult();
        r.fileOffset = fileOffset;
        r.patchLength = patch.length;
        r.originalBytes = new byte[patch.length];
        System.arraycopy(soData, (int) fileOffset, r.originalBytes, 0, patch.length);
        System.arraycopy(patch, 0, soData, (int) fileOffset, patch.length);
        return r;
    }

    /** Parse offset yang diketik user: "0x1A2B3C", "1A2B3C", atau "0X...". Selalu HEX. */
    public static long parseOffsetHex(String text) {
        if (text == null) throw new IllegalArgumentException("Offset kosong");
        String s = text.trim().replaceAll("\\s+", "");
        if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
        if (s.length() == 0) throw new IllegalArgumentException("Offset kosong");
        if (!s.matches("[0-9a-fA-F]+")) throw new IllegalArgumentException("Offset bukan HEX: " + text);
        return Long.parseLong(s, 16);
    }
}
