package com.moddingtools.patcher;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;

/**
 * Animasi tekan (press) v4.1 — semua tombol + kartu yang bisa diketuk
 * BERGERAK seperti kartu "JIWA"/"MEMORI" di aplikasi Muse (foto referensi
 * user 2026-12-11: kartu yang disentuh mengecil lalu membal kembali).
 *
 * Perilaku: saat ditekan (ACTION_DOWN) view mengecil ke 0.95 selama ~100ms;
 * saat dilepas (ACTION_UP / ACTION_CANCEL) kembali ke 1.0 selama ~180ms
 * dengan sedikit pantulan (OvershootInterpolator) — via ViewPropertyAnimator
 * di UI thread. Animasi yang sedang berjalan DIBATALKAN dulu sebelum yang
 * baru dimulai, supaya tekanan cepat berkali-kali tidak menumpuk.
 *
 * Aturan pasang (lihat shouldAnimate):
 * - YA: semua Button, kartu yang bisa diketuk (baris kartu Beranda,
 *   kartu aksi), item drawer.
 * - TIDAK: Spinner (bukan tombol; dropdown-nya bisa rusak), EditText,
 *   ProgressBar, log, TextView biasa yang tidak bisa diketuk, dan
 *   drawerOverlay (layar gelap penuh saat drawer terbuka — mengecilkan
 *   overlay penuh layar itu salah, dan overlay memakai animasi alpha
 *   sendiri di MainActivity).
 * - HANYA scale yang diubah — warna/latar TIDAK disentuh (tetap dari
 *   ThemeManager + StateListDrawable v3.4 + pil aktif drawer v4.0).
 * - OnTouchListener mengembalikan FALSE supaya event sentuh tetap
 *   diteruskan — klik tetap jalan normal.
 * - Idempotent: view yang sudah terpasang (tag PressModel) dilewati,
 *   jadi attachAll() boleh dipanggil berulang (onCreate/refreshTheme/
 *   showScreen) tanpa menumpuk listener.
 * - Aplikasi ini (v4.1) TIDAK punya OnTouchListener lain — diverifikasi
 *   ButtonAnimTest; attach() memakai setOnTouchListener, jadi bila suatu
 *   saat ada view yang butuh listener sentuh sendiri, JANGAN pasang
 *   PressAnim di view itu (atau gabungkan dulu), jangan ditimpa diam-diam.
 *
 * Model murni PressModel (tanpa Android) memegang keputusan skala —
 * dipakai listener di bawah dan diuji langsung di host (ButtonAnimTest).
 */
public final class PressAnim {

    /** Skala saat ditekan (mengecil sedikit). */
    public static final float PRESSED_SCALE = 0.95f;
    /** Skala normal / saat dilepas. */
    public static final float RELEASED_SCALE = 1.0f;
    /** Durasi tekan (ms). */
    public static final int PRESS_MS = 100;
    /** Durasi kembali (ms) — dengan pantulan overshoot. */
    public static final int RELEASE_MS = 180;

    /**
     * Model murni mesin state tekan — Java murni, bisa diuji di host.
     * Hanya memegang SATU target skala terakhir: tekanan cepat berulang
     * tidak pernah menumpuk (tidak ada antrean/pengali — onDown() selalu
     * kembali ke 0.95, bukan 0.95 x 0.95).
     */
    public static final class PressModel {
        private float scale = RELEASED_SCALE;
        private boolean animating = false;

        /** Tekan: target 0.95. */
        public float onDown() {
            animating = true;
            scale = PRESSED_SCALE;
            return scale;
        }

        /** Lepas: target 1.0. */
        public float onUp() {
            animating = true;
            scale = RELEASED_SCALE;
            return scale;
        }

        /** Batal (jari geser keluar / interupsi): target 1.0. */
        public float onCancel() {
            animating = true;
            scale = RELEASED_SCALE;
            return scale;
        }

        /** Animasi selesai (dipanggil listener animator bila ada). */
        public void onAnimationEnd() {
            animating = false;
        }

        /** Kembalikan ke 1.0 saat view disembunyikan (GONE). */
        public float reset() {
            animating = false;
            scale = RELEASED_SCALE;
            return scale;
        }

        public float getScale() {
            return scale;
        }

        public boolean isAnimating() {
            return animating;
        }
    }

    private static final View.OnTouchListener LISTENER = new View.OnTouchListener() {
        @Override
        public boolean onTouch(View v, MotionEvent e) {
            if (v == null || e == null) return false;
            PressModel m = modelOf(v);
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: {
                    float s = m.onDown();
                    v.animate().cancel();
                    v.animate().scaleX(s).scaleY(s)
                            .setDuration(PRESS_MS).start();
                    break;
                }
                case MotionEvent.ACTION_UP: {
                    float s = m.onUp();
                    v.animate().cancel();
                    v.animate().scaleX(s).scaleY(s)
                            .setDuration(RELEASE_MS)
                            .setInterpolator(new OvershootInterpolator(2f)).start();
                    break;
                }
                case MotionEvent.ACTION_CANCEL: {
                    float s = m.onCancel();
                    v.animate().cancel();
                    v.animate().scaleX(s).scaleY(s)
                            .setDuration(RELEASE_MS)
                            .setInterpolator(new OvershootInterpolator(2f)).start();
                    break;
                }
                default:
                    break;
            }
            // JANGAN menelan event — klik / scroll / sentuh lain tetap jalan.
            return false;
        }
    };

    private PressAnim() {
    }

    private static PressModel modelOf(View v) {
        Object tag = v.getTag(R.id.press_anim_attached);
        if (tag instanceof PressModel) return (PressModel) tag;
        PressModel m = new PressModel();
        v.setTag(R.id.press_anim_attached, m);
        return m;
    }

    /**
     * Apakah view ini boleh dianimasikan tekan?
     * Ya: Button, atau view lain yang bisa diketuk (kartu / item drawer).
     * Tidak: Spinner, EditText, ProgressBar, drawerOverlay, view biasa
     * yang tidak bisa diketuk.
     */
    public static boolean shouldAnimate(View v) {
        if (v == null) return false;
        if (v instanceof Spinner) return false;
        if (v instanceof EditText) return false;
        if (v instanceof ProgressBar) return false;
        if (v.getId() == R.id.drawerOverlay) return false;
        if (v instanceof Button) return true;
        return v.isClickable();
    }

    /** Pasang animasi tekan ke satu view (idempotent — sudah terpasang dilewati). */
    public static void attach(View v) {
        if (!shouldAnimate(v)) return;
        if (v.getTag(R.id.press_anim_attached) instanceof PressModel) return;
        v.setTag(R.id.press_anim_attached, new PressModel());
        v.setOnTouchListener(LISTENER);
    }

    /** Pasang animasi tekan ke SELURUH hierarki view (rekursif, idempotent). */
    public static void attachAll(View root) {
        if (root == null) return;
        try {
            attach(root);
            if (root instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) root;
                for (int i = 0; i < g.getChildCount(); i++) attachAll(g.getChildAt(i));
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * Kembalikan scale semua view terpasang ke 1.0 + batalkan animasinya.
     * Dipanggil saat pindah layar (showScreen) supaya tidak ada tombol/
     * kartu yang tertinggal mengecil saat layarnya disembunyikan (GONE).
     */
    public static void resetScales(View root) {
        if (root == null) return;
        try {
            Object tag = root.getTag(R.id.press_anim_attached);
            if (tag instanceof PressModel) {
                root.animate().cancel();
                ((PressModel) tag).reset();
                root.setScaleX(RELEASED_SCALE);
                root.setScaleY(RELEASED_SCALE);
            }
            if (root instanceof ViewGroup) {
                ViewGroup g = (ViewGroup) root;
                for (int i = 0; i < g.getChildCount(); i++) resetScales(g.getChildAt(i));
            }
        } catch (Exception ignored) {
        }
    }
}
