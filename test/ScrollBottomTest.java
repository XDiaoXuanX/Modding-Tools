import com.moddingtools.patcher.ScrollTopModel;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Harness host untuk tombol scroll-ke-bawah (↓) v4.10 — BUKAN bagian APK.
 * Dijalankan dengan JDK sistem (logika murni + baca file, tanpa HP):
 *   javac -encoding UTF-8 -cp $AJ -d build/test-classes \
 *     src/com/moddingtools/patcher/ScrollTopModel.java \
 *     build/gen/com/moddingtools/patcher/R.java test/ScrollBottomTest.java
 *   java -cp build/test-classes:$AJ ScrollBottomTest
 *
 * Latar (laporan user 2026-12-11, balasan ke pesan pengiriman v4.8):
 *  v4.8 hanya punya tombol scroll-ke-atas (↑) — geser/slide hanya
 *  berfungsi ke ATAS, ke BAWAH tidak berfungsi, dan gambar panahnya hanya
 *  menghadap ke atas, untuk bawah tidak ada. Jadi user mau tombol ke
 *  bawah juga.
 *
 * Yang diuji:
 *  (A) MODEL (ScrollTopModel, arah bawah) — ScrollView: ↓ tampil bila
 *      scrollY < maxScrollY dan drawer tertutup; tidak tampil di paling
 *      bawah (scrollY == max) atau bila isi tidak melebihi layar
 *      (max <= 0). ListView: ↓ tampil bila baris terakhir belum terlihat
 *      (last < count-1); tidak tampil di baris terakhir / daftar kosong.
 *  (B) KOMBINASI posisi atas/tengah/bawah — di paling atas hanya ↓,
 *      di tengah keduanya, di paling bawah hanya ↑ (kedua model dipakai
 *      bersama, seperti updateScrollTopButton()).
 *  (C) STATIS XML — btnScrollBottom ada (teks ↓, 56dp, minHeight 48dp,
 *      kanan-bawah, GONE, margin bawah 16dp); btnScrollTop naik jadi
 *      margin bawah 84dp (16 + 56 + 12); tombol ↓ sesudah tombol ↑
 *      dan sebelum overlay drawer.
 *  (D) STATIS MainActivity — scrollActiveScreenToBottom instant
 *      (scrollTo(0, maxScrollY) / setSelection(count-1), tanpa
 *      smoothScroll); updateScrollTopButton mengatur visibilitas kedua
 *      tombol; hideScrollTopButton menyembunyikan keduanya;
 *      styleScrollTopButton mewarnai tombol ↓ sama seperti ↑;
 *      initScrollTopButton memasang klik + PressAnim untuk tombol ↓.
 *  (E) VERSI — AndroidManifest.xml 41/4.10 + flag build.sh 41/4.10.
 */
public class ScrollBottomTest {
    static int checks = 0;
    static int fails = 0;

    static void check(boolean ok, String name) {
        checks++;
        if (!ok) {
            fails++;
            System.out.println("FAIL: " + name);
        }
    }

    static String read(String path) throws Exception {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    /** Potongan source di antara dua penanda (awal method s.d. penanda akhir). */
    static String between(String src, String start, String end) {
        int a = src.indexOf(start);
        if (a < 0) return "";
        int b = src.indexOf(end, a + start.length());
        if (b < 0) return src.substring(a);
        return src.substring(a, b);
    }

    public static void main(String[] args) throws Exception {
        String main = read("src/com/moddingtools/patcher/MainActivity.java");
        String xml = read("res/layout/activity_main.xml");
        String model = read("src/com/moddingtools/patcher/ScrollTopModel.java");
        String man = read("AndroidManifest.xml");
        String buildSh = read("build.sh");

        // ---------- (A) model arah bawah: ScrollView ----------
        check(ScrollTopModel.shouldShowBottomScrollView(0, 1000, false),
                "A: ScrollView di atas (0 < 1000) -> tombol ↓ tampil");
        check(ScrollTopModel.shouldShowBottomScrollView(500, 1000, false),
                "A: ScrollView di tengah (500 < 1000) -> tombol ↓ tampil");
        check(!ScrollTopModel.shouldShowBottomScrollView(1000, 1000, false),
                "A: ScrollView di paling bawah (== max) -> tombol ↓ sembunyi");
        check(!ScrollTopModel.shouldShowBottomScrollView(1200, 1000, false),
                "A: ScrollView lewat max -> tombol ↓ sembunyi");
        check(!ScrollTopModel.shouldShowBottomScrollView(0, 0, false),
                "A: isi tidak melebihi layar (max 0) -> tombol ↓ sembunyi");
        check(!ScrollTopModel.shouldShowBottomScrollView(0, -5, false),
                "A: max negatif -> tombol ↓ sembunyi");
        check(!ScrollTopModel.shouldShowBottomScrollView(0, 1000, true),
                "A: belum di bawah + drawer terbuka -> tombol ↓ sembunyi");

        // ---------- (A) model arah bawah: ListView ----------
        check(ScrollTopModel.shouldShowBottomListView(0, 10, false),
                "A: ListView baris pertama dari 10 -> tombol ↓ tampil");
        check(ScrollTopModel.shouldShowBottomListView(8, 10, false),
                "A: ListView baris 8 dari 10 -> tombol ↓ tampil");
        check(!ScrollTopModel.shouldShowBottomListView(9, 10, false),
                "A: ListView baris terakhir (9/10) -> tombol ↓ sembunyi");
        check(!ScrollTopModel.shouldShowBottomListView(0, 1, false),
                "A: ListView hanya 1 baris -> tombol ↓ sembunyi");
        check(!ScrollTopModel.shouldShowBottomListView(0, 0, false),
                "A: ListView kosong -> tombol ↓ sembunyi");
        check(!ScrollTopModel.shouldShowBottomListView(0, 10, true),
                "A: ListView belum di bawah + drawer terbuka -> tombol ↓ sembunyi");

        // ---------- (B) kombinasi atas/tengah/bawah ----------
        // Paling atas: ↑ sembunyi, ↓ tampil.
        check(!ScrollTopModel.shouldShowScrollView(0, 240, false)
                        && ScrollTopModel.shouldShowBottomScrollView(0, 1000, false),
                "B: ScrollView di atas -> hanya ↓");
        // Tengah: keduanya tampil (scrollY 500 > ambang 240 dan < max 1000).
        check(ScrollTopModel.shouldShowScrollView(500, 240, false)
                        && ScrollTopModel.shouldShowBottomScrollView(500, 1000, false),
                "B: ScrollView di tengah -> ↑ dan ↓");
        // Paling bawah: ↑ tampil, ↓ sembunyi.
        check(ScrollTopModel.shouldShowScrollView(1000, 240, false)
                        && !ScrollTopModel.shouldShowBottomScrollView(1000, 1000, false),
                "B: ScrollView di bawah -> hanya ↑");
        // ListView: paling atas hanya ↓; tengah keduanya; paling bawah hanya ↑.
        check(!ScrollTopModel.shouldShowListView(0, 0, false)
                        && ScrollTopModel.shouldShowBottomListView(0, 10, false),
                "B: ListView di atas -> hanya ↓");
        check(ScrollTopModel.shouldShowListView(5, 0, false)
                        && ScrollTopModel.shouldShowBottomListView(5, 10, false),
                "B: ListView di tengah -> ↑ dan ↓");
        check(ScrollTopModel.shouldShowListView(9, 0, false)
                        && !ScrollTopModel.shouldShowBottomListView(9, 10, false),
                "B: ListView di bawah -> hanya ↑");

        // ---------- (C) XML: tombol ↓ + tumpukan vertikal ----------
        int btnTop = xml.indexOf("android:id=\"@+id/btnScrollTop\"");
        int btnBottom = xml.indexOf("android:id=\"@+id/btnScrollBottom\"");
        check(btnTop >= 0 && btnBottom >= 0,
                "C: btnScrollTop + btnScrollBottom ada di layout");
        check(btnBottom > btnTop,
                "C: tombol ↓ sesudah tombol ↑ (↑ di atas, ↓ di bawah)");
        String bottomXml = btnBottom >= 0
                ? xml.substring(btnBottom, Math.min(xml.length(), btnBottom + 600)) : "";
        check(bottomXml.contains("android:text=\"↓\""),
                "C: tombol bawah memakai panah ke bawah (↓)");
        check(bottomXml.contains("android:layout_width=\"56dp\"")
                        && bottomXml.contains("android:layout_height=\"56dp\""),
                "C: tombol ↓ 56dp (sama seperti ↑)");
        check(bottomXml.contains("android:minHeight=\"48dp\""),
                "C: tombol ↓ minHeight 48dp");
        check(bottomXml.contains("bottom|right") || bottomXml.contains("right|bottom"),
                "C: tombol ↓ di kanan-bawah");
        check(bottomXml.contains("android:layout_marginBottom=\"16dp\""),
                "C: tombol ↓ margin bawah 16dp");
        check(bottomXml.contains("android:visibility=\"gone\""),
                "C: tombol ↓ awalnya GONE");
        String topXml = btnTop >= 0
                ? xml.substring(btnTop, Math.min(xml.length(), btnTop + 600)) : "";
        check(topXml.contains("android:layout_marginBottom=\"84dp\""),
                "C: tombol ↑ margin bawah 84dp (16 + 56 + 12, tidak tertutup ↓)");
        int overlay = xml.indexOf("android:id=\"@+id/drawerOverlay\"");
        check(btnBottom >= 0 && overlay > btnBottom,
                "C: tombol ↓ di bawah overlay drawer (drawer menutupinya)");
        check(model.contains("shouldShowBottomScrollView"),
                "C: model punya shouldShowBottomScrollView");
        check(model.contains("shouldShowBottomListView"),
                "C: model punya shouldShowBottomListView");

        // ---------- (D) wiring MainActivity ----------
        check(main.contains("btnScrollBottom"),
                "D: MainActivity memakai btnScrollBottom");
        check(main.contains("scrollActiveScreenToBottom()"),
                "D: klik tombol ↓ memanggil scrollActiveScreenToBottom");
        String toBottom = between(main, "private void scrollActiveScreenToBottom()",
                "Bentuk tombol");
        check(toBottom.contains("sc.scrollTo(0, maxScrollY(sc))"),
                "D: ScrollView ke paling bawah INSTANT (scrollTo max, bukan smooth)");
        check(toBottom.contains("lvApkApps.setSelection(lvApkApps.getCount() - 1)"),
                "D: ListView extractor ke baris terakhir (setSelection(count-1))");
        check(!toBottom.contains("smoothScroll"),
                "D: tidak ada smoothScroll di jalur tombol ↓");
        check(toBottom.contains("updateScrollTopButton()"),
                "D: sesudah lompat ke bawah, visibilitas dihitung ulang");
        check(main.contains("private int maxScrollY(ScrollView sc)"),
                "D: helper maxScrollY ada");
        String update = between(main, "private void updateScrollTopButton()",
                "Sembunyikan tombol");
        check(update.contains("shouldShowBottomScrollView"),
                "D: update memakai model ↓ ScrollView");
        check(update.contains("shouldShowBottomListView"),
                "D: update memakai model ↓ ListView");
        check(update.contains("btnScrollBottom.setVisibility"),
                "D: update mengatur visibilitas tombol ↓");
        String hide = between(main, "private void hideScrollTopButton()",
                "Ketuk tombol");
        check(hide.contains("btnScrollBottom.setVisibility(View.GONE)"),
                "D: hide menyembunyikan tombol ↓ juga");
        String styleBtn = between(main, "private void styleScrollTopButton()",
                "Ganti layar yang tampil");
        check(styleBtn.contains("btnScrollBottom.setBackground(d2)"),
                "D: tombol ↓ diberi latar oval aksen yang sama");
        check(styleBtn.contains("btnScrollBottom.setTextColor(t.accentText)"),
                "D: panah ↓ memakai warna teks-atas-aksen tema");
        String init = between(main, "private void initScrollTopButton()",
                "ScrollView layar aktif");
        check(init.contains("findViewById(R.id.btnScrollBottom)"),
                "D: init mengikat btnScrollBottom");
        check(init.contains("PressAnim.attach(btnScrollBottom)"),
                "D: tombol ↓ ikut PressAnim");
        check(!main.contains("smoothScrollTo"),
                "D: tidak ada smoothScrollTo di MainActivity");

        // ---------- (E) versi ----------
        check(man.contains("android:versionCode=\"59\""),
                "E: manifest versionCode 41");
        check(man.contains("android:versionName=\"4.28\""),
                "E: manifest versionName 4.10");
        check(buildSh.contains("Modding_Tools_IL2CPP_Patcher_v4.28.apk"),
                "E: build.sh OUT_APK v4.10");
        check(buildSh.contains("--version-code 59 --version-name 4.28"),
                "E: build.sh flag link aapt2 41/4.10");

        System.out.println("ScrollBottomTest: " + checks + " cek, "
                + fails + " FAIL");
        if (fails == 0) System.out.println("ALL OK");
        if (fails > 0) System.exit(1);
    }
}
