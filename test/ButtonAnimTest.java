import com.moddingtools.patcher.PressAnim;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Harness host untuk animasi tekan v4.1 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni + baca file, tanpa HP):
 *   javac -encoding UTF-8 -cp <android.jar> -d build/test-classes \
 *     src/com/moddingtools/patcher/PressAnim.java \
 *     build/gen/com/moddingtools/patcher/R.java test/ButtonAnimTest.java
 *   java -cp build/test-classes:<android.jar> ButtonAnimTest
 * (android.jar WAJIB di classpath runtime juga — verifikasi bytecode
 * PressAnim butuh android.view.View; tanpa itu NoClassDefFoundError
 * saat pemanggilan PressAnim pertama. R.java harus digenerate DULU
 * oleh build.sh langkah aapt2 (atau aapt2 compile+link manual) supaya
 * R.id.press_anim_attached ada.)
 *
 * Latar (permintaan user 2026-12-11): semua tombol di berbagai menu fitur
 * bisa BERGERAK seperti kartu "JIWA"/"MEMORI" di aplikasi Muse (foto
 * ~/workspace/user/files/1000719883_4_z112.jpg) — disentuh mengecil,
 * dilepas membal kembali. HANYA scale yang berubah; warna/latar tetap
 * dari ThemeManager; fungsi dan alur TIDAK berubah.
 *
 * Yang diuji:
 *  (A) STATIS KODE PressAnim — helper ada; listener mengembalikan false
 *      (klik tetap jalan); tekan 0.95/~100ms, lepas 1.0/~180ms + overshoot;
 *      animasi dibatalkan dulu sebelum yang baru (tidak menumpuk);
 *      Spinner/EditText/ProgressBar/drawerOverlay TIDAK dianimasikan;
 *      TIDAK ADA perubahan warna/latar di kode animasi; attach idempotent
 *      (tag PressModel); attachAll walk rekursif; resetScales kembalikan
 *      scale ke 1.0.
 *  (B) SIMULASI MODEL MURNI (PressModel, logika yang sama dipakai
 *      listener) — tekan -> 0.95; lepas -> 1.0; batal -> 1.0; tekan cepat
 *      berulang -> tetap 0.95 (tidak menumpuk, bukan 0.95^n); GONE/reset
 *      -> 1.0; konstanta 0.95/1.0/100/180.
 *  (C) STATIS WIRING MainActivity + layout — attachAll dipanggil
 *      refreshTheme (onCreate/onResume/ganti tema); resetScales dipanggil
 *      showScreen; TIDAK ADA setOnTouchListener lain di aplikasi (PressAnim
 *      tidak menimpa listener sentuh yang sudah ada); 44 Button + 8 baris
 *      kartu Beranda + 10 item drawer di layout (semua terjangkau walk);
 *      6 Spinner + 9 EditText + 1 ProgressBar + drawerOverlay ada
 *      (yang dikecualikan); versi 42/4.11.
 */
public class ButtonAnimTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (!ok) {
            fails++;
            System.out.println("  FAIL: " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    static int count(String s, String sub) {
        int n = 0, i = 0;
        while ((i = s.indexOf(sub, i)) >= 0) {
            n++;
            i += sub.length();
        }
        return n;
    }

    public static void main(String[] args) throws Exception {
        String base = "/home/hatch/workspace/il2cpp-patcher-app/";
        String press = read(base + "src/com/moddingtools/patcher/PressAnim.java");
        String main = read(base + "src/com/moddingtools/patcher/MainActivity.java");
        String layout = read(base + "res/layout/activity_main.xml");
        String manifest = read(base + "AndroidManifest.xml");
        String buildSh = read(base + "build.sh");
        String ids = read(base + "res/values/ids.xml");

        System.out.println("== (A) Statis PressAnim: listener, skala, durasi, pengecualian ==");
        check(press.contains("public final class PressAnim"), "PressAnim ada");
        check(press.contains("public static final class PressModel"), "PressModel murni ada");
        check(press.contains("PRESSED_SCALE = 0.95f"), "PRESSED_SCALE 0.95");
        check(press.contains("RELEASED_SCALE = 1.0f"), "RELEASED_SCALE 1.0");
        check(press.contains("PRESS_MS = 100"), "PRESS_MS 100");
        check(press.contains("RELEASE_MS = 180"), "RELEASE_MS 180");
        check(press.contains("OnTouchListener"), "OnTouchListener dipakai");
        check(press.contains("return false;") && press.contains("JANGAN menelan event"),
                "listener mengembalikan false (klik tetap jalan)");
        check(press.contains("MotionEvent.ACTION_DOWN"), "ACTION_DOWN ditangani");
        check(press.contains("MotionEvent.ACTION_UP"), "ACTION_UP ditangani");
        check(press.contains("MotionEvent.ACTION_CANCEL"), "ACTION_CANCEL ditangani");
        check(press.contains("OvershootInterpolator"), "lepas memakai overshoot (pantulan)");
        check(press.contains(".setInterpolator(new OvershootInterpolator(2f))"),
                "overshoot factor 2");
        check(count(press, "animate().cancel()") >= 4,
                "animasi dibatalkan dulu sebelum yang baru (listener 3x + resetScales 1x)");
        check(press.contains("scaleX(s).scaleY(s)"), "scale X dan Y diubah bersamaan");
        // Pengecualian: Spinner / EditText / ProgressBar / drawerOverlay.
        check(press.contains("v instanceof Spinner) return false"), "Spinner dikecualikan");
        check(press.contains("v instanceof EditText) return false"), "EditText dikecualikan");
        check(press.contains("v instanceof ProgressBar) return false"), "ProgressBar dikecualikan");
        check(press.contains("R.id.drawerOverlay) return false"), "drawerOverlay dikecualikan");
        check(press.contains("v instanceof Button) return true"), "Button selalu dianimasikan");
        check(press.contains("return v.isClickable()"),
                "view lain yang bisa diketuk (kartu/item drawer) dianimasikan");
        // TIDAK ADA perubahan warna/latar di kode animasi.
        check(!press.contains("setBackground") && !press.contains("setBackgroundColor")
                        && !press.contains("setTextColor") && !press.contains("setColorFilter"),
                "PressAnim TIDAK mengubah warna/latar (hanya scale)");
        // Idempotent + walk + reset.
        check(press.contains("instanceof PressModel) return;") || press.contains("instanceof PressModel) return"),
                "attach idempotent (sudah terpasang dilewati)");
        check(press.contains("public static void attachAll(View root)")
                        && press.contains("attach(root);")
                        && press.contains("g.getChildCount()"),
                "attachAll walk rekursif ke seluruh hierarki");
        check(press.contains("public static void resetScales(View root)")
                        && press.contains("setScaleX(RELEASED_SCALE)")
                        && press.contains("setScaleY(RELEASED_SCALE)"),
                "resetScales kembalikan scale ke 1.0");
        check(press.contains("setOnTouchListener(LISTENER)"), "attach memasang LISTENER");
        // Tag id ada di resources.
        check(ids.contains("press_anim_attached"), "ids.xml: press_anim_attached ada");
        check(press.contains("R.id.press_anim_attached"), "PressAnim memakai tag press_anim_attached");

        System.out.println("== (B) Simulasi PressModel: tekan/lepas/batal/cepat/GONE ==");
        PressAnim.PressModel m = new PressAnim.PressModel();
        check(m.getScale() == 1.0f && !m.isAnimating(), "awal: scale 1.0, tidak animating");
        check(PressAnim.PRESSED_SCALE == 0.95f, "konstanta PRESSED_SCALE 0.95");
        check(PressAnim.RELEASED_SCALE == 1.0f, "konstanta RELEASED_SCALE 1.0");
        check(PressAnim.PRESS_MS == 100 && PressAnim.RELEASE_MS == 180,
                "konstanta durasi 100/180");
        check(m.onDown() == 0.95f && m.getScale() == 0.95f, "tekan -> 0.95");
        check(m.onUp() == 1.0f && m.getScale() == 1.0f, "lepas -> 1.0");
        check(m.onDown() == 0.95f, "tekan lagi -> 0.95");
        check(m.onCancel() == 1.0f && m.getScale() == 1.0f, "batal (geser keluar) -> 1.0");
        // Tekan cepat berulang: TIDAK menumpuk — bukan 0.95^n.
        PressAnim.PressModel fast = new PressAnim.PressModel();
        for (int i = 0; i < 10; i++) fast.onDown();
        check(fast.getScale() == 0.95f, "10x tekan cepat -> tetap 0.95 (tidak menumpuk)");
        check(fast.onUp() == 1.0f, "lepas setelah tekan cepat -> 1.0");
        // GONE / pindah layar: reset ke 1.0.
        PressAnim.PressModel gone = new PressAnim.PressModel();
        gone.onDown();
        check(gone.getScale() == 0.95f, "sebelum GONE: 0.95");
        check(gone.reset() == 1.0f && gone.getScale() == 1.0f && !gone.isAnimating(),
                "reset (GONE) -> 1.0 dan tidak animating");
        // Urutan nyata: tekan -> lepas -> tekan -> lepas.
        PressAnim.PressModel seq = new PressAnim.PressModel();
        seq.onDown();
        seq.onUp();
        seq.onDown();
        check(seq.getScale() == 0.95f, "tekan-lepas-tekan: 0.95");
        seq.onCancel();
        check(seq.getScale() == 1.0f, "lalu batal: 1.0");

        System.out.println("== (C) Statis wiring MainActivity + layout + versi ==");
        check(main.contains("PressAnim.attachAll(findViewById(android.R.id.content))"),
                "refreshTheme memanggil PressAnim.attachAll(content)");
        check(main.contains("PressAnim.resetScales(findViewById(android.R.id.content))"),
                "showScreen memanggil PressAnim.resetScales(content)");
        // TIDAK ADA setOnTouchListener lain di aplikasi — PressAnim tidak menimpa apa pun.
        check(count(main, "setOnTouchListener") == 0,
                "MainActivity TIDAK punya setOnTouchListener lain (0)");
        String pressOnly = press;
        check(count(pressOnly, "setOnTouchListener(") == 1,
                "satu-satunya pemanggilan setOnTouchListener di aplikasi ada di PressAnim.attach");
        // Layout: semua target animasi ada dan terjangkau walk.
        check(count(layout, "<Button") == 77, "layout: 77 Button (v4.28 +3 Masuk/Simpan/Tes sambutan)");
        String[] homeCards = {"cardHomeLibil2cpp", "cardHomeDex", "cardHomeProtector",
                "cardHomeLanguage", "cardHomeTheme", "cardHomeAbout", "cardHomeBlankMessage",
                "cardHomeApkExtractor"};
        for (String id : homeCards) {
            check(layout.contains("android:id=\"@+id/" + id + "\""), "layout: " + id + " ada");
        }
        String[] drawerItems = {"drawerItemHome", "drawerItemLibil2cpp", "drawerItemDex",
                "drawerItemProtector", "drawerItemBlankMessage", "drawerItemApkExtractor", "drawerItemLanguage",
                "drawerItemTheme", "drawerItemAbout", "drawerItemClose"};
        for (String id : drawerItems) {
            check(layout.contains("android:id=\"@+id/" + id + "\""), "layout: " + id + " ada");
        }
        check(layout.contains("android:id=\"@+id/drawerOverlay\""),
                "layout: drawerOverlay ada (yang dikecualikan)");
        // Yang dikecualikan ada di layout (pengecualian benar-benar relevan).
        check(count(layout, "<Spinner") == 6, "layout: 6 Spinner (dikecualikan)");
        check(count(layout, "<EditText") == 20, "layout: 20 EditText (v4.28 +3 nama pengguna/nama/frasa sambutan)");
        check(count(layout, "<ProgressBar") == 2, "layout: 2 ProgressBar (v4.22 +progres Anti-Split, dikecualikan)");
        // Versi 41/4.10.
        check(manifest.contains("android:versionCode=\"59\""), "manifest versionCode 41");
        check(manifest.contains("android:versionName=\"4.28\""), "manifest versionName 4.10");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"), "build.sh OUT_APK v4.10");
        check(buildSh.contains("--version-code 59 --version-name 4.28"), "build.sh flag link 41/4.10");

        System.out.println();
        System.out.println("ButtonAnimTest: " + checks + " checks, " + fails + " FAIL");
        if (fails > 0) System.exit(1);
        System.out.println("ButtonAnimTest: ALL OK");
    }
}
