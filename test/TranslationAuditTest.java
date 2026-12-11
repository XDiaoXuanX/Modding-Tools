import com.moddingtools.patcher.LanguageHelper;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * Harness host untuk v4.9 — BUKAN bagian APK.
 * Penjaga terjemahan (aturan tetap mulai v4.9, diperluas v4.17): setiap
 * teks/nama BARU WAJIB langsung diterjemahkan ke id + en + ja + fr + jv
 * saat build. Tes ini GAGAL bila ada string yang identik antar-bahasa
 * di luar allowlist nama asli di bawah, atau placeholder-nya beda.
 *
 * Dijalankan: javac -encoding UTF-8 -d build/test-classes \
 *     src/com/moddingtools/patcher/LanguageHelper.java test/TranslationAuditTest.java \
 *   && java -cp build/test-classes TranslationAuditTest
 * (dari root project — runner build/run-regressions-v49.sh).
 *
 * Yang dicek:
 *   (A) paritas kunci id=en, total 612 (593 v4.9 + 19 baru v4.11).
 *   (B) tidak ada nilai identik id==en kecuali allowlist nama asli
 *       (nama produk/teknis/simbol/nama file — 71 kunci).
 *   (C) nama fitur v4.9 sudah diterjemahkan di id (spot-check).
 *   (D) string baru v4.9 ada di kedua bahasa (lang_auto, exit_*).
 *   (E) format tanggal build dari millis: id -> "Desember",
 *       en -> "December"; waktu "HH:mm WIB".
 *   (F) auto-detect: peta bahasa sistem + bahasa efektif.
 *   (G) versi 40/4.9 + ikon launcher di manifest.
 *   (H) logo: 5 folder mipmap x ic_launcher(.png) + ic_launcher_round(.png),
 *       PNG valid, persegi, ukuran 48/72/96/144/192.
 *   (I) BuildInfo.BUILD_TIME_MILLIS dihasilkan build.sh.
 */
public class TranslationAuditTest {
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

    // 71 kunci yang BOLEH identik id==en: nama asli (produk/teknis),
    // fragmen log/teknis, simbol, angka, nama file. BUKAN nama fitur.
    static final Set<String> ALLOW_IDENTICAL = new HashSet<String>(Arrays.asList(
        "apply_patch_button", "arm64_aarch64",
        "base_re_sign", "byte_2", "byte_3", "byte_4", "byte_5", "byte_6",
        "byte_str", "default_new_value", "default_search",
        "drawer_item_protector", "drawer_title", "export_offsets_ok",
        "export_ok", "export_zip", "export_zip_2", "fileoff_0x",
        "home_item_protector_title", "inner_apk", "lang_english",
        "libil2cpp_so", "log_header", "log_label", "mb", "mb_2",
        "metadata", "patch", "patch_ok", "preview_patch_button",
        "prot_build_button", "prot_build_ok",
        "prot_mode_obfuscator", "prot_mode_pairip", "prot_mode_r8",
        "prot_obfuscator_hasil_dex", "prot_scan_ok", "prot_title",
        "rebuild_ok", "ret", "return_0_mov_w0_0_ret",
        "return_1_mov_w0_1_ret", "rva_unknown", "saf", "sha_256",
        "sign", "sign_apk", "sign_button", "signature", "split",
        "split_bundle", "step_a_title", "str", "str_10", "str_11",
        "str_2", "str_3", "str_4", "str_5", "str_6", "str_7", "str_8",
        "str_9", "target", "theme_mode_label", "total", "v1_v2_default",
        // v4.12: nama asli Tool Lain (Frida/IL2CPP/Toast/Dialog/Edit sama id+en)
        "tool_frida", "tool_il2cpp", "tool_toast_kind_toast",
        "tool_toast_kind_dialog", "tool_sheet_edit",
        // v4.16: nama menu Power sama id+en (nama yang diminta user)
        "drawer_item_power", "home_item_power_title",
        "power_top_title", "power_screen_title"
        // v4.27: ASCII Converter + Anti-Split kini diterjemahkan.
    ));

    // v4.17: kunci tambahan yang BOLEH identik di ja/fr/jv vs id/en —
    // hanya nama asli/simbol/kognat pendek yang memang sama ejaannya.
    static final Set<String> ALLOW_JA = new HashSet<String>(Arrays.asList(
        "apk_prefs_ok", "editor_tag_hex", "power_service_label"
    ));
    static final Set<String> ALLOW_FR = new HashSet<String>(Arrays.asList(
        "apk_menu_sort_date", "apk_prefs_ok", "dex_title", "dex_top_title",
        "drawer_item_dex", "drawer_item_libil2cpp", "editor_dex_classes", "editor_tag_hex",
        "home_item_dex_title", "home_item_libil2cpp_title", "power_service_label", "screen_title_libil2cpp",
        "smob_tab_obfuscation", "theme_accent_orange", "tool_npatch"
    ));
    static final Set<String> ALLOW_JV = new HashSet<String>(Arrays.asList(
        "apk_menu_sort_date", "apk_prefs_ok", "apk_tab_system", "blank_copy",
        "blank_send", "drawer_item_editor", "drawer_item_theme", "editor_class_info",
        "editor_dex_classes", "editor_dex_strings", "editor_screen_title", "editor_tag_arsc",
        "editor_tag_dex", "editor_tag_hex", "editor_tag_xml", "editor_top_title",
        "home_item_editor_title", "home_item_theme_title", "power_service_label", "power_step2_title",
        "prot_class", "prot_keep", "prot_keep_class", "prot_mode_ollvm",
        "prot_step3_title", "smob_constructors", "smob_recursivity", "smob_tab_debug_info",
        "smob_tab_obfuscation", "theme_accent_blue", "theme_accent_purple", "theme_color_accent",
        "theme_color_blue", "theme_color_hex", "theme_effect_off", "theme_effect_title",
        "tool_multiplex", "tool_npatch", "tool_step2_title",
        // v4.20: kognat Jawa sama ejaan dengan Indonesia
        "transfer_copy", "transfer_status_failed", "transfer_pairing",
        // v4.27: kognat Jawa/Indonesia + label teknis yang ejaannya sama.
        "install_status_failure", "install_status_blocked", "install_status_unknown",
        "tool_log_optimize", "tool_log_remove_sig", "tool_log_dedupe", "tool_log_gadget",
        "ascii_hint_text", "ascii_hint_ascii", "ascii_hint_bin", "ascii_hint_oct",
        "ascii_hint_hex", "ascii_hint_base64", "summary_obfuscate", "summary_fakedex",
        "summary_fakedex_app", "summary_pairip_detail", "transfer_error_create_document",
        "transfer_error_open_output", "dex_export_log_exported",
        "dex_export_log_smali_failed_count", "failed_upper", "byte_unit",
        "search_method_unknown", "metadata_summary", "rva_summary_ok"
    ));

    static Set<String> placeholders(String v) {
        Set<String> out = new TreeSet<String>();
        Matcher m = Pattern.compile("%\\d+\\$[sd]").matcher(v);
        while (m.find()) out.add(m.group());
        return out;
    }

    static Map<String, String> loadStrings(String path) throws Exception {
        String text = new String(Files.readAllBytes(Paths.get(path)), "UTF-8");
        Map<String, String> map = new LinkedHashMap<String, String>();
        Matcher m = Pattern.compile("<string name=\"([^\"]+)\">([^<]*)</string>").matcher(text);
        while (m.find()) map.put(m.group(1), m.group(2));
        return map;
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), "UTF-8");
    }

    public static void main(String[] args) throws Exception {
        System.out.println("== (A) Paritas + jumlah string ==");
        Map<String, String> id = loadStrings("res/values/strings.xml");
        Map<String, String> en = loadStrings("res/values-en/strings.xml");
        check(id.keySet().equals(en.keySet()), "paritas kunci id=en");
        check(id.size() == 974, "jumlah string 974 (869 v4.26 + 86 audit terjemahan v4.27)");

        System.out.println("== (B) Tidak ada nilai identik di luar allowlist ==");
        List<String> bad = new ArrayList<String>();
        for (String k : id.keySet()) {
            if (en.containsKey(k) && id.get(k).equals(en.get(k)) && !ALLOW_IDENTICAL.contains(k)) {
                bad.add(k);
            }
        }
        check(bad.isEmpty(), "identik id==en hanya allowlist (pelanggar: " + bad + ")");
        check(ALLOW_IDENTICAL.size() == 76, "allowlist 76 kunci (v4.27: nama aplikasi/mode/menu diterjemahkan)");

        System.out.println("== (C) Nama fitur v4.9 diterjemahkan di id ==");
        check("Pengekstrak APK".equals(id.get("drawer_item_apk_extractor")), "drawer APK Extractor -> Pengekstrak APK");
        check("Pengekstrak APK".equals(id.get("home_item_apk_title")), "home APK Extractor -> Pengekstrak APK");
        check("Pengekstrak APK".equals(id.get("apk_top_title")), "top APK Extractor -> Pengekstrak APK");
        check("Patch Libil2cpp".equals(id.get("drawer_item_libil2cpp")), "Libil2cpp Patches -> Patch Libil2cpp");
        check("Patch Dex".equals(id.get("drawer_item_dex")), "Dex Patches -> Patch Dex");
        check("Pesan Kosong".equals(id.get("drawer_item_blank_message")), "Blank Message -> Pesan Kosong");
        check("Pengganda Teks".equals(id.get("blank_mult_title")), "Text Multiplier -> Pengganda Teks");
        check("Kirim".equals(id.get("blank_send")), "Send -> Kirim");
        check("Masukkan Pesan".equals(id.get("blank_message_hint")), "Enter the Message -> Masukkan Pesan");
        check("Panjang Pesan".equals(id.get("blank_length_hint")), "Message length -> Panjang Pesan");
        check("Ekstrak".equals(id.get("apk_extract")), "Extract -> Ekstrak");
        check("Tentang".equals(id.get("temp_about")), "About (drawer) -> Tentang");
        check("Tentang".equals(id.get("home_item_about_title")), "About (home) -> Tentang");
        check("Pratinjau".equals(id.get("theme_color_preview")), "Preview -> Pratinjau");
        check("Merah Muda".equals(id.get("theme_accent_pink")), "Pink -> Merah Muda");
        check("APK Extractor".equals(en.get("drawer_item_apk_extractor")), "nilai en APK Extractor tetap");
        check("Masukkan panjang pesan kosong yang kamu mau, harus antara 1 sampai 1000"
                .equals(id.get("blank_empty_info")), "kalimat Blank Message diterjemahkan");

        System.out.println("== (D) String baru v4.9 di kedua bahasa ==");
        check(id.containsKey("lang_auto") && en.containsKey("lang_auto"), "lang_auto ada id+en");
        check("Otomatis (Ikuti Sistem)".equals(id.get("lang_auto")), "lang_auto id");
        check("Auto (Follow System)".equals(en.get("lang_auto")), "lang_auto en");
        for (String k : new String[]{"exit_title", "exit_message", "exit_yes", "exit_no"}) {
            check(id.containsKey(k) && en.containsKey(k) && !id.get(k).equals(en.get(k)),
                    k + " ada + berbeda id/en");
        }

        System.out.println("== (E) Format tanggal build dari millis ==");
        Calendar cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"));
        cal.set(2026, Calendar.DECEMBER, 11, 12, 0, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long millis = cal.getTimeInMillis();
        String dId = LanguageHelper.formatBuildDate(millis, "id");
        String dEn = LanguageHelper.formatBuildDate(millis, "en");
        check(dId.contains("Desember") && dId.contains("11") && dId.contains("2026"),
                "tanggal id: " + dId);
        check(dEn.contains("December") && dEn.contains("11") && dEn.contains("2026"),
                "tanggal en: " + dEn);
        check("12:00 WIB".equals(LanguageHelper.formatBuildTime(millis)), "waktu 12:00 WIB");
        // v4.17: bulan Jepang/Prancis/Jawa.
        String dJa = LanguageHelper.formatBuildDate(millis, "ja");
        String dFr = LanguageHelper.formatBuildDate(millis, "fr");
        String dJv = LanguageHelper.formatBuildDate(millis, "jv");
        check(dJa.contains("2026") && !dJa.contains("Desember") && !dJa.contains("December"),
                "tanggal ja: " + dJa);
        check(dFr.toLowerCase().contains("cembre") && dFr.contains("2026"),
                "tanggal fr: " + dFr);
        check(dJv.contains("Desember") && dJv.contains("2026"),
                "tanggal jv: " + dJv);

        System.out.println("== (F) Auto-detect bahasa ==");
        check("en".equals(LanguageHelper.detectSystemLanguage("en")), "sistem en -> en");
        check("id".equals(LanguageHelper.detectSystemLanguage("id")), "sistem id -> id");
        check("id".equals(LanguageHelper.detectSystemLanguage("in")), "sistem in (Java lama) -> id");
        check("jv".equals(LanguageHelper.detectSystemLanguage("jv")), "sistem jv (Jawa) -> jv");
        check("fr".equals(LanguageHelper.detectSystemLanguage("fr")), "sistem fr -> fr");
        check("ja".equals(LanguageHelper.detectSystemLanguage("ja")), "sistem ja -> ja");
        check("en".equals(LanguageHelper.detectSystemLanguage("de")), "sistem de (lain) -> en");
        check("en".equals(LanguageHelper.detectSystemLanguage(null)), "sistem null -> en");
        check("fr".equals(LanguageHelper.effectiveLanguage("auto", "fr")), "tersimpan auto + fr -> fr");
        check("ja".equals(LanguageHelper.effectiveLanguage("auto", "ja")), "tersimpan auto + ja -> ja");
        check("jv".equals(LanguageHelper.effectiveLanguage("auto", "jv")), "tersimpan auto + jv -> jv");
        check("ja".equals(LanguageHelper.effectiveLanguage("ja", "id")), "manual ja menang atas sistem id");
        check("fr".equals(LanguageHelper.effectiveLanguage("fr", "en")), "manual fr menang atas sistem en");
        check("jv".equals(LanguageHelper.effectiveLanguage("jv", "en")), "manual jv menang atas sistem en");
        check(LanguageHelper.isSupported("ja") && LanguageHelper.isSupported("fr")
                && LanguageHelper.isSupported("jv") && LanguageHelper.isSupported("id")
                && LanguageHelper.isSupported("en") && !LanguageHelper.isSupported("auto")
                && !LanguageHelper.isSupported("xx") && !LanguageHelper.isSupported(null),
                "isSupported id/en/ja/fr/jv saja");
        check("id".equals(LanguageHelper.effectiveLanguage("auto", "id")), "tersimpan auto + id -> id");
        check("en".equals(LanguageHelper.effectiveLanguage(null, "en")), "tanpa pref + en -> en");
        check("id".equals(LanguageHelper.effectiveLanguage("id", "en")), "manual id menang atas sistem en");
        check("en".equals(LanguageHelper.effectiveLanguage("en", "id")), "manual en menang atas sistem id");
        check("id".equals(LanguageHelper.effectiveLanguage("xx", "en")), "kode tak dikenal -> id");

        System.out.println("== (G) Versi 40/4.9 + ikon di manifest ==");
        String manifest = read("AndroidManifest.xml");
        check(manifest.contains("android:versionCode=\"59\""), "manifest versionCode 40");
        check(manifest.contains("android:versionName=\"4.28\""), "manifest versionName 4.9");
        check(manifest.contains("android:icon=\"@mipmap/ic_launcher\""), "manifest android:icon");
        check(manifest.contains("android:roundIcon=\"@mipmap/ic_launcher_round\""), "manifest android:roundIcon");
        String buildSh = read("build.sh");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"), "build.sh OUT_APK v4.9");
        check(buildSh.contains("--version-code 59 --version-name 4.28"), "build.sh flag link 40/4.9");
        check(buildSh.contains("BUILD_TIME_MILLIS"), "build.sh generate BUILD_TIME_MILLIS");

        System.out.println("== (H) Logo mipmap ==");
        String[] dpis = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        int[] pxs = {48, 72, 96, 144, 192};
        for (int i = 0; i < dpis.length; i++) {
            for (String name : new String[]{"ic_launcher.png", "ic_launcher_round.png"}) {
                Path p = Paths.get("res/mipmap-" + dpis[i] + "/" + name);
                boolean ok = Files.exists(p);
                if (ok) {
                    byte[] b = Files.readAllBytes(p);
                    ok = b.length > 100 && b[0] == (byte) 0x89 && b[1] == 0x50
                            && b[2] == 0x4E && b[3] == 0x47; // PNG magic
                    int w = ((b[16] & 0xFF) << 24) | ((b[17] & 0xFF) << 16)
                            | ((b[18] & 0xFF) << 8) | (b[19] & 0xFF);
                    int h = ((b[20] & 0xFF) << 24) | ((b[21] & 0xFF) << 16)
                            | ((b[22] & 0xFF) << 8) | (b[23] & 0xFF);
                    ok = ok && w == pxs[i] && h == pxs[i];
                }
                check(ok, "mipmap-" + dpis[i] + "/" + name + " PNG " + pxs[i] + "x" + pxs[i]);
            }
        }

        System.out.println("== (I) BuildInfo.BUILD_TIME_MILLIS ==");
        String bi = read("src/com/moddingtools/patcher/BuildInfo.java");
        check(bi.contains("BUILD_TIME_MILLIS"), "BuildInfo berisi BUILD_TIME_MILLIS");

        System.out.println("== (J) String Mode Smob Protect v4.11 diterjemahkan ==");
        check("Mode Perlindungan Smob".equals(id.get("prot_mode_smob")), "prot_mode_smob diterjemahkan id");
        check("Obfuskasi".equals(id.get("smob_tab_obfuscation")), "smob tab Obfuscation -> Obfuskasi");
        check("Obfuscation".equals(en.get("smob_tab_obfuscation")), "smob tab Obfuscation en");
        check("Info Debug".equals(id.get("smob_tab_debug_info")), "smob tab Debug Info -> Info Debug");
        check("Rekursivitas".equals(id.get("smob_recursivity")), "smob Recursivity -> Rekursivitas");
        check("Konstruktor".equals(id.get("smob_constructors")), "smob Constructors -> Konstruktor");
        check("Pilih Penyimpanan".equals(id.get("smob_choose_storage")), "smob Choose Storage -> Pilih Penyimpanan");
        check("Penyimpanan Internal".equals(id.get("smob_internal_storage")), "smob Internal Storage -> Penyimpanan Internal");
        check("%1$s tersedia".equals(id.get("smob_free")), "smob free -> tersedia");
        check("%1$s free".equals(en.get("smob_free")), "smob free en");
        check(id.containsKey("smob_debug_empty") && en.containsKey("smob_debug_empty"), "smob debug empty ada id+en");

        System.out.println("== (K) String Tool Lain v4.12 diterjemahkan ==");
        check("Tool Lain".equals(id.get("drawer_item_tool_lain")), "drawer Tool Lain id");
        check("Other Tools".equals(en.get("drawer_item_tool_lain")), "drawer Tool Lain en");
        check("Lainnya".equals(id.get("tool_sheet_title")), "sheet Lainnya id");
        check("More".equals(en.get("tool_sheet_title")), "sheet More en");
        check("Tandatangani APK".equals(id.get("tool_sign")), "tool_sign id");
        check("Sign APK".equals(en.get("tool_sign")), "tool_sign en");
        check("Klon APK".equals(id.get("tool_clone")), "tool_clone id");
        check("Clone APK".equals(en.get("tool_clone")), "tool_clone en");
        check("Hapus semua toast".equals(id.get("tool_remove_toasts")), "tool_remove_toasts id");
        check("Remove all toasts".equals(en.get("tool_remove_toasts")), "tool_remove_toasts en");
        check("Pembuka Jiagu".equals(id.get("tool_jiagu")), "tool_jiagu id");
        check("Jiagu Unpacker".equals(en.get("tool_jiagu")), "tool_jiagu en");
        check("Frida Gadget".equals(id.get("tool_frida")), "tool_frida nama asli");
        check("Dump IL2CPP (il2cppdumper)".equals(id.get("tool_il2cpp")), "tool_il2cpp nama asli");
        for (String k : new String[]{"tool_opt", "tool_decompile", "tool_refactor",
                "tool_protect", "tool_add_toast", "tool_remove_sig", "tool_sig_health",
                "tool_manifest_toggles", "tool_permissions", "tool_npatch",
                "tool_multiplex", "tool_patch_libs", "tool_flutter"}) {
            check(id.containsKey(k) && en.containsKey(k) && !id.get(k).equals(en.get(k)),
                    k + " ada + berbeda id/en");
        }

        System.out.println("== (L) Terjemahan lengkap ja/fr/jv v4.17 ==");
        Map<String, String> ja = loadStrings("res/values-ja/strings.xml");
        Map<String, String> fr = loadStrings("res/values-fr/strings.xml");
        Map<String, String> jv = loadStrings("res/values-jv/strings.xml");
        check(ja.keySet().equals(id.keySet()), "paritas kunci ja=id (974)");
        check(fr.keySet().equals(id.keySet()), "paritas kunci fr=id (974)");
        check(jv.keySet().equals(id.keySet()), "paritas kunci jv=id (974)");
        Map<String, Map<String, String>> langs = new LinkedHashMap<String, Map<String, String>>();
        langs.put("ja", ja); langs.put("fr", fr); langs.put("jv", jv);
        Map<String, Set<String>> allow = new HashMap<String, Set<String>>();
        allow.put("ja", ALLOW_JA); allow.put("fr", ALLOW_FR); allow.put("jv", ALLOW_JV);
        for (Map.Entry<String, Map<String, String>> e : langs.entrySet()) {
            String code = e.getKey();
            Map<String, String> m = e.getValue();
            List<String> badId = new ArrayList<String>();
            List<String> badEn = new ArrayList<String>();
            List<String> badPh = new ArrayList<String>();
            for (String k : id.keySet()) {
                if (!m.containsKey(k)) continue;
                boolean allowed = ALLOW_IDENTICAL.contains(k) || allow.get(code).contains(k);
                if (!allowed && m.get(k).equals(id.get(k))) badId.add(k);
                if (!allowed && m.get(k).equals(en.get(k))) badEn.add(k);
                if (!placeholders(m.get(k)).equals(placeholders(id.get(k)))) badPh.add(k);
            }
            check(badId.isEmpty(), code + " tidak identik id di luar allowlist (pelanggar: " + badId + ")");
            check(badEn.isEmpty(), code + " tidak identik en di luar allowlist (pelanggar: " + badEn + ")");
            check(badPh.isEmpty(), code + " placeholder sama dengan id (pelanggar: " + badPh + ")");
        }
        // Nama bahasa di tiap bahasa + dialog 6 pilihan.
        check(id.containsKey("lang_japanese") && id.containsKey("lang_french")
                && id.containsKey("lang_javanese"), "kunci lang_japanese/french/javanese ada");
        check(!ja.get("lang_dialog_title").equals(id.get("lang_dialog_title")), "judul dialog bahasa ja diterjemahkan");
        check(!fr.get("lang_dialog_title").equals(id.get("lang_dialog_title")), "judul dialog bahasa fr diterjemahkan");
        check(!jv.get("lang_dialog_title").equals(id.get("lang_dialog_title")), "judul dialog bahasa jv diterjemahkan");
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        check(main.contains("R.string.lang_japanese") && main.contains("R.string.lang_french")
                && main.contains("R.string.lang_javanese"), "dialog Bahasa memuat Jepang/Prancis/Jawa");
        check(main.contains("\"ja\", \"fr\", \"jv\""), "kode dialog ja/fr/jv");
        check(main.contains("LanguageHelper.isSupported(code)"), "setAppLanguage menerima ja/fr/jv");


        System.out.println("== (M) Empat nama Fun + menu lain v4.27 ==");
        Map<String, Map<String, String>> all = new LinkedHashMap<String, Map<String, String>>();
        all.put("id", id); all.put("en", en); all.put("ja", ja);
        all.put("fr", fr); all.put("jv", jv);
        String[][] expected = {
            {"id", "Alat Modding", "Dex Palsu", "Mode Perlindungan Smob",
                    "Mode Perlindungan Jiagu", "Pengonversi ASCII", "Anti-Pisah"},
            {"en", "Modding Tools", "Fake Dex", "Smob Protect Mode",
                    "Jiagu Protect Mode", "ASCII Converter", "Anti-Split"},
            {"ja", "モッディングツール", "偽Dex", "Smob保護モード",
                    "Jiagu保護モード", "ASCIIコンバーター", "分割解除"},
            {"fr", "Outils de Modding", "Faux Dex", "Mode de protection Smob",
                    "Mode de protection Jiagu", "Convertisseur ASCII",
                    "Anti-fractionnement"},
            {"jv", "Piranti Modding", "Dex Gawean", "Mode Pangreksan Smob",
                    "Mode Pangreksan Jiagu", "Pangowah ASCII", "Anti Kapisah"},
        };
        String[] nameKeys = {"app_name", "prot_mode_fakedex", "prot_mode_smob",
                "prot_mode_jiagu", "drawer_item_ascii", "drawer_item_antisplit"};
        for (String[] row : expected) {
            Map<String, String> m = all.get(row[0]);
            for (int i = 0; i < nameKeys.length; i++) {
                check(row[i + 1].equals(m.get(nameKeys[i])),
                        row[0] + " " + nameKeys[i] + " = " + row[i + 1]);
            }
            // Folder di disk tetap stabil di semua bahasa.
            check(m.get("save_button").contains("Modding Tools"),
                    row[0] + " folder Modding Tools tetap stabil");
            check(m.get("smob_export_dex").contains("Smob Protect"),
                    row[0] + " folder Smob Protect tetap stabil");
        }
        check(manifest.contains("android:label=\"@string/app_name\""),
                "label aplikasi dari @string/app_name");
        check(!manifest.contains("android:label=\"Modding Tools\""),
                "label aplikasi tidak hardcoded");
        String layout = read("res/layout/activity_main.xml");
        check(layout.contains("@string/ascii_hint_ascii")
                && layout.contains("@string/ascii_hint_base64")
                && !layout.contains("android:hint=\"ASCII CODE\""),
                "hint ASCII Converter dari strings.xml");
        check(main.contains("setHintById(R.id.etAsciiText, R.string.ascii_hint_text)")
                && main.contains("setHintById(R.id.etAsciiBase64, R.string.ascii_hint_base64)"),
                "hint ASCII diperbarui saat bahasa berubah");
        check(main.contains("LocalizedInstallMessages.formatStatus")
                && !main.contains("InstallSessionPlan.formatStatus"),
                "status install MainActivity dilokalkan");
        String receiver = read("src/com/moddingtools/patcher/InstallReceiver.java");
        check(receiver.contains("LocalizedInstallMessages.formatStatus")
                && receiver.contains("LocalizedInstallMessages.fallbackMessage")
                && !receiver.contains("InstallSessionPlan.formatStatus")
                && !receiver.contains("InstallConfirm.fallbackMessage"),
                "status/fallback InstallReceiver dilokalkan");

        System.out.println();
        if (fails == 0) {
            System.out.println("TranslationAuditTest: ALL OK (" + checks + " cek)");
        } else {
            System.out.println("TranslationAuditTest: " + fails + " FAIL dari " + checks + " cek");
            System.exit(1);
        }
    }
}
