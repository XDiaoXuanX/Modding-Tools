package com.moddingtools.patcher;

import java.util.Random;

/**
 * Mesin keadaan (state machine) overlay efek animasi v4.4 — Java murni,
 * tanpa Android, supaya bisa disimulasikan di host (EffectOverlayTest).
 * EffectOverlayView hanya membungkus model ini (visibility, cat, loop
 * invalidate); semua keputusan ada di sini.
 *
 * BUG COLD-START v4.2 YANG DIPERBAIKI DI SINI:
 * setEffect() lama mengandalkan getWidth() SAAT DIPANGGIL — bila dipanggil
 * dari onCreate/onResume SEBELUM layout pertama (lebar 0), efek dibuang
 * (model=null + GONE); start() tetap menyetel running=true; onSizeChanged()
 * sesudah layout membuat model baru TAPI tidak pernah menampilkan overlay
 * dan tidak invalidate — overlay TERTINGGAL GONE selamanya (suara jalan,
 * gambar tidak muncul — persis laporan user).
 *
 * Aturan baru (satu-satunya sumber kebenaran):
 * - setEffect() MENYIMPAN nama efek walau view belum terukur; model baru
 *   dibuat saat onSizeChanged() pertama kali (view sudah punya ukuran).
 * - onSizeChanged() dengan efek aktif: model dibuat/diresize + visible=true.
 * - start() TIDAK PERNAH diam-diam return saat sudah jalan — view selalu
 *   invalidate sesudahnya (lihat EffectOverlayView.syncState), jadi loop
 *   selalu dibangunkan.
 * - setEffect("mati") / efek tak dikenal: model=null + visible=false +
 *   running=false (aman).
 */
public final class EffectOverlayModel {

    private String effect = ThemeManager.EFFECT_OFF;
    private int width;
    private int height;
    private int background = 0xFF121212; // latar gelap (default)
    private boolean visible;  // false = GONE
    private boolean running;
    private EffectParticles model;
    private final Random rnd;

    public EffectOverlayModel() {
        this(new Random());
    }

    public EffectOverlayModel(Random rnd) {
        this.rnd = rnd != null ? rnd : new Random();
    }

    public String getEffect() { return effect; }
    public boolean isVisible() { return visible; }
    public boolean isRunning() { return running; }
    public boolean isMeasured() { return width > 0 && height > 0; }
    public EffectParticles getModel() { return model; }
    public int getBackground() { return background; }

    /** Warna cat partikel untuk efek + latar saat ini (kontras tema v4.4). */
    public int getPaintColor() {
        return EffectParticles.colorFor(effect, background);
    }

    /** Latar tema saat ini (dari ThemeManager.getCurrent().background). */
    public void setBackground(int bg) {
        background = bg;
    }

    /**
     * Ganti efek. TIDAK mengandalkan ukuran saat dipanggil: bila view
     * belum terukur, efek DISIMPAN dan model dibuat saat onSizeChanged.
     */
    public void setEffect(String newEffect) {
        if (newEffect == null) newEffect = ThemeManager.EFFECT_OFF;
        if (!ThemeManager.isValidEffect(newEffect)) newEffect = ThemeManager.EFFECT_OFF;
        effect = newEffect;
        if (ThemeManager.EFFECT_OFF.equals(effect)) {
            model = null;
            visible = false;
            running = false;
            return;
        }
        if (isMeasured()) {
            model = new EffectParticles(effect, width, height, rnd, background);
            visible = true;
        } else {
            // Belum terukur (cold-start) — JANGAN buang efeknya;
            // onSizeChanged() akan membuat model + menampilkan overlay.
            model = null;
            visible = false;
        }
    }

    /**
     * Ukuran view berubah / pertama kali terukur. Dengan efek aktif:
     * model dibuat (atau diresize) + overlay DITAMPILKAN — inilah
     * perbaikan bug cold-start v4.2 (dulu visible tidak pernah disetel).
     */
    public void onSizeChanged(int w, int h) {
        width = w;
        height = h;
        if (w <= 0 || h <= 0) return;
        if (ThemeManager.EFFECT_OFF.equals(effect)) {
            model = null;
            visible = false;
            return;
        }
        if (model != null) {
            model.resize(w, h);
        } else {
            model = new EffectParticles(effect, w, h, rnd, background);
        }
        visible = true;
    }

    /**
     * Mulai loop. Selalu tandai visible + running bila efek aktif;
     * view memanggil postInvalidateOnAnimation sesudahnya walau
     * start() dipanggil dua kali (dulu: return diam-diam bila running).
     */
    public void start() {
        if (ThemeManager.EFFECT_OFF.equals(effect)) return;
        visible = true;
        if (model == null && isMeasured()) {
            model = new EffectParticles(effect, width, height, rnd, background);
        }
        running = true;
    }

    /** Hentikan loop (frame terakhir tetap tergambar; visible tidak diubah). */
    public void stop() {
        running = false;
    }
}
