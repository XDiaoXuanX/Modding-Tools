import com.moddingtools.patcher.InstallConfirm;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Harness host untuk logika konfirmasi install v1.3 (BUKAN bagian APK).
 * Dijalankan dengan JDK sistem:
 *   javac -d /tmp/il2cpp-test-classes <logic sources> test/InstallConfirmTest.java
 *   java -cp /tmp/il2cpp-test-classes InstallConfirmTest
 *
 * Yang diuji (tanpa HP, tanpa PackageInstaller asli): simulasi Intent
 * status STATUS_PENDING_USER_ACTION dengan peta tag extra
 * ("intent" / "pending" / "other" — sama seperti yang dibangun
 * InstallReceiver dari Bundle status):
 *  (a) extra di kunci "android.content.pm.extra.INTENT" (PackageInstaller.
 *      EXTRA_INTENT, @hide) -> KIND_INTENT, kunci itu.
 *  (b) extra di kunci "android.intent.extra.INTENT" (Intent.EXTRA_INTENT)
 *      -> KIND_INTENT, kunci itu.
 *  (c) extra berupa PendingIntent (di kunci PM maupun di kunci acak)
 *      -> KIND_PENDING, kunci itu.
 *  (d) extra kosong / hanya nilai "other" -> KIND_NONE, lalu fallback:
 *      APK tunggal -> FALLBACK_VIEW, bundle -> FALLBACK_SAI.
 * Plus prioritas kunci dan format pesan fallback.
 */
public class InstallConfirmTest {
    static int failures = 0;

    static void checkTrue(String name, boolean cond) {
        System.out.println((cond ? "  OK  " : "  FAIL ") + name);
        if (!cond) failures++;
    }

    static void checkEq(String name, int got, int want) {
        boolean ok = got == want;
        System.out.println((ok ? "  OK  " : "  FAIL ") + name + ": " + got
                + (ok ? "" : " (diharapkan " + want + ")"));
        if (!ok) failures++;
    }

    static void checkEqStr(String name, String got, String want) {
        boolean ok = want.equals(got);
        System.out.println((ok ? "  OK  " : "  FAIL ") + name + ": \"" + got + "\""
                + (ok ? "" : " (diharapkan \"" + want + "\")"));
        if (!ok) failures++;
    }

    static void checkContains(String name, String got, String want) {
        boolean ok = got != null && got.contains(want);
        System.out.println((ok ? "  OK  " : "  FAIL ") + name + ": \"" + got + "\""
                + (ok ? "" : " (tidak mengandung \"" + want + "\")"));
        if (!ok) failures++;
    }

    static Map<String, String> tags(String... kv) {
        Map<String, String> m = new HashMap<String, String>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
        return m;
    }

    public static void main(String[] args) {
        // --- (a) extra di kunci PackageInstaller.EXTRA_INTENT ---
        InstallConfirm.Found a = InstallConfirm.find(
                tags(InstallConfirm.KEY_PM, "intent"));
        checkEq("(a) KEY_PM intent -> KIND_INTENT", a.kind, InstallConfirm.KIND_INTENT);
        checkEqStr("(a) KEY_PM intent -> kunci dipakai", a.key, InstallConfirm.KEY_PM);
        checkTrue("(a) found() true", a.found());

        // --- (b) extra di kunci Intent.EXTRA_INTENT ---
        InstallConfirm.Found b = InstallConfirm.find(
                tags(InstallConfirm.KEY_GENERIC, "intent"));
        checkEq("(b) KEY_GENERIC intent -> KIND_INTENT", b.kind, InstallConfirm.KIND_INTENT);
        checkEqStr("(b) KEY_GENERIC intent -> kunci dipakai", b.key, InstallConfirm.KEY_GENERIC);

        // --- (c) extra berupa PendingIntent ---
        InstallConfirm.Found c1 = InstallConfirm.find(
                tags(InstallConfirm.KEY_PM, "pending"));
        checkEq("(c1) KEY_PM pending -> KIND_PENDING", c1.kind, InstallConfirm.KIND_PENDING);
        checkEqStr("(c1) KEY_PM pending -> kunci dipakai", c1.key, InstallConfirm.KEY_PM);
        InstallConfirm.Found c2 = InstallConfirm.find(
                tags("com.oem.custom.CONFIRM", "pending"));
        checkEq("(c2) kunci acak pending -> KIND_PENDING", c2.kind, InstallConfirm.KIND_PENDING);
        checkEqStr("(c2) kunci acak pending -> kunci dipakai", c2.key, "com.oem.custom.CONFIRM");
        InstallConfirm.Found c3 = InstallConfirm.find(
                tags("com.oem.custom.CONFIRM", "intent"));
        checkEq("(c3) kunci acak intent (scan) -> KIND_INTENT", c3.kind, InstallConfirm.KIND_INTENT);
        checkEqStr("(c3) kunci acak intent -> kunci dipakai", c3.key, "com.oem.custom.CONFIRM");

        // --- prioritas: KEY_PM menang atas KEY_GENERIC; intent menang atas pending ---
        InstallConfirm.Found p1 = InstallConfirm.find(tags(
                InstallConfirm.KEY_PM, "intent",
                InstallConfirm.KEY_GENERIC, "intent"));
        checkEqStr("prioritas: KEY_PM menang atas KEY_GENERIC", p1.key, InstallConfirm.KEY_PM);
        InstallConfirm.Found p2 = InstallConfirm.find(tags(
                InstallConfirm.KEY_PM, "other",
                InstallConfirm.KEY_GENERIC, "intent"));
        checkEq("prioritas: KEY_PM 'other' dilewati, KEY_GENERIC dipakai",
                p2.kind, InstallConfirm.KIND_INTENT);
        checkEqStr("prioritas: kunci yang dipakai KEY_GENERIC", p2.key, InstallConfirm.KEY_GENERIC);
        InstallConfirm.Found p3 = InstallConfirm.find(tags(
                "x", "pending",
                "y", "intent"));
        checkEq("prioritas scan: intent menang atas pending", p3.kind, InstallConfirm.KIND_INTENT);
        checkEqStr("prioritas scan: kunci intent dipakai", p3.key, "y");

        // --- (d) extra kosong / hanya nilai lain -> KIND_NONE ---
        InstallConfirm.Found d1 = InstallConfirm.find(tags());
        checkEq("(d1) extra kosong -> KIND_NONE", d1.kind, InstallConfirm.KIND_NONE);
        checkTrue("(d1) found() false", !d1.found());
        InstallConfirm.Found d2 = InstallConfirm.find(null);
        checkEq("(d2) tags null -> KIND_NONE", d2.kind, InstallConfirm.KIND_NONE);
        InstallConfirm.Found d3 = InstallConfirm.find(tags(
                "android.content.pm.extra.STATUS", "other",
                "android.content.pm.extra.STATUS_MESSAGE", "other"));
        checkEq("(d3) hanya nilai 'other' -> KIND_NONE", d3.kind, InstallConfirm.KIND_NONE);

        // --- (d) fallback: APK tunggal -> VIEW; bundle -> SAI ---
        checkEq("(d) fallback tunggal+file -> VIEW",
                InstallConfirm.fallbackFor(false, true), InstallConfirm.FALLBACK_VIEW);
        checkEq("(d) fallback bundle -> SAI",
                InstallConfirm.fallbackFor(true, true), InstallConfirm.FALLBACK_SAI);
        checkEq("(d) fallback bundle tanpa file -> SAI (bukan VIEW)",
                InstallConfirm.fallbackFor(true, false), InstallConfirm.FALLBACK_SAI);
        checkEq("(d) fallback tunggal tanpa file -> NONE",
                InstallConfirm.fallbackFor(false, false), InstallConfirm.FALLBACK_NONE);
        checkContains("(d) pesan VIEW berisi 'installer sistem'",
                InstallConfirm.fallbackMessage(InstallConfirm.FALLBACK_VIEW), "installer sistem");
        checkContains("(d) pesan SAI berisi 'SAI'",
                InstallConfirm.fallbackMessage(InstallConfirm.FALLBACK_SAI), "SAI");
        // v1.4: pesan SAI harus menyebut base re-signed, bukan base asli.
        checkContains("(d) pesan SAI menyebut base re-signed",
                InstallConfirm.fallbackMessage(InstallConfirm.FALLBACK_SAI), "base-resigned");
        checkContains("(d) pesan SAI melarang base.apk asli",
                InstallConfirm.fallbackMessage(InstallConfirm.FALLBACK_SAI), "JANGAN pakai base.apk asli");
        checkTrue("(d) TIDAK ADA lagi pesan 'intent-nya kosong' di fallback",
                !InstallConfirm.fallbackMessage(InstallConfirm.FALLBACK_VIEW).contains("intent-nya kosong")
                        && !InstallConfirm.fallbackMessage(InstallConfirm.FALLBACK_SAI).contains("intent-nya kosong")
                        && !InstallConfirm.fallbackMessage(InstallConfirm.FALLBACK_NONE).contains("intent-nya kosong"));

        // --- describeKeys untuk diagnosis ---
        Set<String> empty = new HashSet<String>();
        checkContains("describeKeys kosong", InstallConfirm.describeKeys(empty), "tidak ada extra");
        checkContains("describeKeys null", InstallConfirm.describeKeys(null), "tidak ada extra");
        Set<String> keys = new HashSet<String>();
        keys.add("android.content.pm.extra.STATUS");
        keys.add("com.oem.custom.CONFIRM");
        String desc = InstallConfirm.describeKeys(keys);
        checkContains("describeKeys berisi kunci STATUS", desc, "android.content.pm.extra.STATUS");
        checkContains("describeKeys berisi kunci OEM", desc, "com.oem.custom.CONFIRM");

        System.out.println(failures == 0
                ? "InstallConfirmTest: ALL OK"
                : "InstallConfirmTest: " + failures + " KEGAGALAN");
        if (failures > 0) System.exit(1);
    }
}
