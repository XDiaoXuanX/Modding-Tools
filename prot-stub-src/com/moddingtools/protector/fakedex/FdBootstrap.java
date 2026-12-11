package com.moddingtools.protector.fakedex;

import android.content.Context;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Bootstrap fake dex Protector: baca assets/fakedex/config.txt
 * (kunci AES di-XOR 0x5A + nama Application asli + jumlah dex),
 * dekripsi setiap assets/fakedex/dexN.enc (format SAMA seperti
 * dex.enc v2.4: 16 byte pertama = IV, sisanya ciphertext
 * AES-256-CBC), tulis ke file privat, lalu suntikkan ke
 * PathClassLoader aplikasi via FdInjector.
 *
 * BATAS JUJUR (sama seperti bootstrap v2.4): dex terdekripsi TETAP
 * ditulis ke file privat (bukan murni in-memory) karena komponen
 * manifest hanya bisa dimuat sistem lewat PathClassLoader. Kunci AES
 * ada di config (di-obfuscate ringan XOR 0x5A) — ini hanya
 * menghambat dekompilasi kasual, bukan analis serius.
 *
 * Catatan desain: stub ini dikompilasi SEKALI saat build aplikasi
 * Modding Tools (build.sh langkah 4d) — tidak ada compiler di HP —
 * jadi data per-target (kunci + nama Application asli) TIDAK bisa
 * dibakar sebagai konstanta dex; data itu dibaca runtime dari
 * config.txt yang ditulis FakeDexBuilder per build target.
 */
final class FdBootstrap {
    private static final String TAG = "FdBootstrap";
    private static final String CONFIG_ASSET = "fakedex/config.txt";
    private static final String ENC_PREFIX = "fakedex/dex";
    private static final String DEX_DIR = "fakedex";

    private static String originalAppClass = "";

    static String getOriginalAppClass() {
        return originalAppClass;
    }

    static void init(Context ctx) {
        try {
            String cfg = readAllText(ctx.getAssets().open(CONFIG_ASSET));
            String keyHex = valueOf(cfg, "key");
            String app = valueOf(cfg, "app");
            String countS = valueOf(cfg, "count");
            if (keyHex == null || countS == null) {
                throw new IOException("config fakedex tidak valid (key/count hilang)");
            }
            int count = Integer.parseInt(countS.trim());
            if (count <= 0) throw new IOException("config fakedex: count <= 0");
            byte[] key = deobfuscate(hexToBytes(keyHex.trim()));
            if (key.length != 32) throw new IOException("config fakedex: kunci bukan 32 byte");
            originalAppClass = (app == null) ? "" : app.trim();

            File dir = ctx.getDir(DEX_DIR, Context.MODE_PRIVATE);
            // Inject dari dex terakhir supaya dex0 berakhir paling depan
            // di dexElements (urutan tidak memengaruhi resolusi class
            // karena isi tiap dex saling lepas, tapi rapi).
            for (int i = count - 1; i >= 0; i--) {
                byte[] blob = readAll(ctx.getAssets().open(ENC_PREFIX + i + ".enc"));
                if (blob.length < 32) {
                    throw new IOException("blob dex" + i + " terlalu kecil: " + blob.length);
                }
                byte[] iv = new byte[16];
                System.arraycopy(blob, 0, iv, 0, 16);
                byte[] ct = new byte[blob.length - 16];
                System.arraycopy(blob, 16, ct, 0, ct.length);

                Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
                c.init(Cipher.DECRYPT_MODE,
                        new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
                byte[] dex = c.doFinal(ct);
                if (dex.length < 4 || dex[0] != 'd' || dex[1] != 'e'
                        || dex[2] != 'x' || dex[3] != '\n') {
                    throw new IOException("dex" + i + " hasil dekripsi bukan dex valid (magic salah)");
                }

                File out = new File(dir, "dex" + i + ".dex");
                FileOutputStream fos = new FileOutputStream(out);
                try {
                    fos.write(dex);
                } finally {
                    fos.close();
                }
                FdInjector.inject(ctx, out);
                Log.i(TAG, "dex asli " + i + " dimuat (" + dex.length + " byte)");
            }
            Log.i(TAG, "semua dex asli dimuat (" + count + " dex)"
                    + (originalAppClass.length() > 0
                            ? ", Application asli: " + originalAppClass : ""));
        } catch (Throwable t) {
            Log.e(TAG, "GAGAL memuat dex asli target", t);
            throw new RuntimeException("FdBootstrap gagal memuat dex asli target", t);
        }
    }

    /** Ambil nilai "kunci=nilai" dari config (baris pertama yang cocok). */
    private static String valueOf(String cfg, String key) {
        String prefix = key + "=";
        int start = 0;
        while (start < cfg.length()) {
            int end = cfg.indexOf('\n', start);
            if (end < 0) end = cfg.length();
            String line = cfg.substring(start, end).trim();
            if (line.startsWith(prefix)) return line.substring(prefix.length());
            start = end + 1;
        }
        return null;
    }

    /** Kebalikan XOR 0x5A (pola yang sama seperti DexKey v2.4). */
    private static byte[] deobfuscate(byte[] obf) {
        byte[] out = new byte[obf.length];
        for (int i = 0; i < obf.length; i++) out[i] = (byte) (obf[i] ^ 0x5A);
        return out;
    }

    private static byte[] hexToBytes(String hex) throws IOException {
        if (hex == null || (hex.length() & 1) != 0) {
            throw new IOException("hex tidak valid: " + hex);
        }
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) {
            int hi = Character.digit(hex.charAt(i * 2), 16);
            int lo = Character.digit(hex.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) throw new IOException("hex tidak valid: " + hex);
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }

    private static String readAllText(InputStream in) throws IOException {
        return new String(readAll(in), "UTF-8");
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        try {
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        } finally {
            in.close();
        }
        return out.toByteArray();
    }

    private FdBootstrap() {}
}
