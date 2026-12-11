import com.moddingtools.patcher.BlankMessage;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Harness host untuk Blank Message v3.9 — BUKAN bagian APK. Dijalankan
 * dengan JDK sistem (logika murni, tanpa HP):
 *   javac -d build/test-classes src/com/moddingtools/patcher/BlankMessage.java test/BlankMessageTest.java
 *   java -cp build/test-classes BlankMessageTest
 *
 * Latar (permintaan user 2026-12-11 + foto referensi
 * 1000719878_3_yjtx.jpg): menu baru "Blank Message" — layar gelap
 * dengan dua kartu bersudut membulat. Kartu 1: teks "Enter how long
 * the empty message you want, It must within 1 to 1000", satu input
 * "Message length" (angka 1-1000), tombol "Send" hanya aktif bila
 * input valid; perilaku: buat teks kosong tak terlihat sepanjang yang
 * diminta (U+2800) lalu bagikan lewat share intent (bisa ke WhatsApp),
 * plus salin ke clipboard sebagai cadangan. Kartu 2 "Text Multiplier":
 * input "Enter the Message", input "Enter the Message Count", tombol
 * "Send" hanya aktif bila pesan terisi dan jumlah valid; perilaku:
 * ulangi pesan sebanyak count (dipisah baris baru) lalu bagikan/salin.
 *
 * MainActivity adalah Activity Android dan tidak bisa diinstansiasi di
 * host JDK, jadi tes ini tiga lapis (pola HomeListTest/LogCleanTest):
 *  (A) LOGIKA MURNI — BlankMessage: parse/validasi batas 1 dan 1000,
 *      makeBlank tepat sepanjang yang diminta (semua U+2800),
 *      multiply tepat count kali, tombol Send aktif/nonaktif.
 *  (B) STATIS — baca file produksi (MainActivity.java,
 *      ThemeManager.java, activity_main.xml, strings.xml id/en,
 *      AndroidManifest.xml, build.sh) dan buktikan Blank Message
 *      BENAR-BENAR ada di kode produksi: layar + drawer + baris
 *      Beranda + string baru (paritas id=en) + refreshLanguage +
 *      tema (tanpa hardcode) + share intent + clipboard + versi 40/4.9.
 *  (C) SIMULASI — model setia updateBlankButtons(): urutan ketik
 *      user -> tombol aktif/nonaktif; alur Send -> teks yang dibagikan.
 */
public class BlankMessageTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (ok) {
            System.out.println("  OK: " + name);
        } else {
            fails++;
            System.out.println("  FAIL: " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }

    static String methodBody(String code, String signature) {
        int start = code.indexOf(signature);
        if (start < 0) return "";
        int brace = code.indexOf('{', start);
        int depth = 0;
        for (int i = brace; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c == '{') depth++;
            else if (c == '}') {
                depth--;
                if (depth == 0) return code.substring(brace, i + 1);
            }
        }
        return "";
    }

    /** Blok elemen XML self-closing yang mengandung id tertentu (atau "" bila tidak ada). */
    static String elementBlock(String layout, String tag, String id) {
        Pattern p = Pattern.compile("<" + tag + "\\b[^>]*?android:id=\"@\\+id/" + id + "\"[^>]*?/>");
        Matcher m = p.matcher(layout);
        return m.find() ? m.group(0) : "";
    }

    /** Tag pembuka elemen (bisa tidak self-closing, mis. LinearLayout kartu) yang mengandung id. */
    static String openTagBlock(String layout, String tag, String id) {
        int idIdx = layout.indexOf("android:id=\"@+id/" + id + "\"");
        if (idIdx < 0) return "";
        int tagStart = layout.lastIndexOf("<" + tag, idIdx);
        if (tagStart < 0) return "";
        int tagEnd = layout.indexOf(">", idIdx);
        if (tagEnd < 0) return "";
        return layout.substring(tagStart, tagEnd + 1);
    }

    static Set<String> stringKeys(String xml) {
        Set<String> keys = new HashSet<String>();
        Matcher km = Pattern.compile("<string name=\"(\\w+)\"").matcher(xml);
        while (km.find()) keys.add(km.group(1));
        return keys;
    }

    static String stringValue(String xml, String key) {
        Matcher m = Pattern.compile("<string name=\"" + key + "\">([^<]*)</string>").matcher(xml);
        return m.find() ? m.group(1) : null;
    }

    /** Bagian layout dari ScrollView scrollBlank sampai penutupnya. */
    static String blankSection(String layout) {
        int start = layout.indexOf("android:id=\"@+id/scrollBlank\"");
        if (start < 0) return "";
        int end = layout.indexOf("</ScrollView>", start);
        if (end < 0) return "";
        return layout.substring(start, end);
    }

    static boolean allBlankChar(String s) {
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) != '\u2800') return false;
        }
        return true;
    }

    public static void main(String[] args) throws Exception {
        String base = "/home/hatch/workspace/il2cpp-patcher-app/";
        String mainCode = read(base + "src/com/moddingtools/patcher/MainActivity.java");
        String themeCode = read(base + "src/com/moddingtools/patcher/ThemeManager.java");
        String layout = read(base + "res/layout/activity_main.xml");
        String idStr = read(base + "res/values/strings.xml");
        String enStr = read(base + "res/values-en/strings.xml");

        System.out.println("== (A1) Logika murni: parseLength batas 1..1000 ==");
        check(BlankMessage.parseLength("1") != null && BlankMessage.parseLength("1") == 1,
                "parseLength(\"1\") = 1 (batas bawah)");
        check(BlankMessage.parseLength("1000") != null && BlankMessage.parseLength("1000") == 1000,
                "parseLength(\"1000\") = 1000 (batas atas)");
        check(BlankMessage.parseLength("5") != null && BlankMessage.parseLength("5") == 5,
                "parseLength(\"5\") = 5");
        check(BlankMessage.parseLength(" 12 ") != null && BlankMessage.parseLength(" 12 ") == 12,
                "parseLength(\" 12 \") = 12 (spasi ujung diabaikan)");
        check(BlankMessage.parseLength("0") == null, "parseLength(\"0\") ditolak");
        check(BlankMessage.parseLength("1001") == null, "parseLength(\"1001\") ditolak");
        check(BlankMessage.parseLength("") == null, "parseLength(\"\") ditolak");
        check(BlankMessage.parseLength(null) == null, "parseLength(null) ditolak");
        check(BlankMessage.parseLength("abc") == null, "parseLength(\"abc\") ditolak");
        check(BlankMessage.parseLength("12a") == null, "parseLength(\"12a\") ditolak");
        check(BlankMessage.parseLength("5.0") == null, "parseLength(\"5.0\") ditolak (desimal)");
        check(BlankMessage.parseLength("-3") == null, "parseLength(\"-3\") ditolak (negatif)");
        check(BlankMessage.parseLength("99999999999999999999") == null,
                "parseLength(overflow int) ditolak");
        check(BlankMessage.isValidLength(1) && BlankMessage.isValidLength(1000)
                        && !BlankMessage.isValidLength(0) && !BlankMessage.isValidLength(1001),
                "isValidLength: 1 dan 1000 valid, 0 dan 1001 tidak");

        System.out.println("== (A2) Logika murni: makeBlank tepat panjang, semua U+2800 ==");
        String b1 = BlankMessage.makeBlank(1);
        check(b1.length() == 1 && b1.charAt(0) == '\u2800',
                "makeBlank(1) = 1 karakter U+2800");
        String b5 = BlankMessage.makeBlank(5);
        check(b5.length() == 5 && allBlankChar(b5), "makeBlank(5) = 5 karakter, semua U+2800");
        String b1000 = BlankMessage.makeBlank(1000);
        check(b1000.length() == 1000 && allBlankChar(b1000),
                "makeBlank(1000) = 1000 karakter, semua U+2800");
        boolean threw0 = false;
        try { BlankMessage.makeBlank(0); } catch (IllegalArgumentException e) { threw0 = true; }
        check(threw0, "makeBlank(0) melempar IllegalArgumentException");
        boolean threw1001 = false;
        try { BlankMessage.makeBlank(1001); } catch (IllegalArgumentException e) { threw1001 = true; }
        check(threw1001, "makeBlank(1001) melempar IllegalArgumentException");

        System.out.println("== (A3) Logika murni: parseCount + multiply ==");
        check(BlankMessage.parseCount("1") != null && BlankMessage.parseCount("1") == 1,
                "parseCount(\"1\") = 1 (batas bawah)");
        check(BlankMessage.parseCount("1000") != null && BlankMessage.parseCount("1000") == 1000,
                "parseCount(\"1000\") = 1000 (batas atas)");
        check(BlankMessage.parseCount("0") == null, "parseCount(\"0\") ditolak");
        check(BlankMessage.parseCount("1001") == null, "parseCount(\"1001\") ditolak");
        check(BlankMessage.parseCount("") == null, "parseCount(\"\") ditolak");
        check("hi\nhi\nhi".equals(BlankMessage.multiply("hi", 3)),
                "multiply(\"hi\", 3) = \"hi\\nhi\\nhi\" (tepat 3x, pisah baris baru)");
        check("hi".equals(BlankMessage.multiply("hi", 1)),
                "multiply(\"hi\", 1) = \"hi\" (tanpa baris baru tambahan)");
        String m1000 = BlankMessage.multiply("a", 1000);
        check(m1000 != null && m1000.split("\n", -1).length == 1000,
                "multiply(\"a\", 1000) = tepat 1000 baris");
        check(BlankMessage.multiply("", 3) == null, "multiply(pesan kosong, 3) = null");
        check(BlankMessage.multiply("   ", 3) == null, "multiply(hanya spasi, 3) = null");
        check(BlankMessage.multiply(null, 3) == null, "multiply(null, 3) = null");
        check(BlankMessage.multiply("hi", 0) == null, "multiply(\"hi\", 0) = null");
        check(BlankMessage.multiply("hi", 1001) == null, "multiply(\"hi\", 1001) = null");

        System.out.println("== (A4) Logika murni: tombol Send aktif/nonaktif ==");
        check(!BlankMessage.canSendBlank(""), "canSendBlank(\"\") = false");
        check(!BlankMessage.canSendBlank("0"), "canSendBlank(\"0\") = false");
        check(!BlankMessage.canSendBlank("1001"), "canSendBlank(\"1001\") = false");
        check(BlankMessage.canSendBlank("1"), "canSendBlank(\"1\") = true");
        check(BlankMessage.canSendBlank("1000"), "canSendBlank(\"1000\") = true");
        check(!BlankMessage.canSendMultiplier("", "3"), "canSendMultiplier(pesan kosong) = false");
        check(!BlankMessage.canSendMultiplier("   ", "3"), "canSendMultiplier(hanya spasi) = false");
        check(!BlankMessage.canSendMultiplier("halo", ""), "canSendMultiplier(jumlah kosong) = false");
        check(!BlankMessage.canSendMultiplier("halo", "0"), "canSendMultiplier(jumlah 0) = false");
        check(!BlankMessage.canSendMultiplier("halo", "1001"), "canSendMultiplier(jumlah 1001) = false");
        check(BlankMessage.canSendMultiplier("halo", "3"), "canSendMultiplier(\"halo\", 3) = true");
        check(BlankMessage.canSendMultiplier("halo", "1000"), "canSendMultiplier(\"halo\", 1000) = true");

        System.out.println("== (B1) Layout: ScrollView + 2 kartu + input + tombol ==");
        check(layout.contains("android:id=\"@+id/scrollBlank\""), "layout: ScrollView scrollBlank ada");
        int blankIdx = layout.indexOf("android:id=\"@+id/scrollBlank\"");
        int blankTagEnd = layout.indexOf(">", blankIdx);
        check(blankTagEnd > 0 && layout.substring(blankIdx, blankTagEnd).contains("android:visibility=\"gone\""),
                "layout: scrollBlank visibility=gone (bukan layar default)");
        check(layout.contains("android:id=\"@+id/cardBlankEmpty\""), "layout: kartu 1 cardBlankEmpty ada");
        check(layout.contains("android:id=\"@+id/cardBlankMultiplier\""), "layout: kartu 2 cardBlankMultiplier ada");
        String infoBlock = elementBlock(layout, "TextView", "tvBlankEmptyInfo");
        check(!infoBlock.isEmpty() && infoBlock.contains("android:text=\"@string/blank_empty_info\"")
                        && infoBlock.contains("android:gravity=\"center\""),
                "layout: teks info kartu 1 (blank_empty_info, rata tengah seperti foto)");
        String lenBlock = elementBlock(layout, "EditText", "etBlankLength");
        check(!lenBlock.isEmpty() && lenBlock.contains("android:hint=\"@string/blank_length_hint\"")
                        && lenBlock.contains("android:inputType=\"number\""),
                "layout: input panjang (hint Message length, inputType number)");
        String sendBlock = elementBlock(layout, "Button", "btnBlankSend");
        check(!sendBlock.isEmpty() && sendBlock.contains("android:text=\"@string/blank_send\"")
                        && sendBlock.contains("android:enabled=\"false\""),
                "layout: tombol Send kartu 1 (teks Send, nonaktif awal)");
        String copyBlock = elementBlock(layout, "Button", "btnBlankCopy");
        check(!copyBlock.isEmpty() && copyBlock.contains("android:text=\"@string/blank_copy\"")
                        && copyBlock.contains("android:enabled=\"false\""),
                "layout: tombol Salin kartu 1 (cadangan clipboard, nonaktif awal)");
        String multTitleBlock = elementBlock(layout, "TextView", "tvBlankMultTitle");
        check(!multTitleBlock.isEmpty() && multTitleBlock.contains("android:text=\"@string/blank_mult_title\"")
                        && multTitleBlock.contains("android:textSize=\"17sp\"")
                        && multTitleBlock.contains("android:textStyle=\"bold\""),
                "layout: judul kartu 2 Text Multiplier 17sp tebal");
        String msgBlock = elementBlock(layout, "EditText", "etBlankMessage");
        check(!msgBlock.isEmpty() && msgBlock.contains("android:hint=\"@string/blank_message_hint\""),
                "layout: input pesan (hint Enter the Message)");
        String countBlock = elementBlock(layout, "EditText", "etBlankCount");
        check(!countBlock.isEmpty() && countBlock.contains("android:hint=\"@string/blank_count_hint\"")
                        && countBlock.contains("android:inputType=\"number\""),
                "layout: input jumlah (hint Enter the Message Count, inputType number)");
        String multSendBlock = elementBlock(layout, "Button", "btnBlankMultSend");
        check(!multSendBlock.isEmpty() && multSendBlock.contains("android:text=\"@string/blank_send\"")
                        && multSendBlock.contains("android:enabled=\"false\""),
                "layout: tombol Send kartu 2 (nonaktif awal)");
        String multCopyBlock = elementBlock(layout, "Button", "btnBlankMultCopy");
        check(!multCopyBlock.isEmpty() && multCopyBlock.contains("android:text=\"@string/blank_copy\"")
                        && multCopyBlock.contains("android:enabled=\"false\""),
                "layout: tombol Salin kartu 2 (nonaktif awal)");
        check(layout.contains("android:id=\"@+id/tvBlankStatus\""), "layout: tvBlankStatus (status dibagikan/disalin) ada");
        // Drawer: item Blank Message setelah Protector, sebelum pemisah Tutup.
        int drawerProtIdx = layout.indexOf("android:id=\"@+id/drawerItemProtector\"");
        int drawerBlankIdx = layout.indexOf("android:id=\"@+id/drawerItemBlankMessage\"");
        int drawerDiv2Idx = layout.indexOf("android:id=\"@+id/drawerDivider2\"");
        check(drawerBlankIdx > 0 && drawerBlankIdx > drawerProtIdx && drawerBlankIdx < drawerDiv2Idx,
                "layout: drawerItemBlankMessage ada (setelah Protector, sebelum pemisah)");
        // Beranda: baris kartu Blank Message setelah About, bisa diketuk.
        int homeAboutIdx = layout.indexOf("android:id=\"@+id/cardHomeAbout\"");
        int homeBlankIdx = layout.indexOf("android:id=\"@+id/cardHomeBlankMessage\"");
        check(homeBlankIdx > 0 && homeBlankIdx > homeAboutIdx,
                "layout: cardHomeBlankMessage ada di Beranda (setelah About)");
        String homeCardBlock = openTagBlock(layout, "LinearLayout", "cardHomeBlankMessage");
        check(!homeCardBlock.isEmpty() && homeCardBlock.contains("android:clickable=\"true\""),
                "layout: baris Beranda Blank Message bisa diketuk (clickable)");
        String homeTitleBlock = elementBlock(layout, "TextView", "tvHomeBlankMessageTitle");
        // v4.0: judul baris 17sp -> 16sp (selaras dengan item drawer 16sp).
        check(!homeTitleBlock.isEmpty() && homeTitleBlock.contains("android:text=\"@string/home_item_blank_title\"")
                        && homeTitleBlock.contains("android:textSize=\"16sp\"")
                        && homeTitleBlock.contains("android:textStyle=\"bold\""),
                "layout: judul baris Beranda Blank Message 16sp tebal");
        String homeDescBlock = elementBlock(layout, "TextView", "tvHomeBlankMessageDesc");
        check(!homeDescBlock.isEmpty() && homeDescBlock.contains("android:text=\"@string/home_item_blank_desc\"")
                        && homeDescBlock.contains("android:textSize=\"13sp\""),
                "layout: deskripsi baris Beranda Blank Message 13sp");

        System.out.println("== (B2) String baru: ada id+en, isi tidak kosong, paritas penuh ==");
        String[] newKeys = {"drawer_item_blank_message", "blank_top_title",
                "home_item_blank_title", "home_item_blank_desc",
                "blank_empty_info", "blank_length_hint", "blank_send", "blank_copy",
                "blank_mult_title", "blank_message_hint", "blank_count_hint",
                "blank_shared", "blank_copied", "blank_share_title"};
        for (String k : newKeys) {
            String idVal = stringValue(idStr, k);
            String enVal = stringValue(enStr, k);
            check(idVal != null && idVal.trim().length() > 0, "strings id: " + k + " ada + berisi");
            check(enVal != null && enVal.trim().length() > 0, "strings en: " + k + " ada + berisi");
        }
        Set<String> idKeys = stringKeys(idStr);
        Set<String> enKeys = stringKeys(enStr);
        check(idKeys.equals(enKeys), "paritas string id == en (" + idKeys.size() + " kunci)");
        check(idKeys.size() == 974, "jumlah string 974 (822 v4.21 + 43 Anti-Split v4.22 + 1 Tampilkan v4.25)");
        // v4.9: teks Blank Message DITERJEMAHKAN ke Indonesia (dulu teks foto
        // verbatim di kedua bahasa — perilaku lama, kini diganti per laporan user).
        String photoText = "Enter how long the empty message you want, It must within 1 to 1000";
        check("Masukkan panjang pesan kosong yang kamu mau, harus antara 1 sampai 1000"
                        .equals(stringValue(idStr, "blank_empty_info")),
                "strings id: blank_empty_info diterjemahkan (v4.9)");
        check(photoText.equals(stringValue(enStr, "blank_empty_info")),
                "strings en: blank_empty_info = teks foto verbatim");
        check("Panjang Pesan".equals(stringValue(idStr, "blank_length_hint"))
                        && "Message length".equals(stringValue(enStr, "blank_length_hint")),
                "strings: hint Message length -> Panjang Pesan (id), tetap en (v4.9)");
        check("Pengganda Teks".equals(stringValue(idStr, "blank_mult_title"))
                        && "Text Multiplier".equals(stringValue(enStr, "blank_mult_title")),
                "strings: judul Text Multiplier -> Pengganda Teks (id), tetap en (v4.9)");

        System.out.println("== (B3) MainActivity: konstanta + wiring navigasi + init ==");
        check(mainCode.contains("private static final int SCREEN_BLANK = 4;"),
                "MainActivity: konstanta SCREEN_BLANK = 4 ada");
        check(mainCode.contains("scrollBlank;") && mainCode.contains("scrollBlank = (ScrollView) findViewById(R.id.scrollBlank);"),
                "MainActivity: field + findViewById scrollBlank ada");
        String showBody = methodBody(mainCode, "private void showScreen(final int screen)");
        check(!showBody.isEmpty(), "method showScreen() ada");
        check(showBody.contains("scrollBlank.setVisibility(screen == SCREEN_BLANK"),
                "showScreen: mengatur visibility scrollBlank");
        check(showBody.contains("getString(R.string.blank_top_title)"),
                "showScreen: judul top bar Blank Message = blank_top_title");
        check(showBody.contains("(screen == SCREEN_BLANK) ? scrollBlank"),
                "showScreen: scroll ke atas scrollBlank saat dibuka");
        check(showBody.contains("scrollLibil2cpp.setVisibility(screen == SCREEN_LIBIL2CPP"),
                "showScreen: ketiga layar lama tetap diatur visibility-nya");
        int drawerBlankIdxCode = mainCode.indexOf("R.id.drawerItemBlankMessage");
        check(drawerBlankIdxCode > 0
                        && mainCode.substring(drawerBlankIdxCode, Math.min(mainCode.length(), drawerBlankIdxCode + 300))
                        .contains("showScreen(SCREEN_BLANK)"),
                "drawer: item Blank Message -> showScreen(SCREEN_BLANK)");
        int homeRowIdx = mainCode.indexOf("R.id.cardHomeBlankMessage");
        check(homeRowIdx > 0
                        && mainCode.substring(homeRowIdx, Math.min(mainCode.length(), homeRowIdx + 300))
                        .contains("showScreen(SCREEN_BLANK)"),
                "Beranda: baris Blank Message -> showScreen(SCREEN_BLANK)");
        check(mainCode.contains("initBlankMessage();"), "onCreate memanggil initBlankMessage()");
        String initBody = methodBody(mainCode, "private void initBlankMessage()");
        check(!initBody.isEmpty(), "method initBlankMessage() ada");
        check(initBody.contains("etBlankLength = (EditText) findViewById(R.id.etBlankLength);")
                        && initBody.contains("etBlankMessage = (EditText) findViewById(R.id.etBlankMessage);")
                        && initBody.contains("etBlankCount = (EditText) findViewById(R.id.etBlankCount);"),
                "initBlankMessage: mengikat ketiga EditText");
        check(initBody.contains("btnBlankSend = (Button) findViewById(R.id.btnBlankSend);")
                        && initBody.contains("btnBlankCopy = (Button) findViewById(R.id.btnBlankCopy);")
                        && initBody.contains("btnBlankMultSend = (Button) findViewById(R.id.btnBlankMultSend);")
                        && initBody.contains("btnBlankMultCopy = (Button) findViewById(R.id.btnBlankMultCopy);"),
                "initBlankMessage: mengikat keempat tombol");
        check(initBody.contains("etBlankLength.addTextChangedListener(blankWatcher)")
                        && initBody.contains("etBlankMessage.addTextChangedListener(blankWatcher)")
                        && initBody.contains("etBlankCount.addTextChangedListener(blankWatcher)"),
                "initBlankMessage: TextWatcher di ketiga input");
        check(initBody.contains("BlankMessage.parseLength") && initBody.contains("BlankMessage.makeBlank"),
                "initBlankMessage: Send kartu 1 pakai parseLength + makeBlank");
        check(initBody.contains("blankMultiplierText()"),
                "initBlankMessage: Send kartu 2 pakai blankMultiplierText()");
        check(initBody.contains("updateBlankButtons();"), "initBlankMessage: memanggil updateBlankButtons() di akhir");
        String updateBody = methodBody(mainCode, "private void updateBlankButtons()");
        check(!updateBody.isEmpty(), "method updateBlankButtons() ada");
        check(updateBody.contains("BlankMessage.canSendBlank("),
                "updateBlankButtons: validasi kartu 1 via canSendBlank()");
        check(updateBody.contains("BlankMessage.canSendMultiplier("),
                "updateBlankButtons: validasi kartu 2 via canSendMultiplier()");
        check(updateBody.contains("btnBlankSend.setEnabled(blankOk)")
                        && updateBody.contains("btnBlankCopy.setEnabled(blankOk)")
                        && updateBody.contains("btnBlankMultSend.setEnabled(multOk)")
                        && updateBody.contains("btnBlankMultCopy.setEnabled(multOk)"),
                "updateBlankButtons: setEnabled keempat tombol sesuai validasi");
        check(updateBody.contains("ThemeManager.styleView(btnBlankSend,")
                        && updateBody.contains("ThemeManager.styleView(btnBlankMultSend,"),
                "updateBlankButtons: warna tombol ikut state via styleView (pola v1.8)");

        System.out.println("== (B4) MainActivity: share intent + clipboard ==");
        String shareBody = methodBody(mainCode, "private void shareBlankText(String text)");
        check(!shareBody.isEmpty(), "method shareBlankText() ada");
        check(shareBody.contains("Intent.ACTION_SEND") && shareBody.contains("setType(\"text/plain\")"),
                "shareBlankText: ACTION_SEND text/plain");
        check(shareBody.contains("Intent.EXTRA_TEXT") && shareBody.contains("Intent.createChooser"),
                "shareBlankText: EXTRA_TEXT + createChooser (pilih WhatsApp dll.)");
        check(shareBody.contains("setBlankStatus(R.string.blank_shared)"),
                "shareBlankText: status 'dibagikan' setelah share");
        String copyBody = methodBody(mainCode, "private void copyBlankText(String text)");
        check(!copyBody.isEmpty(), "method copyBlankText() ada");
        check(copyBody.contains("ClipboardManager") && copyBody.contains("ClipData.newPlainText"),
                "copyBlankText: ClipboardManager + ClipData.newPlainText");
        check(copyBody.contains("setBlankStatus(R.string.blank_copied)"),
                "copyBlankText: status 'disalin' setelah salin");
        // Kode baru tidak memakai warna hardcode.
        String newCode = initBody + updateBody + shareBody + copyBody;
        check(!newCode.contains("0xFF") && !newCode.contains("setBackgroundColor")
                        && !newCode.contains("setTextColor"),
                "kode Blank Message baru: tanpa warna hardcode (warna dari ThemeManager)");

        System.out.println("== (B5) refreshLanguage mencakup semua teks baru ==");
        String refBody = methodBody(mainCode, "private void refreshLanguage()");
        check(!refBody.isEmpty(), "method refreshLanguage() ada");
        check(refBody.contains("R.string.blank_top_title"), "refreshLanguage: judul top bar Blank Message");
        check(refBody.contains("R.id.drawerItemBlankMessage"), "refreshLanguage: drawerItemBlankMessage");
        List<String> uncovered = new ArrayList<String>();
        for (String id : new String[]{"tvHomeBlankMessageTitle", "tvHomeBlankMessageDesc",
                "tvBlankEmptyInfo", "etBlankLength", "btnBlankSend", "btnBlankCopy",
                "tvBlankMultTitle", "etBlankMessage", "etBlankCount",
                "btnBlankMultSend", "btnBlankMultCopy"}) {
            if (!refBody.contains("R.id." + id)) uncovered.add(id);
        }
        check(uncovered.isEmpty(), "refreshLanguage mencakup SEMUA 11 teks/hint Blank Message"
                + (uncovered.isEmpty() ? "" : " — TIDAK tercakup: " + uncovered));

        System.out.println("== (B6) ThemeManager: kartu + teks + tombol Blank Message ikut tema ==");
        check(themeCode.contains("R.id.cardBlankEmpty") && themeCode.contains("R.id.cardBlankMultiplier"),
                "ThemeManager: kedua kartu Blank Message di CARD_VIEW_IDS");
        check(themeCode.contains("R.id.tvBlankEmptyInfo") && themeCode.contains("R.id.tvBlankStatus")
                        && themeCode.contains("R.id.tvHomeBlankMessageDesc"),
                "ThemeManager: info + status + deskripsi Beranda di SECONDARY_TEXT_IDS");
        check(themeCode.contains("R.id.btnBlankCopy") && themeCode.contains("R.id.btnBlankMultCopy"),
                "ThemeManager: kedua tombol Salin di SECONDARY_BUTTON_IDS");
        String section = blankSection(layout);
        check(!section.isEmpty(), "bagian layout scrollBlank ditemukan");
        check(!section.contains("#") && !section.contains("android:textColor")
                        && !section.contains("android:background"),
                "layout Blank Message: tanpa warna hardcode (#/textColor/background)");

        System.out.println("== (B7) Versi 40/4.9 dari manifest + build.sh ==");
        String manifest = read(base + "AndroidManifest.xml");
        check(manifest.contains("android:versionCode=\"59\""), "manifest versionCode 39");
        check(manifest.contains("android:versionName=\"4.28\""), "manifest versionName 4.3");
        String buildSh = read(base + "build.sh");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"),
                "build.sh OUT_APK v4.8");
        check(buildSh.contains("--version-code 59 --version-name 4.28"),
                "build.sh flag link 40/4.9");

        System.out.println("== (C1) Simulasi: tombol aktif/nonaktif mengikuti ketikan user ==");
        // Kartu 1: kosong -> mati; "5" -> hidup; "1001" -> mati lagi; "0" -> mati.
        check(!BlankMessage.canSendBlank(""), "ketik kosong -> Send kartu 1 NONAKTIF");
        check(BlankMessage.canSendBlank("5"), "ketik \"5\" -> Send kartu 1 AKTIF");
        check(!BlankMessage.canSendBlank("1001"), "ketik \"1001\" -> Send kartu 1 NONAKTIF lagi");
        check(!BlankMessage.canSendBlank("0"), "ketik \"0\" -> Send kartu 1 NONAKTIF");
        // Kartu 2: pesan kosong -> mati; pesan + jumlah kosong -> mati;
        // pesan + "0" -> mati; pesan + "3" -> hidup; pesan + "1001" -> mati.
        check(!BlankMessage.canSendMultiplier("", "3"), "pesan kosong -> Send kartu 2 NONAKTIF");
        check(!BlankMessage.canSendMultiplier("halo", ""), "jumlah kosong -> Send kartu 2 NONAKTIF");
        check(!BlankMessage.canSendMultiplier("halo", "0"), "jumlah 0 -> Send kartu 2 NONAKTIF");
        check(BlankMessage.canSendMultiplier("halo", "3"), "pesan \"halo\" + jumlah 3 -> Send kartu 2 AKTIF");
        check(!BlankMessage.canSendMultiplier("halo", "1001"), "jumlah 1001 -> Send kartu 2 NONAKTIF lagi");

        System.out.println("== (C2) Simulasi: alur Send -> teks yang dibagikan ==");
        // Kartu 1: panjang 5 -> share 5 karakter blank.
        Integer n = BlankMessage.parseLength("5");
        String shared1 = (n == null) ? null : BlankMessage.makeBlank(n);
        check(shared1 != null && shared1.length() == 5 && allBlankChar(shared1),
                "Send kartu 1 (panjang 5) -> teks dibagikan 5 karakter U+2800");
        // Kartu 2: pesan "halo" x3 -> "halo\nhalo\nhalo".
        String shared2 = BlankMessage.multiply("halo", 3);
        check("halo\nhalo\nhalo".equals(shared2),
                "Send kartu 2 (\"halo\" x3) -> teks dibagikan \"halo\\nhalo\\nhalo\"");
        // Batas: panjang 1000 dan count 1000 tetap bisa dibagikan.
        check(BlankMessage.makeBlank(1000).length() == 1000,
                "Send kartu 1 (panjang 1000) -> teks dibagikan 1000 karakter");
        check(BlankMessage.multiply("x", 1000).split("\n", -1).length == 1000,
                "Send kartu 2 (\"x\" x1000) -> teks dibagikan 1000 baris");

        System.out.println();
        System.out.println("BlankMessageTest: " + checks + " checks, " + fails + " FAIL");
        if (fails > 0) System.exit(1);
        System.out.println("BlankMessageTest: ALL OK");
    }
}
