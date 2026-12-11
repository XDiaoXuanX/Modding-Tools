package com.moddingtools.patcher;

/**
 * UMPAN (decoy) — penanda tangan palsu di fake dex. BUKAN signer asli.
 * Method ini hanya menghitung checksum sederhana, tidak menandatangani
 * APK apa pun.
 */
public class FakeSignatureHelper {
    public static int checksum(byte[] data) {
        int sum = 0;
        if (data == null) return 0;
        for (int i = 0; i < data.length; i++) sum += (data[i] & 0xFF);
        return sum;
    }

    public static String schemeName(int scheme) {
        switch (scheme) {
            case 1: return "V1-contoh";
            case 2: return "V2-contoh";
            default: return "tidak-dikenal";
        }
    }
}
