package com.moddingtools.patcher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jf.dexlib2.Format;
import org.jf.dexlib2.Opcode;
import org.jf.dexlib2.Opcodes;
import org.jf.dexlib2.dexbacked.DexBackedDexFile;
import org.jf.dexlib2.iface.Annotation;
import org.jf.dexlib2.iface.AnnotationElement;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.ExceptionHandler;
import org.jf.dexlib2.iface.Field;
import org.jf.dexlib2.iface.Method;
import org.jf.dexlib2.iface.MethodImplementation;
import org.jf.dexlib2.iface.MethodParameter;
import org.jf.dexlib2.iface.TryBlock;
import org.jf.dexlib2.iface.debug.DebugItem;
import org.jf.dexlib2.iface.instruction.DualReferenceInstruction;
import org.jf.dexlib2.iface.instruction.FiveRegisterInstruction;
import org.jf.dexlib2.iface.instruction.Instruction;
import org.jf.dexlib2.iface.instruction.NarrowLiteralInstruction;
import org.jf.dexlib2.iface.instruction.OffsetInstruction;
import org.jf.dexlib2.iface.instruction.OneRegisterInstruction;
import org.jf.dexlib2.iface.instruction.ReferenceInstruction;
import org.jf.dexlib2.iface.instruction.RegisterRangeInstruction;
import org.jf.dexlib2.iface.instruction.ThreeRegisterInstruction;
import org.jf.dexlib2.iface.instruction.TwoRegisterInstruction;
import org.jf.dexlib2.iface.instruction.VariableRegisterInstruction;
import org.jf.dexlib2.iface.instruction.VerificationErrorInstruction;
import org.jf.dexlib2.iface.instruction.WideLiteralInstruction;
import org.jf.dexlib2.iface.instruction.formats.ArrayPayload;
import org.jf.dexlib2.iface.instruction.formats.Instruction20bc;
import org.jf.dexlib2.iface.instruction.formats.Instruction22cs;
import org.jf.dexlib2.iface.instruction.formats.Instruction35mi;
import org.jf.dexlib2.iface.instruction.formats.Instruction35ms;
import org.jf.dexlib2.iface.instruction.formats.Instruction3rmi;
import org.jf.dexlib2.iface.instruction.formats.Instruction3rms;
import org.jf.dexlib2.iface.instruction.formats.Instruction45cc;
import org.jf.dexlib2.iface.instruction.formats.Instruction4rcc;
import org.jf.dexlib2.iface.instruction.formats.PackedSwitchPayload;
import org.jf.dexlib2.iface.instruction.formats.SparseSwitchPayload;
import org.jf.dexlib2.iface.reference.CallSiteReference;
import org.jf.dexlib2.iface.reference.FieldReference;
import org.jf.dexlib2.iface.reference.MethodHandleReference;
import org.jf.dexlib2.iface.reference.MethodProtoReference;
import org.jf.dexlib2.iface.reference.MethodReference;
import org.jf.dexlib2.iface.reference.Reference;
import org.jf.dexlib2.iface.reference.StringReference;
import org.jf.dexlib2.iface.reference.TypeReference;
import org.jf.dexlib2.iface.value.AnnotationEncodedValue;
import org.jf.dexlib2.iface.value.ArrayEncodedValue;
import org.jf.dexlib2.iface.value.BooleanEncodedValue;
import org.jf.dexlib2.iface.value.ByteEncodedValue;
import org.jf.dexlib2.iface.value.CharEncodedValue;
import org.jf.dexlib2.iface.value.DoubleEncodedValue;
import org.jf.dexlib2.iface.value.EncodedValue;
import org.jf.dexlib2.iface.value.EnumEncodedValue;
import org.jf.dexlib2.iface.value.FieldEncodedValue;
import org.jf.dexlib2.iface.value.FloatEncodedValue;
import org.jf.dexlib2.iface.value.IntEncodedValue;
import org.jf.dexlib2.iface.value.LongEncodedValue;
import org.jf.dexlib2.iface.value.MethodEncodedValue;
import org.jf.dexlib2.iface.value.MethodHandleEncodedValue;
import org.jf.dexlib2.iface.value.MethodTypeEncodedValue;
import org.jf.dexlib2.iface.value.ShortEncodedValue;
import org.jf.dexlib2.iface.value.StringEncodedValue;
import org.jf.dexlib2.iface.value.TypeEncodedValue;
import org.jf.dexlib2.immutable.ImmutableAnnotation;
import org.jf.dexlib2.immutable.ImmutableAnnotationElement;
import org.jf.dexlib2.immutable.ImmutableMethodParameter;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction22cs;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction35mi;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction35ms;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction3rmi;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction3rms;
import org.jf.dexlib2.immutable.instruction.ImmutableInstructionFactory;
import org.jf.dexlib2.immutable.reference.ImmutableCallSiteReference;
import org.jf.dexlib2.immutable.reference.ImmutableFieldReference;
import org.jf.dexlib2.immutable.reference.ImmutableMethodHandleReference;
import org.jf.dexlib2.immutable.reference.ImmutableMethodProtoReference;
import org.jf.dexlib2.immutable.reference.ImmutableMethodReference;
import org.jf.dexlib2.immutable.reference.ImmutableReference;
import org.jf.dexlib2.immutable.value.ImmutableAnnotationEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableArrayEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableEncodedValueFactory;
import org.jf.dexlib2.immutable.value.ImmutableEnumEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableFieldEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableMethodEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableMethodHandleEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableMethodTypeEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableStringEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableTypeEncodedValue;
import org.jf.dexlib2.base.BaseExceptionHandler;
import org.jf.dexlib2.builder.instruction.BuilderInstruction20bc;
import org.jf.dexlib2.builder.instruction.BuilderInstruction21c;
import org.jf.dexlib2.builder.instruction.BuilderInstruction22c;
import org.jf.dexlib2.builder.instruction.BuilderInstruction31c;
import org.jf.dexlib2.builder.instruction.BuilderInstruction35c;
import org.jf.dexlib2.builder.instruction.BuilderInstruction3rc;
import org.jf.dexlib2.builder.instruction.BuilderInstruction45cc;
import org.jf.dexlib2.builder.instruction.BuilderInstruction4rcc;
import org.jf.dexlib2.writer.builder.BuilderMethodHandleReference;
import org.jf.dexlib2.writer.builder.BuilderReference;
import org.jf.dexlib2.writer.builder.DexBuilder;
import org.jf.dexlib2.writer.io.MemoryDataStore;

/**
 * Obfuscator .dex — Protector v2.6 BAGIAN 1A (BUKAN menjalankan R8;
 * R8 tidak bisa jalan di HP). Rename identifier di file .dex dengan
 * dexlib2 2.5.2 (DexBackedDexFile -> peta rename global -> DexBuilder):
 * nama class/method/field didefinisikan di dex diganti nama pendek yang
 * deterministik, SEMUA referensi ditulis ulang secara konsisten.
 *
 * ATURAN RENAME:
 *  - Rename HANYA class yang DIDEFINISIKAN di dex yang didaftarkan
 *    (class_defs). Referensi ke class luar (android.*, java.*, dsb.
 *    yang tidak didefinisikan) dibiarkan apa adanya.
 *  - Nama class baru deterministik dan pendek (a, b, c, ..., aa, ab,
 *    ...) dalam urutan descriptor terurut. Semua class rename masuk
 *    paket default (L&lt;nama&gt;;). Nama baru tidak pernah bertabrakan
 *    dengan descriptor yang dipertahankan (class keep + tipe luar).
 *  - Nama method baru ditentukan GLOBAL per (nama + proto) dan nama
 *    field baru GLOBAL per (nama + tipe), supaya override antar class
 *    tetap konsisten (superclass dan subclass dapat nama baru sama).
 *  - KEEP (jangan rename):
 *      * semua class di keepClassDotNames (BESERTA semua nama method
 *        dan field milik class itu — framework memanggilnya by name);
 *      * class yang punya method native (keep NAMA CLASS + nama
 *        method native-nya — JNI dicari by name);
 *      * method valueOf/values pada enum;
 *      * field CREATOR dan serialVersionUID;
 *      * constructor &lt;init&gt;/&lt;clinit&gt; (namanya wajib tetap);
 *      * method yang meng-override method class LUAR (terdeteksi dari
 *        method ref ke class yang tidak didefinisikan dengan
 *        nama+proto sama) — plus daftar nama callback lifecycle
 *        Android (onCreate, onClick, run, ...) sebagai jaring
 *        pengaman, karena framework memanggilnya by name;
 *      * bila satu nama method/field di-keep di satu tempat, nama itu
 *        di-keep GLOBAL (konservatif tapi aman).
 *  - Referensi method/field yang menamai method/field WARISAN dari
 *    class luar TIDAK di-rename: sebelum me-rename sebuah ref,
 *    dicek apakah (nama+proto) didefinisikan di class ref itu atau di
 *    superclass/interface-nya yang terdefinisi; bila tidak (berasal
 *    dari class luar), namanya dipertahankan.
 *  - Ditulis ulang: type list, proto (return + param), method/field
 *    refs, annotation (tipe + encoded value yang merujuk class/
 *    method/field), class data, static field initial values, dan
 *    try/catch handler. String di dalam anotasi Signature ditulis
 *    ulang descriptor-nya. Debug info DIBUANG (seperti R8) — line
 *    number hilang, perilaku runtime tidak berubah.
 *  - Tiap dex hasil divalidasi dengan DexInfo.requireDex + parse
 *    SEBELUM dikembalikan; bila gagal, lempar IOException (jangan
 *    kembalikan dex rusak).
 *
 * BATAS YANG DIKETAHUI (jujur):
 *  - String biasa (bukan anotasi) TIDAK ditulis ulang: Class.forName,
 *    refleksi by name, dan string yang berisi nama class tetap berisi
 *    nama lama. Kode yang memakai refleksi by name bisa rusak.
 *  - Generic signature di luar anotasi Signature tidak ada; isi
 *    string Signature ditulis ulang, tapi bila ada string lain yang
 *    berisi descriptor, tidak diubah.
 *  - Konstruksi dex 038+ (invoke-custom / call site, const-method-
 *    handle / const-method-type, invoke-polymorphic) diimplementasi
 *    tapi BELUM teruji — dex MBS 1.0.9 versi 037 tidak mengandungnya.
 *  - Dex hasil ditulis ulang penuh oleh DexBuilder (bukan byte-
 *    identik): urutan string/type/id diurutkan ulang, debug info
 *    hilang. Itu normal dan valid.
 *  - Rename antar-dex hanya konsisten untuk dex yang didaftarkan
 *    dalam SATU Session yang sama.
 */
public final class DexObfuscator {

    private static final int ACC_NATIVE = 0x100;
    private static final int ACC_ENUM = 0x4000;

    /** Nama method callback Android yang dipanggil framework by name — jaring pengaman. */
    private static final String[] LIFECYCLE_METHOD_NAMES = {
        "onCreate", "onStart", "onResume", "onPause", "onStop", "onDestroy",
        "onRestart", "onNewIntent", "onSaveInstanceState", "onRestoreInstanceState",
        "onBackPressed", "onActivityResult", "onRequestPermissionsResult",
        "onConfigurationChanged", "onLowMemory", "onTrimMemory",
        "onCreateView", "onViewCreated", "onDestroyView", "onAttach", "onDetach",
        "onActivityCreated", "onCreateOptionsMenu", "onOptionsItemSelected",
        "onBind", "onUnbind", "onRebind", "onReceive", "onHandleIntent",
        "onClick", "onLongClick", "onTouch", "onKeyDown", "onKeyUp",
        "onFocusChange", "onCheckedChanged", "onItemClick", "onItemSelected",
        "onTextChanged", "beforeTextChanged", "afterTextChanged",
        "run", "doInBackground", "onPreExecute", "onPostExecute", "onProgressUpdate",
        "onDraw", "onMeasure", "onLayout", "onServiceConnected", "onServiceDisconnected",
        "attachBaseContext", "onTransact", "getView", "getCount", "getItem", "getItemId",
        "onCreateViewHolder", "onBindViewHolder", "onCreateContextMenu"
    };

    /** Pola descriptor class di dalam string Signature: Lnama-class; atau Lnama-class< */
    private static final Pattern SIGNATURE_DESC =
            Pattern.compile("L([A-Za-z_$][A-Za-z0-9_$/.]*)(<|;)");

    private DexObfuscator() {}

    // =====================================================================
    // API publik (dipakai agen integrasi layar Protector — jangan ubah)
    // =====================================================================

    public static final class ObfuscateResult {
        public int classCount;
        public int renamedClasses;
        public int renamedMethods;
        public int renamedFields;
        public int keptClasses;
        public List<String> keptClassNames = new ArrayList<String>();
        public String summary = "";
    }

    public interface Log {
        void log(String s);
    }

    public static final class Session {
        private final List<byte[]> dexList = new ArrayList<byte[]>();
        private final List<Set<String>> keepList = new ArrayList<Set<String>>();
        /** v4.11 Smob: keep dalam bentuk DESCRIPTOR ("Lcom/foo/Bar$Inner;") —
         *  dipakai bila nama titik ("com.foo.Bar$Inner") tidak bisa
         *  dibalik ke descriptor dengan pasti (paket berisi segmen
         *  berhuruf kapital, mis. "com.Locos.MBS.R$mipmap" -> toDescriptor
         *  keliru jadi "Lcom/Locos$MBS$R$mipmap;"). */
        private final List<Set<String>> keepDescList = new ArrayList<Set<String>>();
        private List<ObfuscateResult> lastResults = new ArrayList<ObfuscateResult>();

        public Session() {}

        public void addDex(byte[] dexBytes, Set<String> keepClassDotNames) throws IOException {
            addDex(dexBytes, keepClassDotNames, null);
        }

        /** v4.11 Smob: keepDotNames (bentuk titik, mis. dari manifest) +
         *  keepDescriptors (bentuk descriptor dex, eksak). */
        public void addDex(byte[] dexBytes, Set<String> keepClassDotNames,
                           Set<String> keepDescriptors) throws IOException {
            DexInfo.requireDex(dexBytes, "dex input");
            Set<String> keep = (keepClassDotNames == null)
                    ? Collections.<String>emptySet()
                    : new HashSet<String>(keepClassDotNames);
            Set<String> keepDesc = (keepDescriptors == null)
                    ? Collections.<String>emptySet()
                    : new HashSet<String>(keepDescriptors);
            dexList.add(dexBytes);
            keepList.add(keep);
            keepDescList.add(keepDesc);
        }

        public List<byte[]> obfuscateAll(Log log) throws IOException {
            Worker w = new Worker(dexList, keepList, keepDescList);
            List<byte[]> out = w.run(log);
            lastResults = w.results();
            return out;
        }

        public List<byte[]> obfuscateAll() throws IOException {
            return obfuscateAll(null);
        }

        public List<ObfuscateResult> results() {
            return new ArrayList<ObfuscateResult>(lastResults);
        }
    }

    public static byte[] obfuscateDex(byte[] dexBytes, Set<String> keepClassDotNames)
            throws IOException {
        return obfuscateDex(dexBytes, keepClassDotNames, null);
    }

    public static byte[] obfuscateDex(byte[] dexBytes, Set<String> keepClassDotNames, Log log)
            throws IOException {
        Session s = new Session();
        s.addDex(dexBytes, keepClassDotNames);
        return s.obfuscateAll(log).get(0);
    }

    /** Hasil ganti nilai const-string (Editor APK v4.15). */
    public static final class ReplaceStringResult {
        public byte[] dex;
        public int replaced; // instruksi const-string + nilai awal field string
        public int classCount;
    }

    /**
     * v4.15 Editor APK: ganti SEMUA nilai const-string (dan nilai awal
     * field String) yang persis {@code oldValue} menjadi {@code newValue},
     * TANPA rename identifier apa pun (peta rename kosong = identitas).
     * Dex ditulis ulang penuh oleh DexBuilder (debug info hilang, sama
     * seperti hasil obfuscate); nama class/method/field tidak berubah.
     */
    public static ReplaceStringResult replaceConstString(byte[] dexBytes,
            String oldValue, String newValue) throws IOException {
        if (oldValue == null || newValue == null) {
            throw new IOException("Nilai string lama/baru kosong");
        }
        DexInfo.requireDex(dexBytes, "dex input");
        List<byte[]> list = new ArrayList<byte[]>();
        list.add(dexBytes);
        List<Set<String>> keeps = new ArrayList<Set<String>>();
        keeps.add(Collections.<String>emptySet());
        Worker w = new Worker(list, keeps, null);
        w.replaceOld = oldValue;
        w.replaceNew = newValue;
        List<byte[]> out = w.run(null);
        ReplaceStringResult r = new ReplaceStringResult();
        r.dex = out.get(0);
        r.replaced = w.replaceCount;
        r.classCount = w.results().isEmpty() ? 0 : w.results().get(0).classCount;
        return r;
    }

    /** "com.foo.Bar" -> "Lcom/foo/Bar;". Inner class "com.foo.Outer.Inner" -> "Lcom/foo/Outer$Inner;". */
    public static String toDescriptor(String dotName) {
        if (dotName == null) return null;
        String n = dotName.trim();
        if (n.length() == 0) return n;
        if (n.startsWith("L") && n.endsWith(";")) return n; // sudah descriptor
        if (n.startsWith(".")) n = n.substring(1); // nama relatif tanpa paket
        String[] parts = n.split("\\.");
        int cls = -1;
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].length() > 0 && Character.isUpperCase(parts[i].charAt(0))) {
                cls = i;
                break;
            }
        }
        if (cls < 0) cls = parts.length - 1;
        StringBuilder sb = new StringBuilder("L");
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(i <= cls ? '/' : '$');
            sb.append(parts[i]);
        }
        sb.append(';');
        return sb.toString();
    }

    /**
     * Baca string pool manifest biner (AXML) minimal: kembalikan nama class
     * dot-form yang disebut manifest sebagai android:name pada
     * Application/Activity/Activity-alias/Service/Receiver/Provider
     * (plus targetActivity pada activity-alias). Nama relatif (".Foo"
     * atau "Foo") dilengkapi dengan nama paket manifest.
     * Melempar IOException bila manifest tidak bisa dibaca.
     */
    public static Set<String> keepClassNamesFromManifest(byte[] axmlBytes) throws IOException {
        if (axmlBytes == null || axmlBytes.length < 8)
            throw new IOException("Manifest bukan AXML: terlalu kecil ("
                    + (axmlBytes == null ? 0 : axmlBytes.length) + " byte)");
        ByteBuffer bb = ByteBuffer.wrap(axmlBytes).order(ByteOrder.LITTLE_ENDIAN);
        int magic = bb.getInt(0);
        if (magic != 0x00080003)
            throw new IOException("Manifest bukan AXML (magic 0x"
                    + Integer.toHexString(magic) + ", diharapkan 0x80003)");
        int pos = 8;
        if (pos + 8 > axmlBytes.length)
            throw new IOException("Manifest AXML terpotong (tidak ada string pool)");
        int chunkType = bb.getShort(pos) & 0xFFFF;
        if (chunkType != 0x0001)
            throw new IOException("Manifest AXML: chunk pertama bukan string pool (0x"
                    + Integer.toHexString(chunkType) + ")");
        int chunkSize = bb.getInt(pos + 4);
        if (chunkSize < 28 || pos + chunkSize > axmlBytes.length)
            throw new IOException("Manifest AXML: string pool terpotong");
        int stringCount = bb.getInt(pos + 8);
        int flags = bb.getInt(pos + 16);
        int stringsStart = bb.getInt(pos + 20);
        boolean utf8 = (flags & 0x100) != 0;
        List<String> strings = new ArrayList<String>(stringCount);
        int offsetsBase = pos + 28;
        int dataBase = pos + stringsStart;
        for (int i = 0; i < stringCount; i++) {
            int off = bb.getInt(offsetsBase + i * 4);
            strings.add(readAxmlString(axmlBytes, dataBase + off, utf8));
        }
        Set<String> out = new LinkedHashSet<String>();
        String pkg = null;
        boolean seenManifest = false;
        int p = pos + chunkSize;
        while (p + 8 <= axmlBytes.length) {
            int type = bb.getShort(p) & 0xFFFF;
            int size = bb.getInt(p + 4);
            if (size < 8 || p + size > axmlBytes.length) break;
            if (type == 0x0102) { // start element
                String el = strAt(strings, bb.getInt(p + 20));
                int headerSize = bb.getShort(p + 2) & 0xFFFF;
                int attrStart = bb.getShort(p + 24) & 0xFFFF;
                int attrSize = bb.getShort(p + 26) & 0xFFFF;
                int attrCount = bb.getShort(p + 28) & 0xFFFF;
                if (attrSize < 20) attrSize = 20;
                // attributeStart relatif terhadap akhir header node (p + headerSize).
                int aBase = p + headerSize + attrStart;
                for (int j = 0; j < attrCount; j++) {
                    int ao = aBase + j * attrSize;
                    if (ao + 20 > p + size) break;
                    String attrName = strAt(strings, bb.getInt(ao + 4));
                    int dataType = axmlBytes[ao + 15] & 0xFF;
                    int data = bb.getInt(ao + 16);
                    if (dataType != 0x03) continue; // TYPE_STRING
                    String val = strAt(strings, data);
                    if (val.length() == 0) continue;
                    if ("manifest".equals(el)) {
                        seenManifest = true;
                        if ("package".equals(attrName)) pkg = val;
                    } else if (isComponentElement(el) && "name".equals(attrName)) {
                        out.add(resolveManifestClassName(val, pkg));
                    } else if ("activity-alias".equals(el) && "targetActivity".equals(attrName)) {
                        out.add(resolveManifestClassName(val, pkg));
                    }
                }
            }
            p += size;
        }
        if (!seenManifest)
            throw new IOException("Manifest AXML: elemen <manifest> tidak ditemukan");
        return out;
    }

    private static boolean isComponentElement(String el) {
        return "application".equals(el) || "activity".equals(el)
                || "activity-alias".equals(el) || "service".equals(el)
                || "receiver".equals(el) || "provider".equals(el);
    }

    private static String resolveManifestClassName(String val, String pkg) {
        if (val.startsWith(".")) return (pkg == null) ? val.substring(1) : pkg + val;
        if (val.indexOf('.') < 0) return (pkg == null) ? val : pkg + "." + val;
        return val;
    }

    private static String strAt(List<String> list, int idx) {
        if (idx < 0 || idx >= list.size()) return "";
        return list.get(idx);
    }

    private static int[] readMutf8Length(byte[] d, int p) throws IOException {
        if (p >= d.length) throw new IOException("String AXML terpotong");
        int b0 = d[p] & 0xFF;
        if ((b0 & 0x80) == 0) return new int[]{b0, 1};
        if (p + 1 >= d.length) throw new IOException("String AXML terpotong");
        return new int[]{((b0 & 0x7F) << 8) | (d[p + 1] & 0xFF), 2};
    }

    private static String readAxmlString(byte[] data, int off, boolean utf8) throws IOException {
        if (off < 0 || off + 2 > data.length)
            throw new IOException("Offset string AXML di luar file: " + off);
        if (utf8) {
            int[] l1 = readMutf8Length(data, off); // panjang UTF-16 (abaikan)
            int p = off + l1[1];
            int[] l2 = readMutf8Length(data, p); // panjang byte
            p += l2[1];
            int len = l2[0];
            if (p + len > data.length) throw new IOException("String UTF-8 AXML terpotong");
            return new String(data, p, len, StandardCharsets.UTF_8);
        } else {
            int p = off;
            int len = (data[p] & 0xFF) | ((data[p + 1] & 0xFF) << 8);
            p += 2;
            if ((len & 0x8000) != 0) {
                if (p + 2 > data.length) throw new IOException("String UTF-16 AXML terpotong");
                int lo = (data[p] & 0xFF) | ((data[p + 1] & 0xFF) << 8);
                len = ((len & 0x7FFF) << 16) | lo;
                p += 2;
            }
            if (p + len * 2 > data.length) throw new IOException("String UTF-16 AXML terpotong");
            return new String(data, p, len * 2, StandardCharsets.UTF_16LE);
        }
    }

    // =====================================================================
    // Pekerja internal
    // =====================================================================

    private static final class ClassDefInfo {
        String type;
        String superclass; // null untuk java.lang.Object
        List<String> interfaces = new ArrayList<String>();
        Set<String> methodKeys = new HashSet<String>();
        Set<String> fieldKeys = new HashSet<String>();
        Set<String> methodNames = new HashSet<String>();
        Set<String> fieldNames = new HashSet<String>();
        Set<String> nativeMethodNames = new HashSet<String>();
        boolean hasNative;
        boolean isEnum;
    }

    private static final class MethodRefParts {
        String definingClass;
        String name;
        List<String> paramTypes;
        String returnType;
    }

    private static final class FieldRefParts {
        String definingClass;
        String name;
        String type;
    }

    /** Implementasi MethodImplementation sederhana — tanpa konversi instruksi. */
    private static final class SimpleMethodImplementation implements MethodImplementation {
        private final int registerCount;
        private final List<Instruction> instructions;
        private final List<TryBlock<? extends ExceptionHandler>> tryBlocks;

        SimpleMethodImplementation(int registerCount, List<Instruction> instructions,
                List<TryBlock<? extends ExceptionHandler>> tryBlocks) {
            this.registerCount = registerCount;
            this.instructions = instructions;
            this.tryBlocks = tryBlocks;
        }

        @Override public int getRegisterCount() { return registerCount; }
        @Override public Iterable<? extends Instruction> getInstructions() { return instructions; }
        @Override public List<? extends TryBlock<? extends ExceptionHandler>> getTryBlocks() {
            return tryBlocks;
        }
        @Override public Iterable<? extends DebugItem> getDebugItems() {
            return Collections.emptyList();
        }
    }

    /**
     * ExceptionHandler yang getExceptionTypeReference()-nya mengembalikan
     * BuilderTypeReference (DexWriter menolak ImmutableTypeReference di
     * sini — lihat BuilderClassPool.checkTypeReference). null = catch-all.
     */
    private static final class WriterExceptionHandler extends BaseExceptionHandler {
        private final org.jf.dexlib2.writer.builder.BuilderTypeReference typeRef;
        private final int handlerCodeAddress;

        WriterExceptionHandler(org.jf.dexlib2.writer.builder.BuilderTypeReference typeRef,
                int handlerCodeAddress) {
            this.typeRef = typeRef;
            this.handlerCodeAddress = handlerCodeAddress;
        }

        @Override public String getExceptionType() {
            return (typeRef == null) ? null : typeRef.getType();
        }

        @Override public TypeReference getExceptionTypeReference() {
            return typeRef;
        }

        @Override public int getHandlerCodeAddress() {
            return handlerCodeAddress;
        }
    }

    private static final class WriterTryBlock implements TryBlock<WriterExceptionHandler> {
        private final int startCodeAddress;
        private final int codeUnitCount;
        private final List<WriterExceptionHandler> handlers;

        WriterTryBlock(int startCodeAddress, int codeUnitCount,
                List<WriterExceptionHandler> handlers) {
            this.startCodeAddress = startCodeAddress;
            this.codeUnitCount = codeUnitCount;
            this.handlers = handlers;
        }

        @Override public int getStartCodeAddress() { return startCodeAddress; }
        @Override public int getCodeUnitCount() { return codeUnitCount; }
        @Override public List<WriterExceptionHandler> getExceptionHandlers() { return handlers; }

        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof WriterTryBlock)) return false;
            WriterTryBlock other = (WriterTryBlock) o;
            return startCodeAddress == other.startCodeAddress
                    && codeUnitCount == other.codeUnitCount
                    && handlers.equals(other.handlers);
        }

        @Override public int hashCode() {
            int h = startCodeAddress;
            h = 31 * h + codeUnitCount;
            h = 31 * h + handlers.hashCode();
            return h;
        }
    }

    private static final class Worker {
        private final List<byte[]> dexList;
        private final List<Set<String>> keepList;
        private final List<Set<String>> keepDescList; // v4.11 Smob: keep descriptor eksak
        private final Map<String, ClassDefInfo> defined = new HashMap<String, ClassDefInfo>();
        private final Map<String, String> classMap = new HashMap<String, String>();
        private final Map<String, String> methodNameMap = new HashMap<String, String>();
        private final Map<String, String> fieldNameMap = new HashMap<String, String>();
        private final Set<String> keptMethodNames = new HashSet<String>();
        private final Set<String> keptFieldNames = new HashSet<String>();
        private final Set<String> keptDescriptors = new HashSet<String>();
        private final Set<String> externalMethodKeys = new HashSet<String>();
        private final Map<String, Boolean> methodOwnerCache = new HashMap<String, Boolean>();
        private final Map<String, Boolean> fieldOwnerCache = new HashMap<String, Boolean>();
        private final List<ObfuscateResult> results = new ArrayList<ObfuscateResult>();
        private DexBuilder builder; // builder dex yang sedang ditulis
        // v4.15 Editor APK: mode ganti const-string (identitas, tanpa rename).
        private String replaceOld;
        private String replaceNew;
        private int replaceCount;

        Worker(List<byte[]> dexList, List<Set<String>> keepList) {
            this(dexList, keepList, null);
        }

        /** v4.11 Smob: keepDescList berisi descriptor eksak per dex. */
        Worker(List<byte[]> dexList, List<Set<String>> keepList,
               List<Set<String>> keepDescList) {
            this.dexList = dexList;
            this.keepList = keepList;
            this.keepDescList = (keepDescList == null)
                    ? Collections.<Set<String>>emptyList()
                    : keepDescList;
        }

        List<ObfuscateResult> results() {
            return new ArrayList<ObfuscateResult>(results);
        }

        List<byte[]> run(Log log) throws IOException {
            Log lg = (log == null) ? new Log() {
                @Override public void log(String s) {}
            } : log;
            List<DexBackedDexFile> files = new ArrayList<DexBackedDexFile>();
            for (byte[] b : dexList) files.add(loadDex(b));
            collectDefinitions(files);
            collectExternalMethodKeys(files);
            buildKeepSets();
            if (replaceOld == null) {
                buildClassMap(files);
                buildMethodNameMap();
                buildFieldNameMap();
            }
            // Mode ganti-string: peta rename tetap KOSONG sehingga
            // mapType/mapFieldName/mapMethodName = identitas.
            List<byte[]> out = new ArrayList<byte[]>();
            for (int i = 0; i < files.size(); i++) {
                byte[] r = rewriteDex(files.get(i));
                out.add(r);
                lg.log("dex " + (i + 1) + "/" + files.size() + ": " + results.get(i).summary);
            }
            int tc = 0, tr = 0, tm = 0, tf = 0;
            for (ObfuscateResult r : results) {
                tc += r.classCount; tr += r.renamedClasses;
                tm += r.renamedMethods; tf += r.renamedFields;
            }
            lg.log("Selesai: " + files.size() + " dex, " + tc + " class ("
                    + tr + " rename), " + tm + " method rename, " + tf + " field rename.");
            return out;
        }

        // ---- muat + kumpul info ----

        private static DexBackedDexFile loadDex(byte[] dexBytes) throws IOException {
            DexInfo.requireDex(dexBytes, "dex input");
            String version = "";
            if (dexBytes.length >= 7
                    && dexBytes[0] == 'd' && dexBytes[1] == 'e' && dexBytes[2] == 'x') {
                version = new String(new byte[]{dexBytes[4], dexBytes[5], dexBytes[6]},
                        StandardCharsets.UTF_8);
            }
            // Muat dengan Opcodes untuk VERSI dex itu sendiri (bukan api level):
            // DexBuilder menulis ulang dex dengan versi dari Opcodes-nya,
            // jadi forApi(26) akan menaikkan dex 037 menjadi 038. forDexVersion
            // mempertahankan versi asli (037 tetap 037).
            Opcodes opcodes;
            try {
                opcodes = Opcodes.forDexVersion(Integer.parseInt(version));
            } catch (Exception e) {
                opcodes = Opcodes.forApi(apiLevelForDexVersion(version));
            }
            return new DexBackedDexFile(opcodes, dexBytes);
        }

        /** Versi dex ("035"/"037"/...) -> api level (sama seperti SmaliHelper). */
        private static int apiLevelForDexVersion(String version) {
            if ("035".equals(version)) return 24;
            if ("037".equals(version)) return 26;
            if ("038".equals(version)) return 28;
            if ("039".equals(version)) return 33;
            return 28;
        }

        private void collectDefinitions(List<DexBackedDexFile> files) {
            for (DexBackedDexFile dex : files) {
                for (ClassDef cd : dex.getClasses()) {
                    ClassDefInfo info = new ClassDefInfo();
                    info.type = cd.getType();
                    info.superclass = cd.getSuperclass();
                    info.interfaces.addAll(cd.getInterfaces());
                    info.isEnum = (cd.getAccessFlags() & ACC_ENUM) != 0;
                    for (Method m : cd.getMethods()) {
                        info.methodKeys.add(methodKey(m.getName(), m.getReturnType(),
                                paramTypesOf(m.getParameters())));
                        info.methodNames.add(m.getName());
                        if ((m.getAccessFlags() & ACC_NATIVE) != 0) {
                            info.hasNative = true;
                            info.nativeMethodNames.add(m.getName());
                        }
                    }
                    for (Field f : cd.getFields()) {
                        info.fieldKeys.add(fieldKey(f.getName(), f.getType()));
                        info.fieldNames.add(f.getName());
                    }
                    defined.put(info.type, info);
                }
            }
        }

        /** Kunci (nama+proto) semua method ref yang menarget class LUAR (tidak didefinisikan). */
        private void collectExternalMethodKeys(List<DexBackedDexFile> files) {
            for (DexBackedDexFile dex : files) {
                for (MethodReference ref : dex.getMethodSection()) {
                    if (!defined.containsKey(ref.getDefiningClass())) {
                        externalMethodKeys.add(methodKey(ref.getName(), ref.getReturnType(),
                                toStringList(ref.getParameterTypes())));
                    }
                }
            }
        }

        private void buildKeepSets() {
            for (Set<String> keep : keepList) {
                for (String dot : keep) {
                    String d = toDescriptor(dot);
                    if (defined.containsKey(d)) keptDescriptors.add(d);
                }
            }
            // v4.11 Smob: keep descriptor eksak — langsung cocok, tanpa
            // konversi titik->descriptor (hindari ambiguitas paket kapital).
            for (Set<String> keepDesc : keepDescList) {
                for (String d : keepDesc) {
                    if (defined.containsKey(d)) keptDescriptors.add(d);
                }
            }
            for (ClassDefInfo info : defined.values()) {
                if (info.hasNative) keptDescriptors.add(info.type);
            }
            keptMethodNames.add("<init>");
            keptMethodNames.add("<clinit>");
            for (String n : LIFECYCLE_METHOD_NAMES) keptMethodNames.add(n);
            keptFieldNames.add("CREATOR");
            keptFieldNames.add("serialVersionUID");
            for (String d : keptDescriptors) {
                ClassDefInfo info = defined.get(d);
                if (info == null) continue;
                keptMethodNames.addAll(info.methodNames);
                keptFieldNames.addAll(info.fieldNames);
            }
            for (ClassDefInfo info : defined.values()) {
                if (info.hasNative) keptMethodNames.addAll(info.nativeMethodNames);
                if (info.isEnum) {
                    if (info.methodNames.contains("valueOf")) keptMethodNames.add("valueOf");
                    if (info.methodNames.contains("values")) keptMethodNames.add("values");
                }
            }
            // Override method luar: nama di-keep GLOBAL (aturan konservatif).
            for (String key : externalMethodKeys) keptMethodNames.add(keyName(key));
        }

        private void buildClassMap(List<DexBackedDexFile> files) {
            Set<String> allTypes = new HashSet<String>();
            for (DexBackedDexFile dex : files) {
                for (TypeReference t : dex.getTypeReferences()) allTypes.add(t.getType());
            }
            Set<String> reserved = new HashSet<String>(allTypes);
            for (String d : defined.keySet()) {
                if (!keptDescriptors.contains(d)) reserved.remove(d); // akan di-rename, bebas dipakai
            }
            TreeSet<String> sorted = new TreeSet<String>(defined.keySet());
            Set<String> used = new HashSet<String>();
            int n = 0;
            for (String desc : sorted) {
                if (keptDescriptors.contains(desc)) continue;
                String cand;
                do {
                    cand = "L" + shortName(n++) + ";";
                } while (reserved.contains(cand) || used.contains(cand));
                used.add(cand);
                classMap.put(desc, cand);
            }
        }

        private void buildMethodNameMap() {
            TreeSet<String> keys = new TreeSet<String>();
            for (ClassDefInfo info : defined.values()) keys.addAll(info.methodKeys);
            Set<String> used = new HashSet<String>(keptMethodNames);
            int n = 0;
            for (String key : keys) {
                if (keptMethodNames.contains(keyName(key))) continue;
                String cand;
                do {
                    cand = shortName(n++);
                } while (used.contains(cand));
                used.add(cand);
                methodNameMap.put(key, cand);
            }
        }

        private void buildFieldNameMap() {
            TreeSet<String> keys = new TreeSet<String>();
            for (ClassDefInfo info : defined.values()) keys.addAll(info.fieldKeys);
            Set<String> used = new HashSet<String>(keptFieldNames);
            int n = 0;
            for (String key : keys) {
                if (keptFieldNames.contains(keyName(key))) continue;
                String cand;
                do {
                    cand = shortName(n++);
                } while (used.contains(cand));
                used.add(cand);
                fieldNameMap.put(key, cand);
            }
        }

        // ---- pemetaan nama ----

        /** a, b, ..., z, aa, ab, ..., deterministik. */
        private static String shortName(int n) {
            StringBuilder sb = new StringBuilder();
            int x = n;
            while (true) {
                sb.append((char) ('a' + (x % 26)));
                x = x / 26 - 1;
                if (x < 0) break;
            }
            return sb.reverse().toString();
        }

        private static String methodKey(String name, String returnType, List<String> paramTypes) {
            StringBuilder sb = new StringBuilder();
            sb.append(name).append('|').append(returnType).append('(');
            for (int i = 0; i < paramTypes.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(paramTypes.get(i));
            }
            sb.append(')');
            return sb.toString();
        }

        private static String fieldKey(String name, String type) {
            return name + "|" + type;
        }

        /** Bagian nama dari kunci "nama|..." (nama tidak mengandung '|'). */
        private static String keyName(String key) {
            int i = key.indexOf('|');
            return (i < 0) ? key : key.substring(0, i);
        }

        private static List<String> paramTypesOf(List<? extends MethodParameter> params) {
            List<String> out = new ArrayList<String>(params.size());
            for (MethodParameter p : params) out.add(p.getType());
            return out;
        }

        private static List<String> toStringList(List<? extends CharSequence> in) {
            List<String> out = new ArrayList<String>(in.size());
            for (CharSequence c : in) out.add(c.toString());
            return out;
        }

        /** Petakan descriptor tipe (termasuk array "[L...;"), primitif dibiarkan. */
        private String mapType(String desc) {
            if (desc == null) return null;
            int i = 0;
            while (i < desc.length() && desc.charAt(i) == '[') i++;
            if (i >= desc.length() || desc.charAt(i) != 'L') return desc;
            String mapped = classMap.get(desc.substring(i));
            if (mapped == null) return desc;
            return desc.substring(0, i) + mapped;
        }

        private List<String> mapTypeList(List<String> types) {
            List<String> out = new ArrayList<String>(types.size());
            for (String t : types) out.add(mapType(t));
            return out;
        }

        private String mapMethodName(String name, String returnType, List<String> paramTypes) {
            String nn = methodNameMap.get(methodKey(name, returnType, paramTypes));
            return (nn == null) ? name : nn;
        }

        private String mapFieldName(String name, String type) {
            String nn = fieldNameMap.get(fieldKey(name, type));
            return (nn == null) ? name : nn;
        }

        /** True bila (nama+proto) didefinisikan di class itu / superclass / interface terdefinisi. */
        private boolean definesMethodInHierarchy(String classDesc, String methodKey) {
            String ck = classDesc + "|" + methodKey;
            Boolean c = methodOwnerCache.get(ck);
            if (c != null) return c.booleanValue();
            boolean r = definesInHierarchy(classDesc, methodKey, true);
            methodOwnerCache.put(ck, Boolean.valueOf(r));
            return r;
        }

        private boolean definesFieldInHierarchy(String classDesc, String fieldKey) {
            String ck = classDesc + "|" + fieldKey;
            Boolean c = fieldOwnerCache.get(ck);
            if (c != null) return c.booleanValue();
            boolean r = definesInHierarchy(classDesc, fieldKey, false);
            fieldOwnerCache.put(ck, Boolean.valueOf(r));
            return r;
        }

        private boolean definesInHierarchy(String start, String key, boolean isMethod) {
            Deque<String> q = new ArrayDeque<String>();
            Set<String> visited = new HashSet<String>();
            q.add(start);
            while (!q.isEmpty()) {
                String c = q.poll();
                if (!visited.add(c)) continue;
                ClassDefInfo info = defined.get(c);
                if (info == null) continue; // class luar — rantainya berhenti di sini
                if (isMethod ? info.methodKeys.contains(key) : info.fieldKeys.contains(key)) {
                    return true;
                }
                if (info.superclass != null) q.add(info.superclass);
                q.addAll(info.interfaces);
            }
            return false;
        }

        /** "Lcom/foo/Bar;" -> "com.foo.Bar" (untuk keptClassNames). */
        private static String toDotName(String descriptor) {
            String n = descriptor;
            if (n.startsWith("L")) n = n.substring(1);
            if (n.endsWith(";")) n = n.substring(0, n.length() - 1);
            return n.replace('/', '.').replace('$', '.');
        }

        // ---- tulis ulang satu dex ----

        private byte[] rewriteDex(DexBackedDexFile dexFile) throws IOException {
            builder = new DexBuilder(dexFile.getOpcodes());
            ObfuscateResult res = new ObfuscateResult();
            List<String> keptNames = new ArrayList<String>();
            for (ClassDef cd : dexFile.getClasses()) {
                String oldType = cd.getType();
                String newType = mapType(oldType);
                boolean kept = !classMap.containsKey(oldType);
                res.classCount++;
                if (kept) {
                    res.keptClasses++;
                    keptNames.add(toDotName(oldType));
                } else {
                    res.renamedClasses++;
                }
                List<org.jf.dexlib2.writer.builder.BuilderField> fields =
                        new ArrayList<org.jf.dexlib2.writer.builder.BuilderField>();
                for (Field f : cd.getFields()) {
                    String newName = mapFieldName(f.getName(), f.getType());
                    if (!newName.equals(f.getName())) res.renamedFields++;
                    fields.add(builder.internField(newType, newName, mapType(f.getType()),
                            f.getAccessFlags(), rewriteEncodedValue(f.getInitialValue(), false),
                            rewriteAnnotations(f.getAnnotations()),
                            f.getHiddenApiRestrictions()));
                }
                List<org.jf.dexlib2.writer.builder.BuilderMethod> methods =
                        new ArrayList<org.jf.dexlib2.writer.builder.BuilderMethod>();
                for (Method m : cd.getMethods()) {
                    List<String> params = paramTypesOf(m.getParameters());
                    String newName = mapMethodName(m.getName(), m.getReturnType(), params);
                    if (!newName.equals(m.getName())) res.renamedMethods++;
                    List<MethodParameter> newParams =
                            new ArrayList<MethodParameter>(m.getParameters().size());
                    for (MethodParameter p : m.getParameters()) {
                        newParams.add(new ImmutableMethodParameter(mapType(p.getType()),
                                rewriteAnnotations(p.getAnnotations()), p.getName()));
                    }
                    MethodImplementation impl = (m.getImplementation() == null)
                            ? null : rewriteImplementation(m.getImplementation());
                    methods.add(builder.internMethod(newType, newName, newParams,
                            mapType(m.getReturnType()), m.getAccessFlags(),
                            rewriteAnnotations(m.getAnnotations()),
                            m.getHiddenApiRestrictions(), impl));
                }
                builder.internClassDef(newType, cd.getAccessFlags(), mapType(cd.getSuperclass()),
                        mapTypeList(cd.getInterfaces()), cd.getSourceFile(),
                        rewriteAnnotations(cd.getAnnotations()), fields, methods);
            }
            MemoryDataStore store = new MemoryDataStore();
            builder.writeTo(store);
            byte[] out = store.getData();
            // MemoryDataStore.getData() mestinya pas; potong defensif bila ada trailing nol.
            int fileSize = (int) (ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
                    .getInt(32) & 0xFFFFFFFFL);
            if (out.length > fileSize && fileSize > 0) out = Arrays.copyOf(out, fileSize);
            if (out.length < fileSize) {
                throw new IOException("Dex hasil terpotong: " + out.length
                        + " byte, header menyatakan " + fileSize);
            }
            DexInfo.requireDex(out, "dex hasil obfuscate");
            DexInfo parsed = DexInfo.parse(out);
            if (parsed.classDefsSize != res.classCount) {
                throw new IOException("Dex hasil tidak valid: class_defs " + parsed.classDefsSize
                        + ", diharapkan " + res.classCount);
            }
            Collections.sort(keptNames);
            res.keptClassNames = keptNames;
            res.summary = res.classCount + " class (" + res.renamedClasses + " rename, "
                    + res.keptClasses + " keep), " + res.renamedMethods + " method rename, "
                    + res.renamedFields + " field rename";
            results.add(res);
            return out;
        }

        // ---- anotasi + encoded value ----

        private Set<ImmutableAnnotation> rewriteAnnotations(
                java.util.Collection<? extends Annotation> anns) throws IOException {
            if (anns == null || anns.isEmpty()) return Collections.emptySet();
            Set<ImmutableAnnotation> out = new HashSet<ImmutableAnnotation>();
            for (Annotation a : anns) {
                boolean sig = "Ldalvik/annotation/Signature;".equals(a.getType());
                Set<ImmutableAnnotationElement> els =
                        new HashSet<ImmutableAnnotationElement>();
                for (AnnotationElement el : a.getElements()) {
                    els.add(new ImmutableAnnotationElement(el.getName(),
                            rewriteEncodedValue(el.getValue(), sig)));
                }
                out.add(new ImmutableAnnotation(a.getVisibility(), mapType(a.getType()), els));
            }
            return out;
        }

        private ImmutableEncodedValue rewriteEncodedValue(EncodedValue ev, boolean inSignature)
                throws IOException {
            if (ev == null) return null;
            if (ev instanceof StringEncodedValue) {
                String s = ((StringEncodedValue) ev).getValue();
                if (inSignature) s = rewriteSignatureString(s);
                else if (replaceOld != null && replaceOld.equals(s)) {
                    s = replaceNew;
                    replaceCount++;
                }
                return new ImmutableStringEncodedValue(s);
            }
            if (ev instanceof TypeEncodedValue) {
                return new ImmutableTypeEncodedValue(mapType(((TypeEncodedValue) ev).getValue()));
            }
            if (ev instanceof FieldEncodedValue) {
                return new ImmutableFieldEncodedValue(
                        toImmutableFieldRef(((FieldEncodedValue) ev).getValue()));
            }
            if (ev instanceof MethodEncodedValue) {
                return new ImmutableMethodEncodedValue(
                        toImmutableMethodRef(((MethodEncodedValue) ev).getValue()));
            }
            if (ev instanceof EnumEncodedValue) {
                return new ImmutableEnumEncodedValue(
                        toImmutableFieldRef(((EnumEncodedValue) ev).getValue()));
            }
            if (ev instanceof AnnotationEncodedValue) {
                AnnotationEncodedValue av = (AnnotationEncodedValue) ev;
                boolean sig = "Ldalvik/annotation/Signature;".equals(av.getType());
                Set<ImmutableAnnotationElement> els =
                        new HashSet<ImmutableAnnotationElement>();
                for (AnnotationElement el : av.getElements()) {
                    els.add(new ImmutableAnnotationElement(el.getName(),
                            rewriteEncodedValue(el.getValue(), sig)));
                }
                return new ImmutableAnnotationEncodedValue(mapType(av.getType()), els);
            }
            if (ev instanceof ArrayEncodedValue) {
                List<ImmutableEncodedValue> vals = new ArrayList<ImmutableEncodedValue>();
                for (EncodedValue v : ((ArrayEncodedValue) ev).getValue()) {
                    vals.add(rewriteEncodedValue(v, inSignature));
                }
                return new ImmutableArrayEncodedValue(vals);
            }
            if (ev instanceof MethodHandleEncodedValue) {
                return new ImmutableMethodHandleEncodedValue(toImmutableMethodHandleRef(
                        ((MethodHandleEncodedValue) ev).getValue()));
            }
            if (ev instanceof MethodTypeEncodedValue) {
                MethodProtoReference p = ((MethodTypeEncodedValue) ev).getValue();
                return new ImmutableMethodTypeEncodedValue(toImmutableMethodProtoRef(p));
            }
            if (ev instanceof BooleanEncodedValue || ev instanceof ByteEncodedValue
                    || ev instanceof CharEncodedValue || ev instanceof DoubleEncodedValue
                    || ev instanceof FloatEncodedValue || ev instanceof IntEncodedValue
                    || ev instanceof LongEncodedValue || ev instanceof ShortEncodedValue
                    || ev instanceof org.jf.dexlib2.iface.value.NullEncodedValue) {
                // Primitif/null tidak berisi referensi — salin apa adanya.
                return ImmutableEncodedValueFactory.of(ev);
            }
            throw new IOException("Encoded value tidak didukung: " + ev.getClass().getName());
        }

        /** Tulis ulang descriptor class di dalam string Signature generik. */
        private String rewriteSignatureString(String sig) {
            if (sig == null || sig.indexOf('L') < 0 || classMap.isEmpty()) return sig;
            Matcher m = SIGNATURE_DESC.matcher(sig);
            StringBuffer sb = new StringBuffer();
            boolean changed = false;
            while (m.find()) {
                String oldDesc = "L" + m.group(1) + ";";
                String nw = classMap.get(oldDesc);
                String rep;
                if (nw != null) {
                    rep = nw.substring(0, nw.length() - 1) + m.group(2);
                    changed = true;
                } else {
                    rep = m.group(0);
                }
                m.appendReplacement(sb, Matcher.quoteReplacement(rep));
            }
            m.appendTail(sb);
            return changed ? sb.toString() : sig;
        }

        // ---- referensi: versi Immutable (anotasi/encoded value) ----

        private ImmutableFieldReference toImmutableFieldRef(FieldReference ref) {
            FieldRefParts p = rewriteFieldRefParts(ref);
            return new ImmutableFieldReference(p.definingClass, p.name, p.type);
        }

        private ImmutableMethodReference toImmutableMethodRef(MethodReference ref) {
            MethodRefParts p = rewriteMethodRefParts(ref);
            return new ImmutableMethodReference(p.definingClass, p.name, p.paramTypes,
                    p.returnType);
        }

        private ImmutableMethodProtoReference toImmutableMethodProtoRef(MethodProtoReference p) {
            return new ImmutableMethodProtoReference(mapTypeList(toStringList(p.getParameterTypes())),
                    mapType(p.getReturnType()));
        }

        private ImmutableMethodHandleReference toImmutableMethodHandleRef(MethodHandleReference mh)
                throws IOException {
            Reference member = mh.getMemberReference();
            ImmutableReference imm;
            if (member instanceof FieldReference) {
                imm = toImmutableFieldRef((FieldReference) member);
            } else if (member instanceof MethodReference) {
                imm = toImmutableMethodRef((MethodReference) member);
            } else {
                throw new IOException("Method handle member tidak didukung: "
                        + member.getClass().getName());
            }
            return new ImmutableMethodHandleReference(mh.getMethodHandleType(), imm);
        }

        // ---- referensi: versi Builder (instruksi — DexWriter butuh Builder*) ----

        private FieldRefParts rewriteFieldRefParts(FieldReference ref) {
            FieldRefParts p = new FieldRefParts();
            p.definingClass = mapType(ref.getDefiningClass());
            String name = ref.getName();
            if (defined.containsKey(ref.getDefiningClass())
                    && definesFieldInHierarchy(ref.getDefiningClass(),
                            fieldKey(ref.getName(), ref.getType()))) {
                String nn = fieldNameMap.get(fieldKey(ref.getName(), ref.getType()));
                if (nn != null) name = nn;
            }
            p.name = name;
            p.type = mapType(ref.getType());
            return p;
        }

        private MethodRefParts rewriteMethodRefParts(MethodReference ref) {
            MethodRefParts p = new MethodRefParts();
            p.definingClass = mapType(ref.getDefiningClass());
            List<String> origParams = toStringList(ref.getParameterTypes());
            String key = methodKey(ref.getName(), ref.getReturnType(), origParams);
            String name = ref.getName();
            if (defined.containsKey(ref.getDefiningClass())
                    && definesMethodInHierarchy(ref.getDefiningClass(), key)) {
                String nn = methodNameMap.get(key);
                if (nn != null) name = nn;
            }
            p.name = name;
            p.paramTypes = mapTypeList(origParams);
            p.returnType = mapType(ref.getReturnType());
            return p;
        }

        private org.jf.dexlib2.writer.builder.BuilderFieldReference toBuilderFieldRef(
                FieldReference ref) {
            FieldRefParts p = rewriteFieldRefParts(ref);
            return builder.internFieldReference(
                    new ImmutableFieldReference(p.definingClass, p.name, p.type));
        }

        private org.jf.dexlib2.writer.builder.BuilderMethodReference toBuilderMethodRef(
                MethodReference ref) {
            MethodRefParts p = rewriteMethodRefParts(ref);
            return builder.internMethodReference(
                    new ImmutableMethodReference(p.definingClass, p.name, p.paramTypes,
                            p.returnType));
        }

        private org.jf.dexlib2.writer.builder.BuilderMethodProtoReference toBuilderMethodProtoRef(
                MethodProtoReference p) {
            return builder.internMethodProtoReference(toImmutableMethodProtoRef(p));
        }

        private BuilderMethodHandleReference toBuilderMethodHandleRef(MethodHandleReference mh)
                throws IOException {
            Reference member = mh.getMemberReference();
            BuilderReference bm;
            if (member instanceof FieldReference) {
                bm = toBuilderFieldRef((FieldReference) member);
            } else if (member instanceof MethodReference) {
                bm = toBuilderMethodRef((MethodReference) member);
            } else {
                throw new IOException("Method handle member tidak didukung: "
                        + member.getClass().getName());
            }
            BuilderMethodHandleReference bmh =
                    new BuilderMethodHandleReference(mh.getMethodHandleType(), bm);
            return builder.internMethodHandle(bmh);
        }

        private org.jf.dexlib2.writer.builder.BuilderCallSiteReference toBuilderCallSiteRef(
                CallSiteReference cs) throws IOException {
            List<ImmutableEncodedValue> args = new ArrayList<ImmutableEncodedValue>();
            for (EncodedValue ev : cs.getExtraArguments()) {
                args.add(rewriteEncodedValue(ev, false));
            }
            ImmutableCallSiteReference imm = new ImmutableCallSiteReference(cs.getName(),
                    toBuilderMethodHandleRef(cs.getMethodHandle()), cs.getMethodName(),
                    toImmutableMethodProtoRef(cs.getMethodProto()), args);
            return builder.internCallSite(imm);
        }

        /** Tulis ulang satu referensi instruksi menjadi referensi Builder*. */
        private Reference rewriteReference(Reference ref) throws IOException {
            if (ref instanceof StringReference) {
                String s = ((StringReference) ref).getString();
                if (replaceOld != null && replaceOld.equals(s)) {
                    s = replaceNew;
                    replaceCount++;
                }
                return builder.internStringReference(s);
            }
            if (ref instanceof TypeReference) {
                return builder.internTypeReference(mapType(((TypeReference) ref).getType()));
            }
            if (ref instanceof FieldReference) {
                return toBuilderFieldRef((FieldReference) ref);
            }
            if (ref instanceof MethodReference) {
                return toBuilderMethodRef((MethodReference) ref);
            }
            if (ref instanceof MethodProtoReference) {
                return toBuilderMethodProtoRef((MethodProtoReference) ref);
            }
            if (ref instanceof MethodHandleReference) {
                return toBuilderMethodHandleRef((MethodHandleReference) ref);
            }
            if (ref instanceof CallSiteReference) {
                return toBuilderCallSiteRef((CallSiteReference) ref);
            }
            throw new IOException("Tipe referensi tidak didukung: " + ref.getClass().getName());
        }

        // ---- instruksi + implementasi ----

        private MethodImplementation rewriteImplementation(MethodImplementation impl)
                throws IOException {
            List<Instruction> insns = new ArrayList<Instruction>();
            for (Instruction insn : impl.getInstructions()) {
                insns.add(rewriteInstruction(insn));
            }
            List<TryBlock<? extends ExceptionHandler>> tries =
                    new ArrayList<TryBlock<? extends ExceptionHandler>>();
            for (TryBlock<? extends ExceptionHandler> tb : impl.getTryBlocks()) {
                List<WriterExceptionHandler> handlers =
                        new ArrayList<WriterExceptionHandler>();
                for (ExceptionHandler h : tb.getExceptionHandlers()) {
                    String t = mapType(h.getExceptionType());
                    org.jf.dexlib2.writer.builder.BuilderTypeReference ref =
                            (t == null) ? null : builder.internTypeReference(t);
                    handlers.add(new WriterExceptionHandler(ref, h.getHandlerCodeAddress()));
                }
                tries.add(new WriterTryBlock(tb.getStartCodeAddress(),
                        tb.getCodeUnitCount(), handlers));
            }
            // Debug info sengaja dibuang (seperti R8): line number hilang,
            // perilaku runtime tidak berubah.
            return new SimpleMethodImplementation(impl.getRegisterCount(), insns, tries);
        }

        private static int regA(Instruction i) {
            return ((OneRegisterInstruction) i).getRegisterA();
        }

        private static int regB(Instruction i) {
            return ((TwoRegisterInstruction) i).getRegisterB();
        }

        private static int regC(Instruction i) {
            return ((ThreeRegisterInstruction) i).getRegisterC();
        }

        private static int narrow(Instruction i) {
            return ((NarrowLiteralInstruction) i).getNarrowLiteral();
        }

        private static long wide(Instruction i) {
            return ((WideLiteralInstruction) i).getWideLiteral();
        }

        private static int offset(Instruction i) {
            return ((OffsetInstruction) i).getCodeOffset();
        }

        private static int regCount(Instruction i) {
            return ((VariableRegisterInstruction) i).getRegisterCount();
        }

        private Instruction rewriteInstruction(Instruction insn) throws IOException {
            Opcode op = insn.getOpcode();
            Format fmt = op.format;
            ImmutableInstructionFactory f = ImmutableInstructionFactory.INSTANCE;
            // Format BUKAN enum (class biasa) — pakai rantai if/else.
            if (fmt == Format.Format10x) {
                return f.makeInstruction10x(op);
            } else if (fmt == Format.Format12x) {
                return f.makeInstruction12x(op, regA(insn), regB(insn));
            } else if (fmt == Format.Format11n) {
                return f.makeInstruction11n(op, regA(insn), narrow(insn));
            } else if (fmt == Format.Format11x) {
                return f.makeInstruction11x(op, regA(insn));
            } else if (fmt == Format.Format10t) {
                return f.makeInstruction10t(op, offset(insn));
            } else if (fmt == Format.Format20t) {
                return f.makeInstruction20t(op, offset(insn));
            } else if (fmt == Format.Format21t) {
                return f.makeInstruction21t(op, regA(insn), offset(insn));
            } else if (fmt == Format.Format22t) {
                return f.makeInstruction22t(op, regA(insn), regB(insn), offset(insn));
            } else if (fmt == Format.Format30t) {
                return f.makeInstruction30t(op, offset(insn));
            } else if (fmt == Format.Format21s) {
                return f.makeInstruction21s(op, regA(insn), narrow(insn));
            } else if (fmt == Format.Format21ih) {
                return f.makeInstruction21ih(op, regA(insn), narrow(insn));
            } else if (fmt == Format.Format21lh) {
                return f.makeInstruction21lh(op, regA(insn), wide(insn));
            } else if (fmt == Format.Format22b) {
                return f.makeInstruction22b(op, regA(insn), regB(insn), narrow(insn));
            } else if (fmt == Format.Format22s) {
                return f.makeInstruction22s(op, regA(insn), regB(insn), narrow(insn));
            } else if (fmt == Format.Format22x) {
                return f.makeInstruction22x(op, regA(insn), regB(insn));
            } else if (fmt == Format.Format23x) {
                return f.makeInstruction23x(op, regA(insn), regB(insn), regC(insn));
            } else if (fmt == Format.Format31i) {
                return f.makeInstruction31i(op, regA(insn), narrow(insn));
            } else if (fmt == Format.Format31t) {
                return f.makeInstruction31t(op, regA(insn), offset(insn));
            } else if (fmt == Format.Format32x) {
                return f.makeInstruction32x(op, regA(insn), regB(insn));
            } else if (fmt == Format.Format51l) {
                return f.makeInstruction51l(op, regA(insn), wide(insn));
            } else if (fmt == Format.Format21c) {
                // HARUS BuilderInstruction: ImmutableInstruction* mengonversi
                // referensi menjadi ImmutableReference (DexWriter butuh Builder*).
                return new BuilderInstruction21c(op, regA(insn),
                        rewriteReference(((ReferenceInstruction) insn).getReference()));
            } else if (fmt == Format.Format22c) {
                return new BuilderInstruction22c(op, regA(insn), regB(insn),
                        rewriteReference(((ReferenceInstruction) insn).getReference()));
            } else if (fmt == Format.Format31c) {
                return new BuilderInstruction31c(op, regA(insn),
                        rewriteReference(((ReferenceInstruction) insn).getReference()));
            } else if (fmt == Format.Format35c) {
                FiveRegisterInstruction r = (FiveRegisterInstruction) insn;
                return new BuilderInstruction35c(op, regCount(insn), r.getRegisterC(),
                        r.getRegisterD(), r.getRegisterE(), r.getRegisterF(),
                        r.getRegisterG(),
                        rewriteReference(((ReferenceInstruction) insn).getReference()));
            } else if (fmt == Format.Format3rc) {
                RegisterRangeInstruction r = (RegisterRangeInstruction) insn;
                return new BuilderInstruction3rc(op, r.getStartRegister(), regCount(insn),
                        rewriteReference(((ReferenceInstruction) insn).getReference()));
            } else if (fmt == Format.Format20bc) {
                return new BuilderInstruction20bc(op,
                        ((VerificationErrorInstruction) insn).getVerificationError(),
                        ((ReferenceInstruction) insn).getReference());
            } else if (fmt == Format.Format35mi) {
                return ImmutableInstruction35mi.of((Instruction35mi) insn);
            } else if (fmt == Format.Format3rmi) {
                return ImmutableInstruction3rmi.of((Instruction3rmi) insn);
            } else if (fmt == Format.Format35ms) {
                return ImmutableInstruction35ms.of((Instruction35ms) insn);
            } else if (fmt == Format.Format3rms) {
                return ImmutableInstruction3rms.of((Instruction3rms) insn);
            } else if (fmt == Format.Format22cs) {
                return ImmutableInstruction22cs.of((Instruction22cs) insn);
            } else if (fmt == Format.Format45cc) {
                FiveRegisterInstruction r = (FiveRegisterInstruction) insn;
                DualReferenceInstruction d = (DualReferenceInstruction) insn;
                return new BuilderInstruction45cc(op, regCount(insn), r.getRegisterC(),
                        r.getRegisterD(), r.getRegisterE(), r.getRegisterF(),
                        r.getRegisterG(), rewriteReference(d.getReference()),
                        rewriteReference(d.getReference2()));
            } else if (fmt == Format.Format4rcc) {
                RegisterRangeInstruction r = (RegisterRangeInstruction) insn;
                DualReferenceInstruction d = (DualReferenceInstruction) insn;
                return new BuilderInstruction4rcc(op, r.getStartRegister(),
                        regCount(insn), rewriteReference(d.getReference()),
                        rewriteReference(d.getReference2()));
            } else if (fmt == Format.PackedSwitchPayload) {
                return f.makePackedSwitchPayload(
                        ((PackedSwitchPayload) insn).getSwitchElements());
            } else if (fmt == Format.SparseSwitchPayload) {
                return f.makeSparseSwitchPayload(
                        ((SparseSwitchPayload) insn).getSwitchElements());
            } else if (fmt == Format.ArrayPayload) {
                return f.makeArrayPayload(((ArrayPayload) insn).getElementWidth(),
                        ((ArrayPayload) insn).getArrayElements());
            }
            throw new IOException("Format instruksi tidak didukung: " + fmt
                    + " (opcode " + op + ")");
        }
    }
}
