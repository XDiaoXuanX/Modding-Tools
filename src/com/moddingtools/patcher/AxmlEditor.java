package com.moddingtools.patcher;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Editor binary AndroidManifest.xml (AXML) murni Java, tanpa
 * dependensi eksternal — dipakai Protector FakeDex (bagian 2) untuk
 * mengganti/menambah atribut {@code android:name} pada elemen
 * {@code <application>} menjadi StubApplication FakeDex.
 *
 * Yang ditangani:
 *  - string pool UTF-8 maupun UTF-16 (baca + tambah string baru);
 *  - atribut sudah ada -> nilainya diganti (kasus umum aplikasi
 *    dengan Application sendiri);
 *  - atribut BELUM ada -> atribut baru ditambahkan di akhir daftar
 *    atribut elemen application, attrCount + chunk size diperbarui,
 *    dan classIndex diisi bila sebelumnya kosong (kasus umum game
 *    Unity seperti MBS yang tidak punya custom Application);
 *  - nama class relatif (".MyApp" / "MyApp") di-resolve terhadap
 *    package manifest saat membaca nama Application asli.
 *
 * Selain bagian yang diubah, file dipertahankan byte-per-byte
 * (chunk lain disalin utuh, hanya ukuran file/chunk yang berubah
 * bila ada penambahan). String pool dengan style (styleCount != 0)
 * DITOLAK dengan jelas daripada dirusak — manifest hasil aapt2
 * praktis selalu styleCount 0.
 */
public final class AxmlEditor {

    public static final String ANDROID_NS =
            "http://schemas.android.com/apk/res/android";

    public static class Result {
        /** Manifest hasil edit. */
        public byte[] manifest;
        /** Nama Application asli (sudah di-resolve penuh), "" bila tidak ada. */
        public String originalAppClass = "";
        /** True bila atribut android:name sudah ada dan diganti. */
        public boolean hadName;
    }

    private AxmlEditor() {}

    // ---- API utama ----

    /**
     * Set android:name pada elemen &lt;application&gt; menjadi
     * {@code stubClassName} (nama lengkap, mis.
     * com.moddingtools.protector.fakedex.FdApplication).
     */
    public static Result setApplicationName(byte[] axml, String stubClassName)
            throws IOException {
        if (axml == null || axml.length < 8) {
            throw new IOException("Manifest bukan AXML: terlalu kecil");
        }
        if (getInt(axml, 0) != 0x00080003) {
            throw new IOException("Manifest bukan AXML (magic 0x"
                    + Integer.toHexString(getInt(axml, 0)) + ", diharapkan 0x80003)");
        }
        if (stubClassName == null || stubClassName.length() == 0) {
            throw new IOException("Nama stub Application kosong");
        }

        byte[] work = axml;
        // 1. Pastikan string yang dibutuhkan ada di string pool
        //    (android NS, "name", nama stub) — tambah sekaligus bila ada
        //    yang belum ada, supaya pool hanya di-rebuild sekali.
        Pool pool = parsePool(work);
        List<String> toAdd = new ArrayList<String>();
        if (pool.indexOf(ANDROID_NS) < 0) toAdd.add(ANDROID_NS);
        if (pool.indexOf("name") < 0) toAdd.add("name");
        if (pool.indexOf(stubClassName) < 0) toAdd.add(stubClassName);
        if (!toAdd.isEmpty()) {
            work = rebuildPoolWith(work, pool, toAdd);
            pool = parsePool(work);
        }
        int androidNsIdx = pool.indexOf(ANDROID_NS);
        int nameIdx = pool.indexOf("name");
        int stubIdx = pool.indexOf(stubClassName);

        // 2. Package manifest (untuk resolve nama relatif).
        String pkg = findPackageName(work, pool);

        // 3. Cari elemen <application>, lalu atribut android:name.
        int p = pool.end;
        Result result = new Result();
        while (p + 8 <= work.length) {
            int type = getShort(work, p);
            int size = getInt(work, p + 4);
            if (size < 8 || p + size > work.length) break;
            if (type == 0x0102) { // start element
                String el = pool.stringAt(getInt(work, p + 20));
                if ("application".equals(el)) {
                    int headerSize = getShort(work, p + 2);
                    int attrStart = getShort(work, p + 24);
                    int attrSize = getShort(work, p + 26);
                    int attrCount = getShort(work, p + 28);
                    if (attrSize < 20) attrSize = 20;
                    int aBase = p + headerSize + attrStart;
                    int foundAt = -1;
                    String original = "";
                    for (int j = 0; j < attrCount; j++) {
                        int ao = aBase + j * attrSize;
                        if (ao + 20 > p + size) break;
                        int ns = getInt(work, ao);
                        int nm = getInt(work, ao + 4);
                        if (ns == androidNsIdx && nm == nameIdx) {
                            foundAt = ao;
                            int dataType = work[ao + 15] & 0xFF;
                            int data = getInt(work, ao + 16);
                            if (dataType == 0x03) { // TYPE_STRING
                                original = pool.stringAt(data);
                            } else if (dataType == 0x01) { // TYPE_REFERENCE
                                throw new IOException("android:name di <application> "
                                        + "berupa referensi resource (0x"
                                        + Integer.toHexString(data)
                                        + ") — tidak didukung FakeDex");
                            } else {
                                throw new IOException("android:name di <application> "
                                        + "bertipe tak dikenal: " + dataType);
                            }
                            break;
                        }
                    }
                    result.originalAppClass = resolveClassName(original, pkg);
                    if (foundAt >= 0) {
                        // Ganti nilai di tempat (ukuran file tidak berubah).
                        putInt(work, foundAt + 8, stubIdx); // rawValue
                        putInt(work, foundAt + 16, stubIdx); // data
                        result.hadName = true;
                        result.manifest = work;
                    } else {
                        // Tambah atribut baru di akhir daftar atribut.
                        result.hadName = false;
                        result.manifest = insertAttribute(work, p, size,
                                aBase, attrCount, attrSize,
                                androidNsIdx, nameIdx, stubIdx);
                    }
                    return result;
                }
            }
            p += size;
        }
        throw new IOException("Manifest AXML: elemen <application> tidak ditemukan");
    }

    /** Nama Application asli (resolve penuh), "" bila tidak ada. */
    public static String getApplicationName(byte[] axml) throws IOException {
        Pool pool = parsePool(axml);
        String pkg = findPackageName(axml, pool);
        int androidNsIdx = pool.indexOf(ANDROID_NS);
        int nameIdx = pool.indexOf("name");
        if (androidNsIdx < 0 || nameIdx < 0) return "";
        int p = pool.end;
        while (p + 8 <= axml.length) {
            int type = getShort(axml, p);
            int size = getInt(axml, p + 4);
            if (size < 8 || p + size > axml.length) break;
            if (type == 0x0102 && "application".equals(pool.stringAt(getInt(axml, p + 20)))) {
                int headerSize = getShort(axml, p + 2);
                int attrStart = getShort(axml, p + 24);
                int attrSize = getShort(axml, p + 26);
                int attrCount = getShort(axml, p + 28);
                if (attrSize < 20) attrSize = 20;
                int aBase = p + headerSize + attrStart;
                for (int j = 0; j < attrCount; j++) {
                    int ao = aBase + j * attrSize;
                    if (ao + 20 > p + size) break;
                    if (getInt(axml, ao) == androidNsIdx
                            && getInt(axml, ao + 4) == nameIdx) {
                        int dataType = axml[ao + 15] & 0xFF;
                        if (dataType != 0x03) return "";
                        return resolveClassName(pool.stringAt(getInt(axml, ao + 16)), pkg);
                    }
                }
                return "";
            }
            p += size;
        }
        return "";
    }

    /** Package dari elemen &lt;manifest&gt;. */
    public static String getPackageName(byte[] axml) throws IOException {
        return findPackageName(axml, parsePool(axml));
    }

    // ---- API v4.22 (Anti-Split): info split di manifest ----

    /** Atribut split pada &lt;manifest&gt; (namespace android). */
    private static final String[] SPLIT_MANIFEST_ATTRS = {
            "requiredSplitTypes", "splitTypes", "isSplitRequired"};

    /** Meta-data penanda split Play (anak &lt;application&gt;). */
    private static final String[] SPLIT_META_NAMES = {
            "com.android.vending.splits", "com.android.vending.splits.required",
            "com.android.dynamic.apk.fused.modules"};

    /** Nama split dari atribut {@code split} &lt;manifest&gt; (tanpa
     *  namespace), "" bila APK ini base/bukan split. */
    public static String getSplitName(byte[] axml) throws IOException {
        Pool pool = parsePool(axml);
        int splitIdx = pool.indexOf("split");
        if (splitIdx < 0) return "";
        int p = findStartElement(axml, pool, "manifest");
        if (p < 0) return "";
        int size = getInt(axml, p + 4);
        String v = readAttr(axml, p, size, pool, -1, splitIdx);
        return v == null ? "" : v;
    }

    /** True bila manifest masih membawa info split apa pun. */
    public static boolean hasSplitInfo(byte[] axml) throws IOException {
        Pool pool = parsePool(axml);
        int androidNsIdx = pool.indexOf(ANDROID_NS);
        int p = pool.end;
        while (p + 8 <= axml.length) {
            int type = getShort(axml, p);
            int size = getInt(axml, p + 4);
            if (size < 8 || p + size > axml.length) break;
            if (type == 0x0102) {
                String el = pool.stringAt(getInt(axml, p + 20));
                if ("uses-split".equals(el)) return true;
                if ("manifest".equals(el)) {
                    if (getSplitName(axml).length() > 0) return true;
                    for (String a : SPLIT_MANIFEST_ATTRS) {
                        int ai = pool.indexOf(a);
                        if (ai >= 0 && androidNsIdx >= 0
                                && hasAttr(axml, p, size, androidNsIdx, ai)) {
                            return true;
                        }
                    }
                } else if ("application".equals(el)) {
                    int ai = pool.indexOf("isSplitRequired");
                    if (ai >= 0 && androidNsIdx >= 0
                            && hasAttr(axml, p, size, androidNsIdx, ai)) {
                        return true;
                    }
                } else if ("meta-data".equals(el)) {
                    int nameIdx = pool.indexOf("name");
                    String v = (nameIdx >= 0 && androidNsIdx >= 0)
                            ? readAttr(axml, p, size, pool, androidNsIdx, nameIdx) : null;
                    if (v != null) {
                        for (String m : SPLIT_META_NAMES) if (m.equals(v)) return true;
                    }
                }
            }
            p += size;
        }
        return false;
    }

    /** True bila elemen di offset p punya atribut (ns, name) itu. */
    private static boolean hasAttr(byte[] data, int p, int size,
            int nsIdx, int nameIdx) {
        int headerSize = getShort(data, p + 2);
        int attrStart = getShort(data, p + 24);
        int attrSize = getShort(data, p + 26);
        int attrCount = getShort(data, p + 28);
        if (attrSize < 20) attrSize = 20;
        int aBase = p + headerSize + attrStart;
        for (int j = 0; j < attrCount; j++) {
            int ao = aBase + j * attrSize;
            if (ao + 20 > p + size) break;
            if (getInt(data, ao) == nsIdx && getInt(data, ao + 4) == nameIdx) {
                return true;
            }
        }
        return false;
    }

    /**
     * Hapus SEMUA info split dari manifest hasil gabung Anti-Split:
     * atribut {@code split}/{@code requiredSplitTypes}/
     * {@code splitTypes} pada &lt;manifest&gt;, atribut
     * {@code android:isSplitRequired} pada &lt;manifest&gt; dan
     * &lt;application&gt;, elemen &lt;uses-split&gt;, dan meta-data
     * {@code com.android.vending.splits*} pada &lt;application&gt;.
     * Tanpa ini APK hasil gabung bisa ditolak installer sebagian HP
     * ("App not installed") karena sistem masih menganggapnya split
     * yang mewajibkan split pendamping. Chunk lain disalin utuh;
     * changed=false bila tidak ada info split.
     */
    public static EditResult removeSplitInfo(byte[] axml) throws IOException {
        if (axml == null || axml.length < 8 || getInt(axml, 0) != 0x00080003) {
            throw new IOException("Manifest bukan AXML");
        }
        Pool pool = parsePool(axml);
        int androidNsIdx = pool.indexOf(ANDROID_NS);
        int nameIdx = pool.indexOf("name");
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        out.write(axml, 0, pool.end);
        boolean changed = false;
        int p = pool.end;
        int skipDepth = 0; // >0 = sedang membuang elemen (uses-split/meta-data)
        while (p + 8 <= axml.length) {
            int type = getShort(axml, p);
            int size = getInt(axml, p + 4);
            if (size < 8 || p + size > axml.length) break;
            if (skipDepth > 0) {
                if (type == 0x0102) skipDepth++;
                else if (type == 0x0103) skipDepth--;
                p += size;
                continue;
            }
            if (type == 0x0102) {
                String el = pool.stringAt(getInt(axml, p + 20));
                boolean dropElement = "uses-split".equals(el);
                if (!dropElement && "meta-data".equals(el)
                        && nameIdx >= 0 && androidNsIdx >= 0) {
                    String v = readAttr(axml, p, size, pool, androidNsIdx, nameIdx);
                    if (v != null) {
                        for (String m : SPLIT_META_NAMES) {
                            if (m.equals(v)) { dropElement = true; break; }
                        }
                    }
                }
                if (dropElement) {
                    changed = true;
                    skipDepth = 1;
                    p += size;
                    continue;
                }
                if ("manifest".equals(el) || "application".equals(el)) {
                    byte[] chunk = new byte[size];
                    System.arraycopy(axml, p, chunk, 0, size);
                    int headerSize = getShort(chunk, 2);
                    int attrStart = getShort(chunk, 24);
                    int attrSize = getShort(chunk, 26);
                    int attrCount = getShort(chunk, 28);
                    if (attrSize < 20) attrSize = 20;
                    int aBase = headerSize + attrStart;
                    // Kumpulkan atribut yang dipertahankan (urutan sama).
                    List<byte[]> keep = new ArrayList<byte[]>();
                    List<Integer> keepOldIndex = new ArrayList<Integer>();
                    for (int j = 0; j < attrCount; j++) {
                        int ao = aBase + j * attrSize;
                        if (ao + attrSize > size) break;
                        int ns = getInt(chunk, ao);
                        String nm = pool.stringAt(getInt(chunk, ao + 4));
                        boolean drop = false;
                        if ("manifest".equals(el) && ns == -1 && "split".equals(nm)) {
                            drop = true;
                        } else if (ns == androidNsIdx) {
                            for (String a : SPLIT_MANIFEST_ATTRS) {
                                if (a.equals(nm)) { drop = true; break; }
                            }
                        }
                        if (drop) {
                            changed = true;
                        } else {
                            byte[] attr = new byte[attrSize];
                            System.arraycopy(chunk, ao, attr, 0, attrSize);
                            keep.add(attr);
                            keepOldIndex.add(j);
                        }
                    }
                    if (keep.size() != attrCount) {
                        int newSize = aBase + keep.size() * attrSize;
                        // Ekor chunk sesudah daftar atribut (biasanya kosong).
                        int tailFrom = aBase + attrCount * attrSize;
                        int tailLen = Math.max(0, size - tailFrom);
                        newSize += tailLen;
                        byte[] nc = new byte[newSize];
                        System.arraycopy(chunk, 0, nc, 0, aBase);
                        for (int j = 0; j < keep.size(); j++) {
                            System.arraycopy(keep.get(j), 0, nc,
                                    aBase + j * attrSize, attrSize);
                        }
                        if (tailLen > 0) {
                            System.arraycopy(chunk, tailFrom, nc,
                                    aBase + keep.size() * attrSize, tailLen);
                        }
                        putInt(nc, 4, newSize);
                        putShort(nc, 28, keep.size());
                        // idIndex/classIndex/styleIndex: posisi 1-based
                        // atribut; petakan ulang ke posisi baru (0 bila
                        // atributnya ikut terhapus).
                        for (int off : new int[]{30, 32, 34}) {
                            int idx = getShort(nc, off);
                            if (idx == 0 || idx == 0xFFFF) continue;
                            int oldPos = idx - 1;
                            int newPos = keepOldIndex.indexOf(oldPos);
                            putShort(nc, off, newPos < 0 ? 0 : newPos + 1);
                        }
                        out.write(nc, 0, nc.length);
                        p += size;
                        continue;
                    }
                }
            }
            out.write(axml, p, size);
            p += size;
        }
        if (p < axml.length) out.write(axml, p, axml.length - p);
        byte[] result = out.toByteArray();
        putInt(result, 4, result.length);
        return new EditResult(result, changed);
    }

    /**
     * Activity launcher (MAIN/LAUNCHER) dari manifest — nama lengkap
     * (sudah di-resolve penuh), "" bila tidak ada.
     *
     * Dipakai Protector Pairip (bagian 3): onCreate Activity inilah yang
     * di-hook. Bila launcher adalah &lt;activity-alias&gt;, yang
     * dikembalikan adalah targetActivity-nya (class asli yang
     * onCreate-nya di-hook), bukan nama alias.
     */
    public static String getLauncherActivity(byte[] axml) throws IOException {
        Pool pool = parsePool(axml);
        String pkg = findPackageName(axml, pool);
        int androidNsIdx = pool.indexOf(ANDROID_NS);
        int nameIdx = pool.indexOf("name");
        if (androidNsIdx < 0 || nameIdx < 0) return "";
        int targetIdx = pool.indexOf("targetActivity");
        int p = pool.end;
        while (p + 8 <= axml.length) {
            int type = getShort(axml, p);
            int size = getInt(axml, p + 4);
            if (size < 8 || p + size > axml.length) break;
            if (type == 0x0102) {
                String el = pool.stringAt(getInt(axml, p + 20));
                if ("activity".equals(el) || "activity-alias".equals(el)) {
                    boolean isAlias = "activity-alias".equals(el);
                    String activityName = readAndroidNameAttr(axml, p, size,
                            pool, androidNsIdx, nameIdx);
                    String targetActivity = "";
                    if (isAlias && targetIdx >= 0) {
                        targetActivity = readAttr(axml, p, size, pool,
                                androidNsIdx, targetIdx);
                    }
                    // Pindai elemen bersarang sampai end element activity
                    // ini: cari intent-filter dengan action MAIN +
                    // category LAUNCHER.
                    int q = p + size;
                    int depth = 1;
                    boolean hasMain = false;
                    boolean hasLauncher = false;
                    while (q + 8 <= axml.length && depth > 0) {
                        int t2 = getShort(axml, q);
                        int s2 = getInt(axml, q + 4);
                        if (s2 < 8 || q + s2 > axml.length) break;
                        if (t2 == 0x0102) {
                            depth++;
                            String el2 = pool.stringAt(getInt(axml, q + 20));
                            if ("action".equals(el2) || "category".equals(el2)) {
                                String v = readAndroidNameAttr(axml, q, s2,
                                        pool, androidNsIdx, nameIdx);
                                if ("action".equals(el2)
                                        && "android.intent.action.MAIN".equals(v)) {
                                    hasMain = true;
                                }
                                if ("category".equals(el2)
                                        && "android.intent.category.LAUNCHER".equals(v)) {
                                    hasLauncher = true;
                                }
                            }
                        } else if (t2 == 0x0103) {
                            depth--;
                        }
                        q += s2;
                    }
                    if (hasMain && hasLauncher) {
                        String hook = isAlias ? targetActivity : activityName;
                        if (hook == null || hook.length() == 0) return "";
                        return resolveClassName(hook, pkg);
                    }
                    p = q; // lanjut setelah activity ini
                    continue;
                }
            }
            p += size;
        }
        return "";
    }

    // ---- API tambahan v4.12 (Tool Lain) ----

    /** Hasil edit yang mungkin tidak berubah (mis. izin sudah ada). */
    public static class EditResult {
        public byte[] manifest;
        public boolean changed;
        public EditResult(byte[] manifest, boolean changed) {
            this.manifest = manifest;
            this.changed = changed;
        }
    }

    /**
     * Set atribut boolean pada elemen &lt;application&gt; (mis.
     * debuggable, allowBackup, extractNativeLibs, usesCleartextTraffic,
     * largeHeap, requestLegacyExternalStorage). Atribut sudah ada
     * diganti di tempat (tipe jadi TYPE_BOOLEAN); belum ada ditambah
     * di akhir daftar atribut (pola insertAttribute).
     */
    public static byte[] setApplicationBooleanAttr(byte[] axml, String attrName,
            boolean value) throws IOException {
        if (axml == null || axml.length < 8) throw new IOException("Manifest bukan AXML");
        if (getInt(axml, 0) != 0x00080003) throw new IOException("Manifest bukan AXML (magic)");
        if (attrName == null || attrName.length() == 0) {
            throw new IOException("Nama atribut kosong");
        }
        byte[] work = axml;
        Pool pool = parsePool(work);
        List<String> toAdd = new ArrayList<String>();
        if (pool.indexOf(ANDROID_NS) < 0) toAdd.add(ANDROID_NS);
        if (pool.indexOf(attrName) < 0) toAdd.add(attrName);
        if (!toAdd.isEmpty()) {
            work = rebuildPoolWith(work, pool, toAdd);
            pool = parsePool(work);
        }
        int androidNsIdx = pool.indexOf(ANDROID_NS);
        int attrIdx = pool.indexOf(attrName);
        int p = findStartElement(work, pool, "application");
        if (p < 0) throw new IOException("Manifest AXML: elemen <application> tidak ditemukan");
        int size = getInt(work, p + 4);
        int headerSize = getShort(work, p + 2);
        int attrStart = getShort(work, p + 24);
        int attrSize = getShort(work, p + 26);
        int attrCount = getShort(work, p + 28);
        if (attrSize < 20) attrSize = 20;
        int aBase = p + headerSize + attrStart;
        for (int j = 0; j < attrCount; j++) {
            int ao = aBase + j * attrSize;
            if (ao + 20 > p + size) break;
            if (getInt(work, ao) == androidNsIdx && getInt(work, ao + 4) == attrIdx) {
                work[ao + 15] = 0x12; // TYPE_BOOLEAN
                putInt(work, ao + 16, value ? 1 : 0);
                return work;
            }
        }
        return insertAttributeTyped(work, p, size, aBase, attrCount, attrSize,
                androidNsIdx, attrIdx, -1, 0x12, value ? 1 : 0, false);
    }

    /**
     * Nilai atribut boolean pada &lt;application&gt; — true/false,
     * atau null bila atribut tidak ada / bukan boolean/string/angka.
     */
    public static Boolean getApplicationBooleanAttr(byte[] axml, String attrName)
            throws IOException {
        Pool pool = parsePool(axml);
        int androidNsIdx = pool.indexOf(ANDROID_NS);
        int attrIdx = pool.indexOf(attrName);
        if (androidNsIdx < 0 || attrIdx < 0) return null;
        int p = findStartElement(axml, pool, "application");
        if (p < 0) return null;
        int size = getInt(axml, p + 4);
        int headerSize = getShort(axml, p + 2);
        int attrStart = getShort(axml, p + 24);
        int attrSize = getShort(axml, p + 26);
        int attrCount = getShort(axml, p + 28);
        if (attrSize < 20) attrSize = 20;
        int aBase = p + headerSize + attrStart;
        for (int j = 0; j < attrCount; j++) {
            int ao = aBase + j * attrSize;
            if (ao + 20 > p + size) break;
            if (getInt(axml, ao) == androidNsIdx && getInt(axml, ao + 4) == attrIdx) {
                int dataType = axml[ao + 15] & 0xFF;
                int data = getInt(axml, ao + 16);
                if (dataType == 0x12) return data != 0; // TYPE_BOOLEAN
                if (dataType == 0x03) {
                    return "true".equalsIgnoreCase(pool.stringAt(data));
                }
                if (dataType == 0x10) return data != 0; // TYPE_INT_DEC
                return null;
            }
        }
        return null;
    }

    /** Semua uses-permission di manifest (apa adanya, urutan tampil). */
    public static List<String> listUsesPermissions(byte[] axml) throws IOException {
        List<String> out = new ArrayList<String>();
        Pool pool = parsePool(axml);
        int androidNsIdx = pool.indexOf(ANDROID_NS);
        int nameIdx = pool.indexOf("name");
        if (androidNsIdx < 0 || nameIdx < 0) return out;
        int p = pool.end;
        while (p + 8 <= axml.length) {
            int type = getShort(axml, p);
            int size = getInt(axml, p + 4);
            if (size < 8 || p + size > axml.length) break;
            if (type == 0x0102
                    && "uses-permission".equals(pool.stringAt(getInt(axml, p + 20)))) {
                String v = readAttr(axml, p, size, pool, androidNsIdx, nameIdx);
                if (v != null && v.length() > 0) out.add(v);
            }
            p += size;
        }
        return out;
    }

    /**
     * Tambah &lt;uses-permission android:name="perm"/&gt; sebagai anak
     * pertama elemen &lt;manifest&gt;. Bila izin sudah ada, tidak
     * berubah (changed=false).
     */
    public static EditResult addUsesPermission(byte[] axml, String perm)
            throws IOException {
        if (perm == null || perm.length() == 0) {
            throw new IOException("Nama permission kosong");
        }
        List<String> cur = listUsesPermissions(axml);
        for (String s : cur) {
            if (perm.equals(s)) return new EditResult(axml, false);
        }
        byte[] work = axml;
        Pool pool = parsePool(work);
        List<String> toAdd = new ArrayList<String>();
        if (pool.indexOf(ANDROID_NS) < 0) toAdd.add(ANDROID_NS);
        if (pool.indexOf("name") < 0) toAdd.add("name");
        if (pool.indexOf("uses-permission") < 0) toAdd.add("uses-permission");
        if (pool.indexOf(perm) < 0) toAdd.add(perm);
        if (!toAdd.isEmpty()) {
            work = rebuildPoolWith(work, pool, toAdd);
            pool = parsePool(work);
        }
        int androidNsIdx = pool.indexOf(ANDROID_NS);
        int nameIdx = pool.indexOf("name");
        int permIdx = pool.indexOf(perm);
        int p = findStartElement(work, pool, "manifest");
        if (p < 0) throw new IOException("Manifest AXML: elemen <manifest> tidak ditemukan");
        int size = getInt(work, p + 4);
        List<int[]> attrs = new ArrayList<int[]>();
        attrs.add(new int[]{androidNsIdx, nameIdx, permIdx, 0x03, permIdx});
        byte[] out = insertChildElement(work, p, size, pool, "uses-permission", attrs);
        return new EditResult(out, true);
    }

    /**
     * Hapus &lt;uses-permission android:name="perm"/&gt; (start +
     * end chunk-nya). Bila tidak ada, tidak berubah (changed=false).
     */
    public static EditResult removeUsesPermission(byte[] axml, String perm)
            throws IOException {
        if (perm == null || perm.length() == 0) {
            throw new IOException("Nama permission kosong");
        }
        Pool pool = parsePool(axml);
        int androidNsIdx = pool.indexOf(ANDROID_NS);
        int nameIdx = pool.indexOf("name");
        if (androidNsIdx < 0 || nameIdx < 0) return new EditResult(axml, false);
        int p = pool.end;
        while (p + 8 <= axml.length) {
            int type = getShort(axml, p);
            int size = getInt(axml, p + 4);
            if (size < 8 || p + size > axml.length) break;
            if (type == 0x0102
                    && "uses-permission".equals(pool.stringAt(getInt(axml, p + 20)))) {
                String v = readAttr(axml, p, size, pool, androidNsIdx, nameIdx);
                if (perm.equals(v)) {
                    // Cari end-element pasangannya (hitung depth).
                    int q = p + size;
                    int depth = 1;
                    int endPos = -1;
                    int endSize = 0;
                    while (q + 8 <= axml.length && depth > 0) {
                        int t2 = getShort(axml, q);
                        int s2 = getInt(axml, q + 4);
                        if (s2 < 8 || q + s2 > axml.length) break;
                        if (t2 == 0x0102) depth++;
                        else if (t2 == 0x0103) {
                            depth--;
                            if (depth == 0) { endPos = q; endSize = s2; }
                        }
                        q += s2;
                    }
                    if (endPos < 0) {
                        throw new IOException("Manifest AXML: end-element uses-permission "
                                + "tidak ditemukan");
                    }
                    int cutEnd = endPos + endSize;
                    byte[] out = new byte[axml.length - (cutEnd - p)];
                    System.arraycopy(axml, 0, out, 0, p);
                    System.arraycopy(axml, cutEnd, out, p, axml.length - cutEnd);
                    putInt(out, 4, out.length);
                    return new EditResult(out, true);
                }
            }
            p += size;
        }
        return new EditResult(axml, false);
    }

    /**
     * Ganti atribut package elemen &lt;manifest&gt; (dipakai Klon APK).
     * Nilai baru ditambah ke string pool bila belum ada; diganti di
     * tempat (ukuran file tidak berubah).
     */
    public static byte[] setPackageName(byte[] axml, String newPkg) throws IOException {
        if (newPkg == null || newPkg.length() == 0) {
            throw new IOException("Nama package baru kosong");
        }
        if (!newPkg.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")) {
            throw new IOException("Nama package tidak valid: " + newPkg);
        }
        byte[] work = axml;
        Pool pool = parsePool(work);
        if (pool.indexOf(newPkg) < 0) {
            List<String> toAdd = new ArrayList<String>();
            toAdd.add(newPkg);
            work = rebuildPoolWith(work, pool, toAdd);
            pool = parsePool(work);
        }
        int pkgIdx = pool.indexOf("package");
        int newIdx = pool.indexOf(newPkg);
        int p = findStartElement(work, pool, "manifest");
        if (p < 0) throw new IOException("Manifest AXML: elemen <manifest> tidak ditemukan");
        int size = getInt(work, p + 4);
        int headerSize = getShort(work, p + 2);
        int attrStart = getShort(work, p + 24);
        int attrSize = getShort(work, p + 26);
        int attrCount = getShort(work, p + 28);
        if (attrSize < 20) attrSize = 20;
        int aBase = p + headerSize + attrStart;
        for (int j = 0; j < attrCount; j++) {
            int ao = aBase + j * attrSize;
            if (ao + 20 > p + size) break;
            if (getInt(work, ao) == -1 && getInt(work, ao + 4) == pkgIdx) {
                putInt(work, ao + 8, newIdx); // rawValue
                putInt(work, ao + 16, newIdx); // data
                return work;
            }
        }
        throw new IOException("Manifest AXML: atribut package tidak ditemukan");
    }

    /**
     * Tambah/ganti &lt;meta-data android:name="name"
     * android:value="value"/&gt; sebagai anak pertama &lt;application&gt;
     * (dipakai Tambah Toast/Dialog — pesan + jenis dibaca helper smali
     * dari meta-data aplikasi sendiri saat onCreate launcher).
     */
    public static byte[] addMetaData(byte[] axml, String name, String value)
            throws IOException {
        if (name == null || name.length() == 0) {
            throw new IOException("Nama meta-data kosong");
        }
        if (value == null) value = "";
        byte[] work = axml;
        Pool pool = parsePool(work);
        List<String> toAdd = new ArrayList<String>();
        if (pool.indexOf(ANDROID_NS) < 0) toAdd.add(ANDROID_NS);
        if (pool.indexOf("name") < 0) toAdd.add("name");
        if (pool.indexOf("value") < 0) toAdd.add("value");
        if (pool.indexOf("meta-data") < 0) toAdd.add("meta-data");
        if (pool.indexOf(name) < 0) toAdd.add(name);
        if (pool.indexOf(value) < 0) toAdd.add(value);
        if (!toAdd.isEmpty()) {
            work = rebuildPoolWith(work, pool, toAdd);
            pool = parsePool(work);
        }
        int androidNsIdx = pool.indexOf(ANDROID_NS);
        int nameIdx = pool.indexOf("name");
        int valueIdx = pool.indexOf("value");
        int metaNameIdx = pool.indexOf(name);
        int metaValueIdx = pool.indexOf(value);
        int appPos = findStartElement(work, pool, "application");
        if (appPos < 0) {
            throw new IOException("Manifest AXML: elemen <application> tidak ditemukan");
        }
        int appSize = getInt(work, appPos + 4);
        // Cari meta-data dengan nama yang sama di antara anak application.
        int p = appPos + appSize;
        int depth = 1;
        while (p + 8 <= work.length && depth > 0) {
            int type = getShort(work, p);
            int size = getInt(work, p + 4);
            if (size < 8 || p + size > work.length) break;
            if (type == 0x0102) {
                if (depth == 1
                        && "meta-data".equals(pool.stringAt(getInt(work, p + 20)))) {
                    String v = readAttr(work, p, size, pool, androidNsIdx, nameIdx);
                    if (name.equals(v)) {
                        // Ganti android:value di tempat (atau tambah bila belum ada).
                        int headerSize = getShort(work, p + 2);
                        int attrStart = getShort(work, p + 24);
                        int attrSize = getShort(work, p + 26);
                        int attrCount = getShort(work, p + 28);
                        if (attrSize < 20) attrSize = 20;
                        int aBase = p + headerSize + attrStart;
                        for (int j = 0; j < attrCount; j++) {
                            int ao = aBase + j * attrSize;
                            if (ao + 20 > p + size) break;
                            if (getInt(work, ao) == androidNsIdx
                                    && getInt(work, ao + 4) == valueIdx) {
                                putInt(work, ao + 8, metaValueIdx);
                                putInt(work, ao + 16, metaValueIdx);
                                return work;
                            }
                        }
                        return insertAttributeTyped(work, p, size, aBase, attrCount,
                                attrSize, androidNsIdx, valueIdx, metaValueIdx,
                                0x03, metaValueIdx, false);
                    }
                }
                depth++;
            } else if (type == 0x0103) {
                depth--;
            }
            p += size;
        }
        // Belum ada — sisip elemen meta-data baru sebagai anak pertama application.
        List<int[]> attrs = new ArrayList<int[]>();
        attrs.add(new int[]{androidNsIdx, nameIdx, metaNameIdx, 0x03, metaNameIdx});
        attrs.add(new int[]{androidNsIdx, valueIdx, metaValueIdx, 0x03, metaValueIdx});
        return insertChildElement(work, appPos, appSize, pool, "meta-data", attrs);
    }

    /** Posisi start-element pertama bernama elName, atau -1 bila tidak ada. */
    private static int findStartElement(byte[] data, Pool pool, String elName) {
        int p = pool.end;
        while (p + 8 <= data.length) {
            int type = getShort(data, p);
            int size = getInt(data, p + 4);
            if (size < 8 || p + size > data.length) break;
            if (type == 0x0102 && elName.equals(pool.stringAt(getInt(data, p + 20)))) {
                return p;
            }
            p += size;
        }
        return -1;
    }

    /**
     * Sisip satu elemen kosong (start + end chunk) sebagai anak PERTAMA
     * elemen di parentPos — tepat setelah chunk start-element parent.
     * attrs: tiap {nsIdx, nameIdx, rawValueIdx, dataType, data}.
     * Ukuran file di offset 4 diperbarui; chunk parent TIDAK berubah
     * (chunk AXML berdiri sendiri — anak bukan bagian ukuran parent).
     */
    private static byte[] insertChildElement(byte[] data, int parentPos, int parentSize,
            Pool pool, String elName, List<int[]> attrs) throws IOException {
        int elNameIdx = pool.indexOf(elName);
        if (elNameIdx < 0) throw new IOException("Nama elemen tidak ada di string pool: " + elName);
        int n = (attrs == null) ? 0 : attrs.size();
        int startSize = 36 + 20 * n;
        int endSize = 24;
        int insertAt = parentPos + parentSize;
        if (insertAt < 0 || insertAt > data.length) {
            throw new IOException("Posisi sisip elemen di luar file");
        }
        byte[] out = new byte[data.length + startSize + endSize];
        System.arraycopy(data, 0, out, 0, insertAt);
        int q = insertAt;
        // Start-element chunk.
        putShort(out, q, 0x0102);
        putShort(out, q + 2, 16);
        putInt(out, q + 4, startSize);
        putInt(out, q + 8, 0); // lineNumber
        putInt(out, q + 12, -1); // comment
        putInt(out, q + 16, -1); // ns
        putInt(out, q + 20, elNameIdx); // name
        putShort(out, q + 24, 20); // attributeStart
        putShort(out, q + 26, 20); // attributeSize
        putShort(out, q + 28, n); // attributeCount
        putShort(out, q + 30, (short) 0xFFFF); // idIndex
        putShort(out, q + 32, (short) 0xFFFF); // classIndex
        putShort(out, q + 34, (short) 0xFFFF); // styleIndex
        for (int i = 0; i < n; i++) {
            int[] a = attrs.get(i);
            int ao = q + 36 + i * 20;
            putInt(out, ao, a[0]); // ns
            putInt(out, ao + 4, a[1]); // name
            putInt(out, ao + 8, a[2]); // rawValue
            putShort(out, ao + 12, 8); // typedValue size
            out[ao + 14] = 0; // res0
            out[ao + 15] = (byte) a[3]; // dataType
            putInt(out, ao + 16, a[4]); // data
        }
        q += startSize;
        // End-element chunk.
        putShort(out, q, 0x0103);
        putShort(out, q + 2, 16);
        putInt(out, q + 4, endSize);
        putInt(out, q + 8, 0); // lineNumber
        putInt(out, q + 12, -1); // comment
        putInt(out, q + 16, -1); // ns
        putInt(out, q + 20, elNameIdx); // name
        System.arraycopy(data, insertAt, out, insertAt + startSize + endSize,
                data.length - insertAt);
        putInt(out, 4, out.length);
        return out;
    }

    /** Nilai atribut android:name (TYPE_STRING) pada elemen di offset p. */
    private static String readAndroidNameAttr(byte[] data, int p, int size, Pool pool,
            int androidNsIdx, int nameIdx) throws IOException {
        return readAttr(data, p, size, pool, androidNsIdx, nameIdx);
    }

    /** Nilai atribut string (ns + name) pada elemen di offset p, "" bila tidak ada. */
    private static String readAttr(byte[] data, int p, int size, Pool pool,
            int nsIdx, int nameIdx) throws IOException {
        int headerSize = getShort(data, p + 2);
        int attrStart = getShort(data, p + 24);
        int attrSize = getShort(data, p + 26);
        int attrCount = getShort(data, p + 28);
        if (attrSize < 20) attrSize = 20;
        int aBase = p + headerSize + attrStart;
        for (int j = 0; j < attrCount; j++) {
            int ao = aBase + j * attrSize;
            if (ao + 20 > p + size) break;
            if (getInt(data, ao) == nsIdx && getInt(data, ao + 4) == nameIdx) {
                int dataType = data[ao + 15] & 0xFF;
                if (dataType == 0x03) { // TYPE_STRING
                    return pool.stringAt(getInt(data, ao + 16));
                } else if (dataType == 0x01) { // TYPE_REFERENCE
                    throw new IOException("Atribut android:name berupa referensi "
                            + "resource (0x" + Integer.toHexString(getInt(data, ao + 16))
                            + ") — tidak didukung");
                }
                return "";
            }
        }
        return "";
    }

    // ---- v4.15 Editor APK: daftar + edit atribut terstruktur ----

    /** Satu atribut elemen AXML (untuk editor terstruktur). */
    public static class AttrInfo {
        public int elementOrdinal; // urutan start-element (0-based)
        public String element = "";
        public int attrIndex;      // urutan atribut dalam elemen
        public String namespace = ""; // "" = tanpa namespace
        public String name = "";
        public int dataType;
        public int data;
        public String value = "";  // nilai tampil (sudah diformat)
        public boolean editable;   // tipe yang bisa diedit editor ini
    }

    /** Semua atribut semua elemen, urutan dokumen. */
    public static List<AttrInfo> listAttributes(byte[] axml) throws IOException {
        requireAxml(axml);
        Pool pool = parsePool(axml);
        List<AttrInfo> out = new ArrayList<AttrInfo>();
        int ordinal = -1;
        int p = pool.end;
        while (p + 8 <= axml.length) {
            int type = getShort(axml, p);
            int size = getInt(axml, p + 4);
            if (size < 8 || p + size > axml.length) break;
            if (type == 0x0102) { // start-element
                ordinal++;
                String el = pool.stringAt(getInt(axml, p + 20));
                int headerSize = getShort(axml, p + 2);
                int attrStart = getShort(axml, p + 24);
                int attrSize = getShort(axml, p + 26);
                int attrCount = getShort(axml, p + 28);
                if (attrSize < 20) attrSize = 20;
                int aBase = p + headerSize + attrStart;
                for (int j = 0; j < attrCount; j++) {
                    int ao = aBase + j * attrSize;
                    if (ao + 20 > p + size) break;
                    AttrInfo a = new AttrInfo();
                    a.elementOrdinal = ordinal;
                    a.element = el;
                    a.attrIndex = j;
                    int ns = getInt(axml, ao);
                    a.namespace = (ns == -1) ? "" : pool.stringAt(ns);
                    a.name = pool.stringAt(getInt(axml, ao + 4));
                    a.dataType = axml[ao + 15] & 0xFF;
                    a.data = getInt(axml, ao + 16);
                    a.value = formatAttrValue(pool, a.dataType, a.data);
                    a.editable = isEditableType(a.dataType);
                    out.add(a);
                }
            }
            p += size;
        }
        return out;
    }

    /**
     * Edit nilai satu atribut (elementOrdinal + attrIndex dari
     * listAttributes). Tipe nilai DIPERTAHANKAN: string diganti lewat
     * string pool (ditambah bila belum ada), boolean/int/hex/float/
     * warna/referensi di-parse dari teks baru. Tipe lain ditolak jelas.
     * Ini edit TERSTRUKTUR — bukan edit teks XML bebas + recompile
     * (batas jujur Editor APK: aapt2 tidak jalan di HP).
     */
    public static byte[] setAttributeValue(byte[] axml, int elementOrdinal,
            int attrIndex, String newValue) throws IOException {
        requireAxml(axml);
        if (newValue == null) throw new IOException("Nilai atribut baru kosong");
        byte[] work = axml.clone();
        Pool pool = parsePool(work);
        // Temukan atribut target dulu untuk tahu tipenya.
        int ao = findAttrOffset(work, pool, elementOrdinal, attrIndex);
        if (ao < 0) {
            throw new IOException("Atribut tidak ditemukan (elemen "
                    + elementOrdinal + ", atribut " + attrIndex + ")");
        }
        int dataType = work[ao + 15] & 0xFF;
        if (!isEditableType(dataType)) {
            throw new IOException("Tipe nilai atribut 0x"
                    + Integer.toHexString(dataType) + " tidak bisa diedit editor ini");
        }
        if (dataType == 0x03) { // TYPE_STRING: pastikan ada di pool
            if (pool.indexOf(newValue) < 0) {
                List<String> add = new ArrayList<String>();
                add.add(newValue);
                work = rebuildPoolWith(work, pool, add);
                pool = parsePool(work);
                ao = findAttrOffset(work, pool, elementOrdinal, attrIndex);
                if (ao < 0) throw new IOException("Atribut hilang setelah rebuild pool");
            }
            int idx = pool.indexOf(newValue);
            putInt(work, ao + 8, idx);  // rawValue
            putInt(work, ao + 16, idx); // data
            return work;
        }
        int data = parseAttrValue(dataType, newValue.trim());
        putInt(work, ao + 8, -1); // rawValue tidak ada untuk tipe non-string
        putInt(work, ao + 16, data);
        return work;
    }

    private static void requireAxml(byte[] axml) throws IOException {
        if (axml == null || axml.length < 8) {
            throw new IOException("Bukan AXML: terlalu kecil");
        }
        if (getInt(axml, 0) != 0x00080003) {
            throw new IOException("Bukan AXML biner (magic 0x"
                    + Integer.toHexString(getInt(axml, 0)) + ", diharapkan 0x80003)");
        }
    }

    private static boolean isEditableType(int dataType) {
        return dataType == 0x03 || dataType == 0x12 || dataType == 0x10
                || dataType == 0x11 || dataType == 0x04 || dataType == 0x01
                || dataType == 0x02 || (dataType >= 0x1c && dataType <= 0x1f);
    }

    private static String formatAttrValue(Pool pool, int dataType, int data) {
        switch (dataType) {
            case 0x03: return pool.stringAt(data);
            case 0x10: return Integer.toString(data);
            case 0x11: return "0x" + Integer.toHexString(data);
            case 0x12: return data != 0 ? "true" : "false";
            case 0x04: return Float.toString(Float.intBitsToFloat(data));
            case 0x01: return "@0x" + Integer.toHexString(data);
            case 0x02: return "?0x" + Integer.toHexString(data);
            case 0x1c: case 0x1d: case 0x1e: case 0x1f:
                return String.format("#%08X", data);
            case 0x00: return "";
            default: return "0x" + Integer.toHexString(data);
        }
    }

    private static int parseAttrValue(int dataType, String v) throws IOException {
        try {
            switch (dataType) {
                case 0x12:
                    if ("true".equalsIgnoreCase(v) || "1".equals(v)) return -1;
                    if ("false".equalsIgnoreCase(v) || "0".equals(v)) return 0;
                    throw new IOException("Nilai boolean harus true/false: " + v);
                case 0x10:
                    return Integer.parseInt(v);
                case 0x11: case 0x01: case 0x02: {
                    String h = v;
                    if (h.startsWith("@") || h.startsWith("?")) h = h.substring(1);
                    if (h.startsWith("0x") || h.startsWith("0X")) h = h.substring(2);
                    return (int) Long.parseLong(h, 16);
                }
                case 0x04:
                    return Float.floatToIntBits(Float.parseFloat(v));
                case 0x1c: case 0x1d: case 0x1e: case 0x1f: {
                    String h = v.startsWith("#") ? v.substring(1) : v;
                    if (h.length() == 6) h = "FF" + h;
                    if (h.length() != 8) {
                        throw new IOException("Warna harus #RRGGBB atau #AARRGGBB: " + v);
                    }
                    return (int) Long.parseLong(h, 16);
                }
                default:
                    throw new IOException("Tipe nilai 0x"
                            + Integer.toHexString(dataType) + " tidak bisa diedit");
            }
        } catch (NumberFormatException e) {
            throw new IOException("Nilai tidak valid untuk tipe 0x"
                    + Integer.toHexString(dataType) + ": " + v);
        }
    }

    /** Offset atribut (elementOrdinal, attrIndex), atau -1. */
    private static int findAttrOffset(byte[] data, Pool pool,
            int elementOrdinal, int attrIndex) {
        int ordinal = -1;
        int p = pool.end;
        while (p + 8 <= data.length) {
            int type = getShort(data, p);
            int size = getInt(data, p + 4);
            if (size < 8 || p + size > data.length) break;
            if (type == 0x0102) {
                ordinal++;
                if (ordinal == elementOrdinal) {
                    int headerSize = getShort(data, p + 2);
                    int attrStart = getShort(data, p + 24);
                    int attrSize = getShort(data, p + 26);
                    int attrCount = getShort(data, p + 28);
                    if (attrSize < 20) attrSize = 20;
                    if (attrIndex < 0 || attrIndex >= attrCount) return -1;
                    int ao = p + headerSize + attrStart + attrIndex * attrSize;
                    return (ao + 20 <= p + size) ? ao : -1;
                }
            }
            p += size;
        }
        return -1;
    }

    // ---- string pool ----

    private static class Pool {
        List<String> strings = new ArrayList<String>();
        boolean utf8;
        int end; // offset akhir chunk string pool
        int chunkSize;

        int indexOf(String s) {
            for (int i = 0; i < strings.size(); i++) {
                if (strings.get(i).equals(s)) return i;
            }
            return -1;
        }

        String stringAt(int idx) {
            if (idx < 0 || idx >= strings.size()) return "";
            return strings.get(idx);
        }
    }

    private static Pool parsePool(byte[] data) throws IOException {
        if (data.length < 16) throw new IOException("Manifest AXML terpotong");
        int pos = 8;
        if (pos + 8 > data.length) {
            throw new IOException("Manifest AXML terpotong (tidak ada string pool)");
        }
        int chunkType = getShort(data, pos);
        if (chunkType != 0x0001) {
            throw new IOException("Manifest AXML: chunk pertama bukan string pool (0x"
                    + Integer.toHexString(chunkType) + ")");
        }
        int chunkSize = getInt(data, pos + 4);
        if (chunkSize < 28 || pos + chunkSize > data.length) {
            throw new IOException("Manifest AXML: string pool terpotong");
        }
        int stringCount = getInt(data, pos + 8);
        int styleCount = getInt(data, pos + 12);
        if (styleCount != 0) {
            throw new IOException("Manifest AXML: string pool punya style ("
                    + styleCount + ") — tidak didukung editor ini");
        }
        int flags = getInt(data, pos + 16);
        int stringsStart = getInt(data, pos + 20);
        Pool pool = new Pool();
        pool.utf8 = (flags & 0x100) != 0;
        pool.chunkSize = chunkSize;
        pool.end = pos + chunkSize;
        int offsetsBase = pos + 28;
        int dataBase = pos + stringsStart;
        for (int i = 0; i < stringCount; i++) {
            int off = getInt(data, offsetsBase + i * 4);
            pool.strings.add(readAxmlString(data, dataBase + off, pool.utf8));
        }
        return pool;
    }

    /**
     * Rebuild string pool dengan string tambahan di akhir. Offset string
     * lama TIDAK berubah (data lama disalin utuh); string baru mendapat
     * index = jumlah lama. Semua chunk setelah pool bergeser sejauh
     * pertumbuhan pool — file size header diperbarui.
     */
    private static byte[] rebuildPoolWith(byte[] data, Pool pool, List<String> add)
            throws IOException {
        List<String> all = new ArrayList<String>(pool.strings);
        all.addAll(add);
        int newCount = all.size();
        // Encode semua string ulang dalam encoding pool yang sama.
        List<byte[]> encoded = new ArrayList<byte[]>(newCount);
        int dataLen = 0;
        for (int i = 0; i < newCount; i++) {
            byte[] e = encodeAxmlString(all.get(i), pool.utf8);
            encoded.add(e);
            dataLen += e.length;
        }
        int newStringsStart = 28 + 4 * newCount;
        int newChunkSize = newStringsStart + dataLen;
        // aapt2/libandroidfw MENOLAK chunk yang ukurannya bukan kelipatan
        // 4 ("not on an integer boundary") — pad ujung data dengan nol
        // (di luar string terakhir, jadi tidak mengubah offset apa pun).
        // Pool asli juga punya padding seperti ini di ujung datanya.
        int pad = (4 - (newChunkSize & 3)) & 3;
        newChunkSize += pad;
        int delta = newChunkSize - pool.chunkSize;
        byte[] out = new byte[data.length + delta];
        // Header file (8 byte): magic + ukuran baru.
        System.arraycopy(data, 0, out, 0, 8);
        putInt(out, 4, data.length + delta);
        // Chunk string pool baru.
        int pos = 8;
        putShort(out, pos, 0x0001);
        putShort(out, pos + 2, 28);
        putInt(out, pos + 4, newChunkSize);
        putInt(out, pos + 8, newCount);
        putInt(out, pos + 12, 0); // styleCount
        putInt(out, pos + 16, pool.utf8 ? 0x100 : 0x000); // flags
        putInt(out, pos + 20, newStringsStart);
        putInt(out, pos + 24, 0); // stylesStart
        int off = 0;
        for (int i = 0; i < newCount; i++) {
            putInt(out, pos + 28 + i * 4, off);
            off += encoded.get(i).length;
        }
        int dp = pos + newStringsStart;
        for (int i = 0; i < newCount; i++) {
            System.arraycopy(encoded.get(i), 0, out, dp, encoded.get(i).length);
            dp += encoded.get(i).length;
        }
        // Sisa file setelah pool lama, disalin utuh (bergeser sejauh delta).
        System.arraycopy(data, pool.end, out, pool.end + delta, data.length - pool.end);
        return out;
    }

    // ---- sisip atribut ----

    /**
     * Sisip satu atribut (20/attrSize byte) di akhir daftar atribut
     * elemen di offset {@code elPos}. Chunk membesar, ekor file bergeser.
     * v4.12: varian bertipe (dipakai atribut boolean — rawValue -1,
     * dataType TYPE_BOOLEAN; fixClassIndex hanya untuk android:name).
     */
    private static byte[] insertAttribute(byte[] data, int elPos, int elSize,
            int aBase, int attrCount, int attrSize,
            int androidNsIdx, int nameIdx, int stubIdx) throws IOException {
        return insertAttributeTyped(data, elPos, elSize, aBase, attrCount, attrSize,
                androidNsIdx, nameIdx, stubIdx, 0x03, stubIdx, true);
    }

    private static byte[] insertAttributeTyped(byte[] data, int elPos, int elSize,
            int aBase, int attrCount, int attrSize,
            int nsIdx, int nameIdx, int rawValueIdx, int dataType, int dataValue,
            boolean fixClassIndex) throws IOException {
        int insertAt = aBase + attrCount * attrSize;
        if (insertAt > elPos + elSize || insertAt > data.length) {
            throw new IOException("Posisi sisip atribut di luar elemen application");
        }
        byte[] out = new byte[data.length + attrSize];
        System.arraycopy(data, 0, out, 0, insertAt);
        // Atribut baru: ns, name, rawValue, typedValue(size=8, res0=0,
        // dataType, data).
        putInt(out, insertAt, nsIdx);
        putInt(out, insertAt + 4, nameIdx);
        putInt(out, insertAt + 8, rawValueIdx);
        putShort(out, insertAt + 12, 8);
        out[insertAt + 14] = 0;
        out[insertAt + 15] = (byte) dataType;
        putInt(out, insertAt + 16, dataValue);
        for (int i = 20; i < attrSize; i++) out[insertAt + i] = 0;
        System.arraycopy(data, insertAt, out, insertAt + attrSize, data.length - insertAt);
        // Perbarui ukuran chunk + jumlah atribut + ukuran file.
        putInt(out, elPos + 4, elSize + attrSize);
        putShort(out, elPos + 28, attrCount + 1);
        putInt(out, 4, data.length + attrSize);
        // classIndex (offset +32): bila kosong (0xFFFF), isi dengan
        // index atribut baru — aapt2 memakai ini untuk android:name.
        if (fixClassIndex && getShort(out, elPos + 32) == 0xFFFF) {
            putShort(out, elPos + 32, attrCount);
        }
        return out;
    }

    // ---- helper baca manifest ----

    private static String findPackageName(byte[] data, Pool pool) throws IOException {
        int p = pool.end;
        while (p + 8 <= data.length) {
            int type = getShort(data, p);
            int size = getInt(data, p + 4);
            if (size < 8 || p + size > data.length) break;
            if (type == 0x0102 && "manifest".equals(pool.stringAt(getInt(data, p + 20)))) {
                int headerSize = getShort(data, p + 2);
                int attrStart = getShort(data, p + 24);
                int attrSize = getShort(data, p + 26);
                int attrCount = getShort(data, p + 28);
                if (attrSize < 20) attrSize = 20;
                int aBase = p + headerSize + attrStart;
                int pkgIdx = pool.indexOf("package");
                for (int j = 0; j < attrCount; j++) {
                    int ao = aBase + j * attrSize;
                    if (ao + 20 > p + size) break;
                    // Atribut "package" tidak punya namespace (ns = -1).
                    if (getInt(data, ao) == -1 && getInt(data, ao + 4) == pkgIdx) {
                        int dataType = data[ao + 15] & 0xFF;
                        if (dataType == 0x03) {
                            return pool.stringAt(getInt(data, ao + 16));
                        }
                    }
                }
                return "";
            }
            p += size;
        }
        return "";
    }

    private static String resolveClassName(String val, String pkg) {
        if (val == null || val.length() == 0) return "";
        if (val.startsWith(".")) return (pkg == null) ? val.substring(1) : pkg + val;
        if (val.indexOf('.') < 0) return (pkg == null) ? val : pkg + "." + val;
        return val;
    }

    // ---- codec string AXML (pola yang sama seperti DexObfuscator) ----

    private static String readAxmlString(byte[] data, int off, boolean utf8)
            throws IOException {
        if (off < 0 || off + 2 > data.length) {
            throw new IOException("Offset string AXML di luar file: " + off);
        }
        if (utf8) {
            int[] l1 = readMutf8Length(data, off); // panjang UTF-16 (abaikan)
            int p = off + l1[1];
            int[] l2 = readMutf8Length(data, p); // panjang byte
            p += l2[1];
            int len = l2[0];
            if (p + len > data.length) {
                throw new IOException("String UTF-8 AXML terpotong");
            }
            return new String(data, p, len, StandardCharsets.UTF_8);
        } else {
            int p = off;
            int len = (data[p] & 0xFF) | ((data[p + 1] & 0xFF) << 8);
            p += 2;
            if ((len & 0x8000) != 0) {
                if (p + 2 > data.length) {
                    throw new IOException("String UTF-16 AXML terpotong");
                }
                int lo = (data[p] & 0xFF) | ((data[p + 1] & 0xFF) << 8);
                len = ((len & 0x7FFF) << 16) | lo;
                p += 2;
            }
            if (p + len * 2 > data.length) {
                throw new IOException("String UTF-16 AXML terpotong");
            }
            return new String(data, p, len * 2, StandardCharsets.UTF_16LE);
        }
    }

    private static int[] readMutf8Length(byte[] d, int p) throws IOException {
        if (p >= d.length) throw new IOException("String AXML terpotong");
        int b0 = d[p] & 0xFF;
        if ((b0 & 0x80) == 0) return new int[]{b0, 1};
        if (p + 1 >= d.length) throw new IOException("String AXML terpotong");
        return new int[]{((b0 & 0x7F) << 8) | (d[p + 1] & 0xFF), 2};
    }

    /** Encode satu string AXML dalam encoding pool (UTF-8/MUTF-8 atau UTF-16). */
    private static byte[] encodeAxmlString(String s, boolean utf8) throws IOException {
        if (utf8) {
            byte[] bytes = s.getBytes(StandardCharsets.UTF_8);
            int utf16Len = s.length();
            if (utf16Len > 0x7FFF || bytes.length > 0x7FFF) {
                throw new IOException("String terlalu panjang untuk pool AXML: " + s);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            writeMutf8Length(out, utf16Len);
            writeMutf8Length(out, bytes.length);
            out.write(bytes);
            out.write(0);
            return out.toByteArray();
        } else {
            byte[] bytes = s.getBytes(StandardCharsets.UTF_16LE);
            int utf16Len = s.length();
            if (utf16Len > 0x7FFF) {
                throw new IOException("String terlalu panjang untuk pool AXML: " + s);
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write(utf16Len & 0xFF);
            out.write((utf16Len >> 8) & 0xFF);
            out.write(bytes);
            out.write(0);
            out.write(0);
            return out.toByteArray();
        }
    }

    private static void writeMutf8Length(ByteArrayOutputStream out, int len) {
        if (len < 0x80) {
            out.write(len);
        } else {
            out.write(0x80 | ((len >> 8) & 0x7F));
            out.write(len & 0xFF);
        }
    }

    // ---- akses little-endian ----

    private static int getShort(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8);
    }

    private static int getInt(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8)
                | ((d[p + 2] & 0xFF) << 16) | ((d[p + 3] & 0xFF) << 24);
    }

    private static void putShort(byte[] d, int p, int v) {
        d[p] = (byte) (v & 0xFF);
        d[p + 1] = (byte) ((v >> 8) & 0xFF);
    }

    private static void putInt(byte[] d, int p, int v) {
        d[p] = (byte) (v & 0xFF);
        d[p + 1] = (byte) ((v >> 8) & 0xFF);
        d[p + 2] = (byte) ((v >> 16) & 0xFF);
        d[p + 3] = (byte) ((v >> 24) & 0xFF);
    }
}
