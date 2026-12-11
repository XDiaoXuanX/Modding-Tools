import com.moddingtools.patcher.SplashWelcome;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * v4.28: Splash + Login nama pengguna + Splash Setting + suara sambutan.
 * (A) Behavioral logika murni SplashWelcome: progres 0->100, Login hanya
 *     bila nama/frasa kosong, format kata sambutan (placeholder {nama},
 *     tanpa placeholder, frasa kosong -> bawaan).
 * (B) Statis: wiring MainActivity/layout/strings 5 bahasa/versi 59/4.28.
 */
public class SplashWelcomeTest {
    static int checks = 0, fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) System.out.println("  OK   " + name);
        else { fails++; System.out.println("  FAIL " + name); }
    }

    static String read(String p) throws Exception {
        return new String(Files.readAllBytes(new File(p).toPath()), StandardCharsets.UTF_8);
    }

    static Map<String, String> strings(String folder) throws Exception {
        String xml = read("res/" + folder + "/strings.xml");
        Map<String, String> map = new HashMap<String, String>();
        Matcher m = Pattern.compile("<string name=\"([^\"]+)\">(.*?)</string>",
                Pattern.DOTALL).matcher(xml);
        while (m.find()) map.put(m.group(1), m.group(2));
        return map;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== (A) Progres Splash 0 -> 100 ==");
        long d = SplashWelcome.SPLASH_DURATION_MS;
        check(d >= 2000 && d <= 4000, "durasi splash wajar (" + d + "ms)");
        check(SplashWelcome.progressPercent(0, d) == 0, "awal 0%");
        check(SplashWelcome.progressPercent(d / 2, d) == 50, "tengah 50%");
        check(SplashWelcome.progressPercent(d, d) == 100, "akhir 100%");
        check(SplashWelcome.progressPercent(d * 2, d) == 100, "lewat akhir tetap 100%");
        check(SplashWelcome.progressPercent(-5, d) == 0, "negatif tetap 0%");
        check(!SplashWelcome.isComplete(d - 1, d) && SplashWelcome.isComplete(d, d),
                "isComplete hanya di 100%");
        int prev = -1;
        boolean monotonic = true;
        for (long t = 0; t <= d; t += 100) {
            int p = SplashWelcome.progressPercent(t, d);
            if (p < prev) monotonic = false;
            prev = p;
        }
        check(monotonic, "progres monoton naik");

        System.out.println("== (B) Login hanya bila nama/frasa belum terisi ==");
        check(SplashWelcome.needsLogin("", ""), "keduanya kosong -> Login");
        check(SplashWelcome.needsLogin("Fun", ""), "frasa kosong -> Login");
        check(SplashWelcome.needsLogin("", "Halo"), "nama kosong -> Login");
        check(SplashWelcome.needsLogin(null, null), "null -> Login");
        check(SplashWelcome.needsLogin("  ", "  "), "spasi saja -> Login");
        check(!SplashWelcome.needsLogin("Fun", "Selamat datang, {nama}!"),
                "nama+frasa terisi -> tanpa Login, Splash langsung Beranda");

        System.out.println("== (C) Format kata sambutan ==");
        check("Selamat datang, Fun!".equals(SplashWelcome.formatWelcome(
                "Selamat datang, {nama}!", "Fun", "Halo, {nama}!")),
                "placeholder {nama} diganti nama");
        check("Welcome back, Fun!".equals(SplashWelcome.formatWelcome(
                "Welcome back, {name}!", "Fun", "")),
                "placeholder {name} juga diganti");
        check("Selamat datang kembali, Fun".equals(SplashWelcome.formatWelcome(
                "Selamat datang kembali", "Fun", "")),
                "tanpa placeholder -> frasa + koma + nama");
        check("Halo! Fun".equals(SplashWelcome.formatWelcome("Halo!", "Fun", "")),
                "frasa berakhir tanda baca -> frasa + spasi + nama");
        check("Selamat datang, Fun!".equals(SplashWelcome.formatWelcome(
                "", "Fun", "Selamat datang, {nama}!")),
                "frasa custom kosong -> kata sambutan bawaan");
        check("Selamat datang, !".equals(SplashWelcome.formatWelcome(
                "", "", "Selamat datang, {nama}!")),
                "nama kosong -> placeholder tidak tersisa mentah");
        check("Fun".equals(SplashWelcome.formatWelcome("", "Fun", "")),
                "frasa+bawaan kosong -> nama saja");

        System.out.println("== (D) Wiring statis ==");
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        String layout = read("res/layout/activity_main.xml");
        String manifest = read("AndroidManifest.xml");
        check(main.contains("SCREEN_SPLASH_SETTING = 12"), "layar Splash Setting = 12");
        check(main.contains("startSplashFlow()") && main.contains("finishSplash()")
                && main.contains("SplashWelcome.needsLogin(welcomeName(), welcomePhrase())"),
                "alur Splash -> Login hanya bila belum terisi");
        check(main.contains("enterHomeWithWelcome()") && main.contains("speakWelcome(")
                && main.contains("TextToSpeech") && main.contains("playWelcomeChime()"),
                "suara sambutan TTS + fallback bunyi");
        check(main.contains("R.id.drawerItemSplashSetting")
                && main.contains("R.id.cardHomeSplash"),
                "menu drawer + baris Beranda Splash Setting terikat");
        check(main.contains("saveSplashSetting()") && main.contains("loadSplashSettingFields()")
                && main.contains("SplashWelcome.KEY_WELCOME_NAME")
                && main.contains("SplashWelcome.KEY_WELCOME_PHRASE"),
                "Splash Setting simpan/muat prefs nama+frasa");
        check(layout.contains("@+id/layoutSplash") && layout.contains("@+id/layoutLogin")
                && layout.contains("SplashLoadingView")
                && layout.contains("@+id/scrollSplashSetting")
                && layout.contains("@+id/etLoginUsername")
                && layout.contains("@+id/etSplashName")
                && layout.contains("@+id/etSplashPhrase"),
                "layout Splash/Login/Splash Setting ada");
        String view = read("src/com/moddingtools/patcher/SplashLoadingView.java");
        check(view.contains("drawWater") && view.contains("drawAnimal")
                && view.contains("setColors"),
                "animasi air + hewan berjalan + warna tema");
        check(manifest.contains("android:versionCode=\"59\"")
                && manifest.contains("android:versionName=\"4.28\""),
                "versi 59/4.28");

        System.out.println("== (E) String 5 bahasa ==");
        String[] keys = {"drawer_item_splash_setting", "home_item_splash_title",
                "home_item_splash_desc", "splash_top_title", "splash_loading",
                "login_title", "login_desc", "login_username_hint", "login_button",
                "splash_name_label", "splash_name_hint", "splash_phrase_label",
                "splash_phrase_hint", "splash_phrase_help", "splash_save",
                "splash_saved", "splash_test_sound", "splash_name_empty",
                "welcome_default_phrase"};
        Map<String, String> id = strings("values");
        boolean parity = id.size() == 974;
        for (String f : new String[]{"values-en", "values-ja", "values-fr", "values-jv"}) {
            Map<String, String> m = strings(f);
            if (m.size() != 974 || !m.keySet().equals(id.keySet())) parity = false;
            for (String k : keys) if (!m.containsKey(k)) parity = false;
        }
        for (String k : keys) if (!id.containsKey(k)) parity = false;
        check(parity, "19 string Splash baru, paritas 5 bahasa total 974");
        check(id.get("welcome_default_phrase").contains("{nama}"),
                "kata sambutan bawaan id memakai {nama}");

        System.out.println("SplashWelcomeTest: " + checks + " cek, " + fails + " gagal");
        if (fails > 0) { System.out.println("SplashWelcomeTest FAIL"); System.exit(1); }
        System.out.println("SplashWelcomeTest ALL OK (" + checks + " cek)");
    }
}
