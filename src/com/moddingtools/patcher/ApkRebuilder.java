package com.moddingtools.patcher;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Rebuild APK: baca semua entry ZIP asli, ganti hanya libil2cpp.so yang
 * sudah dipatch, buang signature lama (META-INF/*), tulis ulang ZIP
 * dengan zipalign untuk entry STORED (data offset kelipatan 4).
 *
 * Penulis ZIP manual (bukan ZipOutputStream) supaya alignment bisa
 * dikontrol lewat extra field. Semua field ZIP ditulis LITTLE-ENDIAN
 * (DataOutputStream Java itu big-endian — TIDAK dipakai di sini).
 * Kompresi ulang DEFLATED memakai Deflater raw (nowrap) level default —
 * isi yang di-decompress byte-identik dengan aslinya, kecuali .so yang dipatch.
 */
public final class ApkRebuilder {

    /**
     * v1.5: callback progres — done/total (entry untuk rebuild, byte untuk
     * salinan file bila dipakai pemanggil). Dipanggil dari thread kerja;
     * pemanggil (MainActivity) harus meneruskan ke UI thread.
     */
    public interface ProgressListener {
        void onProgress(long done, long total);
    }

    public static class EntryData {
        public String name;
        public int method; // 0 = STORED, 8 = DEFLATED
        public long time;  // millis, -1 bila tidak ada
        public byte[] data; // data yang SUDAH di-decompress
    }

    private ApkRebuilder() {}

    // ---- little-endian writers ----
    private static void w16(OutputStream o, int v) throws IOException {
        o.write(v & 0xFF);
        o.write((v >> 8) & 0xFF);
    }

    private static void w32(OutputStream o, long v) throws IOException {
        o.write((int) (v & 0xFF));
        o.write((int) ((v >> 8) & 0xFF));
        o.write((int) ((v >> 16) & 0xFF));
        o.write((int) ((v >> 24) & 0xFF));
    }

    public static List<String> listEntries(File apk) throws IOException {
        List<String> out = new ArrayList<String>();
        ZipFile zf = new ZipFile(apk);
        try {
            Enumeration<? extends ZipEntry> e = zf.entries();
            while (e.hasMoreElements()) out.add(e.nextElement().getName());
        } finally { zf.close(); }
        return out;
    }

    public static List<EntryData> readAllEntries(File apk) throws IOException {
        return readAllEntries(apk, null);
    }

    /** Seperti readAllEntries, tapi melaporkan progres per entry (boleh null). */
    public static List<EntryData> readAllEntries(File apk, ProgressListener listener) throws IOException {
        List<EntryData> out = new ArrayList<EntryData>();
        ZipFile zf = new ZipFile(apk);
        try {
            List<ZipEntry> all = new ArrayList<ZipEntry>();
            Enumeration<? extends ZipEntry> e0 = zf.entries();
            while (e0.hasMoreElements()) all.add((ZipEntry) e0.nextElement());
            int total = all.size();
            int done = 0;
            for (ZipEntry ze : all) {
                if (ze.isDirectory()) { done++; continue; }
                EntryData ed = new EntryData();
                ed.name = ze.getName();
                ed.method = ze.getMethod();
                ed.time = ze.getTime();
                InputStream in = zf.getInputStream(ze);
                try { ed.data = ZipUtil.readAll(in); } finally { in.close(); }
                out.add(ed);
                done++;
                if (listener != null) listener.onProgress(done, total);
            }
        } finally { zf.close(); }
        return out;
    }

    /** Ekstrak satu entry ke file. Return false bila entry tidak ada. */
    public static boolean extractEntry(File apk, String entryName, File out) throws IOException {
        ZipFile zf = new ZipFile(apk);
        try {
            ZipEntry ze = zf.getEntry(entryName);
            if (ze == null) return false;
            InputStream in = zf.getInputStream(ze);
            try {
                File parent = out.getParentFile();
                if (parent != null) parent.mkdirs();
                FileOutputStream fos = new FileOutputStream(out);
                try { ZipUtil.copyStream(in, fos); } finally { fos.close(); }
            } finally { in.close(); }
            return true;
        } finally { zf.close(); }
    }

    /**
     * Rebuild: salin semua entry asli, ganti entry .so dengan byte patch,
     * buang META-INF/* (signature lama — akan diganti signer baru).
     * Listener progres (boleh null): total = 2 x jumlah entry — separuh
     * pertama = membaca APK asli, separuh kedua = menulis unsigned.apk.
     */
    public static void rebuildApk(File originalApk, byte[] patchedSo, String soEntryName, File outApk)
            throws IOException {
        rebuildApk(originalApk, patchedSo, soEntryName, outApk, null);
    }

    public static void rebuildApk(File originalApk, byte[] patchedSo, String soEntryName, File outApk,
                                  ProgressListener listener) throws IOException {
        final int entryCount = listEntries(originalApk).size();
        final long total = Math.max(1, 2L * entryCount);
        ProgressListener readListener = (listener == null) ? null : new ProgressListener() {
            @Override public void onProgress(long done, long t) { listener.onProgress(done, total); }
        };
        ProgressListener writeListener = (listener == null) ? null : new ProgressListener() {
            @Override public void onProgress(long done, long t) {
                listener.onProgress(entryCount + done, total);
            }
        };
        List<EntryData> entries = readAllEntries(originalApk, readListener);
        boolean replaced = false;
        List<EntryData> kept = new ArrayList<EntryData>();
        for (EntryData ed : entries) {
            if (ed.name.startsWith("META-INF/")) continue; // signature lama dibuang
            if (ed.name.equals(soEntryName)) {
                EntryData repl = new EntryData();
                repl.name = ed.name;
                repl.method = ed.method;
                repl.time = ed.time;
                repl.data = patchedSo;
                kept.add(repl);
                replaced = true;
            } else {
                kept.add(ed);
            }
        }
        if (!replaced) throw new IOException("Entry " + soEntryName + " tidak ditemukan di APK asli");
        writeApk(outApk, kept, writeListener);
        if (listener != null) listener.onProgress(total, total);
    }

    /** Tulis daftar entry sebagai ZIP dengan alignment 4 byte untuk STORED. */
    public static void writeApk(File outApk, List<EntryData> entries) throws IOException {
        writeApk(outApk, entries, null);
    }

    /** Seperti writeApk, tapi melaporkan progres per entry (boleh null). */
    public static void writeApk(File outApk, List<EntryData> entries, ProgressListener listener) throws IOException {
        File parent = outApk.getParentFile();
        if (parent != null) parent.mkdirs();
        ByteArrayOutputStream cdBuf = new ByteArrayOutputStream();
        FileOutputStream fos = new FileOutputStream(outApk);
        long pos = 0;
        int totalEntries = entries.size();
        int doneEntries = 0;
        try {
            for (EntryData ed : entries) {
                byte[] nameBytes = ed.name.getBytes("UTF-8");
                byte[] comp;
                if (ed.method == 0) {
                    comp = ed.data; // STORED
                } else {
                    comp = deflateRaw(ed.data);
                }
                CRC32 crc32 = new CRC32();
                crc32.update(ed.data);
                long crc = crc32.getValue();

                // Alignment: data offset kelipatan 4 untuk STORED.
                byte[] extra = new byte[0];
                if (ed.method == 0) {
                    long base = pos + 30 + nameBytes.length;
                    if ((base & 3) != 0) {
                        int padding = (int) ((4 - ((base + 4) & 3)) & 3);
                        int extraLen = 4 + padding;
                        extra = new byte[extraLen];
                        // Extra field 0xD001 (alignment), isi padding nol.
                        extra[0] = 0x01;
                        extra[1] = (byte) 0xD0;
                        extra[2] = (byte) (padding & 0xFF);
                        extra[3] = (byte) ((padding >> 8) & 0xFF);
                    }
                }

                long localOffset = pos;
                int[] dos = dosTime(ed.time);
                // Local file header
                w32(fos, 0x04034b50L);
                w16(fos, 20); // version needed
                w16(fos, 0x0800); // flags: UTF-8
                w16(fos, ed.method);
                w16(fos, dos[0]); // time
                w16(fos, dos[1]); // date
                w32(fos, crc);
                w32(fos, comp.length);
                w32(fos, ed.data.length);
                w16(fos, nameBytes.length);
                w16(fos, extra.length);
                fos.write(nameBytes);
                fos.write(extra);
                fos.write(comp);
                pos = localOffset + 30 + nameBytes.length + extra.length + comp.length;

                // Central directory record
                w32(cdBuf, 0x02014b50L);
                w16(cdBuf, 20); // version made by
                w16(cdBuf, 20); // version needed
                w16(cdBuf, 0x0800);
                w16(cdBuf, ed.method);
                w16(cdBuf, dos[0]);
                w16(cdBuf, dos[1]);
                w32(cdBuf, crc);
                w32(cdBuf, comp.length);
                w32(cdBuf, ed.data.length);
                w16(cdBuf, nameBytes.length);
                w16(cdBuf, extra.length);
                w16(cdBuf, 0); // comment
                w16(cdBuf, 0); // disk
                w16(cdBuf, 0); // internal attrs
                w32(cdBuf, 0); // external attrs
                w32(cdBuf, localOffset);
                cdBuf.write(nameBytes);
                cdBuf.write(extra);
                doneEntries++;
                if (listener != null) listener.onProgress(doneEntries, totalEntries);
            }
            long cdOffset = pos;
            byte[] cdBytes = cdBuf.toByteArray();
            fos.write(cdBytes);
            // End of central directory
            w32(fos, 0x06054b50L);
            w16(fos, 0);
            w16(fos, 0);
            w16(fos, entries.size());
            w16(fos, entries.size());
            w32(fos, cdBytes.length);
            w32(fos, cdOffset);
            w16(fos, 0);
            fos.flush();
        } finally {
            try { fos.close(); } catch (Exception ignored) {}
        }
    }

    private static byte[] deflateRaw(byte[] data) throws IOException {
        Deflater def = new Deflater(Deflater.DEFAULT_COMPRESSION, true);
        def.setInput(data);
        def.finish();
        ByteArrayOutputStream out = new ByteArrayOutputStream(data.length / 2 + 64);
        byte[] buf = new byte[65536];
        while (!def.finished()) {
            int n = def.deflate(buf);
            out.write(buf, 0, n);
        }
        def.end();
        return out.toByteArray();
    }

    /** millis -> {dosTime, dosDate}. */
    private static int[] dosTime(long millis) {
        if (millis <= 0) return new int[]{0, 0x21}; // 1980-01-01
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(millis);
        int year = c.get(Calendar.YEAR);
        if (year < 1980) year = 1980;
        if (year > 2107) year = 2107;
        int time = (c.get(Calendar.HOUR_OF_DAY) << 11)
                | (c.get(Calendar.MINUTE) << 5)
                | (c.get(Calendar.SECOND) / 2);
        int date = ((year - 1980) << 9)
                | ((c.get(Calendar.MONTH) + 1) << 5)
                | c.get(Calendar.DAY_OF_MONTH);
        return new int[]{time, date};
    }
}
