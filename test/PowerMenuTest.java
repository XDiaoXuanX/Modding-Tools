import com.moddingtools.patcher.PowerMenu;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * Harness host untuk v4.16 menu Power — BUKAN bagian APK.
 * (A) logika murni PowerMenu: parse daftar layanan Aksesibilitas
 *     aktif (bentuk penuh + pendek), pemetaan aksi power dialog,
 *     aturan aktif tombol.
 * (B) wiring statis: manifest service + config XML + proguard keep,
 *     layout (drawer/Beranda/layar), MainActivity (init/status/
 *     refreshLanguage/showScreen/scroll), ThemeManager, string
 *     id+en, versi 47/4.16.
 */
public class PowerMenuTest {
    static int checks = 0, fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) System.out.println("  OK   " + name);
        else { fails++; System.out.println("  FAIL " + name); }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), "UTF-8");
    }

    static Map<String, String> loadStrings(String path) throws Exception {
        Map<String, String> map = new LinkedHashMap<String, String>();
        Matcher m = Pattern.compile("<string name=\"([^\"]+)\">([^<]*)</string>")
                .matcher(read(path));
        while (m.find()) map.put(m.group(1), m.group(2));
        return map;
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== (A) Logika murni PowerMenu ==");
        check(PowerMenu.ACTION_POWER_DIALOG == 6,
                "aksi = GLOBAL_ACTION_POWER_DIALOG (6)");
        check("com.moddingtools.patcher/com.moddingtools.patcher.PowerAccessibilityService"
                .equals(PowerMenu.SERVICE_COMPONENT), "komponen layanan pipih");
        check(!PowerMenu.isServiceEnabled(null), "setting null -> belum aktif");
        check(!PowerMenu.isServiceEnabled(""), "setting kosong -> belum aktif");
        check(!PowerMenu.isServiceEnabled("com.lain/com.lain.Service"),
                "layanan aplikasi lain -> belum aktif");
        check(PowerMenu.isServiceEnabled(PowerMenu.SERVICE_COMPONENT),
                "bentuk penuh -> aktif");
        check(PowerMenu.isServiceEnabled(
                "com.moddingtools.patcher/.PowerAccessibilityService"),
                "bentuk pendek pkg/.Class -> aktif");
        check(PowerMenu.isServiceEnabled(
                "com.lain/com.lain.Service:" + PowerMenu.SERVICE_COMPONENT
                        + ":com.x/com.x.Y"),
                "di tengah daftar -> aktif");
        check(!PowerMenu.isServiceEnabled(
                "com.moddingtools.patcher/com.moddingtools.patcher.LayananLain"),
                "class lain di package sama -> belum aktif");
        check(!PowerMenu.canShowPower(false, false), "mati+putus -> tombol nonaktif");
        check(!PowerMenu.canShowPower(true, false), "aktif tapi belum terhubung -> nonaktif");
        check(!PowerMenu.canShowPower(false, true), "terhubung tapi belum diaktifkan -> nonaktif");
        check(PowerMenu.canShowPower(true, true), "aktif+terhubung -> tombol aktif");

        System.out.println("== (B) Wiring statis ==");
        String manifest = read("AndroidManifest.xml");
        check(manifest.contains("android:versionCode=\"59\"")
                && manifest.contains("android:versionName=\"4.28\""),
                "versi manifest 49/4.18");
        check(manifest.contains(".PowerAccessibilityService")
                && manifest.contains("android.permission.BIND_ACCESSIBILITY_SERVICE")
                && manifest.contains("android.accessibilityservice.AccessibilityService")
                && manifest.contains("@xml/power_accessibility_service"),
                "manifest: service Aksesibilitas + meta-data config");
        String config = read("res/xml/power_accessibility_service.xml");
        check(config.contains("accessibilityEventTypes")
                && config.contains("accessibilityFeedbackType")
                && config.contains("canRetrieveWindowContent=\"false\"")
                && config.contains("@string/power_service_desc"),
                "config XML: event/feedback/tidak baca layar/deskripsi");
        String proguard = read("proguard-rules.pro");
        check(proguard.contains(
                "-keep public class com.moddingtools.patcher.PowerAccessibilityService"),
                "proguard: keep PowerAccessibilityService");
        String buildSh = read("build.sh");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk")
                && buildSh.contains("--version-code 59 --version-name 4.28"),
                "build.sh OUT_APK + flag 49/4.18");

        String layout = read("res/layout/activity_main.xml");
        for (String id : new String[]{"drawerItemPower", "cardHomePower",
                "tvHomePowerTitle", "tvHomePowerDesc", "scrollPower",
                "cardPowerHeader", "cardPowerStep1", "cardPowerStep2",
                "tvPowerStatus", "btnPowerPerm", "btnPowerShow",
                "tvPowerResult", "tvPowerLimits"}) {
            check(layout.contains("@+id/" + id), "layout: " + id);
        }
        check(layout.indexOf("@+id/scrollPower") < layout.indexOf("@+id/btnScrollTop"),
                "layar Power sebelum tombol scroll melayang");

        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        check(main.contains("SCREEN_POWER = 8"), "MainActivity: SCREEN_POWER=8");
        check(main.contains("initPower()") && main.contains("updatePowerStatus()")
                && main.contains("isPowerServiceEnabled()"),
                "MainActivity: init/status Power");
        check(main.contains("Settings.ACTION_ACCESSIBILITY_SETTINGS"),
                "MainActivity: tombol izin membuka Pengaturan Aksesibilitas");
        check(main.contains("PowerAccessibilityService.showPowerDialog()"),
                "MainActivity: tombol menampilkan menu power");
        check(main.contains("ENABLED_ACCESSIBILITY_SERVICES")
                && main.contains("getEnabledAccessibilityServiceList"),
                "MainActivity: cek status via setting + AccessibilityManager");
        check(main.contains("drawerItemPower") && main.contains("cardHomePower")
                && main.contains("scrollPower"),
                "MainActivity: drawer + Beranda + scroll Power");
        check(main.contains("R.string.power_top_title")
                && main.contains("R.string.drawer_item_power")
                && main.contains("R.string.home_item_power_title"),
                "MainActivity: judul/drawer/Beranda Power di refreshLanguage/showScreen");

        String svc = read("src/com/moddingtools/patcher/PowerAccessibilityService.java");
        check(svc.contains("extends AccessibilityService")
                && svc.contains("performGlobalAction(PowerMenu.ACTION_POWER_DIALOG)")
                && svc.contains("onServiceConnected"),
                "layanan: performGlobalAction power dialog");

        String theme = read("src/com/moddingtools/patcher/ThemeManager.java");
        check(theme.contains("R.id.cardHomePower")
                && theme.contains("R.id.drawerItemPower")
                && theme.contains("R.id.cardPowerHeader")
                && theme.contains("R.id.tvHomePowerDesc"),
                "ThemeManager: kartu/baris/drawer/deskripsi Power");

        Map<String, String> id = loadStrings("res/values/strings.xml");
        Map<String, String> en = loadStrings("res/values-en/strings.xml");
        check(id.keySet().equals(en.keySet()) && id.size() == 974,
                "string paritas id=en, total 974 (822 v4.21 + 43 Anti-Split v4.22 + 1 Tampilkan v4.25)");
        for (String k : new String[]{"drawer_item_power", "home_item_power_title",
                "home_item_power_desc", "power_top_title", "power_screen_title",
                "power_instructions", "power_step1_title", "power_status_active",
                "power_status_inactive", "power_grant_button", "power_perm_note",
                "power_step2_title", "power_show_button", "power_result_ready",
                "power_result_waiting", "power_result_failed", "power_limits",
                "power_service_label", "power_service_desc"}) {
            check(id.containsKey(k) && en.containsKey(k), "string ada id+en: " + k);
        }
        check(id.get("power_grant_button").contains("Aksesibilitas")
                && en.get("power_grant_button").contains("Accessibility"),
                "tombol izin diterjemahkan id/en");
        check(id.get("power_limits").contains("tidak bisa me-restart")
                && en.get("power_limits").contains("cannot restart"),
                "batas jujur ada di UI id/en");

        System.out.println("PowerMenuTest: " + checks + " cek, " + fails + " gagal");
        if (fails > 0) { System.out.println("PowerMenuTest FAIL"); System.exit(1); }
        System.out.println("PowerMenuTest ALL OK (" + checks + " cek)");
    }
}
