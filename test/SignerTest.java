import com.moddingtools.patcher.*;
import java.io.File;

/**
 * Harness host untuk ApkRebuilder + ApkSigner (v1+v2) memakai APK MBS asli.
 *   javac -d /tmp/il2cpp-test-classes <logic sources> test/SignerTest.java
 *   java -cp /tmp/il2cpp-test-classes SignerTest
 * Lalu di shell: apksigner verify + zipalign -c pada signed.apk hasil.
 */
public class SignerTest {
    public static void main(String[] args) throws Exception {
        File home = new File("/home/hatch");
        File splitApk = new File(home, "workspace/mbs-work/orig/split_config.arm64_v8a.apk");
        File work = new File("/tmp/il2cpp-test");
        work.mkdirs();

        // Rebuild split APK dengan .so yang SAMA (tanpa patch) -> unsigned.
        byte[] so = ZipUtil.readFile(new File(work, "libil2cpp.so"));
        File unsignedApk = new File(work, "unsigned-split.apk");
        ApkRebuilder.rebuildApk(splitApk, so, "lib/arm64-v8a/libil2cpp.so", unsignedApk);
        System.out.println("rebuild OK: " + unsignedApk.length() + " byte (asli "
                + splitApk.length() + ")");

        // Sign v1+v2 dengan kunci yang dibuat di /tmp (sama pola dengan di HP).
        File keyDir = new File(work, "signing");
        File signedApk = new File(work, "signed-split.apk");
        ApkSigner.signApk(unsignedApk, signedApk, keyDir);
        System.out.println("sign OK: " + signedApk.length() + " byte");

        ApkSigner.VerifyResult vr = ApkSigner.verifySigningBlock(signedApk);
        System.out.println("verifySigningBlock: ok=" + vr.ok + " (" + vr.details + ")");
        if (!vr.ok) throw new RuntimeException("FAIL: verify signing block");

        // Kunci sama bila dipanggil dua kali (overwrite install).
        File signed2 = new File(work, "signed-split-2.apk");
        ApkSigner.signApk(unsignedApk, signed2, keyDir);
        System.out.println("sign ke-2 OK: " + signed2.length() + " byte");
        System.out.println("SHA-256 signed1: " + ZipUtil.sha256Hex(signedApk));
        System.out.println("SHA-256 signed2: " + ZipUtil.sha256Hex(signed2));
        System.out.println("SIGNERTEST: ALL OK");
    }
}
