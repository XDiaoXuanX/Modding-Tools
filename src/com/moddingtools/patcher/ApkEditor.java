package com.moddingtools.patcher;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import org.jf.dexlib2.Opcodes;
import org.jf.dexlib2.dexbacked.DexBackedDexFile;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.Method;
import org.jf.dexlib2.iface.MethodImplementation;
import org.jf.dexlib2.iface.MethodParameter;
import org.jf.dexlib2.iface.instruction.Instruction;
import org.jf.dexlib2.iface.instruction.ReferenceInstruction;
import org.jf.dexlib2.iface.reference.StringReference;

/**
 * Logika murni layar "Editor APK" (v4.15): daftar file di dalam APK,
 * telusuri .dex (class/method/string), dan editor hex. Edit-nya sendiri
 * memakai komponen yang sudah ada: DexObfuscator.replaceConstString
 * (const-string), AxmlEditor/AxmlDecoder (.xml biner), ArscEditor
 * (resources.arsc), ToolLain.rebuildWithReplacements + ApkSigner
 * (simpan hasil). Implementasi sendiri meniru cara kerja editor
 * MP-Manager — BUKAN kode MP-Manager (GPL-3.0).
 *
 * Batas jujur: edit dex dibatasi nilai const-string (+ nilai awal
 * field String); instruksi smali tidak ditulis ulang bebas.
 */
public final class ApkEditor {

    private ApkEditor() {}

    public static final int KIND_DEX = 0;
    public static final int KIND_XML = 1;   // AXML biner
    public static final int KIND_ARSC = 2;
    public static final int KIND_OTHER = 3; // editor hex

    /** Satu file di dalam APK. */
    public static class EntryInfo {
        public String name = "";
        public long size = -1;
        public int kind = KIND_OTHER;
    }

    /** Daftar file APK (tanpa direktori), urutan nama. */
    public static List<EntryInfo> listEntries(File apk) throws IOException {
        List<EntryInfo> out = new ArrayList<EntryInfo>();
        ZipFile zf = new ZipFile(apk);
        try {
            Enumeration<? extends ZipEntry> en = zf.entries();
            while (en.hasMoreElements()) {
                ZipEntry ze = en.nextElement();
                if (ze.isDirectory()) continue;
                EntryInfo e = new EntryInfo();
                e.name = ze.getName();
                e.size = ze.getSize();
                e.kind = classify(e.name);
                if (e.kind == KIND_XML && !isBinaryXml(zf, ze)) {
                    e.kind = KIND_OTHER; // XML teks biasa -> hex
                }
                out.add(e);
            }
        } finally {
            zf.close();
        }
        Collections.sort(out, new Comparator<EntryInfo>() {
            @Override public int compare(EntryInfo a, EntryInfo b) {
                return a.name.compareToIgnoreCase(b.name);
            }
        });
        return out;
    }

    static int classify(String name) {
        String n = name.toLowerCase(java.util.Locale.US);
        if (n.endsWith(".dex")) return KIND_DEX;
        if (n.equals("resources.arsc")) return KIND_ARSC;
        if (n.endsWith(".xml")) return KIND_XML;
        return KIND_OTHER;
    }

    private static boolean isBinaryXml(ZipFile zf, ZipEntry ze) {
        InputStream in = null;
        try {
            in = zf.getInputStream(ze);
            byte[] magic = new byte[4];
            int read = 0;
            while (read < 4) {
                int r = in.read(magic, read, 4 - read);
                if (r < 0) break;
                read += r;
            }
            // AXML biner: 03 00 08 00 (0x00080003 little-endian).
            return read == 4 && magic[0] == 0x03 && magic[1] == 0x00
                    && magic[2] == 0x08 && magic[3] == 0x00;
        } catch (Exception e) {
            return false;
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignored) {}
        }
    }

    // ---- telusuri dex ----

    public static class ClassInfo {
        public String type = "";     // descriptor, mis. Lcom/foo/Bar;
        public String dotName = "";  // com.foo.Bar
        public int methodCount;
        public int fieldCount;
    }

    /** Class dalam dex yang cocok query (kosong = semua), maks limit. */
    public static List<ClassInfo> listClasses(byte[] dex, String query, int limit)
            throws IOException {
        DexBackedDexFile file = loadDex(dex);
        String q = (query == null) ? "" : query.trim().toLowerCase(java.util.Locale.US);
        List<ClassInfo> out = new ArrayList<ClassInfo>();
        for (ClassDef cd : file.getClasses()) {
            String dot = toDotName(cd.getType());
            if (q.length() > 0 && dot.toLowerCase(java.util.Locale.US).indexOf(q) < 0) {
                continue;
            }
            ClassInfo c = new ClassInfo();
            c.type = cd.getType();
            c.dotName = dot;
            c.methodCount = count(cd.getMethods());
            c.fieldCount = count(cd.getFields());
            out.add(c);
            if (limit > 0 && out.size() >= limit) break;
        }
        return out;
    }

    /** Tanda tangan method satu class: "nama(param)ret". */
    public static List<String> listMethods(byte[] dex, String classType)
            throws IOException {
        DexBackedDexFile file = loadDex(dex);
        List<String> out = new ArrayList<String>();
        for (ClassDef cd : file.getClasses()) {
            if (!cd.getType().equals(classType)) continue;
            for (Method m : cd.getMethods()) {
                StringBuilder sb = new StringBuilder();
                sb.append(m.getName()).append('(');
                boolean first = true;
                for (MethodParameter p : m.getParameters()) {
                    if (!first) sb.append(", ");
                    sb.append(shortType(p.getType()));
                    first = false;
                }
                sb.append(')').append(shortType(m.getReturnType()));
                out.add(sb.toString());
            }
            break;
        }
        Collections.sort(out);
        return out;
    }

    public static class StringInfo {
        public String value = "";
        public int occurrences; // instruksi const-string memakai nilai ini
    }

    /**
     * Nilai const-string unik dalam dex yang cocok query, beserta jumlah
     * kemunculannya. Urutan: kemunculan terbanyak dulu, lalu alfabet.
     */
    public static List<StringInfo> listStrings(byte[] dex, String query, int limit)
            throws IOException {
        DexBackedDexFile file = loadDex(dex);
        Map<String, Integer> counts = new HashMap<String, Integer>();
        for (ClassDef cd : file.getClasses()) {
            for (Method m : cd.getMethods()) {
                MethodImplementation impl = m.getImplementation();
                if (impl == null) continue;
                for (Instruction insn : impl.getInstructions()) {
                    if (insn instanceof ReferenceInstruction) {
                        org.jf.dexlib2.iface.reference.Reference ref =
                                ((ReferenceInstruction) insn).getReference();
                        if (ref instanceof StringReference) {
                            String v = ((StringReference) ref).getString();
                            Integer c = counts.get(v);
                            counts.put(v, c == null ? 1 : c + 1);
                        }
                    }
                }
            }
        }
        String q = (query == null) ? "" : query.trim().toLowerCase(java.util.Locale.US);
        List<StringInfo> out = new ArrayList<StringInfo>();
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            if (q.length() > 0
                    && e.getKey().toLowerCase(java.util.Locale.US).indexOf(q) < 0) {
                continue;
            }
            StringInfo s = new StringInfo();
            s.value = e.getKey();
            s.occurrences = e.getValue();
            out.add(s);
        }
        Collections.sort(out, new Comparator<StringInfo>() {
            @Override public int compare(StringInfo a, StringInfo b) {
                if (a.occurrences != b.occurrences) {
                    return b.occurrences - a.occurrences;
                }
                return a.value.compareTo(b.value);
            }
        });
        if (limit > 0 && out.size() > limit) {
            return new ArrayList<StringInfo>(out.subList(0, limit));
        }
        return out;
    }

    static DexBackedDexFile loadDex(byte[] dexBytes) throws IOException {
        DexInfo.requireDex(dexBytes, "dex input");
        String version = "";
        if (dexBytes.length >= 7 && dexBytes[0] == 'd'
                && dexBytes[1] == 'e' && dexBytes[2] == 'x') {
            version = new String(new byte[]{dexBytes[4], dexBytes[5], dexBytes[6]},
                    StandardCharsets.UTF_8);
        }
        Opcodes opcodes;
        try {
            opcodes = Opcodes.forDexVersion(Integer.parseInt(version));
        } catch (Exception e) {
            int api = 28;
            if ("035".equals(version)) api = 24;
            else if ("037".equals(version)) api = 26;
            else if ("039".equals(version)) api = 33;
            opcodes = Opcodes.forApi(api);
        }
        return new DexBackedDexFile(opcodes, dexBytes);
    }

    private static int count(Iterable<?> it) {
        int n = 0;
        for (Object ignored : it) n++;
        return n;
    }

    static String toDotName(String descriptor) {
        String n = descriptor;
        if (n.startsWith("L")) n = n.substring(1);
        if (n.endsWith(";")) n = n.substring(0, n.length() - 1);
        return n.replace('/', '.');
    }

    private static String shortType(String desc) {
        if (desc == null) return "?";
        int dims = 0;
        while (dims < desc.length() && desc.charAt(dims) == '[') dims++;
        String base = desc.substring(dims);
        String name;
        if (base.startsWith("L") && base.endsWith(";")) {
            String dot = toDotName(base);
            int dotIdx = dot.lastIndexOf('.');
            name = (dotIdx >= 0) ? dot.substring(dotIdx + 1) : dot;
        } else if (base.equals("V")) name = "void";
        else if (base.equals("Z")) name = "boolean";
        else if (base.equals("B")) name = "byte";
        else if (base.equals("C")) name = "char";
        else if (base.equals("S")) name = "short";
        else if (base.equals("I")) name = "int";
        else if (base.equals("J")) name = "long";
        else if (base.equals("F")) name = "float";
        else if (base.equals("D")) name = "double";
        else name = base;
        StringBuilder sb = new StringBuilder(name);
        for (int i = 0; i < dims; i++) sb.append("[]");
        return sb.toString();
    }

    // ---- editor hex ----

    /** Dump hex: "00000000  50 4B 03 04 ...  |PK..|", 16 byte/baris. */
    public static String formatHex(byte[] data, int offset, int length) {
        if (data == null || offset < 0 || offset >= data.length || length <= 0) {
            return "";
        }
        int end = Math.min(data.length, offset + length);
        StringBuilder out = new StringBuilder();
        for (int base = offset; base < end; base += 16) {
            out.append(String.format("%08X  ", base));
            StringBuilder ascii = new StringBuilder();
            for (int i = 0; i < 16; i++) {
                int pos = base + i;
                if (pos < end) {
                    int b = data[pos] & 0xFF;
                    out.append(String.format("%02X ", b));
                    ascii.append(b >= 32 && b < 127 ? (char) b : '.');
                } else {
                    out.append("   ");
                }
                if (i == 7) out.append(' ');
            }
            out.append(" |").append(ascii).append("|\n");
        }
        return out.toString();
    }

    /**
     * Terapkan patch hex di offset: hexBytes = digit hex (spasi boleh),
     * jumlah byte genap, tidak boleh melewati akhir file. Mengembalikan
     * salinan baru; data asli tidak diubah.
     */
    public static byte[] applyHexPatch(byte[] data, int offset, String hexBytes)
            throws IOException {
        if (data == null) throw new IOException("Data kosong");
        if (hexBytes == null) throw new IOException("Byte hex kosong");
        String h = hexBytes.replaceAll("\\s+", "");
        if (h.length() == 0 || (h.length() & 1) != 0) {
            throw new IOException("Byte hex harus genap dan tidak kosong: " + hexBytes);
        }
        int n = h.length() / 2;
        if (offset < 0 || offset + n > data.length) {
            throw new IOException("Patch hex di luar file (offset " + offset
                    + ", " + n + " byte, ukuran file " + data.length + ")");
        }
        byte[] out = data.clone();
        for (int i = 0; i < n; i++) {
            int hi = Character.digit(h.charAt(i * 2), 16);
            int lo = Character.digit(h.charAt(i * 2 + 1), 16);
            if (hi < 0 || lo < 0) {
                throw new IOException("Bukan digit hex: " + hexBytes);
            }
            out[offset + i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }

    /** Baca byte hex di offset sebagai teks "50 4B 03 04" (untuk dialog). */
    public static String hexAt(byte[] data, int offset, int length) {
        if (data == null || offset < 0 || offset >= data.length) return "";
        int end = Math.min(data.length, offset + Math.max(0, length));
        StringBuilder sb = new StringBuilder();
        for (int i = offset; i < end; i++) {
            if (i > offset) sb.append(' ');
            sb.append(String.format("%02X", data[i] & 0xFF));
        }
        return sb.toString();
    }
}
