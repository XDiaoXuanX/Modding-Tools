import com.moddingtools.patcher.ApkRebuilder;
import com.moddingtools.patcher.ArscEditor;
import com.moddingtools.patcher.AxmlDecoder;
import com.moddingtools.patcher.AxmlEditor;
import com.moddingtools.patcher.SmaliHelper;
import com.moddingtools.patcher.ToolLain;
import com.moddingtools.patcher.ZipUtil;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Harness host untuk v4.12 Tool Lain — BUKAN bagian APK.
 * Menguji: urutan 19 tool (ApkMoreMenuOrder.DEFAULT_ORDER MP-Manager),
 * sembunyi/tampil (pensil), logika greyed-out, inspeksi APK MBS asli,
 * strip/dedupe/optimize/rebuild, hapus Toast + injeksi hook smali
 * (dirakit jadi dex untuk bukti valid), edit manifest (sakelar/izin/
 * package/meta-data), edit resources.arsc, decode manifest, decompile.
 *
 * Dijalankan lewat build/run-regressions-v412.sh (setelah build.sh).
 * Folder kerja di build/tool-test (BUKAN /tmp — pelajaran v3.5).
 */
public class ToolLainTest {
    static int checks = 0, fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) {
            System.out.println("  OK   " + name);
        } else {
            fails++;
            System.out.println("  FAIL " + name);
        }
    }

    static ApkRebuilder.EntryData entry(String name, String text) {
        ApkRebuilder.EntryData ed = new ApkRebuilder.EntryData();
        ed.name = name;
        ed.method = 8;
        ed.time = System.currentTimeMillis();
        ed.data = text.getBytes(StandardCharsets.UTF_8);
        return ed;
    }

    public static void main(String[] args) throws Exception {
        String home = "/home/hatch";
        File mbsBase = new File(home + "/workspace/mbs-work/orig/base.apk");
        File mbsSplit = new File(home + "/workspace/mbs-work/orig/split_config.arm64_v8a.apk");
        File work = new File("build/tool-test");
        SmaliHelper.deleteRecursively(work);
        work.mkdirs();

        System.out.println("== (A) Urutan 19 tool ==");
        String[] expected = {"sign", "opt", "decompile", "refactor", "protect",
                "clone", "add_toast", "remove_toasts", "remove_sig", "sig_health",
                "manifest_toggles", "permissions", "npatch", "multiplex", "il2cpp",
                "patch_libs", "flutter", "frida", "jiagu"};
        check(ToolLain.TOOL_IDS.length == 19, "19 tool");
        check(Arrays.equals(ToolLain.TOOL_IDS, expected),
                "urutan = ApkMoreMenuOrder.DEFAULT_ORDER MP-Manager");
        check("tool_sign".equals(ToolLain.toolStringKey("sign")), "toolStringKey sign");
        check(ToolLain.isKnownTool("jiagu") && !ToolLain.isKnownTool("xxx"),
                "isKnownTool");
        check("apk_more_menu_hidden_ids".equals(ToolLain.PREF_HIDDEN_IDS),
                "kunci prefs sembunyi = MP-Manager");

        System.out.println("== (B) Sembunyi/tampil (pensil) ==");
        Set<String> hidden = new HashSet<String>();
        check(ToolLain.visibleTools(hidden).size() == 19, "semua tampil awalnya");
        hidden = ToolLain.toggleHidden(hidden, "sign");
        hidden = ToolLain.toggleHidden(hidden, "jiagu");
        List<String> vis = ToolLain.visibleTools(hidden);
        check(vis.size() == 17 && !vis.contains("sign") && !vis.contains("jiagu"),
                "2 disembunyikan -> 17 tampil");
        check("opt".equals(vis.get(0)), "urutan tetap setelah sembunyi");
        hidden = ToolLain.toggleHidden(hidden, "sign");
        check(ToolLain.visibleTools(hidden).size() == 18, "toggle lagi -> tampil lagi");

        System.out.println("== (C) Greyed-out (isEnabled) ==");
        ToolLain.ApkInfo plain = new ToolLain.ApkInfo();
        check(!ToolLain.isEnabled("il2cpp", plain), "APK biasa: il2cpp nonaktif");
        check(!ToolLain.isEnabled("flutter", plain), "APK biasa: flutter nonaktif");
        check(!ToolLain.isEnabled("patch_libs", plain), "APK biasa: patch_libs nonaktif");
        check(!ToolLain.isEnabled("jiagu", plain), "APK biasa: jiagu nonaktif");
        check(ToolLain.isEnabled("sign", plain) && ToolLain.isEnabled("clone", plain)
                && ToolLain.isEnabled("frida", plain) && ToolLain.isEnabled("npatch", plain),
                "APK biasa: tool umum aktif");
        ToolLain.ApkInfo il2 = new ToolLain.ApkInfo();
        il2.hasIl2cpp = true;
        il2.hasNativeLibs = true;
        check(ToolLain.isEnabled("il2cpp", il2) && ToolLain.isEnabled("patch_libs", il2),
                "IL2CPP: il2cpp + patch_libs aktif");
        ToolLain.ApkInfo fl = new ToolLain.ApkInfo();
        fl.hasFlutter = true;
        check(ToolLain.isEnabled("flutter", fl), "Flutter: flutter aktif");
        ToolLain.ApkInfo jg = new ToolLain.ApkInfo();
        jg.isJiagu = true;
        check(ToolLain.isEnabled("jiagu", jg), "Jiagu: jiagu aktif");
        check(!ToolLain.isEnabled(null, plain) && !ToolLain.isEnabled("sign", null),
                "null aman");

        System.out.println("== (D) Inspeksi APK MBS asli ==");
        check(mbsBase.isFile(), "MBS base.apk ada");
        ToolLain.ApkInfo base = ToolLain.inspect(mbsBase);
        check(base.dexEntries.size() == 3, "MBS base: 3 dex (" + base.dexEntries + ")");
        check(base.hasIl2cpp, "MBS base: IL2CPP terdeteksi (global-metadata.dat)");
        check(!base.hasFlutter, "MBS base: bukan Flutter");
        check(!base.isJiagu, "MBS base: bukan Jiagu");
        check("com.Locos.MBS".equals(base.packageName),
                "MBS base: package " + base.packageName);
        check(base.launcherActivity != null
                && base.launcherActivity.contains("UnityPlayerActivity"),
                "MBS base: launcher " + base.launcherActivity);
        ToolLain.ApkInfo split = ToolLain.inspect(mbsSplit);
        check(split.hasNativeLibs, "MBS split: ada .so");
        check(split.hasIl2cpp, "MBS split: IL2CPP terdeteksi (libil2cpp.so)");
        check(ToolLain.isEnabled("il2cpp", base) && ToolLain.isEnabled("patch_libs", split),
                "MBS: il2cpp + patch_libs aktif");
        check(!ToolLain.isEnabled("flutter", base) && !ToolLain.isEnabled("jiagu", base),
                "MBS: flutter + jiagu nonaktif");

        System.out.println("== (E) Strip / kesehatan tanda tangan / dedupe ==");
        List<ApkRebuilder.EntryData> syn = new ArrayList<ApkRebuilder.EntryData>();
        syn.add(entry("AndroidManifest.xml", "x"));
        syn.add(entry("META-INF/MANIFEST.MF", "x"));
        syn.add(entry("META-INF/CERT.SF", "x"));
        syn.add(entry("META-INF/CERT.RSA", "x"));
        syn.add(entry("classes.dex", "x"));
        ToolLain.StripResult sr = ToolLain.stripSignature(syn);
        check(sr.removed == 3 && sr.entries.size() == 2, "strip META-INF: 3 dibuang");
        ToolLain.SigHealth h = ToolLain.signatureHealth(mbsBase);
        check(h.isSigned(), "MBS base: bertanda tangan (V1=" + h.hasV1
                + " blok=" + h.hasSigningBlock + ")");
        List<ApkRebuilder.EntryData> dup = new ArrayList<ApkRebuilder.EntryData>();
        dup.add(entry("a.txt", "satu"));
        dup.add(entry("b.txt", "x"));
        dup.add(entry("a.txt", "dua"));
        ToolLain.DedupeResult dr = ToolLain.dedupeEntries(dup);
        check(dr.removed == 1 && dr.entries.size() == 2, "dedupe: 1 duplikat dibuang");
        check("satu".equals(new String(dr.entries.get(0).data, StandardCharsets.UTF_8)),
                "dedupe: yang pertama dipertahankan");

        System.out.println("== (F) Optimize + rebuild dengan penggantian ==");
        File optOut = new File(work, "opt.apk");
        ToolLain.OptimizeResult or = ToolLain.optimizeApk(mbsBase, optOut);
        check(optOut.isFile() && or.entries > 0, "optimize MBS: " + or.entries
                + " entry, " + or.inSize + " -> " + or.outSize + " byte");
        Map<String, byte[]> repl = new HashMap<String, byte[]>();
        repl.put("assets/tool-test.txt", "halo".getBytes(StandardCharsets.UTF_8));
        File rebuilt = new File(work, "rebuilt.apk");
        ToolLain.rebuildWithReplacements(mbsBase, repl, rebuilt);
        byte[] added = ToolLain.readEntry(rebuilt, "assets/tool-test.txt");
        check(added != null && "halo".equals(new String(added, StandardCharsets.UTF_8)),
                "rebuild: entry baru masuk");
        ToolLain.ApkInfo rb = ToolLain.inspect(rebuilt);
        boolean metaInf = false;
        for (String n : rb.entries) if (n.startsWith("META-INF/")) metaInf = true;
        check(!metaInf, "rebuild: META-INF lama dibuang");
        check(rb.dexEntries.size() == 3, "rebuild: dex utuh");

        System.out.println("== (G) Hapus Toast dari smali ==");
        File smaliDir = new File(work, "smali-toast/com/contoh");
        smaliDir.mkdirs();
        String smali = ".class public Lcom/contoh/Main;\n"
                + ".super Landroid/app/Activity;\n"
                + "\n"
                + ".method public onCreate(Landroid/os/Bundle;)V\n"
                + "    .locals 3\n"
                + "    invoke-virtual {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V\n"
                + "    const-string v0, \"halo\"\n"
                + "    const/4 v1, 0x0\n"
                + "    invoke-static {p0, v0, v1}, Landroid/widget/Toast;->makeText(Landroid/content/Context;Ljava/lang/CharSequence;I)Landroid/widget/Toast;\n"
                + "    move-result-object v2\n"
                + "    invoke-virtual {v2}, Landroid/widget/Toast;->show()V\n"
                + "    new-instance v2, Landroid/widget/Toast;\n"
                + "    invoke-direct {v2, p0}, Landroid/widget/Toast;-><init>(Landroid/content/Context;)V\n"
                + "    return-void\n"
                + ".end method\n";
        ZipUtil.writeFile(new File(smaliDir, "Main.smali"),
                smali.getBytes(StandardCharsets.UTF_8));
        ToolLain.RemoveToastsResult rt = ToolLain.removeToastsInSmaliDir(
                new File(work, "smali-toast"));
        check(rt.invokesRemoved == 2, "2 invoke Toast dihapus (" + rt.invokesRemoved + ")");
        check(rt.makeTextNulled == 1, "makeText di-null-kan 1x");
        String after = new String(Files.readAllBytes(
                Paths.get(smaliDir.getPath(), "Main.smali")), StandardCharsets.UTF_8);
        check(after.contains("const/4 v2, 0x0"), "register hasil jadi const/4 v2, 0x0");
        check(!after.contains("->show()V") && !after.contains("->makeText"),
                "show + makeText hilang");
        check(after.contains("Toast;-><init>"), "<init> dibiarkan");
        // Rakit jadi dex — bukti smali hasil edit valid.
        File dexOut = new File(work, "toast-test.dex");
        SmaliHelper.assembleSmaliDir(new File(work, "smali-toast"), dexOut, 28, null);
        check(dexOut.isFile() && dexOut.length() > 0, "smali hasil hapus Toast valid (dex jadi)");

        System.out.println("== (H) Injeksi hook + helper smali ==");
        File hookDir = new File(work, "smali-hook");
        File launcherDir = new File(hookDir, "com/contoh");
        launcherDir.mkdirs();
        String launcherSmali = ".class public Lcom/contoh/Main;\n"
                + ".super Landroid/app/Activity;\n"
                + "\n"
                + ".method public onCreate(Landroid/os/Bundle;)V\n"
                + "    .locals 1\n"
                + "    invoke-virtual {p0, p1}, Landroid/app/Activity;->onCreate(Landroid/os/Bundle;)V\n"
                + "    return-void\n"
                + ".end method\n";
        ZipUtil.writeFile(new File(launcherDir, "Main.smali"),
                launcherSmali.getBytes(StandardCharsets.UTF_8));
        File found = ToolLain.findLauncherSmali(hookDir, "Lcom/contoh/Main;");
        check(found != null && found.getName().equals("Main.smali"),
                "findLauncherSmali ketemu");
        check(ToolLain.findLauncherSmali(hookDir, "Lcom/contoh/Lain;") == null,
                "findLauncherSmali tidak ketemu = null");
        ToolLain.writeHelperSmali(hookDir, "toast");
        ToolLain.writeHelperSmali(hookDir, "frida");
        check(new File(hookDir, "com/moddingtools/toollain/ToastShow.smali").isFile(),
                "ToastShow.smali ditulis");
        check(new File(hookDir, "com/moddingtools/toollain/NativeLoad.smali").isFile(),
                "NativeLoad.smali ditulis");
        boolean first = ToolLain.injectHookIntoSmali(found,
                ToolLain.TOAST_HELPER_TYPE, ToolLain.TOAST_HELPER_METHOD);
        check(first, "hook Toast terpasang");
        boolean second = ToolLain.injectHookIntoSmali(found,
                ToolLain.TOAST_HELPER_TYPE, ToolLain.TOAST_HELPER_METHOD);
        check(!second, "hook kedua idempotent (tidak dobel)");
        String hooked = new String(Files.readAllBytes(found.toPath()),
                StandardCharsets.UTF_8);
        int localsAt = hooked.indexOf(".locals");
        int hookAt = hooked.indexOf("ToastShow;->show");
        int superAt = hooked.indexOf("Activity;->onCreate");
        check(localsAt >= 0 && hookAt > localsAt && hookAt < superAt,
                "hook = instruksi pertama onCreate");
        File hookDex = new File(work, "hook-test.dex");
        SmaliHelper.assembleSmaliDir(hookDir, hookDex, 28, null);
        check(hookDex.isFile() && hookDex.length() > 0,
                "smali hook + helper valid (dex jadi)");

        System.out.println("== (I) Edit manifest MBS asli ==");
        byte[] manifest = ToolLain.readEntry(mbsBase, "AndroidManifest.xml");
        check(manifest != null, "manifest MBS terbaca");
        check("com.Locos.MBS".equals(AxmlEditor.getPackageName(manifest)),
                "getPackageName MBS");
        String launcher = AxmlEditor.getLauncherActivity(manifest);
        check(launcher != null && launcher.contains("UnityPlayerActivity"),
                "getLauncherActivity MBS: " + launcher);
        byte[] edited = AxmlEditor.setApplicationBooleanAttr(manifest, "debuggable", true);
        Boolean dbg = AxmlEditor.getApplicationBooleanAttr(edited, "debuggable");
        check(dbg != null && dbg.booleanValue(), "sakelar debuggable=true terbaca balik");
        edited = AxmlEditor.setApplicationBooleanAttr(edited, "debuggable", false);
        dbg = AxmlEditor.getApplicationBooleanAttr(edited, "debuggable");
        check(dbg != null && !dbg.booleanValue(), "sakelar debuggable=false terbaca balik");
        List<String> perms = AxmlEditor.listUsesPermissions(manifest);
        check(perms.size() > 0, "izin MBS terdaftar: " + perms.size());
        AxmlEditor.EditResult add = AxmlEditor.addUsesPermission(
                manifest, "android.permission.CAMERA");
        check(add.changed && AxmlEditor.listUsesPermissions(add.manifest)
                .contains("android.permission.CAMERA"), "tambah izin CAMERA");
        AxmlEditor.EditResult addAgain = AxmlEditor.addUsesPermission(
                add.manifest, "android.permission.CAMERA");
        check(!addAgain.changed, "tambah izin yang sama = tidak berubah");
        AxmlEditor.EditResult rem = AxmlEditor.removeUsesPermission(
                add.manifest, "android.permission.CAMERA");
        check(rem.changed && !AxmlEditor.listUsesPermissions(rem.manifest)
                .contains("android.permission.CAMERA"), "hapus izin CAMERA");
        byte[] cloned = AxmlEditor.setPackageName(manifest, "com.contoh.mbs2");
        check("com.contoh.mbs2".equals(AxmlEditor.getPackageName(cloned)),
                "klon: package manifest diganti");
        byte[] withMeta = AxmlEditor.addMetaData(manifest,
                ToolLain.META_TOAST_MSG, "Halo dari Tool Lain");
        String decodedMeta = AxmlDecoder.decode(withMeta);
        check(decodedMeta.contains("Halo dari Tool Lain"),
                "meta-data Toast masuk manifest");

        System.out.println("== (J) Edit resources.arsc MBS asli ==");
        byte[] arsc = ToolLain.readEntry(mbsBase, "resources.arsc");
        check(arsc != null, "resources.arsc MBS terbaca");
        List<String> pkgs = ArscEditor.listPackageNames(arsc);
        check(pkgs.contains("com.Locos.MBS"), "arsc package: " + pkgs);
        ArscEditor.PackageRenameResult pr = ArscEditor.renamePackageName(
                arsc, "com.Locos.MBS", "com.contoh.mbs2");
        check(pr.renamed >= 1 && ArscEditor.listPackageNames(pr.arsc)
                .contains("com.contoh.mbs2"), "arsc package diganti (" + pr.renamed + ")");
        ArscEditor.RenameResult rr = ArscEditor.renameObfuscatedKeys(arsc);
        check(rr.arsc != null && rr.arsc.length > 0,
                "refactor arsc jalan (diganti: " + rr.renamed + ")");

        System.out.println("== (K) Decode manifest + decompile ==");
        String decoded = AxmlDecoder.decode(manifest);
        check(decoded.contains("<manifest") && decoded.contains("com.Locos.MBS"),
                "decode manifest: package tampil");
        check(decoded.contains("UnityPlayerActivity"),
                "decode manifest: launcher tampil");
        // APK sintetis: manifest MBS + dex kecil hasil rakitan + asset.
        List<ApkRebuilder.EntryData> synApk = new ArrayList<ApkRebuilder.EntryData>();
        ApkRebuilder.EntryData mEd = new ApkRebuilder.EntryData();
        mEd.name = "AndroidManifest.xml";
        mEd.method = 8;
        mEd.time = System.currentTimeMillis();
        mEd.data = manifest;
        synApk.add(mEd);
        ApkRebuilder.EntryData dEd = new ApkRebuilder.EntryData();
        dEd.name = "classes.dex";
        dEd.method = 8;
        dEd.time = System.currentTimeMillis();
        dEd.data = ZipUtil.readFile(hookDex);
        synApk.add(dEd);
        synApk.add(entry("assets/catatan.txt", "isi asset"));
        File synFile = new File(work, "sintetis.apk");
        ApkRebuilder.writeApk(synFile, synApk);
        File decDir = new File(work, "decompile-out");
        ToolLain.DecompileResult dec = ToolLain.decompileApk(synFile, decDir);
        check(dec.dexCount == 1 && dec.smaliFiles >= 3,
                "decompile: 1 dex, " + dec.smaliFiles + " smali");
        String decManifest = new String(Files.readAllBytes(
                Paths.get(decDir.getPath(), "AndroidManifest.xml")),
                StandardCharsets.UTF_8);
        check(decManifest.contains("com.Locos.MBS"),
                "decompile: manifest jadi teks XML");
        check(new File(decDir, "assets/catatan.txt").isFile(),
                "decompile: asset disalin");
        File decZip = new File(work, "decompile.zip");
        int zipped = ToolLain.zipDirectory(decDir, decZip);
        check(zipped >= 5 && decZip.isFile(), "zipDirectory: " + zipped + " file");

        System.out.println("== (L) Info Flutter / Jiagu ==");
        ToolLain.ApkInfo flInfo = new ToolLain.ApkInfo();
        flInfo.hasFlutter = true;
        flInfo.soEntries.add("lib/arm64-v8a/libapp.so");
        flInfo.soEntries.add("lib/arm64-v8a/libflutter.so");
        ToolLain.FlutterInfo fi = ToolLain.flutterInfo(flInfo);
        check(fi.isFlutter && fi.libAppEntry.endsWith("libapp.so")
                && fi.libFlutterEntry.endsWith("libflutter.so"), "flutterInfo");
        ToolLain.ApkInfo jgInfo = new ToolLain.ApkInfo();
        jgInfo.isJiagu = true;
        jgInfo.jiaguReason = "Application = com.stub.StubApp";
        jgInfo.entries.add("assets/jiagu.dat");
        jgInfo.entries.add("assets/payload.bin");
        jgInfo.entries.add("classes.dex");
        ToolLain.JiaguInfo ji = ToolLain.jiaguInfo(jgInfo);
        check(ji.isJiagu && ji.payloadCandidates.size() == 2,
                "jiaguInfo: 2 kandidat payload " + ji.payloadCandidates);

        System.out.println();
        if (fails == 0) {
            System.out.println("ToolLainTest: ALL OK (" + checks + " cek)");
        } else {
            System.out.println("ToolLainTest: " + fails + " FAIL dari " + checks + " cek");
            System.exit(1);
        }
    }
}
