package com.moddingtools.patcher;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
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
 * Injektor Pairip — Protector v3.0 BAGIAN 3 (BUKAN PairIP asli).
 *
 * Menyuntikkan cek signature buatan sendiri ke APK target:
 *  1. Class {@code com.moddingtools.protector.pairip.PairipCheck}
 *     (template dari asset pairip-stub.dex) ditambahkan ke dex yang
 *     berisi Activity launcher target, dengan placeholder sidik jari
 *     diganti sidik jari SHA-256 sertifikat kunci signing protector.
 *  2. Panggilan {@code PairipCheck.check(this)} disuntikkan sebagai
 *     instruksi PERTAMA method {@code onCreate(Bundle)} Activity
 *     launcher — tanpa edit manifest.
 *
 * Mesin tulis-ulang dex di sini memakai pola DexObfuscator (DexBackedDexFile
 * -> DexBuilder) dengan pemetaan IDENTITAS (tidak ada rename): semua class
 * target disalin apa adanya, hanya onCreate launcher yang ditambah hook
 * dan class cek yang ditambahkan. Instruksi TIDAK bisa disalin mentah
 * (DexWriter menuntut referensi Builder* — dibuktikan prototipe: salinan
 * mentah gagal ClassCastException DexBackedMethodReference), jadi tiap
 * instruksi ditulis ulang seperti DexObfuscator.
 *
 * Aturan hook (gagal dengan pesan jelas, bukan diam-diam):
 *  - Activity launcher tidak ada di dex ini -> lempar IOException.
 *  - onCreate tidak ada / abstract / native / tanpa implementasi ->
 *    lempar IOException.
 *  - Placeholder tidak terganti sama sekali -> lempar IOException
 *    (template berubah tanpa sepengetahuan injector).
 *
 * Detail hook: invoke-static 35c = 3 code unit; try block onCreate
 * digeser +3 code unit (start + handler). Branch memakai offset
 * relatif — prepend di awal menggeser cabang dan targetnya sama jauh,
 * jadi offset relatif tetap benar. Debug info DIBUANG (seperti
 * DexObfuscator/R8). Register count onCreate TIDAK berubah (p0 = this
 * dipakai ulang sebagai argumen check).
 */
public final class PairipInjector {

    /** Descriptor class cek (harus sama dengan prot-pairip-src). */
    public static final String CHECK_TYPE =
            "Lcom/moddingtools/protector/pairip/PairipCheck;";
    /** Method cek yang dipanggil dari onCreate target. */
    public static final String CHECK_METHOD = "check";
    /** Nama field sidik jari di class cek. */
    public static final String FINGERPRINT_FIELD = "EXPECTED_SHA256";
    /** Placeholder di template — diganti sidik jari saat Build. */
    public static final String PLACEHOLDER =
            "0000000000000000000000000000000000000000000000000000000000000000";

    /** Ukuran invoke-static format 35c dalam code unit (untuk geser try block). */
    private static final int HOOK_CODE_UNITS = 3;
    private static final int ACC_NATIVE = 0x100;
    private static final int ACC_ABSTRACT = 0x400;

    /** Hasil injeksi ke satu dex. */
    public static class Result {
        /** Dex baru (target + class cek + hook onCreate). */
        public byte[] dex;
        /** Nama Activity launcher (dot), mis. com.unity3d.player.UnityPlayerActivity. */
        public String launcherActivity = "";
        /** Sidik jari yang dibakar ke class cek. */
        public String fingerprint = "";
        /** Jumlah const-string placeholder yang diganti. */
        public int replacedStrings;
        /** Jumlah class di dex hasil. */
        public int classCount;
        public String summary = "";
    }

    private PairipInjector() {}

    /** SHA-256 (hex huruf besar, tanpa pemisah) dari byte sertifikat DER. */
    public static String sha256Hex(byte[] data) {
        if (data == null) return "";
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(data);
            StringBuilder sb = new StringBuilder(d.length * 2);
            for (int i = 0; i < d.length; i++) {
                sb.append(Character.forDigit((d[i] >> 4) & 0xF, 16));
                sb.append(Character.forDigit(d[i] & 0xF, 16));
            }
            return sb.toString().toUpperCase();
        } catch (Exception e) {
            throw new RuntimeException("SHA-256 tidak tersedia", e);
        }
    }

    /** "com.foo.Bar" -> "Lcom/foo/Bar;" (pola DexObfuscator.toDescriptor). */
    public static String toDescriptor(String dotName) {
        if (dotName == null) return null;
        String n = dotName.trim();
        if (n.length() == 0) return n;
        if (n.startsWith("L") && n.endsWith(";")) return n;
        if (n.startsWith(".")) n = n.substring(1);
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

    /** "Lcom/foo/Bar;" -> "com.foo.Bar". */
    public static String toDotName(String descriptor) {
        if (descriptor == null) return "";
        String n = descriptor;
        if (n.startsWith("L")) n = n.substring(1);
        if (n.endsWith(";")) n = n.substring(0, n.length() - 1);
        return n.replace('/', '.').replace('$', '.');
    }

    /**
     * Cari index dex di list yang berisi class Activity launcher.
     * @param dexList byte tiap .dex (urutan sama seperti protList)
     * @param launcherDescriptor descriptor class launcher
     * @return index dex, atau -1 bila tidak ada dex yang berisi class itu.
     */
    public static int findLauncherDexIndex(List<byte[]> dexList, String launcherDescriptor)
            throws IOException {
        if (dexList == null || launcherDescriptor == null) return -1;
        for (int i = 0; i < dexList.size(); i++) {
            DexBackedDexFile dex = loadDex(dexList.get(i));
            for (ClassDef cd : dex.getClasses()) {
                if (launcherDescriptor.equals(cd.getType())) return i;
            }
        }
        return -1;
    }

    /**
     * Inject Pairip ke SATU dex (dex ini HARUS berisi Activity launcher).
     * @param targetDexBytes dex target yang berisi Activity launcher
     * @param templateDexBytes pairip-stub.dex (berisi PairipCheck + placeholder)
     * @param launcherDescriptor descriptor Activity launcher
     * @param fingerprint SHA-256 sertifikat kunci signing protector (64 hex)
     */
    public static Result inject(byte[] targetDexBytes, byte[] templateDexBytes,
            String launcherDescriptor, String fingerprint) throws IOException {
        if (fingerprint == null || !fingerprint.matches("(?i)[0-9A-F]{64}")) {
            throw new IOException("Pairip: sidik jari tidak valid (harus 64 hex): "
                    + fingerprint);
        }
        DexInfo.requireDex(targetDexBytes, "dex target Pairip");
        DexInfo.requireDex(templateDexBytes, "pairip-stub.dex");
        DexBackedDexFile target = loadDex(targetDexBytes);
        DexBackedDexFile template = loadDex(templateDexBytes);

        // Validasi awal (gagal cepat, pesan jelas): launcher + onCreate
        // harus ada dan bisa di-instrumentasi.
        ClassDef launcherClass = null;
        Method onCreate = null;
        for (ClassDef cd : target.getClasses()) {
            if (launcherDescriptor.equals(cd.getType())) { launcherClass = cd; break; }
        }
        if (launcherClass == null) {
            throw new IOException("Pairip: Activity launcher " + launcherDescriptor
                    + " tidak ada di dex ini");
        }
        for (Method m : launcherClass.getMethods()) {
            if (isOnCreate(m)) { onCreate = m; break; }
        }
        if (onCreate == null) {
            throw new IOException("Pairip: onCreate(Bundle) tidak ditemukan di "
                    + toDotName(launcherDescriptor) + " — tidak bisa di-instrumentasi");
        }
        int flags = onCreate.getAccessFlags();
        if ((flags & ACC_ABSTRACT) != 0 || (flags & ACC_NATIVE) != 0
                || onCreate.getImplementation() == null) {
            throw new IOException("Pairip: onCreate " + toDotName(launcherDescriptor)
                    + " abstract/native/tanpa implementasi — tidak bisa di-instrumentasi");
        }
        ClassDef checkClass = null;
        for (ClassDef cd : template.getClasses()) {
            if (CHECK_TYPE.equals(cd.getType())) { checkClass = cd; break; }
        }
        if (checkClass == null) {
            throw new IOException("Pairip: class cek " + CHECK_TYPE
                    + " tidak ada di pairip-stub.dex");
        }

        Worker w = new Worker(target, template, checkClass, launcherDescriptor,
                fingerprint.toUpperCase());
        return w.run();
    }

    /** True bila method adalah onCreate(Bundle):V yang bisa di-hook. */
    static boolean isOnCreate(Method m) {
        if (m == null || !"onCreate".equals(m.getName())) return false;
        if (!"V".equals(m.getReturnType())) return false;
        List<? extends MethodParameter> params = m.getParameters();
        return params != null && params.size() == 1
                && "Landroid/os/Bundle;".equals(params.get(0).getType());
    }

    /** Muat dex dari byte dengan Opcodes versi dex itu (pola DexObfuscator). */
    static DexBackedDexFile loadDex(byte[] dexBytes) throws IOException {
        DexInfo.requireDex(dexBytes, "dex input");
        String version = "";
        if (dexBytes.length >= 7
                && dexBytes[0] == 'd' && dexBytes[1] == 'e' && dexBytes[2] == 'x') {
            version = new String(new byte[]{dexBytes[4], dexBytes[5], dexBytes[6]},
                    StandardCharsets.UTF_8);
        }
        Opcodes opcodes;
        try {
            opcodes = Opcodes.forDexVersion(Integer.parseInt(version));
        } catch (Exception e) {
            opcodes = Opcodes.forApi(apiLevelForDexVersion(version));
        }
        return new DexBackedDexFile(opcodes, dexBytes);
    }

    /** Versi dex ("035"/"037"/...) -> api level (sama seperti SmaliHelper). */
    static int apiLevelForDexVersion(String version) {
        if ("035".equals(version)) return 24;
        if ("037".equals(version)) return 26;
        if ("038".equals(version)) return 28;
        if ("039".equals(version)) return 33;
        return 28;
    }

    // ================= Worker: tulis-ulang dex (identitas + hook) =================

    private static final class Worker {
        private final DexBackedDexFile target;
        private final DexBackedDexFile template;
        private final ClassDef checkClass;
        private final String launcherDescriptor;
        private final String fingerprint;
        private DexBuilder builder;
        private MethodReference checkRef;
        private int replacedStrings = 0;
        private boolean hooked = false;

        Worker(DexBackedDexFile target, DexBackedDexFile template, ClassDef checkClass,
                String launcherDescriptor, String fingerprint) {
            this.target = target;
            this.template = template;
            this.checkClass = checkClass;
            this.launcherDescriptor = launcherDescriptor;
            this.fingerprint = fingerprint;
        }

        Result run() throws IOException {
            builder = new DexBuilder(target.getOpcodes());
            checkRef = builder.internMethodReference(
                    new ImmutableMethodReference(CHECK_TYPE, CHECK_METHOD,
                            Collections.singletonList("Landroid/content/Context;"), "V"));
            int targetClasses = 0;
            for (ClassDef cd : target.getClasses()) {
                targetClasses++;
                copyClass(cd, launcherDescriptor.equals(cd.getType()));
            }
            if (!hooked) {
                throw new IOException("Pairip: hook onCreate tidak terpasang di "
                        + toDotName(launcherDescriptor));
            }
            // Class cek dari template: field sidik jari diganti, method
            // ditulis ulang (const-string placeholder diganti).
            copyClass(checkClass, false);
            if (replacedStrings < 1) {
                throw new IOException("Pairip: placeholder sidik jari tidak ditemukan "
                        + "di template — template berubah, injeksi dibatalkan");
            }
            MemoryDataStore store = new MemoryDataStore();
            builder.writeTo(store);
            byte[] out = store.getData();
            int fileSize = (int) (ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
                    .getInt(32) & 0xFFFFFFFFL);
            if (out.length > fileSize && fileSize > 0) out = Arrays.copyOf(out, fileSize);
            if (out.length < fileSize) {
                throw new IOException("Dex hasil Pairip terpotong: " + out.length
                        + " byte, header menyatakan " + fileSize);
            }
            DexInfo.requireDex(out, "dex hasil Pairip");
            DexInfo parsed = DexInfo.parse(out);
            if (parsed.classDefsSize != targetClasses + 1) {
                throw new IOException("Dex hasil Pairip tidak valid: class_defs "
                        + parsed.classDefsSize + ", diharapkan " + (targetClasses + 1));
            }
            Result r = new Result();
            r.dex = out;
            r.launcherActivity = toDotName(launcherDescriptor);
            r.fingerprint = fingerprint;
            r.replacedStrings = replacedStrings;
            r.classCount = (int) parsed.classDefsSize;
            r.summary = targetClasses + " class target + PairipCheck, hook onCreate "
                    + r.launcherActivity + ", sidik jari " + fingerprint.substring(0, 8) + "...";
            return r;
        }

        /** Salin satu class ke builder; hook=true hanya untuk class launcher. */
        private void copyClass(ClassDef cd, boolean isLauncher) throws IOException {
            List<org.jf.dexlib2.writer.builder.BuilderField> fields =
                    new ArrayList<org.jf.dexlib2.writer.builder.BuilderField>();
            for (Field f : cd.getFields()) {
                EncodedValue init = f.getInitialValue();
                // Field sidik jari class cek: nilai awal diganti sidik jari asli.
                if (CHECK_TYPE.equals(cd.getType())
                        && FINGERPRINT_FIELD.equals(f.getName()) && init != null) {
                    init = new ImmutableStringEncodedValue(fingerprint);
                    replacedStrings++;
                }
                fields.add(builder.internField(cd.getType(), f.getName(), f.getType(),
                        f.getAccessFlags(), init,
                        rewriteAnnotations(f.getAnnotations()),
                        f.getHiddenApiRestrictions()));
            }
            List<org.jf.dexlib2.writer.builder.BuilderMethod> methods =
                    new ArrayList<org.jf.dexlib2.writer.builder.BuilderMethod>();
            for (Method m : cd.getMethods()) {
                boolean hookThis = isLauncher && isOnCreate(m);
                MethodImplementation impl = (m.getImplementation() == null)
                        ? null : rewriteImplementation(m.getImplementation(), hookThis);
                if (hookThis) hooked = true;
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
         * Tulis ulang implementasi method. Bila hook=true (onCreate
         * launcher), sisipkan invoke-static PairipCheck.check(p0) di
         * AWAL dan geser try block +3 code unit (start + handler).
         * Debug info dibuang (seperti DexObfuscator/R8).
         */
        private MethodImplementation rewriteImplementation(MethodImplementation impl,
                boolean hook) throws IOException {
            List<Instruction> insns = new ArrayList<Instruction>();
            if (hook) {
                insns.add(new BuilderInstruction35c(Opcode.INVOKE_STATIC,
                        1, 0, 0, 0, 0, 0, checkRef));
            }
            for (Instruction insn : impl.getInstructions()) {
                insns.add(rewriteInstruction(insn));
            }
            int shift = hook ? HOOK_CODE_UNITS : 0;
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
                            h.getHandlerCodeAddress() + shift));
                }
                tries.add(new WriterTryBlock(tb.getStartCodeAddress() + shift,
                        tb.getCodeUnitCount(), handlers));
            }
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

        /**
         * Tulis ulang satu instruksi (identitas — TIDAK ada rename).
         * Satu-satunya pengecualian: const-string placeholder diganti
         * sidik jari asli (template PairipCheck).
         */
        private Instruction rewriteInstruction(Instruction insn) throws IOException {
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
                return rewriteInstruction21c(op, regA(insn),
                        ((ReferenceInstruction) insn).getReference());
            } else if (fmt == Format.Format22c) {
                return new BuilderInstruction22c(op, regA(insn), regB(insn),
                        rewriteReference(((ReferenceInstruction) insn).getReference()));
            } else if (fmt == Format.Format31c) {
                return rewriteInstruction31c(op, regA(insn),
                        ((ReferenceInstruction) insn).getReference());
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
            throw new IOException("Pairip: format instruksi tidak didukung: " + fmt
                    + " (opcode " + op + ")");
        }

        /** const-string (21c): placeholder -> sidik jari. */
        private Instruction rewriteInstruction21c(Opcode op, int reg, Reference ref)
                throws IOException {
            if ((op == Opcode.CONST_STRING) && ref instanceof StringReference
                    && PLACEHOLDER.equals(((StringReference) ref).getString())) {
                replacedStrings++;
                return new BuilderInstruction21c(op, reg,
                        builder.internStringReference(fingerprint));
            }
            return new BuilderInstruction21c(op, reg, rewriteReference(ref));
        }

        /** const-string/jumbo (31c): placeholder -> sidik jari. */
        private Instruction rewriteInstruction31c(Opcode op, int reg, Reference ref)
                throws IOException {
            if ((op == Opcode.CONST_STRING_JUMBO) && ref instanceof StringReference
                    && PLACEHOLDER.equals(((StringReference) ref).getString())) {
                replacedStrings++;
                return new BuilderInstruction31c(op, reg,
                        builder.internStringReference(fingerprint));
            }
            return new BuilderInstruction31c(op, reg, rewriteReference(ref));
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
            throw new IOException("Pairip: tipe referensi tidak didukung: "
                    + ref.getClass().getName());
        }

        // ---- anotasi + encoded value (identitas) ----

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
                // Primitif/null tidak berisi referensi — salin apa adanya.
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
            throw new IOException("Pairip: encoded value tidak didukung: "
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
                throw new IOException("Pairip: method handle member tidak didukung: "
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
                throw new IOException("Pairip: method handle member tidak didukung: "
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

    // ================= implementasi method + try block (pola DexObfuscator) =================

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
