package com.moddingtools.patcher;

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
 * Bootstrap fake dex: baca assets/dex.enc (dex asli hasil R8, terenkripsi
 * AES-256-CBC, 16 byte pertama = IV), dekripsi di memori, tulis ke file
 * privat, lalu suntikkan ke PathClassLoader aplikasi via DexInjector.
 *
 * BATAS JUJUR: dex terdekripsi TETAP ditulis ke file privat (bukan murni
 * in-memory) karena komponen manifest (MainActivity, receiver, provider)
 * hanya bisa dimuat sistem lewat PathClassLoader — InMemoryDexClassLoader
 * (API 26+) membuat classloader terpisah yang tidak dipakai sistem untuk
 * menginstansiasi komponen. File itu ada di penyimpanan privat aplikasi
 * (tidak bisa dibaca aplikasi lain tanpa root). Kunci AES ada di DexKey
 * (di-obfuscate ringan) — ini hanya menghambat dekompilasi kasual, bukan
 * analis serius.
 */
final class DexBootstrap {
    private static final String TAG = "DexBootstrap";
    private static final String ENC_ASSET = "dex.enc";
    private static final String DEX_DIR = "dex";
    private static final String DEX_NAME = "real.dex";

    static void init(Context ctx) {
        try {
            byte[] blob = readAll(ctx.getAssets().open(ENC_ASSET));
            if (blob.length < 32) throw new IOException("dex.enc terlalu kecil: " + blob.length);
            byte[] iv = new byte[16];
            System.arraycopy(blob, 0, iv, 0, 16);
            byte[] ct = new byte[blob.length - 16];
            System.arraycopy(blob, 16, ct, 0, ct.length);

            Cipher c = Cipher.getInstance("AES/CBC/PKCS5Padding");
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(DexKey.getKey(), "AES"), new IvParameterSpec(iv));
            byte[] dex = c.doFinal(ct);
            if (dex.length < 4 || dex[0] != 'd' || dex[1] != 'e' || dex[2] != 'x' || dex[3] != '\n') {
                throw new IOException("dex hasil dekripsi bukan dex valid (magic salah)");
            }

            File dir = ctx.getDir(DEX_DIR, Context.MODE_PRIVATE);
            File out = new File(dir, DEX_NAME);
            FileOutputStream fos = new FileOutputStream(out);
            try { fos.write(dex); } finally { fos.close(); }

            DexInjector.inject(ctx, out);
            // Bukti injeksi bekerja: class asli harus bisa dimuat classloader aplikasi.
            Class.forName("com.moddingtools.patcher.MainActivity");
            Log.i(TAG, "dex asli dimuat (" + dex.length + " byte)");
        } catch (Throwable t) {
            Log.e(TAG, "GAGAL memuat dex asli", t);
            throw new RuntimeException("DexBootstrap gagal memuat dex asli", t);
        }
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

    private DexBootstrap() {}
}
