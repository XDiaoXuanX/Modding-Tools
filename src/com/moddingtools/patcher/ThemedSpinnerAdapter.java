package com.moddingtools.patcher;

import android.content.Context;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

/**
 * Adapter Spinner bertema (v2.0) — Java murni, tanpa library.
 *
 * Masalah yang diperbaiki: Spinner sebelumnya memakai layout sistem
 * bawaan Android untuk dropdown — warna teksnya mengikuti
 * textColorPrimary SISTEM (gelap), bukan tema custom aplikasi. Setelah
 * tema Gelap/Custom diterapkan, teks Spinner tetap gelap di atas latar
 * gelap sehingga tidak terbaca, dan popup dropdown tetap putih sistem.
 *
 * Adapter ini membaca warna dari ThemeManager.getCurrent() SETIAP kali
 * getView()/getDropDownView() dipanggil (bukan sekali saat dibuat) —
 * jadi ganti tema langsung mengubah Spinner setelah notifyDataSetChanged()
 * (dipanggil refreshTheme() di MainActivity).
 *
 * - Tampilan terpilih (getView): teks = textPrimary tema, latar transparan
 *   (mengikuti latar aplikasi) — selalu kontras di Terang, Gelap, Custom.
 * - Popup (getDropDownView): tiap baris latar = surface tema, teks =
 *   textPrimary tema — popup mengikuti tema aplikasi.
 *
 * Logika warna hidup di method static murni (selectedColors,
 * dropdownColors, contrastRatio, readable) supaya bisa diuji di host
 * tanpa kelas Android; getView/getDropDownView hanya menerapkan hasilnya.
 */
public class ThemedSpinnerAdapter extends ArrayAdapter<String> {

    private final Context ctx;

    public ThemedSpinnerAdapter(Context context, String[] items) {
        super(context, 0, items);
        this.ctx = context;
    }

    /**
     * Warna baris terpilih: {teks, latar}. Teks = textPrimary tema, latar
     * transparan (latar aplikasi di bawahnya yang terlihat).
     */
    public static int[] selectedColors(int textPrimary) {
        return new int[]{textPrimary, 0x00000000};
    }

    /**
     * Warna baris popup dropdown: {teks, latar}. Teks = textPrimary tema,
     * latar = surface tema.
     */
    public static int[] dropdownColors(int textPrimary, int surface) {
        return new int[]{textPrimary, surface};
    }

    /** Luminansi relatif (0 = hitam, 1 = putih) untuk satu warna ARGB. */
    public static double luminance(int argb) {
        double r = ((argb >> 16) & 0xFF) / 255.0;
        double g = ((argb >> 8) & 0xFF) / 255.0;
        double b = (argb & 0xFF) / 255.0;
        r = r <= 0.03928 ? r / 12.92 : Math.pow((r + 0.055) / 1.055, 2.4);
        g = g <= 0.03928 ? g / 12.92 : Math.pow((g + 0.055) / 1.055, 2.4);
        b = b <= 0.03928 ? b / 12.92 : Math.pow((b + 0.055) / 1.055, 2.4);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    /** Rasio kontras WCAG antara warna teks dan warna latar (1..21). */
    public static double contrastRatio(int text, int bg) {
        double lt = luminance(text);
        double lb = luminance(bg);
        double hi = Math.max(lt, lb);
        double lo = Math.min(lt, lb);
        return (hi + 0.05) / (lo + 0.05);
    }

    /** Apakah teks terbaca di atas latar (rasio kontras >= 3.0, ambang teks besar). */
    public static boolean readable(int text, int bg) {
        return contrastRatio(text, bg) >= 3.0;
    }

    private TextView rowView(View convertView, ViewGroup parent, String text,
                             int textColor, int bgColor) {
        TextView tv;
        if (convertView instanceof TextView) {
            tv = (TextView) convertView;
        } else {
            tv = new TextView(ctx);
            float density = ctx.getResources().getDisplayMetrics().density;
            int padH = (int) (16 * density + 0.5f);
            int padV = (int) (12 * density + 0.5f);
            tv.setPadding(padH, padV, padH, padV);
            tv.setTextSize(16);
        }
        // v4.23: SATU baris selalu — tanpa ini, Spinner sempit (Level
        // Smob di samping 2 checkbox, ~67dp) melipat teks per karakter
        // jadi kotak ~4x tinggi spinner normal dan teksnya terpotong/
        // tidak kelihatan (bukti foto HP v4.22). Ellipsize menjaga teks
        // panjang tetap sebaris; gravity tengah vertikal merapikan.
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER_VERTICAL);
        tv.setText(text == null ? "" : text);
        tv.setTextColor(textColor);
        tv.setBackgroundColor(bgColor);
        return tv;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ThemeManager.Theme t = ThemeManager.getCurrent(ctx);
        int[] c = selectedColors(t.textPrimary);
        return rowView(convertView, parent, getItem(position), c[0], c[1]);
    }

    @Override
    public View getDropDownView(int position, View convertView, ViewGroup parent) {
        ThemeManager.Theme t = ThemeManager.getCurrent(ctx);
        int[] c = dropdownColors(t.textPrimary, t.surface);
        return rowView(convertView, parent, getItem(position), c[0], c[1]);
    }
}
