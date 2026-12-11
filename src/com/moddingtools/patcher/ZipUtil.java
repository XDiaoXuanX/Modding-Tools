package com.moddingtools.patcher;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Util ZIP + hash. Java murni, tanpa dependensi Android.
 * Dipakai untuk export ZIP dan helper umum.
 */
public final class ZipUtil {

    private ZipUtil() {}

    public static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
        return out.toByteArray();
    }

    public static byte[] readFile(File f) throws IOException {
        FileInputStream in = new FileInputStream(f);
        try { return readAll(in); } finally { in.close(); }
    }

    public static void writeFile(File f, byte[] data) throws IOException {
        File parent = f.getParentFile();
        if (parent != null) parent.mkdirs();
        FileOutputStream out = new FileOutputStream(f);
        try { out.write(data); } finally { out.close(); }
    }

    public static void copyStream(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
    }

    public static String sha256Hex(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return toHex(md.digest(data));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static String sha256Hex(File f) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            FileInputStream in = new FileInputStream(f);
            try {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) != -1) md.update(buf, 0, n);
            } finally { in.close(); }
            return toHex(md.digest());
        } catch (IOException e) {
            throw e;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static String toHex(byte[] data) {
        StringBuilder sb = new StringBuilder(data.length * 2);
        for (byte b : data) sb.append(String.format("%02x", b & 0xFF));
        return sb.toString();
    }

    public static byte[] fromHex(String hex) {
        String s = hex.replaceAll("[^0-9a-fA-F]", "");
        if (s.length() == 0) return new byte[0];
        if ((s.length() & 1) != 0) throw new IllegalArgumentException("Panjang HEX harus genap: " + hex);
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }

    /** Buat ZIP sederhana (DEFLATED) dari pasangan nama -> file. */
    public static void createZip(File outZip, String[] entryNames, File[] files) throws IOException {
        File parent = outZip.getParentFile();
        if (parent != null) parent.mkdirs();
        ZipOutputStream zos = new ZipOutputStream(new FileOutputStream(outZip));
        try {
            for (int i = 0; i < entryNames.length; i++) {
                zos.putNextEntry(new ZipEntry(entryNames[i]));
                FileInputStream in = new FileInputStream(files[i]);
                try { copyStream(in, zos); } finally { in.close(); }
                zos.closeEntry();
            }
        } finally { zos.close(); }
    }
}
