package com.moddingtools.patcher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jf.dexlib2.Format;
import org.jf.dexlib2.Opcode;
import org.jf.dexlib2.Opcodes;
import org.jf.dexlib2.base.BaseExceptionHandler;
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
import org.jf.dexlib2.immutable.value.ImmutableIntEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableMethodEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableMethodHandleEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableMethodTypeEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableStringEncodedValue;
import org.jf.dexlib2.immutable.value.ImmutableTypeEncodedValue;
import org.jf.dexlib2.builder.instruction.BuilderInstruction11x;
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
 * Obfuscator string .dex — Protector v3.1 BAGIAN 4 (mode "Obfuscator").
 *
 * Enkripsi string KONSTANTA di kode method (const-string /
 * const-string/jumbo) dengan XOR + kunci acak per-build, lalu ganti
 * tiap instruksi itu dengan panggilan helper dekripsi runtime:
 *   const-string/jumbo vX, "<hex>"
 *   invoke-static {vX}, StrDec.d(String)String
 *   move-result-object vX
 * Helper {@code com.moddingtools.protector.obfuscator.StrDec} (template
 * dari asset obf-stub.dex) disuntikkan ke tiap dex yang string-nya
 * dienkripsi, dengan placeholder KEY diganti kunci per-build. Nilai
 * string ASLI kembali tersedia saat runtime, persis sebelum dipakai —
 * perilaku aplikasi tidak berubah, hanya string-nya tidak lagi terbaca
 * langsung dari dex.
 *
 * Mesin tulis-ulang dex memakai pola PairipInjector (DexBackedDexFile
 * -> DexBuilder, tiap instruksi ditulis ulang — salinan mentah gagal
 * ClassCastException di DexWriter). Beda dengan Pairip, penggantian di
 * sini MENGUBAH ukuran kode (1 instruksi -> 3 instruksi, 7 code unit),
 * jadi offset cabang (goto/if/switch/fill-array) dan try block
 * DIPETAKAN ULANG lewat peta alamat lama -> baru per method. Debug
 * info dibuang (seperti DexObfuscator/R8/Pairip).
 *
 * PENGECUALIAN (JANGAN dienkripsi — konservatif, bila ragu dilewati):
 *  - string kosong;
 *  - string nama class: semua class yang didefinisikan di dex-dex
 *    target + semua class yang disebut manifest (keep set) — bentuk
 *    dot (com.foo.Bar) MAUPUN descriptor (Lcom/foo/Bar;), plus
 *    string apa pun yang terlihat seperti descriptor (L...;);
 *  - nama method native yang didefinisikan di dex;
 *  - const-string di dalam static initializer (&lt;clinit&gt;);
 *  - string di anotasi / nilai awal field statis — TIDAK tersentuh
 *    karena hanya instruksi yang ditulis ulang (encoded value
 *    disalin apa adanya); begitu juga switch payload (isinya int,
 *    bukan string).
 * Bila sebuah dex tidak punya const-string yang aman -> dex
 * dikembalikan APA ADANYA (byte-identik, tanpa rebuild) dan hasil
 * melaporkan encrypted = 0 — Build tetap berhasil, bukan gagal.
 *
 * BATAS JUJUR: obfuscation ringan — kunci XOR ada di dalam APK hasil
 * (field StrDec.KEY), analis serius bisa mendekripsi string. Ini
 * menghambat pembacaan string kasual, BUKAN enkripsi tak terpecahkan.
 * String hasil di-hex (2x ukuran byte asli) — dex sedikit membesar.
 */
public final class StringObfuscator {

    /** Descriptor helper dekripsi runtime (harus sama dengan prot-obfuscator-src). */
    public static final String HELPER_TYPE =
            "Lcom/moddingtools/protector/obfuscator/StrDec;";
    /** Method dekripsi di helper. */
    public static final String HELPER_METHOD = "d";
    /** Nama field kunci di helper. */
    public static final String KEY_FIELD = "KEY";
    /** Placeholder kunci di template stub — diganti kunci per-build. */
    public static final int KEY_PLACEHOLDER = 0x4F424653; // "OBFS"

    private static final int ACC_NATIVE = 0x100;

    /** Hasil obfuscation satu dex. */
    public static class Result {
        /** Dex baru (atau byte asli bila tidak ada string yang dienkripsi). */
        public byte[] dex;
        /** Jumlah const-string yang dienkripsi. */
        public int encrypted;
        /** Jumlah const-string yang dilewati (pengecualian). */
        public int skipped;
        /** Jumlah total const-string di dex. */
        public int totalConstStrings;
        /** Jumlah class di dex hasil. */
        public int classCount;
        /** Kunci XOR per-build (0 bila tidak ada string yang dienkripsi). */
        public int key;
        public String summary = "";
    }

    /** Log opsional selama obfuscation (boleh null). */
    public interface Log {
        void log(String s);
    }

    private StringObfuscator() {}

    /** Kunci XOR acak per-build (int bukan 0). */
    public static int generateKey() {
        SecureRandom r = new SecureRandom();
        int k;
        do {
            k = r.nextInt();
        } while (k == 0);
        return k;
    }

    /** 4 byte kunci (little-endian, urutan sama seperti StrDec.keyBytes). */
    static byte[] keyBytes(int key) {
        return new byte[]{(byte) key, (byte) (key >> 8),
                (byte) (key >> 16), (byte) (key >> 24)};
    }

    /** Enkripsi: byte UTF-8 -> XOR kunci -> hex huruf kecil. */
    public static String encrypt(String plain, int key) {
        if (plain == null) return null;
        byte[] data = plain.getBytes(StandardCharsets.UTF_8);
        byte[] kb = keyBytes(key);
        StringBuilder sb = new StringBuilder(data.length * 2);
        for (int i = 0; i < data.length; i++) {
            int b = (data[i] ^ kb[i & 3]) & 0xFF;
            sb.append(Character.forDigit((b >> 4) & 0xF, 16));
            sb.append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    /** Dekripsi (kebalikan encrypt — dipakai uji round-trip host). */
    public static String decrypt(String hex, int key) {
        if (hex == null) return null;
        int n = hex.length() / 2;
        byte[] data = new byte[n];
        byte[] kb = keyBytes(key);
        for (int i = 0; i < n; i++) {
            int b = (hexVal(hex.charAt(i * 2)) << 4) | hexVal(hex.charAt(i * 2 + 1));
            data[i] = (byte) (b ^ kb[i & 3]);
        }
        return new String(data, StandardCharsets.UTF_8);
    }

    static int hexVal(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        if (c >= 'a' && c <= 'f') return c - 'a' + 10;
        if (c >= 'A' && c <= 'F') return c - 'A' + 10;
        return 0;
    }

    /**
     * Kumpulkan string yang TIDAK BOLEH dienkripsi dari SEMUA dex target
     * + keep set manifest: nama class (dot + descriptor) tiap class yang
     * didefinisikan di dex mana pun, plus nama class manifest.
     * Dipakai sekali per Build (rantai antar-dex konsisten).
     */
    public static Set<String> collectSkipStrings(List<byte[]> dexList,
            Set<String> keepClassDotNames) throws IOException {
        Set<String> out = new HashSet<String>();
        if (keepClassDotNames != null) {
            for (String dot : keepClassDotNames) {
                if (dot == null) continue;
                out.add(dot);
                String desc = DexObfuscator.toDescriptor(dot);
                if (desc != null) out.add(desc);
            }
        }
        if (dexList != null) {
            for (byte[] dexBytes : dexList) {
                DexBackedDexFile dex = PairipInjector.loadDex(dexBytes);
                for (ClassDef cd : dex.getClasses()) {
                    out.add(cd.getType());
                    out.add(PairipInjector.toDotName(cd.getType()));
                }
            }
        }
        return out;
    }

    /**
     * Obfuscate SATU dex.
     * @param dexBytes dex target
     * @param helperStubDex obf-stub.dex (berisi StrDec + placeholder KEY)
     * @param key kunci XOR per-build (bukan 0)
     * @param skipStrings string yang tidak boleh dienkripsi (lihat
     *        collectSkipStrings; boleh null)
     * @param log log opsional (boleh null)
     */
    public static Result obfuscate(byte[] dexBytes, byte[] helperStubDex,
            int key, Set<String> skipStrings, Log log) throws IOException {
        if (key == 0) throw new IOException("Obfuscator: kunci tidak boleh 0");
        DexInfo.requireDex(dexBytes, "dex target Obfuscator");
        DexInfo.requireDex(helperStubDex, "obf-stub.dex");
        DexBackedDexFile target = PairipInjector.loadDex(dexBytes);
        DexBackedDexFile template = PairipInjector.loadDex(helperStubDex);
        ClassDef helperClass = null;
        for (ClassDef cd : template.getClasses()) {
            if (HELPER_TYPE.equals(cd.getType())) { helperClass = cd; break; }
        }
        if (helperClass == null) {
            throw new IOException("Obfuscator: class helper " + HELPER_TYPE
                    + " tidak ada di obf-stub.dex");
        }
        // Nama method native di dex ini juga tidak boleh dienkripsi.
        Set<String> skip = (skipStrings == null)
                ? new HashSet<String>() : new HashSet<String>(skipStrings);
        for (ClassDef cd : target.getClasses()) {
            skip.add(cd.getType());
            skip.add(PairipInjector.toDotName(cd.getType()));
            for (Method m : cd.getMethods()) {
                if ((m.getAccessFlags() & ACC_NATIVE) != 0) skip.add(m.getName());
            }
        }
        Worker w = new Worker(dexBytes, target, template, helperClass, key, skip);
        return w.run(log);
    }

    // ================= Worker: tulis-ulang dex + enkripsi string =================

    private static final class Worker {
        private final byte[] originalDex;
        private final DexBackedDexFile target;
        private final DexBackedDexFile template;
        private final ClassDef helperClass;
        private final int key;
        private final Set<String> skip;
        private DexBuilder builder;
        private org.jf.dexlib2.writer.builder.BuilderMethodReference decryptRef;
        private int encrypted = 0;
        private int skipped = 0;
        private int totalConstStrings = 0;
        private int replacedKey = 0;

        Worker(byte[] originalDex, DexBackedDexFile target, DexBackedDexFile template,
                ClassDef helperClass, int key, Set<String> skip) {
            this.originalDex = originalDex;
            this.target = target;
            this.template = template;
            this.helperClass = helperClass;
            this.key = key;
            this.skip = skip;
        }

        Result run(Log log) throws IOException {
            builder = new DexBuilder(target.getOpcodes());
            decryptRef = builder.internMethodReference(
                    new ImmutableMethodReference(HELPER_TYPE, HELPER_METHOD,
                            Collections.singletonList("Ljava/lang/String;"),
                            "Ljava/lang/String;"));
            int targetClasses = 0;
            for (ClassDef cd : target.getClasses()) {
                targetClasses++;
                copyClass(cd, false);
            }
            byte[] out;
            int classCount;
            if (encrypted == 0) {
                // Tidak ada string yang bisa dienkripsi — kembalikan dex
                // ASLI apa adanya (byte-identik), tanpa helper.
                if (log != null) {
                    log.log("Obfuscator: tidak ada string yang bisa dienkripsi "
                            + "di dex ini (" + totalConstStrings
                            + " const-string dilewati) — dex dibiarkan apa adanya");
                }
                Result r = new Result();
                r.dex = Arrays.copyOf(originalDex, originalDex.length);
                r.encrypted = 0;
                r.skipped = skipped;
                r.totalConstStrings = totalConstStrings;
                r.classCount = targetClasses;
                r.key = 0;
                r.summary = "tidak ada string yang dienkripsi (" + skipped
                        + " dilewati) — dex dibiarkan apa adanya";
                return r;
            }
            // Ada string terenkripsi — helper wajib disuntik.
            copyClass(helperClass, true);
            if (replacedKey < 1) {
                throw new IOException("Obfuscator: placeholder kunci KEY tidak "
                        + "ditemukan di template — template berubah, injeksi dibatalkan");
            }
            MemoryDataStore store = new MemoryDataStore();
            builder.writeTo(store);
            out = store.getData();
            int fileSize = (int) (ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
                    .getInt(32) & 0xFFFFFFFFL);
            if (out.length > fileSize && fileSize > 0) out = Arrays.copyOf(out, fileSize);
            if (out.length < fileSize) {
                throw new IOException("Dex hasil Obfuscator terpotong: " + out.length
                        + " byte, header menyatakan " + fileSize);
            }
            DexInfo.requireDex(out, "dex hasil Obfuscator");
            DexInfo parsed = DexInfo.parse(out);
            if (parsed.classDefsSize != targetClasses + 1) {
                throw new IOException("Dex hasil Obfuscator tidak valid: class_defs "
                        + parsed.classDefsSize + ", diharapkan " + (targetClasses + 1));
            }
            Result r = new Result();
            r.dex = out;
            r.encrypted = encrypted;
            r.skipped = skipped;
            r.totalConstStrings = totalConstStrings;
            r.classCount = (int) parsed.classDefsSize;
            r.key = key;
            r.summary = encrypted + " string dienkripsi, " + skipped
                    + " dilewati, helper StrDec disuntik (kunci "
                    + String.format("%08x", key) + ")";
            return r;
        }

        /** Salin satu class ke builder; isHelper=true hanya untuk StrDec. */
        private void copyClass(ClassDef cd, boolean isHelper) throws IOException {
            List<org.jf.dexlib2.writer.builder.BuilderField> fields =
                    new ArrayList<org.jf.dexlib2.writer.builder.BuilderField>();
            for (Field f : cd.getFields()) {
                EncodedValue init = f.getInitialValue();
                // Field kunci helper: nilai awal diganti kunci per-build.
                if (isHelper && KEY_FIELD.equals(f.getName()) && init != null) {
                    init = new ImmutableIntEncodedValue(key);
                    replacedKey++;
                }
                fields.add(builder.internField(cd.getType(), f.getName(), f.getType(),
                        f.getAccessFlags(), init,
                        rewriteAnnotations(f.getAnnotations()),
                        f.getHiddenApiRestrictions()));
            }
            List<org.jf.dexlib2.writer.builder.BuilderMethod> methods =
                    new ArrayList<org.jf.dexlib2.writer.builder.BuilderMethod>();
            for (Method m : cd.getMethods()) {
                // Helper TIDAK dienkripsi (string-nya sendiri, mis. di
                // d(), harus tetap polos — kalau tidak, dekripsi akan
                // memanggil dirinya sendiri tanpa henti).
                // <clinit> target juga tidak dienkripsi (konservatif).
                boolean doEncrypt = !isHelper && !"<clinit>".equals(m.getName());
                MethodImplementation impl = (m.getImplementation() == null)
                        ? null : rewriteImplementation(m.getImplementation(), doEncrypt, isHelper);
                List<MethodParameter> newParams =
                        new ArrayList<MethodParameter>(m.getParameters().size());
                for (MethodParameter p : m.getParameters()) {
                    newParams.add(new ImmutableMethodParameter(p.getType(),
                            rewriteAnnotations(p.getAnnotations()), p.getName()));
                }
                methods.add(builder.internMethod(cd.getType(), m.getName(), newParams,
                        m.getReturnType(), m.getAccessFlags(),
                        rewriteAnnotations(m.getAnnotations()),
                        m.getHiddenApiRestrictions(), impl));
            }
            builder.internClassDef(cd.getType(), cd.getAccessFlags(), cd.getSuperclass(),
                    cd.getInterfaces(), cd.getSourceFile(),
                    rewriteAnnotations(cd.getAnnotations()), fields, methods);
        }

        /**
         * Tulis ulang implementasi method. Penggantian const-string
         * MENGUBAH ukuran kode, jadi di sini dibangun peta alamat
         * lama -> baru per instruksi; offset cabang (goto/if/switch/
         * fill-array) dan try block dipetakan ulang lewat peta itu.
         * Debug info dibuang (seperti DexObfuscator/R8/Pairip).
         */
        /**
         * Tulis ulang implementasi method. Penggantian const-string
         * MENGUBAH ukuran kode, jadi di sini dibangun peta alamat
         * lama -> baru per instruksi; offset cabang (goto/if/switch/
         * fill-array) dan try block dipetakan ulang lewat peta itu.
         * Instruksi cabang yang offset-nya tidak lagi muat setelah
         * penyisipan DILEBARKAN (goto -> goto/16 -> goto/32; if-* ->
         * if-terbalik + goto/32) lewat loop fixpoint — pelebaran hanya
         * menambah ukuran, jadi loop pasti berhenti. Debug info
         * dibuang (seperti DexObfuscator/R8/Pairip).
         */
        private MethodImplementation rewriteImplementation(MethodImplementation impl,
                boolean doEncrypt, boolean isHelper) throws IOException {
            // Kumpulkan instruksi asli + alamat lama tiap instruksi.
            List<Instruction> orig = new ArrayList<Instruction>();
            for (Instruction insn : impl.getInstructions()) orig.add(insn);
            int n = orig.size();
            int[] oldAddr = new int[n + 1]; // alamat awal tiap instruksi + sentinel akhir
            // Keputusan enkripsi per instruksi — simpan supaya konsisten.
            boolean[] encryptThis = new boolean[n];
            String[] encryptedHex = new String[n];
            int[] size = new int[n]; // ukuran BARU tiap instruksi (berubah saat pelebaran)
            int[] form = new int[n]; // bentuk cabang: 0 = asli, 1 = lebar sekali, 2 = lebar dua kali
            int oldPos = 0;
            for (int i = 0; i < n; i++) {
                Instruction insn = orig.get(i);
                oldAddr[i] = oldPos;
                int sz = insn.getCodeUnits();
                int nsz = sz;
                if (doEncrypt) {
                    Opcode op = insn.getOpcode();
                    if ((op == Opcode.CONST_STRING || op == Opcode.CONST_STRING_JUMBO)
                            && insn instanceof ReferenceInstruction) {
                        Reference ref = ((ReferenceInstruction) insn).getReference();
                        if (ref instanceof StringReference) {
                            String s = ((StringReference) ref).getString();
                            totalConstStrings++;
                            if (shouldEncrypt(s)) {
                                encryptThis[i] = true;
                                encryptedHex[i] = encrypt(s, key);
                                // 31c(3) + 35c(3) + 11x(1) = 7 code unit.
                                nsz = 7;
                                encrypted++;
                            } else {
                                skipped++;
                            }
                        }
                    }
                }
                size[i] = nsz;
                oldPos += sz;
            }
            oldAddr[n] = oldPos;
            // Loop fixpoint pelebaran cabang: hitung peta dari ukuran
            // saat ini, periksa tiap cabang, lebarkan yang tidak muat,
            // ulangi sampai tidak ada yang berubah. Jarak cabang-target
            // tidak pernah menyusut saat ukuran bertambah, jadi bentuk
            // yang dibutuhkan monoton naik dan loop pasti berhenti.
            AddrMap map = null;
            for (int iter = 0; iter < 64; iter++) {
                int[] newAddr = new int[n + 1];
                int newPos = 0;
                for (int i = 0; i < n; i++) { newAddr[i] = newPos; newPos += size[i]; }
                newAddr[n] = newPos;
                map = new AddrMap(oldAddr, newAddr, n);
                boolean changed = false;
                for (int i = 0; i < n; i++) {
                    if (encryptThis[i]) continue;
                    Instruction insn = orig.get(i);
                    Format fmt = insn.getOpcode().format;
                    if (fmt != Format.Format10t && fmt != Format.Format20t
                            && fmt != Format.Format21t && fmt != Format.Format22t) continue;
                    int oldTarget = oldAddr[i] + offset(insn);
                    int need = map.map(oldTarget) - map.map(oldAddr[i]);
                    int want = widenForm(insn.getOpcode(), need);
                    if (want > form[i]) {
                        form[i] = want;
                        size[i] = widenedSize(insn.getOpcode(), want);
                        changed = true;
                    }
                }
                if (!changed) break;
                if (iter == 63) {
                    throw new IOException("Obfuscator: pelebaran cabang tidak stabil "
                            + "di method (loop fixpoint) — build dibatalkan");
                }
            }

            List<Instruction> insns = new ArrayList<Instruction>();
            for (int i = 0; i < n; i++) {
                Instruction insn = orig.get(i);
                if (encryptThis[i]) {
                    int reg = regA(insn);
                    String hex = encryptedHex[i];
                    // const-string/jumbo (31c) SELALU — aman untuk index
                    // string berapa pun (string baru dapat index besar).
                    insns.add(new BuilderInstruction31c(Opcode.CONST_STRING_JUMBO, reg,
                            builder.internStringReference(hex)));
                    if (reg <= 15) {
                        insns.add(new BuilderInstruction35c(Opcode.INVOKE_STATIC,
                                1, reg, 0, 0, 0, 0, decryptRef));
                    } else {
                        // Register > 15 tidak muat di format 35c (4 bit)
                        // — pakai bentuk range (3rc, 16 bit).
                        insns.add(new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,
                                reg, 1, decryptRef));
                    }
                    insns.add(new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, reg));
                } else if (form[i] > 0) {
                    emitBranch(insns, insn, oldAddr[i], map, form[i]);
                } else {
                    insns.add(rewriteInstruction(insn, oldAddr[i], map, isHelper));
                }
            }
            List<TryBlock<? extends ExceptionHandler>> tries =
                    new ArrayList<TryBlock<? extends ExceptionHandler>>();
            for (TryBlock<? extends ExceptionHandler> tb : impl.getTryBlocks()) {
                List<WriterExceptionHandler> handlers =
                        new ArrayList<WriterExceptionHandler>();
                for (ExceptionHandler h : tb.getExceptionHandlers()) {
                    String t = h.getExceptionType();
                    org.jf.dexlib2.writer.builder.BuilderTypeReference ref =
                            (t == null) ? null : builder.internTypeReference(t);
                    handlers.add(new WriterExceptionHandler(ref,
                            map.map(h.getHandlerCodeAddress())));
                }
                int newStart = map.map(tb.getStartCodeAddress());
                int newEnd = map.map(tb.getStartCodeAddress() + tb.getCodeUnitCount());
                tries.add(new WriterTryBlock(newStart, newEnd - newStart, handlers));
            }
            return new SimpleMethodImplementation(impl.getRegisterCount(), insns, tries);
        }

        /** Bentuk minimal cabang yang muat untuk offset `need` (0 = asli). */
        private static int widenForm(Opcode op, int need) {
            Format fmt = op.format;
            if (fmt == Format.Format10t) {
                if (need >= -128 && need <= 127) return 0;
                if (need >= -32768 && need <= 32767) return 1;
                return 2;
            }
            if (fmt == Format.Format20t) {
                if (need >= -32768 && need <= 32767) return 0;
                return 1;
            }
            if (fmt == Format.Format21t || fmt == Format.Format22t) {
                if (need >= -32768 && need <= 32767) return 0;
                return 1;
            }
            return 0;
        }

        /** Ukuran (code unit) cabang dalam bentuk `form`. */
        private static int widenedSize(Opcode op, int form) {
            Format fmt = op.format;
            if (fmt == Format.Format10t) return form == 0 ? 1 : (form == 1 ? 2 : 3);
            if (fmt == Format.Format20t) return form == 0 ? 2 : 3;
            if (fmt == Format.Format21t || fmt == Format.Format22t) return form == 0 ? 2 : 5;
            return -1;
        }

        /** Opcode if-* kebalikan (kondisi dibalik). */
        private static Opcode inverseIf(Opcode op) {
            switch (op) {
                case IF_EQ: return Opcode.IF_NE;
                case IF_NE: return Opcode.IF_EQ;
                case IF_LT: return Opcode.IF_GE;
                case IF_GE: return Opcode.IF_LT;
                case IF_GT: return Opcode.IF_LE;
                case IF_LE: return Opcode.IF_GT;
                case IF_EQZ: return Opcode.IF_NEZ;
                case IF_NEZ: return Opcode.IF_EQZ;
                case IF_LTZ: return Opcode.IF_GEZ;
                case IF_GEZ: return Opcode.IF_LTZ;
                case IF_GTZ: return Opcode.IF_LEZ;
                case IF_LEZ: return Opcode.IF_GTZ;
                default: return null;
            }
        }

        /**
         * Tulis instruksi cabang yang DILEBARKAN (form > 0) ke daftar.
         * if-* yang dilebarkan menjadi: if-terbalik (loncat 5 unit,
         * melewati goto/32) + goto/32 ke target asli.
         */
        private void emitBranch(List<Instruction> insns, Instruction insn,
                int insnOldAddr, AddrMap map, int form) throws IOException {
            Opcode op = insn.getOpcode();
            Format fmt = op.format;
            ImmutableInstructionFactory f = ImmutableInstructionFactory.INSTANCE;
            int oldTarget = insnOldAddr + offset(insn);
            int newTarget = map.map(oldTarget);
            int newAddr = map.map(insnOldAddr);
            if (fmt == Format.Format10t) {
                if (form == 1) {
                    insns.add(f.makeInstruction20t(Opcode.GOTO_16, newTarget - newAddr));
                } else {
                    insns.add(f.makeInstruction30t(Opcode.GOTO_32, newTarget - newAddr));
                }
                return;
            }
            if (fmt == Format.Format20t) {
                insns.add(f.makeInstruction30t(Opcode.GOTO_32, newTarget - newAddr));
                return;
            }
            if (fmt == Format.Format21t || fmt == Format.Format22t) {
                Opcode inv = inverseIf(op);
                if (inv == null) {
                    throw new IOException("Obfuscator: tidak ada kebalikan if untuk " + op);
                }
                // if-terbalik di newAddr (2 unit) -> target newAddr+5.
                if (fmt == Format.Format21t) {
                    insns.add(f.makeInstruction21t(inv, regA(insn), 5));
                } else {
                    insns.add(f.makeInstruction22t(inv, regA(insn), regB(insn), 5));
                }
                // goto/32 di newAddr+2 -> target asli.
                insns.add(f.makeInstruction30t(Opcode.GOTO_32, newTarget - (newAddr + 2)));
                return;
            }
            throw new IOException("Obfuscator: cabang tidak bisa dilebarkan: " + op);
        }

        /** Peta alamat kode lama -> baru untuk satu method. */
        private static final class AddrMap {
            private final int[] oldAddr;
            private final int[] newAddr;
            private final int n;

            AddrMap(int[] oldAddr, int[] newAddr, int n) {
                this.oldAddr = oldAddr;
                this.newAddr = newAddr;
                this.n = n;
            }

            /** Alamat lama (code unit) -> alamat baru. */
            int map(int old) {
                if (old <= oldAddr[0]) return newAddr[0];
                if (old >= oldAddr[n]) return newAddr[n];
                // Cari instruksi yang memuat alamat ini (batas instruksi
                // adalah kasus normal untuk start/handler/branch target).
                int lo = 0;
                int hi = n;
                while (lo < hi) {
                    int mid = (lo + hi + 1) / 2;
                    if (oldAddr[mid] <= old) lo = mid; else hi = mid - 1;
                }
                int delta = old - oldAddr[lo];
                int span = oldAddr[lo + 1] - oldAddr[lo];
                int newSpan = newAddr[lo + 1] - newAddr[lo];
                // Di tengah instruksi (tidak seharusnya terjadi) — skala
                // proporsional lalu clamp ke ukuran baru.
                int nd = (span <= 0) ? 0 : (int) ((long) delta * newSpan / span);
                if (nd > newSpan) nd = newSpan;
                return newAddr[lo] + nd;
            }
        }

        /** True bila string boleh dienkripsi (bukan pengecualian). */
        private boolean shouldEncrypt(String s) {
            if (s == null || s.length() == 0) return false;
            if (skip.contains(s)) return false;
            // Terlihat seperti descriptor class (Lcom/foo/Bar;) — jangan.
            if (s.length() > 2 && s.charAt(0) == 'L' && s.endsWith(";")) return false;
            return true;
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

        /**
         * Tulis ulang satu instruksi (identitas — TIDAK ada rename).
         * Instruksi cabang dipetakan ulang offset-nya lewat peta alamat,
         * karena penggantian const-string mengubah jarak cabang-target.
         * const-string yang TIDAK dienkripsi disalin apa adanya (21c/31c
         * lewat rewriteReference — placeholder kunci helper diganti
         * di tempat lain, lihat copyClass).
         */
        private Instruction rewriteInstruction(Instruction insn, int insnOldAddr,
                AddrMap map, boolean isHelper) throws IOException {
            Opcode op = insn.getOpcode();
            Format fmt = op.format;
            ImmutableInstructionFactory f = ImmutableInstructionFactory.INSTANCE;
            if (fmt == Format.Format10x) {
                return f.makeInstruction10x(op);
            } else if (fmt == Format.Format12x) {
                return f.makeInstruction12x(op, regA(insn), regB(insn));
            } else if (fmt == Format.Format11n) {
                return f.makeInstruction11n(op, regA(insn), narrow(insn));
            } else if (fmt == Format.Format11x) {
                return f.makeInstruction11x(op, regA(insn));
            } else if (fmt == Format.Format10t) {
                return f.makeInstruction10t(op, remapOffset(insn, insnOldAddr, map));
            } else if (fmt == Format.Format20t) {
                return f.makeInstruction20t(op, remapOffset(insn, insnOldAddr, map));
            } else if (fmt == Format.Format21t) {
                return f.makeInstruction21t(op, regA(insn),
                        remapOffset(insn, insnOldAddr, map));
            } else if (fmt == Format.Format22t) {
                return f.makeInstruction22t(op, regA(insn), regB(insn),
                        remapOffset(insn, insnOldAddr, map));
            } else if (fmt == Format.Format30t) {
                return f.makeInstruction30t(op, remapOffset(insn, insnOldAddr, map));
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
                // const 32-bit: HANYA di method helper — bila d8 menyimpan
                // KEY sebagai const di method (bukan nilai awal field),
                // ganti placeholder dengan kunci per-build. Di method
                // target, konstanta ini TIDAK BOLEH diganti.
                int lit = narrow(insn);
                if (isHelper && lit == KEY_PLACEHOLDER) {
                    replacedKey++;
                    return f.makeInstruction31i(op, regA(insn), key);
                }
                return f.makeInstruction31i(op, regA(insn), lit);
            } else if (fmt == Format.Format31t) {
                return f.makeInstruction31t(op, regA(insn),
                        remapOffset(insn, insnOldAddr, map));
            } else if (fmt == Format.Format32x) {
                return f.makeInstruction32x(op, regA(insn), regB(insn));
            } else if (fmt == Format.Format51l) {
                return f.makeInstruction51l(op, regA(insn), wide(insn));
            } else if (fmt == Format.Format21c) {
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
            throw new IOException("Obfuscator: format instruksi tidak didukung: " + fmt
                    + " (opcode " + op + ")");
        }

        /** Offset cabang lama (relatif) -> offset baru lewat peta alamat. */
        private int remapOffset(Instruction insn, int insnOldAddr, AddrMap map) {
            int oldTarget = insnOldAddr + offset(insn);
            int newTarget = map.map(oldTarget);
            int newAddr = map.map(insnOldAddr);
            return newTarget - newAddr;
        }

        /** Tulis ulang satu referensi instruksi menjadi referensi Builder* (identitas). */
        private Reference rewriteReference(Reference ref) throws IOException {
            if (ref instanceof StringReference) {
                return builder.internStringReference(((StringReference) ref).getString());
            }
            if (ref instanceof TypeReference) {
                return builder.internTypeReference(((TypeReference) ref).getType());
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
            throw new IOException("Obfuscator: tipe referensi tidak didukung: "
                    + ref.getClass().getName());
        }

        // ---- anotasi + encoded value (identitas — string di sini TIDAK dienkripsi) ----

        private Set<ImmutableAnnotation> rewriteAnnotations(
                java.util.Collection<? extends Annotation> anns) throws IOException {
            if (anns == null || anns.isEmpty()) return Collections.emptySet();
            Set<ImmutableAnnotation> out = new HashSet<ImmutableAnnotation>();
            for (Annotation a : anns) {
                Set<ImmutableAnnotationElement> els =
                        new HashSet<ImmutableAnnotationElement>();
                for (AnnotationElement el : a.getElements()) {
                    els.add(new ImmutableAnnotationElement(el.getName(),
                            rewriteEncodedValue(el.getValue())));
                }
                out.add(new ImmutableAnnotation(a.getVisibility(), a.getType(), els));
            }
            return out;
        }

        private ImmutableEncodedValue rewriteEncodedValue(EncodedValue ev) throws IOException {
            if (ev == null) return null;
            if (ev instanceof BooleanEncodedValue || ev instanceof ByteEncodedValue
                    || ev instanceof CharEncodedValue || ev instanceof DoubleEncodedValue
                    || ev instanceof FloatEncodedValue || ev instanceof IntEncodedValue
                    || ev instanceof LongEncodedValue || ev instanceof ShortEncodedValue
                    || ev instanceof org.jf.dexlib2.iface.value.NullEncodedValue) {
                return ImmutableEncodedValueFactory.of(ev);
            }
            if (ev instanceof StringEncodedValue) {
                return new ImmutableStringEncodedValue(
                        ((StringEncodedValue) ev).getValue());
            }
            if (ev instanceof TypeEncodedValue) {
                return new ImmutableTypeEncodedValue(
                        ((TypeEncodedValue) ev).getValue());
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
                Set<ImmutableAnnotationElement> els =
                        new HashSet<ImmutableAnnotationElement>();
                for (AnnotationElement el : av.getElements()) {
                    els.add(new ImmutableAnnotationElement(el.getName(),
                            rewriteEncodedValue(el.getValue())));
                }
                return new ImmutableAnnotationEncodedValue(av.getType(), els);
            }
            if (ev instanceof ArrayEncodedValue) {
                List<ImmutableEncodedValue> vals = new ArrayList<ImmutableEncodedValue>();
                for (EncodedValue v : ((ArrayEncodedValue) ev).getValue()) {
                    vals.add(rewriteEncodedValue(v));
                }
                return new ImmutableArrayEncodedValue(vals);
            }
            if (ev instanceof MethodHandleEncodedValue) {
                return new ImmutableMethodHandleEncodedValue(
                        toImmutableMethodHandleRef(
                                ((MethodHandleEncodedValue) ev).getValue()));
            }
            if (ev instanceof MethodTypeEncodedValue) {
                return new ImmutableMethodTypeEncodedValue(
                        toImmutableMethodProtoRef(
                                ((MethodTypeEncodedValue) ev).getValue()));
            }
            throw new IOException("Obfuscator: encoded value tidak didukung: "
                    + ev.getClass().getName());
        }

        // ---- referensi: versi Immutable (anotasi/encoded value) ----

        private ImmutableFieldReference toImmutableFieldRef(FieldReference ref) {
            return new ImmutableFieldReference(ref.getDefiningClass(), ref.getName(),
                    ref.getType());
        }

        private ImmutableMethodReference toImmutableMethodRef(MethodReference ref) {
            List<String> params = new ArrayList<String>();
            for (CharSequence p : ref.getParameterTypes()) params.add(p.toString());
            return new ImmutableMethodReference(ref.getDefiningClass(), ref.getName(),
                    params, ref.getReturnType());
        }

        private ImmutableMethodProtoReference toImmutableMethodProtoRef(MethodProtoReference p) {
            List<String> params = new ArrayList<String>();
            for (CharSequence t : p.getParameterTypes()) params.add(t.toString());
            return new ImmutableMethodProtoReference(params, p.getReturnType());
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
                throw new IOException("Obfuscator: method handle member tidak didukung: "
                        + member.getClass().getName());
            }
            return new ImmutableMethodHandleReference(mh.getMethodHandleType(), imm);
        }

        // ---- referensi: versi Builder (instruksi — DexWriter butuh Builder*) ----

        private org.jf.dexlib2.writer.builder.BuilderFieldReference toBuilderFieldRef(
                FieldReference ref) {
            return builder.internFieldReference(toImmutableFieldRef(ref));
        }

        private org.jf.dexlib2.writer.builder.BuilderMethodReference toBuilderMethodRef(
                MethodReference ref) {
            return builder.internMethodReference(toImmutableMethodRef(ref));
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
                throw new IOException("Obfuscator: method handle member tidak didukung: "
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
                args.add(rewriteEncodedValue(ev));
            }
            ImmutableCallSiteReference imm = new ImmutableCallSiteReference(cs.getName(),
                    toBuilderMethodHandleRef(cs.getMethodHandle()), cs.getMethodName(),
                    toImmutableMethodProtoRef(cs.getMethodProto()), args);
            return builder.internCallSite(imm);
        }
    }

    // ================= implementasi method + try block (pola PairipInjector) =================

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
}
